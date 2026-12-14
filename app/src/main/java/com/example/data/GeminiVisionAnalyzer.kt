package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.model.FactItem
import com.example.model.IdentificationCertainty
import com.example.model.ImageSource
import com.example.model.LandmarkDetails
import com.example.model.ObjectFactBlock
import com.example.model.RecognizedObject
import com.example.model.ReferenceVerification
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.ScannerMode
import com.example.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

interface VisionScanAnalyzer {
    suspend fun analyze(
        imageSource: ImageSource,
        presetId: String?,
        mode: ScannerMode,
        autoSave: Boolean,
        defaultCategory: ScanCategory?,
        highAccuracyMode: Boolean,
        onProgress: (Float) -> Unit = {}
    ): ScanRecord
}

class LocalSampleVisionAnalyzer(
    private val repository: SampleScanRepository
) : VisionScanAnalyzer {
    override suspend fun analyze(
        imageSource: ImageSource,
        presetId: String?,
        mode: ScannerMode,
        autoSave: Boolean,
        defaultCategory: ScanCategory?,
        highAccuracyMode: Boolean,
        onProgress: (Float) -> Unit
    ): ScanRecord {
        onProgress(0.55f)
        val record = repository.analyzeSource(
            imageSource = imageSource,
            presetId = presetId,
            mode = mode,
            autoSave = autoSave,
            defaultCategory = defaultCategory,
            highAccuracyMode = highAccuracyMode
        )
        onProgress(1.0f)
        return record
    }
}

private data class GeminiFactDto(
    val label: String? = null,
    val value: String? = null
)

private data class GeminiObjectDto(
    val name: String? = null,
    val subtitle: String? = null,
    val category: String? = null,
    val confidencePercent: Int? = null,
    val certaintyLevel: String? = null,
    val uncertaintyReason: String? = null,
    val cityMunicipality: String? = null,
    val province: String? = null,
    val region: String? = null,
    val country: String? = null,
    val historicalBackground: String? = null,
    val culturalSignificance: String? = null,
    val interestingFacts: List<String>? = null,
    val aboutText: String? = null,
    val factSectionTitle: String? = null,
    val servingNote: String? = null,
    val facts: List<GeminiFactDto>? = null,
    val tipText: String? = null
)

private data class GeminiScanPayloadDto(
    val sceneTitle: String? = null,
    val objects: List<GeminiObjectDto>? = null
)

object GeminiResponseParser {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(GeminiScanPayloadDto::class.java)

    private val uncertaintyTitleMarkers = listOf(
        "unidentified",
        "unknown",
        "uncertain",
        "not clearly",
        "unrecognized"
    )

