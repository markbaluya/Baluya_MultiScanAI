package com.example.data

import com.example.R
import com.example.model.FactItem
import com.example.model.IdentificationCertainty
import com.example.model.ImageSource
import com.example.model.LandmarkDetails
import com.example.model.ObjectFactBlock
import com.example.model.RecognizedObject
import com.example.model.ReferenceVerification
import com.example.model.SampleScenePreset
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.ScannerMode
import com.example.model.VerificationStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SampleScanRepository {

    val scenePresets: List<SampleScenePreset> = listOf(
        SampleScenePreset(
            id = "preset_living_room",
            title = "Living room set",
            detectedChipText = "Aloe Vera detected · 96%",
            drawableResId = R.drawable.img_living_room,
            defaultMode = ScannerMode.AUTO
        ),
        SampleScenePreset(
            id = "preset_aloe",
            title = "Botanical plant",
            detectedChipText = "Aloe Vera detected · 97%",
            drawableResId = R.drawable.img_aloe_vera,
            defaultMode = ScannerMode.PLANT
        ),
        SampleScenePreset(
            id = "preset_dog",
            title = "Golden Retriever",
            detectedChipText = "Golden Retriever detected · 97%",
            drawableResId = R.drawable.img_golden_retriever,
            defaultMode = ScannerMode.AUTO
        ),
        SampleScenePreset(
            id = "preset_landmark",
            title = "Gothic Cathedral",
            detectedChipText = "Gothic Cathedral detected · 95%",
            drawableResId = R.drawable.img_gothic_cathedral,
            defaultMode = ScannerMode.AUTO
        )
    )

    private val aloeVeraObj = RecognizedObject(
        id = "obj_aloe_vera",
        name = "Aloe Vera",
        subtitle = "Aloe barbadensis miller",
        category = ScanCategory.PLANT,
        confidencePercent = 96,
        imageSource = ImageSource.DrawableRes(R.drawable.img_aloe_vera),
        aboutText = "A hardy succulent prized for its thick, soothing gel-filled leaves. Thrives indoors on sunny windowsills with minimal watering and fast-draining soil.",
        factBlock = ObjectFactBlock.FactGrid(
            sectionTitle = "Care & Growth",
            items = listOf(
                FactItem("Sunlight", "Bright indirect"),
                FactItem("Watering", "Every 2–3 wks"),
                FactItem("Soil", "Sandy, well-drained"),
                FactItem("Hardiness", "Zone 9–11")
            )
        ),
        tipText = "Let the top 5 cm of soil dry completely between waterings to keep roots healthy."
    )

    private val smartphoneObj = RecognizedObject(
        id = "obj_smartphone",
        name = "Smartphone",
        subtitle = "Nova X5 Pro · Flagship 5G",
        category = ScanCategory.PRODUCT,
        confidencePercent = 94,
        imageSource = ImageSource.DrawableRes(R.drawable.img_smartphone),
        aboutText = "Slim anodized-aluminum smartphone with an edge-to-edge OLED panel, triple-lens computational camera bar, and all-day adaptive battery.",
        factBlock = ObjectFactBlock.FactGrid(
            sectionTitle = "Key Specifications",
            items = listOf(
                FactItem("Display", "6.7\" OLED 120Hz"),
                FactItem("Battery", "5,000 mAh"),
                FactItem("Camera", "50 MP Triple"),
                FactItem("Storage", "256 GB")
            )
        ),
        tipText = "Supports 65W USB-PD rapid charging and Qi wireless charging pads."
    )

    private val goldenRetrieverObj = RecognizedObject(
        id = "obj_golden_retriever",
        name = "Golden Retriever",
        subtitle = "Canis lupus familiaris",
        category = ScanCategory.ANIMAL,
        confidencePercent = 97,
        imageSource = ImageSource.DrawableRes(R.drawable.img_golden_retriever),
        aboutText = "Affectionate, eager-to-please sporting breed recognized by its dense, water-repellent golden double coat and gentle expression.",
        factBlock = ObjectFactBlock.FactGrid(
            sectionTitle = "Breed Profile",
            items = listOf(
                FactItem("Origin", "Scotland"),
                FactItem("Lifespan", "10–12 years"),
                FactItem("Temperament", "Friendly, loyal"),
                FactItem("Weight", "25–34 kg")
            )
        ),
        tipText = "Brush twice weekly to reduce shedding and provide at least 60 minutes of daily play."
    )

    private val fruitBowlObj = RecognizedObject(
        id = "obj_fruit_bowl",
        name = "Fruit Bowl",
        subtitle = "Crisp Red & Granny Smith Apples",
        category = ScanCategory.FOOD,
        confidencePercent = 92,
        imageSource = ImageSource.DrawableRes(R.drawable.img_fruit_bowl),
        aboutText = "Hand-carved wooden bowl of fresh orchard apples rich in soluble pectin fiber, natural antioxidants, and crisp hydration.",
        factBlock = ObjectFactBlock.NutritionTable(
            sectionTitle = "Nutrition",
            servingNote = "per 100 g",
            rows = listOf(
                FactItem("Calories", "52 kcal"),
                FactItem("Carbohydrates", "14 g"),
                FactItem("Dietary Fiber", "2.4 g"),
                FactItem("Vitamin C", "4.6 mg")
            )
        ),
        tipText = "AI nutrition values are approximate and may vary by apple variety and serving size."
    )

    private val cathedralObj = RecognizedObject(
        id = "obj_cathedral",
        name = "Gothic Cathedral",
        subtitle = "14th-Century Architectural Landmark",
        category = ScanCategory.LANDMARK,
        confidencePercent = 95,
        imageSource = ImageSource.DrawableRes(R.drawable.img_gothic_cathedral),
        aboutText = "Monumental limestone cathedral featuring flying buttresses, an intricate stained-glass rose window, and soaring twin spires illuminated at golden hour.",
        factBlock = ObjectFactBlock.FactGrid(
            sectionTitle = "Visitor Facts",
            items = listOf(
                FactItem("Built", "1344–1520"),
                FactItem("Style", "High Gothic"),
                FactItem("Spire Height", "96.5 m"),
                FactItem("Best Time", "Golden hour")
            )
        ),
        tipText = "Climb the south tower stair gallery 30 minutes before sunset for panoramic city views.",
        certainty = IdentificationCertainty.HIGH,
        landmarkDetails = LandmarkDetails(
            historicalBackground = "Monumental limestone cathedral constructed across the 14th to 16th centuries with High Gothic flying buttresses and twin spires.",
            culturalSignificance = "Representative heritage cathedral showcasing classical Gothic sacred architecture."
        ),
        verification = ReferenceVerification(
            status = VerificationStatus.AI_ONLY,
            sourceName = "Sample Scene",
            note = "Built-in preview preset"
        )
    )

    fun initialScans(): List<ScanRecord> = listOf(
        ScanRecord(
            id = "scan_living_room",
            title = "Living room set",
            dayLabel = "Today",
            timeLabel = "14:32",
            imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
            objects = listOf(aloeVeraObj, smartphoneObj, goldenRetrieverObj, fruitBowlObj),
            isSavedToHistory = true
        ),
        ScanRecord(
            id = "scan_aloe_solo",
            title = "Aloe Vera",
            dayLabel = "Today",
            timeLabel = "11:08",
            imageSource = ImageSource.DrawableRes(R.drawable.img_aloe_vera),
            objects = listOf(aloeVeraObj),
            isSavedToHistory = true
        ),
        ScanRecord(
            id = "scan_fruit_snack",
            title = "Granny Smith Apple",
            dayLabel = "Today",
            timeLabel = "08:25",
            imageSource = ImageSource.DrawableRes(R.drawable.img_fruit_bowl),
            objects = listOf(
                fruitBowlObj.copy(
                    id = "obj_granny_smith",
                    name = "Granny Smith Apple",
                    subtitle = "Malus domestica · Crisp Green",
                    confidencePercent = 95
                )
            ),
            isSavedToHistory = true
        ),
        ScanRecord(
            id = "scan_nature_walk",
            title = "Nature walk",
            dayLabel = "Yesterday",
            timeLabel = "16:15",
            imageSource = ImageSource.DrawableRes(R.drawable.img_golden_retriever),
            objects = listOf(goldenRetrieverObj, aloeVeraObj),
            isSavedToHistory = true
        ),
        ScanRecord(
            id = "scan_cathedral",
            title = "Gothic Cathedral",
            dayLabel = "Yesterday",
            timeLabel = "13:40",
            imageSource = ImageSource.DrawableRes(R.drawable.img_gothic_cathedral),
            objects = listOf(cathedralObj),
            isSavedToHistory = true
        ),
        ScanRecord(
            id = "scan_nova_x5",
            title = "Nova X5 Pro",
            dayLabel = "Yesterday",
            timeLabel = "09:50",
            imageSource = ImageSource.DrawableRes(R.drawable.img_smartphone),
            objects = listOf(
                smartphoneObj.copy(
                    id = "obj_nova_x5",
                    name = "Nova X5 Pro",
                    subtitle = "256 GB · Obsidian Matte",
                    confidencePercent = 96
                )
            ),
            isSavedToHistory = true
        )
    )

    fun previewObjectsFor(
        imageSource: ImageSource,
        presetId: String?,
        mode: ScannerMode,
        defaultCategory: ScanCategory? = null
    ): List<RecognizedObject> {
        return analyzeSource(
            imageSource = imageSource,
            presetId = presetId,
            mode = mode,
            autoSave = false,
            defaultCategory = defaultCategory,
            highAccuracyMode = true
        ).objects
    }

    fun analyzeSource(
        imageSource: ImageSource,
        presetId: String?,
        mode: ScannerMode,
        autoSave: Boolean,
        defaultCategory: ScanCategory? = null,
        highAccuracyMode: Boolean = true
    ): ScanRecord {
        val timeNow = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val uniqueSuffix = System.currentTimeMillis().toString().takeLast(5)

        val baseScan = when {
            presetId == "preset_aloe" || mode == ScannerMode.PLANT -> ScanRecord(
                id = "scan_$uniqueSuffix",
                title = "Aloe Vera",
                dayLabel = "Today",
                timeLabel = timeNow,
                imageSource = imageSource,
                objects = listOf(aloeVeraObj.copy(imageSource = imageSource)),
                isSavedToHistory = autoSave
            )
            presetId == "preset_dog" -> ScanRecord(
                id = "scan_$uniqueSuffix",
                title = "Golden Retriever",
                dayLabel = "Today",
                timeLabel = timeNow,
                imageSource = imageSource,
                objects = listOf(goldenRetrieverObj.copy(imageSource = imageSource)),
                isSavedToHistory = autoSave
            )
            presetId == "preset_landmark" || mode == ScannerMode.LANDMARK -> ScanRecord(
                id = "scan_$uniqueSuffix",
                title = "Gothic Cathedral",
                dayLabel = "Today",
                timeLabel = timeNow,
                imageSource = imageSource,
                objects = listOf(cathedralObj.copy(imageSource = imageSource)),
                isSavedToHistory = autoSave
            )
            mode == ScannerMode.BARCODE -> ScanRecord(
                id = "scan_$uniqueSuffix",
                title = "Nova X5 Pro",
                dayLabel = "Today",
                timeLabel = timeNow,
                imageSource = imageSource,
                objects = listOf(
                    smartphoneObj.copy(
                        name = "Nova X5 Pro",
                        imageSource = imageSource
                    )
                ),
                isSavedToHistory = autoSave
            )
            mode == ScannerMode.TEXT -> ScanRecord(
                id = "scan_$uniqueSuffix",
                title = "Label & Nutrition Scan",
                dayLabel = "Today",
                timeLabel = timeNow,
                imageSource = imageSource,
                objects = listOf(
                    fruitBowlObj.copy(
                        name = "Organic Apple Pack",
                        imageSource = imageSource
                    ),
                    smartphoneObj
                ),
                isSavedToHistory = autoSave
            )
            imageSource is ImageSource.UriString && defaultCategory != null -> {
                val primaryObj = when (defaultCategory) {
                    ScanCategory.PLANT -> aloeVeraObj
                    ScanCategory.LANDMARK -> cathedralObj
                    ScanCategory.PRODUCT -> smartphoneObj
                    ScanCategory.ANIMAL -> goldenRetrieverObj
                    ScanCategory.FOOD -> fruitBowlObj
                }.copy(imageSource = imageSource)
                ScanRecord(
                    id = "scan_$uniqueSuffix",
                    title = primaryObj.name,
                    dayLabel = "Today",
                    timeLabel = timeNow,
                    imageSource = imageSource,
                    objects = listOf(primaryObj),
                    isSavedToHistory = autoSave
                )
            }
            else -> {
                val baseObjects = listOf(aloeVeraObj, smartphoneObj, goldenRetrieverObj, fruitBowlObj)
                val ordered = if (defaultCategory != null) {
                    val matching = baseObjects.filter { it.category == defaultCategory }
                    val others = baseObjects.filterNot { it.category == defaultCategory }
                    if (matching.isNotEmpty()) {
                        matching + others
                    } else if (defaultCategory == ScanCategory.LANDMARK) {
                        listOf(cathedralObj) + baseObjects
                    } else {
                        baseObjects
                    }
                } else {
                    baseObjects
                }
                ScanRecord(
                    id = "scan_$uniqueSuffix",
                    title = if (imageSource is ImageSource.UriString) "Photo capture" else "Living room set",
                    dayLabel = "Today",
                    timeLabel = timeNow,
                    imageSource = imageSource,
                    objects = ordered,
                    isSavedToHistory = autoSave
                )
            }
        }

        return if (highAccuracyMode) {
            baseScan
        } else {
            baseScan.copy(
                objects = baseScan.objects.map { obj ->
                    obj.copy(confidencePercent = (obj.confidencePercent - 3).coerceAtLeast(75))
                }
            )
        }
    }
}
