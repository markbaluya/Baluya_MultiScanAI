package com.example.data.local

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.FactItem
import com.example.model.IdentificationCertainty
import com.example.model.ImageSource
import com.example.model.LandmarkDetails
import com.example.model.ObjectFactBlock
import com.example.model.RecognizedObject
import com.example.model.ReferenceVerification
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.VerificationStatus
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@Entity(tableName = "scan_records")
data class ScanRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dayLabel: String,
    val timeLabel: String,
    val imageDrawableResId: Int?,
    val imageResName: String?,
    val imageUri: String?,
    val objectsJson: String,
    val isSavedToHistory: Boolean,
    val createdAtMillis: Long
)

private data class StoredFactDto(
    val label: String = "",
    val value: String = ""
)

private data class StoredObjectDto(
    val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val category: String = ScanCategory.PRODUCT.name,
    val confidencePercent: Int = 85,
    val aboutText: String = "",
    val tipText: String = "",
    val isBookmarked: Boolean = false,
    val imageType: String = "DRAWABLE",
    val imageResId: Int? = null,
    val imageResName: String? = null,
    val imageUri: String? = null,
    val factType: String = "GRID",
    val sectionTitle: String = "Details",
    val servingNote: String = "Estimated per serving",
    val facts: List<StoredFactDto> = emptyList(),
    val certainty: String? = null,
    val uncertaintyReason: String? = null,
    val cityMunicipality: String? = null,
    val province: String? = null,
    val region: String? = null,
    val country: String? = null,
    val historicalBackground: String? = null,
    val culturalSignificance: String? = null,
    val interestingFacts: List<String>? = null,
    val verificationStatus: String? = null,
    val verificationSourceName: String? = null,
    val verificationMatchedTitle: String? = null,
    val verificationSummarySnippet: String? = null,
    val verificationReferenceUrl: String? = null,
    val verificationNote: String? = null
)

object ScanObjectCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, StoredObjectDto::class.java)
    private val objectListAdapter = moshi.adapter<List<StoredObjectDto>>(listType)

    fun encodeObjects(objects: List<RecognizedObject>, context: Context? = null): String {
        val dtos = objects.map { obj ->
            val imageType: String
            val resId: Int?
            val resName: String?
            val uri: String?
            when (val img = obj.imageSource) {
                is ImageSource.DrawableRes -> {
                    imageType = "DRAWABLE"
                    resId = img.resId
                    resName = context?.let { ctx ->
                        runCatching { ctx.resources.getResourceEntryName(img.resId) }.getOrNull()
                    }
                    uri = null
                }
                is ImageSource.UriString -> {
                    imageType = "URI"
                    resId = null
                    resName = null
                    uri = img.uri
                }
            }

            val factType: String
            val sectionTitle: String
            val servingNote: String
            val facts: List<StoredFactDto>
            when (val block = obj.factBlock) {
                is ObjectFactBlock.NutritionTable -> {
                    factType = "NUTRITION"
                    sectionTitle = block.sectionTitle
                    servingNote = block.servingNote
                    facts = block.rows.map { StoredFactDto(it.label, it.value) }
                }
                is ObjectFactBlock.FactGrid -> {
                    factType = "GRID"
                    sectionTitle = block.sectionTitle
                    servingNote = ""
                    facts = block.items.map { StoredFactDto(it.label, it.value) }
                }
            }

            StoredObjectDto(
                id = obj.id,
                name = obj.name,
                subtitle = obj.subtitle,
                category = obj.category.name,
                confidencePercent = obj.confidencePercent,
                aboutText = obj.aboutText,
                tipText = obj.tipText,
                isBookmarked = obj.isBookmarked,
                imageType = imageType,
                imageResId = resId,
                imageResName = resName,
                imageUri = uri,
                factType = factType,
                sectionTitle = sectionTitle,
                servingNote = servingNote,
                facts = facts,
                certainty = obj.certainty.name,
                uncertaintyReason = obj.uncertaintyReason,
                cityMunicipality = obj.landmarkDetails?.cityMunicipality,
                province = obj.landmarkDetails?.province,
                region = obj.landmarkDetails?.region,
                country = obj.landmarkDetails?.country,
                historicalBackground = obj.landmarkDetails?.historicalBackground,
                culturalSignificance = obj.landmarkDetails?.culturalSignificance,
                interestingFacts = obj.landmarkDetails?.interestingFacts?.takeIf { it.isNotEmpty() },
                verificationStatus = obj.verification?.status?.name,
                verificationSourceName = obj.verification?.sourceName,
                verificationMatchedTitle = obj.verification?.matchedTitle,
                verificationSummarySnippet = obj.verification?.summarySnippet,
                verificationReferenceUrl = obj.verification?.referenceUrl,
                verificationNote = obj.verification?.note
            )
        }
        return objectListAdapter.toJson(dtos)
    }

    fun decodeObjects(jsonString: String, context: Context? = null): List<RecognizedObject> {
        if (jsonString.isBlank()) return emptyList()
        val dtos = runCatching { objectListAdapter.fromJson(jsonString) }.getOrNull().orEmpty()
        return dtos.mapIndexed { index, dto ->
            val category = runCatching {
                ScanCategory.valueOf(dto.category)
            }.getOrDefault(ScanCategory.PRODUCT)

            val imageSource = decodeImageSource(
                imageType = dto.imageType,
                resId = dto.imageResId,
                resName = dto.imageResName,
                uri = dto.imageUri,
                context = context
            )

            val factItems = dto.facts.map { FactItem(it.label, it.value) }
            val factBlock = if (dto.factType == "NUTRITION") {
                ObjectFactBlock.NutritionTable(
                    sectionTitle = dto.sectionTitle,
                    servingNote = dto.servingNote.ifBlank { "Estimated per serving" },
                    rows = factItems
                )
            } else {
                ObjectFactBlock.FactGrid(
                    sectionTitle = dto.sectionTitle,
                    items = factItems
                )
            }

            val certainty = dto.certainty?.let { raw ->
                runCatching { IdentificationCertainty.valueOf(raw) }.getOrNull()
            } ?: IdentificationCertainty.HIGH

            val landmarkDetails = if (
                !dto.cityMunicipality.isNullOrBlank() ||
                !dto.province.isNullOrBlank() ||
                !dto.region.isNullOrBlank() ||
                !dto.country.isNullOrBlank() ||
                !dto.historicalBackground.isNullOrBlank() ||
                !dto.culturalSignificance.isNullOrBlank() ||
                !dto.interestingFacts.isNullOrEmpty()
            ) {
                LandmarkDetails(
                    cityMunicipality = dto.cityMunicipality.orEmpty(),
                    province = dto.province.orEmpty(),
                    region = dto.region.orEmpty(),
                    country = dto.country.orEmpty(),
                    historicalBackground = dto.historicalBackground.orEmpty(),
                    culturalSignificance = dto.culturalSignificance.orEmpty(),
                    interestingFacts = dto.interestingFacts.orEmpty()
                )
            } else {
                null
            }

            val verification = dto.verificationStatus?.let { rawStatus ->
                val status = runCatching { VerificationStatus.valueOf(rawStatus) }
                    .getOrDefault(VerificationStatus.AI_ONLY)
                ReferenceVerification(
                    status = status,
                    sourceName = dto.verificationSourceName.orEmpty().ifBlank { "Gemini Vision" },
                    matchedTitle = dto.verificationMatchedTitle,
                    summarySnippet = dto.verificationSummarySnippet,
                    referenceUrl = dto.verificationReferenceUrl,
                    note = dto.verificationNote
                )
            }

            RecognizedObject(
                id = dto.id.ifBlank { "obj_$index" },
                name = dto.name.ifBlank { "Object" },
                subtitle = dto.subtitle.ifBlank { category.singularLabel },
                category = category,
                confidencePercent = dto.confidencePercent,
                imageSource = imageSource,
                aboutText = dto.aboutText,
                factBlock = factBlock,
                tipText = dto.tipText,
                isBookmarked = dto.isBookmarked,
                certainty = certainty,
                uncertaintyReason = dto.uncertaintyReason,
                landmarkDetails = landmarkDetails,
                verification = verification
            )
        }
    }

    fun toEntity(
        scan: ScanRecord,
        createdAtMillis: Long,
        context: Context? = null
    ): ScanRecordEntity {
        val drawableResId = (scan.imageSource as? ImageSource.DrawableRes)?.resId
        val resName = drawableResId?.let { id ->
            context?.let { ctx ->
                runCatching { ctx.resources.getResourceEntryName(id) }.getOrNull()
            }
        }
        val uri = (scan.imageSource as? ImageSource.UriString)?.uri

        return ScanRecordEntity(
            id = scan.id,
            title = scan.title,
            dayLabel = scan.dayLabel,
            timeLabel = scan.timeLabel,
            imageDrawableResId = drawableResId,
            imageResName = resName,
            imageUri = uri,
            objectsJson = encodeObjects(scan.objects, context),
            isSavedToHistory = scan.isSavedToHistory,
            createdAtMillis = createdAtMillis
        )
    }

    fun toDomain(entity: ScanRecordEntity, context: Context? = null): ScanRecord {
        val imageSource = decodeImageSource(
            imageType = if (entity.imageUri != null) "URI" else "DRAWABLE",
            resId = entity.imageDrawableResId,
            resName = entity.imageResName,
            uri = entity.imageUri,
            context = context
        )
        return ScanRecord(
            id = entity.id,
            title = entity.title,
            dayLabel = entity.dayLabel,
            timeLabel = entity.timeLabel,
            imageSource = imageSource,
            objects = decodeObjects(entity.objectsJson, context),
            isSavedToHistory = entity.isSavedToHistory
        )
    }

    private fun decodeImageSource(
        imageType: String,
        resId: Int?,
        resName: String?,
        uri: String?,
        context: Context?
    ): ImageSource {
        if (imageType == "URI" && !uri.isNullOrBlank()) {
            return ImageSource.UriString(uri)
        }
        val resolvedId = if (context != null && !resName.isNullOrBlank()) {
            val lookup = context.resources.getIdentifier(resName, "drawable", context.packageName)
            if (lookup != 0) lookup else (resId ?: com.example.R.drawable.img_living_room)
        } else {
            resId ?: com.example.R.drawable.img_living_room
        }
        return ImageSource.DrawableRes(resolvedId)
    }
}