    fun parseAndValidate(
        jsonString: String,
        imageSource: ImageSource,
        autoSave: Boolean,
        timeNow: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
        idSuffix: String = "${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(4)}"
    ): ScanRecord {
        val trimmed = jsonString.trim()
        if (trimmed.isEmpty()) {
            throw IllegalStateException("Gemini Vision returned an empty response. Please tap Retry.")
        }

        val root = try {
            payloadAdapter.fromJson(trimmed)
        } catch (e: Exception) {
            throw IllegalStateException("Gemini Vision returned an invalid response format. Please tap Retry.", e)
        } ?: throw IllegalStateException("Gemini Vision returned an invalid response format. Please tap Retry.")

        val sceneTitle = root.sceneTitle.orEmpty().trim()
        val objectsList = root.objects
            ?: throw IllegalStateException("No objects were returned in the AI response. Please try again.")

        val recognizedObjects = buildList {
            objectsList.forEachIndexed { index, objDto ->
                val name = objDto.name.orEmpty().trim()
                if (name.isEmpty()) return@forEachIndexed

                val category = parseCategory(objDto.category ?: "PRODUCT")
                val rawConfidence = objDto.confidencePercent ?: 85
                val cityMunicipality = objDto.cityMunicipality.orEmpty().trim()
                val province = objDto.province.orEmpty().trim()
                val region = objDto.region.orEmpty().trim()
                val country = objDto.country.orEmpty().trim()
                val historicalBackground = objDto.historicalBackground.orEmpty().trim()
                val culturalSignificance = objDto.culturalSignificance.orEmpty().trim()
                val interestingFacts = objDto.interestingFacts.orEmpty()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(4)

                var certainty = parseCertainty(objDto.certaintyLevel, rawConfidence)
                val nameIndicatesUncertainty = uncertaintyTitleMarkers.any {
                    name.contains(it, ignoreCase = true)
                }
                val locationUnknownForLandmark = category == ScanCategory.LANDMARK &&
                    !hasConcretePlace(cityMunicipality) &&
                    !hasConcretePlace(province) &&
                    !hasConcretePlace(country)

                if (nameIndicatesUncertainty || (locationUnknownForLandmark && historicalBackground.isUnidentifiedText())) {
                    certainty = IdentificationCertainty.UNCERTAIN
                } else if (category == ScanCategory.LANDMARK && locationUnknownForLandmark && certainty == IdentificationCertainty.HIGH) {
                    certainty = IdentificationCertainty.MEDIUM
                }

                val confidence = when (certainty) {
                    IdentificationCertainty.UNCERTAIN -> rawConfidence.coerceIn(30, 64)
                    IdentificationCertainty.MEDIUM -> rawConfidence.coerceIn(55, 84)
                    IdentificationCertainty.HIGH -> rawConfidence.coerceIn(50, 99)
                }

                val rawUncertaintyReason = objDto.uncertaintyReason.orEmpty().trim()
                val uncertaintyReason = when {
                    certainty == IdentificationCertainty.HIGH && rawUncertaintyReason.isBlank() -> null
                    rawUncertaintyReason.isNotBlank() -> rawUncertaintyReason
                    certainty == IdentificationCertainty.UNCERTAIN -> {
                        "Visual details in this image (such as a cropped angle, lighting, or lack of distinctive architecture or signage) are insufficient to confirm the exact landmark."
                    }
                    else -> null
                }

                val rawSubtitle = objDto.subtitle.orEmpty().trim()
                val subtitle = when {
                    category == ScanCategory.LANDMARK && rawSubtitle.isEmpty() -> {
                        buildLandmarkSubtitle(cityMunicipality, province, country)
                    }
                    rawSubtitle.isNotEmpty() -> rawSubtitle
                    else -> defaultUncertainSubtitle(category)
                }

                val rawAbout = objDto.aboutText.orEmpty().trim()
                val aboutText = when {
                    rawAbout.isNotEmpty() -> rawAbout
                    category == ScanCategory.LANDMARK && historicalBackground.isNotEmpty() -> historicalBackground
                    else -> "Identified visually as $name (${category.singularLabel})."
                }

                val rawSectionTitle = objDto.factSectionTitle.orEmpty().trim()
                val sectionTitle = when (category) {
                    ScanCategory.FOOD -> if (rawSectionTitle.contains("estimate", ignoreCase = true)) {
                        rawSectionTitle
                    } else {
                        "Estimated Nutrition"
                    }
                    else -> rawSectionTitle.ifEmpty { defaultSectionTitle(category) }
                }

                val rawServingNote = objDto.servingNote.orEmpty().trim()
                val servingNote = when {
                    rawServingNote.isEmpty() -> "Estimated per serving (approx.)"
                    rawServingNote.contains("estimat", ignoreCase = true) -> rawServingNote
                    else -> "Estimated · $rawServingNote"
                }

                val rawTip = objDto.tipText.orEmpty().trim()
                val tipText = if (category == ScanCategory.FOOD) {
                    if (rawTip.contains("estimat", ignoreCase = true)) {
                        rawTip
                    } else if (rawTip.isNotEmpty()) {
                        "$rawTip Values shown are AI visual estimates."
                    } else {
                        "Nutrition values are AI visual estimates based on visible ingredients and portion size."
                    }
                } else if (category == ScanCategory.LANDMARK && rawTip.isEmpty() && interestingFacts.isNotEmpty()) {
                    interestingFacts.first()
                } else {
                    rawTip.ifEmpty { "Save to History or bookmark this item for quick reference." }
                }

                val rawFacts = objDto.facts.orEmpty().mapNotNull { item ->
                    val label = item.label.orEmpty().trim()
                    val value = item.value.orEmpty().trim()
                    if (label.isNotEmpty() && value.isNotEmpty()) {
                        FactItem(label = label, value = value)
                    } else {
                        null
                    }
                }

                val hasLandmarkFields = category == ScanCategory.LANDMARK ||
                    hasConcretePlace(cityMunicipality) ||
                    hasConcretePlace(province) ||
                    hasConcretePlace(region) ||
                    hasConcretePlace(country) ||
                    historicalBackground.isNotEmpty() ||
                    culturalSignificance.isNotEmpty() ||
                    interestingFacts.isNotEmpty()

                val landmarkDetails = if (hasLandmarkFields) {
                    LandmarkDetails(
                        cityMunicipality = cityMunicipality.ifEmpty { "Not clearly identifiable" },
                        province = province.ifEmpty { "Not clearly identifiable" },
                        region = region.ifEmpty { "Not clearly identifiable" },
                        country = country.ifEmpty { "Not clearly identifiable" },
                        historicalBackground = historicalBackground.ifEmpty { aboutText },
                        culturalSignificance = culturalSignificance,
                        interestingFacts = interestingFacts.ifEmpty {
                            rawTip.takeIf { it.isNotBlank() && !it.startsWith("Save to History") }
                                ?.let { listOf(it) }
                                .orEmpty()
                        }
                    )
                } else {
                    null
                }

                val factItems = normalizeCategoryFacts(category, rawFacts, landmarkDetails)
                val factBlock = if (category == ScanCategory.FOOD) {
                    ObjectFactBlock.NutritionTable(
                        sectionTitle = sectionTitle,
                        servingNote = servingNote,
                        rows = factItems
                    )
                } else {
                    ObjectFactBlock.FactGrid(
                        sectionTitle = sectionTitle,
                        items = factItems
                    )
                }

                val initialVerification = if (category == ScanCategory.LANDMARK) {
                    ReferenceVerification(
                        status = VerificationStatus.AI_ONLY,
                        sourceName = "Gemini Vision",
                        note = if (certainty == IdentificationCertainty.UNCERTAIN) {
                            "Identification is AI-generated with low certainty; reference lookup was skipped."
                        } else {
                            "AI-generated identification via Gemini Vision."
                        }
                    )
                } else {
                    null
                }

                add(
                    RecognizedObject(
                        id = "obj_${idSuffix}_$index",
                        name = name,
                        subtitle = subtitle,
                        category = category,
                        confidencePercent = confidence,
                        imageSource = imageSource,
                        aboutText = aboutText,
                        factBlock = factBlock,
                        tipText = tipText,
                        certainty = certainty,
                        uncertaintyReason = uncertaintyReason,
                        landmarkDetails = landmarkDetails,
                        verification = initialVerification
                    )
                )
            }
        }

        if (recognizedObjects.isEmpty()) {
            throw IllegalStateException(
                "No recognizable objects were found in this image. Try retaking with clearer lighting."
            )
        }

        val resolvedTitle = sceneTitle.ifEmpty {
            if (recognizedObjects.size == 1) recognizedObjects.first().name
            else "${recognizedObjects.first().name} + ${recognizedObjects.size - 1} more"
        }

        return ScanRecord(
            id = "scan_$idSuffix",
            title = resolvedTitle,
            dayLabel = "Today",
            timeLabel = timeNow,
            imageSource = imageSource,
            objects = recognizedObjects,
            isSavedToHistory = autoSave
        )
    }

