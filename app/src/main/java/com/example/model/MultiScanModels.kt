package com.example.model

import androidx.annotation.DrawableRes

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System")
}

enum class ScanCategory(
    val singularLabel: String,
    val pluralLabel: String
) {
    PLANT("Plant", "Plants"),
    LANDMARK("Landmark", "Landmarks"),
    PRODUCT("Product", "Products"),
    ANIMAL("Animal", "Animals"),
    FOOD("Food", "Food")
}

enum class ScannerMode(val label: String) {
    AUTO("Auto"),
    PLANT("Plant"),
    LANDMARK("Landmark"),
    BARCODE("Barcode"),
    TEXT("Text")
}

enum class IdentificationCertainty(val label: String) {
    HIGH("High Certainty"),
    MEDIUM("Moderate Certainty"),
    UNCERTAIN("Uncertain")
}

enum class VerificationStatus(val label: String) {
    VERIFIED_WIKIPEDIA("Wikipedia Verified"),
    AI_ONLY("AI Identification"),
    UNAVAILABLE("AI Only (Unverified)")
}

data class LandmarkDetails(
    val cityMunicipality: String = "",
    val province: String = "",
    val region: String = "",
    val country: String = "",
    val historicalBackground: String = "",
    val culturalSignificance: String = "",
    val interestingFacts: List<String> = emptyList()
)

data class ReferenceVerification(
    val status: VerificationStatus = VerificationStatus.AI_ONLY,
    val sourceName: String = "Gemini Vision",
    val matchedTitle: String? = null,
    val summarySnippet: String? = null,
    val referenceUrl: String? = null,
    val note: String? = null
)

sealed class ImageSource {
    data class DrawableRes(@param:androidx.annotation.DrawableRes val resId: Int) : ImageSource()
    data class UriString(val uri: String) : ImageSource()
}

data class FactItem(
    val label: String,
    val value: String
)

sealed class ObjectFactBlock {
    abstract val sectionTitle: String

    data class FactGrid(
        override val sectionTitle: String,
        val items: List<FactItem>
    ) : ObjectFactBlock()

    data class NutritionTable(
        override val sectionTitle: String,
        val servingNote: String,
        val rows: List<FactItem>
    ) : ObjectFactBlock()
}

data class RecognizedObject(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: ScanCategory,
    val confidencePercent: Int,
    val imageSource: ImageSource,
    val aboutText: String,
    val factBlock: ObjectFactBlock,
    val tipText: String,
    val isBookmarked: Boolean = false,
    val certainty: IdentificationCertainty = IdentificationCertainty.HIGH,
    val uncertaintyReason: String? = null,
    val landmarkDetails: LandmarkDetails? = null,
    val verification: ReferenceVerification? = null
)

data class ScanRecord(
    val id: String,
    val title: String,
    val dayLabel: String,
    val timeLabel: String,
    val imageSource: ImageSource,
    val objects: List<RecognizedObject>,
    val isSavedToHistory: Boolean = true
) {
    val objectCountLabel: String
        get() = "${objects.size} ${if (objects.size == 1) "object" else "objects"}"

    val averageConfidence: Int
        get() = if (objects.isEmpty()) 0 else objects.sumOf { it.confidencePercent } / objects.size

    val categorySummary: String
        get() = objects.map { it.category.singularLabel }.distinct().take(3).joinToString(" · ")
}

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val username: String = "",
    val bio: String = "",
    val memberSince: String = "",
    val planLabel: String = "MultiScan Member",
    val photoUri: String? = null,
    val provider: String = ""
) {
    val displayNameOrFallback: String
        get() = fullName.trim().ifEmpty {
            email.substringBefore("@").trim().ifEmpty { "Explorer" }
        }

    val initials: String
        get() = displayNameOrFallback
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "MS" }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val autoSaveScans: Boolean = true,
    val highAccuracyMode: Boolean = true,
    val defaultCategory: ScanCategory? = null,
    val pushNotifications: Boolean = true,
    val weeklyInsightSummary: Boolean = true,
    val cacheSizeMb: Double = 12.4
)

data class SampleScenePreset(
    val id: String,
    val title: String,
    val detectedChipText: String,
    @param:DrawableRes val drawableResId: Int,
    val defaultMode: ScannerMode = ScannerMode.AUTO
)

data class SessionBootstrap(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isLoggedIn: Boolean = false,
    val currentUid: String? = null
)