    private fun parseCertainty(rawLevel: String?, confidencePercent: Int): IdentificationCertainty {
        return when (rawLevel?.trim()?.uppercase(Locale.US)) {
            "HIGH" -> IdentificationCertainty.HIGH
            "MEDIUM", "MODERATE" -> IdentificationCertainty.MEDIUM
            "UNCERTAIN", "LOW" -> IdentificationCertainty.UNCERTAIN
            else -> when {
                confidencePercent < 65 -> IdentificationCertainty.UNCERTAIN
                confidencePercent < 80 -> IdentificationCertainty.MEDIUM
                else -> IdentificationCertainty.HIGH
            }
        }
    }

    private fun hasConcretePlace(value: String): Boolean {
        return value.isNotBlank() && !value.isUnidentifiedText()
    }

    private fun String.isUnidentifiedText(): Boolean {
        val lower = trim().lowercase(Locale.US)
        return lower.isEmpty() ||
            lower.contains("not clearly") ||
            lower.contains("unidentified") ||
            lower.contains("unknown")
    }

    private fun buildLandmarkSubtitle(
        cityMunicipality: String,
        province: String,
        country: String
    ): String {
        val parts = listOf(cityMunicipality, province, country)
            .filter { hasConcretePlace(it) }
            .distinct()
        return if (parts.isEmpty()) "Location not clearly identifiable" else parts.joinToString(", ")
    }

    private fun normalizeCategoryFacts(
        category: ScanCategory,
        rawFacts: List<FactItem>,
        landmarkDetails: LandmarkDetails?
    ): List<FactItem> {
        if (category == ScanCategory.LANDMARK && landmarkDetails != null) {
            val geoFacts = listOf(
                FactItem("City / Municipality", landmarkDetails.cityMunicipality),
                FactItem("Province", landmarkDetails.province),
                FactItem("Region", landmarkDetails.region),
                FactItem("Country", landmarkDetails.country)
            )
            val existingLabels = geoFacts.map { it.label.lowercase(Locale.US) }.toSet()
            val extraFacts = rawFacts.filterNot { item ->
                val l = item.label.lowercase(Locale.US)
                l in existingLabels || l == "location" || l == "city" || l == "municipality"
            }.take(2)
            return (geoFacts + extraFacts)
        }
        if (category != ScanCategory.FOOD) {
            return rawFacts.ifEmpty {
                listOf(FactItem("Identification", "Visual match"))
            }
        }
        val normalized = rawFacts.map { item ->
            val labelLower = item.label.lowercase(Locale.US)
            val isMacroOrCalorie = labelLower.contains("calor") ||
                labelLower.contains("protein") ||
                labelLower.contains("carb") ||
                labelLower.contains("fat")
            val finalLabel = if (isMacroOrCalorie && !labelLower.contains("est")) {
                "Est. ${item.label}"
            } else {
                item.label
            }
            FactItem(label = finalLabel, value = item.value)
        }
        return normalized.ifEmpty {
            listOf(
                FactItem("Ingredients", "Not clearly identifiable"),
                FactItem("Est. Calories", "Estimate unavailable"),
                FactItem("Est. Protein", "Estimate unavailable"),
                FactItem("Est. Carbohydrates", "Estimate unavailable"),
                FactItem("Est. Fat", "Estimate unavailable")
            )
        }
    }

    private fun parseCategory(raw: String): ScanCategory {
        val cleaned = raw.trim().uppercase(Locale.US)
        return when {
            cleaned == "PLANT" || cleaned == "PLANTS" -> ScanCategory.PLANT
            cleaned == "LANDMARK" || cleaned == "LANDMARKS" -> ScanCategory.LANDMARK
            cleaned == "PRODUCT" || cleaned == "PRODUCTS" -> ScanCategory.PRODUCT
            cleaned == "ANIMAL" || cleaned == "ANIMALS" -> ScanCategory.ANIMAL
            cleaned.startsWith("FOOD") -> ScanCategory.FOOD
            else -> ScanCategory.PRODUCT
        }
    }

    private fun defaultUncertainSubtitle(category: ScanCategory): String = when (category) {
        ScanCategory.PLANT -> "Scientific name not clearly identifiable"
        ScanCategory.LANDMARK -> "Location not clearly identifiable"
        ScanCategory.PRODUCT -> "Product · Brand not clearly visible"
        ScanCategory.ANIMAL -> "Species not clearly identifiable"
        ScanCategory.FOOD -> "Visible ingredients vary"
    }

    private fun defaultSectionTitle(category: ScanCategory): String = when (category) {
        ScanCategory.PLANT -> "Characteristics & Care"
        ScanCategory.LANDMARK -> "Location & Details"
        ScanCategory.PRODUCT -> "Product Details"
        ScanCategory.ANIMAL -> "Characteristics & Habitat"
        ScanCategory.FOOD -> "Estimated Nutrition"
    }
}

private const val TAG = "GeminiVisionAnalyzer"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_DIMENSION_PX = 1280
private const val MAX_WIKIPEDIA_VERIFICATIONS_PER_SCAN = 2

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiVisionAnalyzer(
    context: Context,
    private val landmarkVerifier: LandmarkVerifier = WikimediaLandmarkVerifier()
) : VisionScanAnalyzer {

    private val appContext = context.applicationContext

    private val scanResponseSchema: Schema = Schema.obj(
        properties = mapOf(
            "sceneTitle" to Schema.string(
                description = "Concise 2-4 word title summarizing the scanned photo or primary subject."
            ),
            "objects" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(
                            description = "Official or commonly recognized name. For uncertain landmarks, use a descriptive non-fabricated label such as 'Spanish Colonial Church (Unidentified)'."
                        ),
                        "subtitle" to Schema.string(
                            description = "PLANT: scientific name; LANDMARK: City/Municipality, Province, Country (or 'Location not clearly identifiable'); PRODUCT: Type and recognizable brand; ANIMAL: species; FOOD: recognizable ingredients. Never invent uncertain info."
                        ),
                        "category" to Schema.enumeration(
                            values = listOf("PLANT", "LANDMARK", "PRODUCT", "ANIMAL", "FOOD"),
                            description = "Classify into PLANT, LANDMARK, PRODUCT, ANIMAL, or FOOD."
                        ),
                        "confidencePercent" to Schema.integer(
                            description = "Visual confidence score: 85-99 for HIGH certainty, 65-84 for MEDIUM, 35-64 for UNCERTAIN."
                        ),
                        "certaintyLevel" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "UNCERTAIN"),
                            description = "HIGH when distinctive visual cues confirm the exact subject; MEDIUM when probable; UNCERTAIN when visual clues are insufficient or ambiguous."
                        ),
                        "uncertaintyReason" to Schema.string(
                            description = "If certaintyLevel is UNCERTAIN or MEDIUM, explain specifically which visual clues are missing or ambiguous (e.g., cropped facade, generic interior, no visible inscription, obscured skyline). Empty string if HIGH."
                        ),
                        "cityMunicipality" to Schema.string(
                            description = "For LANDMARK only: official city or municipality, or 'Not clearly identifiable' if unsure. Empty string for non-landmarks."
                        ),
                        "province" to Schema.string(
                            description = "For LANDMARK only: official province (or 'Metro Manila' for NCR), or 'Not clearly identifiable' if unsure. Empty string for non-landmarks."
                        ),
                        "region" to Schema.string(
                            description = "For LANDMARK only: official region (e.g. 'Ilocos Region (Region I)', 'Central Visayas (Region VII)', 'Davao Region (Region XI)', 'BARMM', 'NCR'), or 'Not clearly identifiable'. Empty string for non-landmarks."
                        ),
                        "country" to Schema.string(
                            description = "For LANDMARK only: country (e.g. 'Philippines'), or 'Not clearly identifiable' if unsure. Empty string for non-landmarks."
                        ),
                        "historicalBackground" to Schema.string(
                            description = "For LANDMARK only: concise verified historical background (founding era, builders, key events); state 'Not clearly identifiable' if landmark identity is uncertain. Empty string for non-landmarks."
                        ),
                        "culturalSignificance" to Schema.string(
                            description = "For LANDMARK only: cultural, heritage, or architectural significance (e.g. UNESCO Heritage, national shrine, local festival/tradition); state 'Not clearly identifiable' if uncertain. Empty string for non-landmarks."
                        ),
                        "interestingFacts" to Schema.array(
                            items = Schema.string(description = "Verified interesting fact."),
                            description = "For LANDMARK only: 1-3 concise verified interesting facts; empty list if uncertain or non-landmark."
                        ),
                        "aboutText" to Schema.string(
                            description = "PLANT: characteristics; LANDMARK: concise visual & heritage overview; PRODUCT: type & uses; ANIMAL: characteristics; FOOD: dish summary & visible ingredients. Only state visually supported or verified facts."
                        ),
                        "factSectionTitle" to Schema.string(
                            description = "PLANT: Characteristics & Care; LANDMARK: Location & Details; PRODUCT: Product Details; ANIMAL: Characteristics & Habitat; FOOD: Estimated Nutrition."
                        ),
                        "servingNote" to Schema.string(
                            description = "For FOOD: 'Estimated per serving (approx.)' or 'Estimated per 100 g'. Empty string for non-food."
                        ),
                        "facts" to Schema.array(
                            items = Schema.obj(
                                properties = mapOf(
                                    "label" to Schema.string(description = "Attribute or nutrition label."),
                                    "value" to Schema.string(description = "Concise factual value or estimate; write 'Not clearly identifiable' if uncertain.")
                                )
                            ),
                            description = "PLANT: Scientific Name, Characteristics, Watering, Sunlight. LANDMARK: Era/Built, Architectural Style or Type. PRODUCT: Type, Brand, Uses, Material/Feature. ANIMAL: Species, Characteristics, Habitat, Diet. FOOD: Ingredients, Est. Calories, Est. Protein, Est. Carbohydrates, Est. Fat."
                        ),
                        "tipText" to Schema.string(
                            description = "PLANT: care tip; LANDMARK: key highlight or interesting fact; PRODUCT: practical use tip; ANIMAL: habitat/care insight; FOOD: clear note that nutrition values are estimates."
                        )
                    )
                ),
                description = "Between 1 and 6 visible objects clearly detected in the image; empty list if no recognizable object is visible."
            )
        )
    )

    private val sharedSystemInstruction = content {
        text(
            "You are MultiScan AI's visual recognition engine. Inspect only the supplied image and " +
                "return raw JSON matching the response schema.\n" +
                "Rules:\n" +
                "1. Detect prominent, clearly visible objects (up to 6) and classify each into PLANT, LANDMARK, PRODUCT, ANIMAL, or FOOD.\n" +
                "2. STRICT ANTI-HALLUCINATION: Never invent a landmark name, city/municipality, province, region, historical date, historical event, scientific name, species, or brand. If evidence is insufficient, mark certaintyLevel as 'UNCERTAIN' (or 'MEDIUM' if only partly supported), state 'Not clearly identifiable' for unknown fields, keep confidencePercent <= 64 when UNCERTAIN, and clearly explain in uncertaintyReason which visual clues are missing or ambiguous.\n" +
                "3. PHILIPPINE LANDMARK RECOGNITION (Luzon, Visayas, Mindanao):\n" +
                "   - Recognize natural landmarks, historical sites, churches, monuments, museums, bridges, and tourist attractions across Luzon (e.g., Cordillera, Ilocos, Cagayan Valley, Central Luzon, NCR, CALABARZON, MIMAROPA, Bicol), Visayas (Western, Central, Eastern Visayas), and Mindanao (Davao, Northern/Southern Mindanao, Caraga, Zamboanga, BARMM).\n" +
                "   - Carefully distinguish visually similar Philippine churches (masonry such as coral stone vs. brick vs. adobe/tuff, pediment relief carvings, detached vs. attached bell towers), mountains/volcanoes (cone symmetry, crater lake, karst hills, ridge profile), monuments (obelisk vs. bronze group vs. marker inscriptions), bridges (truss/arch/cable-stayed span), and colonial/civic museums.\n" +
                "   - Never assume a generic church altar, stone wall, unnamed mountain trail, or cropped facade is a famous landmark unless distinctive features confirm it.\n" +
                "   - For every LANDMARK, populate cityMunicipality, province, region, country, historicalBackground, culturalSignificance, and interestingFacts (using 'Not clearly identifiable' for any unconfirmed field).\n" +
                "4. Other categories:\n" +
                "   - PLANT: common name, scientific name when identifiable, characteristics, and care tips.\n" +
                "   - PRODUCT: product name, type, recognizable brand (or 'Not clearly visible'), and uses.\n" +
                "   - ANIMAL: common name, species when identifiable, characteristics, and habitat.\n" +
                "   - FOOD: food name, recognizable ingredients, and nutrition figures strictly labeled as visual estimates (e.g. 'Est. ~240 kcal')."
        )
    }

    private fun buildGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = scanResponseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = buildGenerationConfig(ThinkingLevel.LOW),
            systemInstruction = sharedSystemInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = buildGenerationConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedSystemInstruction
        )
    }

    override suspend fun analyze(
        imageSource: ImageSource,
        presetId: String?,
        mode: ScannerMode,
        autoSave: Boolean,
        defaultCategory: ScanCategory?,
        highAccuracyMode: Boolean,
        onProgress: (Float) -> Unit
    ): ScanRecord {
        onProgress(0.18f)
        val bitmap = decodeScaledBitmap(imageSource)
        onProgress(0.32f)

        val prompt = content {
            image(bitmap)
            text(buildPromptText(mode, defaultCategory, highAccuracyMode))
        }

        val jsonPayload = try {
            runWithFallback { model ->
                val buffer = StringBuilder()
                var chunkProgress = 0.40f
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        chunkProgress = (chunkProgress + 0.07f).coerceAtMost(0.84f)
                        onProgress(chunkProgress)
                    }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapReadableException(e)
        }

        onProgress(0.88f)
        val parsed = GeminiResponseParser.parseAndValidate(
            jsonString = jsonPayload,
            imageSource = imageSource,
            autoSave = autoSave
        )
        val enriched = enrichWithReferenceVerification(parsed)
        onProgress(1.0f)
        return enriched
    }

    internal suspend fun enrichWithReferenceVerification(scan: ScanRecord): ScanRecord {
        var verificationsUsed = 0
        val updatedObjects = scan.objects.map { obj ->
            if (obj.category != ScanCategory.LANDMARK) {
                return@map obj
            }
            if (obj.certainty == IdentificationCertainty.UNCERTAIN) {
                return@map obj
            }
            if (verificationsUsed >= MAX_WIKIPEDIA_VERIFICATIONS_PER_SCAN) {
                return@map obj
            }
            verificationsUsed++
            val details = obj.landmarkDetails
            val verification = landmarkVerifier.verifyLandmark(
                name = obj.name,
                cityMunicipality = details?.cityMunicipality.orEmpty(),
                province = details?.province.orEmpty(),
                region = details?.region.orEmpty(),
                country = details?.country.orEmpty()
            )
            obj.copy(verification = verification)
        }
        return scan.copy(objects = updatedObjects)
    }

    private fun buildPromptText(
        mode: ScannerMode,
        defaultCategory: ScanCategory?,
        highAccuracyMode: Boolean
    ): String {
        val modeGuidance = when (mode) {
            ScannerMode.AUTO -> "Identify every clearly visible object (up to 6) across Plants, Landmarks, Products, Animals, and Food."
            ScannerMode.PLANT -> "Focus on botanical identification: common name, scientific name if identifiable, plant characteristics, and care tips."
            ScannerMode.LANDMARK -> "Focus on Landmark Recognition, with special attention to Philippine landmarks across Luzon, Visayas, and Mindanao (natural wonders, historic sites, churches, monuments, museums, bridges, and attractions). Inspect stonework, facade carvings, bell towers, landforms, plaques, and structural spans to distinguish visually similar sites. Return official name, city/municipality, province, region, country, historical background, cultural significance, and interesting facts. If visual clues are insufficient, set certaintyLevel to UNCERTAIN and explain why in uncertaintyReason instead of guessing."
            ScannerMode.BARCODE -> "Focus on visible products, packaging, SKU/barcode text, product type, brand if recognizable, and everyday uses."
            ScannerMode.TEXT -> "Read visible packaging labels, signs, menus, or food nutrition labels and classify the associated item accurately."
        }
        val categoryHint = defaultCategory?.let {
            " Give extra attention to objects in the ${it.pluralLabel} category if present."
        }.orEmpty()
        val accuracyHint = if (highAccuracyMode) {
            " Inspect fine details carefully, never guess uncertain names or locations, explain missing visual clues when uncertain, and clearly label any food nutrition numbers as estimates."
        } else {
            " Keep descriptions concise while remaining factual, marking uncertain items honestly, and labeling any food nutrition values as estimates."
        }
        return "$modeGuidance$categoryHint$accuracyHint"
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun mapReadableException(e: Exception): Exception {
        val chainMessages = generateSequence<Throwable>(e) { it.cause }
            .mapNotNull { it.message }
            .joinToString(" | ")
            .lowercase(Locale.US)

        val isNetworkError = e is UnknownHostException ||
            e is ConnectException ||
            e is SocketTimeoutException ||
            (e is IOException && "unable to resolve host" in chainMessages) ||
            "unable to resolve host" in chainMessages ||
            "failed to connect" in chainMessages ||
            "network is unreachable" in chainMessages

        if (isNetworkError) {
            return IllegalStateException(
                "No internet connection detected. Check your connection and tap Retry.",
                e
            )
        }
        return e
    }

    private suspend fun decodeScaledBitmap(imageSource: ImageSource): Bitmap = withContext(Dispatchers.IO) {
        val rawBitmap = when (imageSource) {
            is ImageSource.DrawableRes -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(appContext.resources, imageSource.resId, bounds)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION_PX)
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeResource(appContext.resources, imageSource.resId, decodeOpts)
                    ?: throw IllegalStateException("Unable to decode the selected image.")
            }

            is ImageSource.UriString -> {
                if (imageSource.uri.isBlank()) {
                    throw IllegalArgumentException("No image was selected for analysis.")
                }
                val uri = Uri.parse(imageSource.uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(appContext.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val maxSide = max(info.size.width, info.size.height)
                        if (maxSide > MAX_IMAGE_DIMENSION_PX && maxSide > 0) {
                            val scale = MAX_IMAGE_DIMENSION_PX.toFloat() / maxSide.toFloat()
                            decoder.setTargetSize(
                                (info.size.width * scale).toInt().coerceAtLeast(1),
                                (info.size.height * scale).toInt().coerceAtLeast(1)
                            )
                        }
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, bounds)
                    } ?: throw IllegalStateException("Unable to open the selected photo.")
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIMENSION_PX)
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream, null, decodeOpts)
                    } ?: throw IllegalStateException("Unable to decode the selected photo.")
                }
            }
        }
        scaleDownIfNeeded(rawBitmap, MAX_IMAGE_DIMENSION_PX)
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sampleSize = 1
        if (width <= 0 || height <= 0) return sampleSize
        var w = width
        var h = height
        while (max(w, h) > maxDim * 2) {
            w /= 2
            h /= 2
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val currentMax = max(bitmap.width, bitmap.height)
        if (currentMax <= maxDim || currentMax <= 0) {
            return if (bitmap.config == Bitmap.Config.ARGB_8888) {
                bitmap
            } else {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            }
        }
        val scale = maxDim.toFloat() / currentMax.toFloat()
        val targetWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }
}
