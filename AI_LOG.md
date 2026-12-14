# MultiScan AI — AI Prompt & Verification Log

**Project:** MultiScan AI (`com.aistudio.multiscan.vktzqw`)  
**APK Artifact:** `Baluya_MultiScanAI.apk`  
**Platform:** Native Android (Kotlin, Jetpack Compose, Material 3, Firebase AI Logic, Firebase Auth, Cloud Firestore, Room)

---

## (a) Key Prompts Used in Google AI Studio

1. **Codebase Audit, Bug Remediation & Gemini Model Verification**
   - *Intent:* Audit MultiScan AI end-to-end, verify configured Gemini model IDs (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` fallback) against the Firebase AI Logic SDK and official documentation, fix confirmed bugs, expand automated test coverage, and accurately mark device-only runtime checks as `NOT TESTED`.
2. **Firebase Authentication & Cloud Firestore Persistence**
   - *Intent:* Replace demo authentication with real Firebase Email/Password registration & login and Android Credential Manager Google Sign-In; implement `users/{uid}` and `users/{uid}/scans/{scanId}` Firestore sync with strict `request.auth.uid` security rules while keeping local Room scan history, thumbnails, and bookmarks intact.
3. **Philippine Landmark Recognition & Anti-Hallucination Enhancement**
   - *Intent:* Upgrade Landmark Recognition for natural wonders, historic churches, monuments, museums, bridges, and attractions across **Luzon, Visayas, and Mindanao**—returning official name, city/municipality, province, region, country, historical background, cultural significance, interesting facts, and certainty tiers, while explaining missing visual clues instead of guessing when an image is inconclusive.
4. **Free External Reference Verification & Scanner Mode Targeting**
   - *Intent:* Add a **Landmark** chip to the Universal Scanner mode bar, display certainty badges alongside missing-clues explanation banners in Scan Results and Object Details, and integrate free **Wikimedia/Wikipedia Search & REST Summary** cross-checking clearly separated from AI-generated Gemini Vision output.
5. **Installable APK Generation**
   - *Intent:* Assemble and package `Baluya_MultiScanAI.apk` for direct installation on an Android device or emulator.

---

## (b) Bugs, Layout Issues & AI Hallucinations Caught and Fixed

### 1. AI Hallucination, Confidence Inflation & Foreign Homonym Risk
- **Problem Caught:** On cropped or ambiguous heritage photos (e.g., close-up stone masonry with no belfry or signage), vision models can emit inflated confidence scores or guess a well-known landmark name. Additionally, Wikimedia searches for Philippine churches (such as *San Agustin Church*) can return same-named churches in other countries.
- **Fix Applied:**
  - Added structured `certaintyLevel` (`HIGH`, `MEDIUM`, `UNCERTAIN`) and `uncertaintyReason` fields in `GeminiVisionAnalyzer` and `GeminiResponseParser`.
  - Enforced parser-side clamping (`confidencePercent <= 64` when `UNCERTAIN`), skipped Wikipedia linking on uncertain results, and displayed an inline warning banner explaining which visual clues are missing.
  - Added Philippine geographic and subject-token scoring in `WikimediaParser` (`WikimediaLandmarkVerifier.kt`) to reject disambiguation pages and foreign homonyms, falling back gracefully to `AI Identification` / `Unavailable` offline.

### 2. Compact Screen Overflow on Scanner Mode Bar & Details Badges
- **Problem Caught:** Adding the **Landmark** chip expanded the Universal Scanner bottom bar to 5 mode pills (`Auto`, `Plant`, `Landmark`, `Barcode`, `Text`), risking horizontal cramping on narrow phones. On `ObjectDetailsScreen`, placing Category, Confidence, Certainty, and Source pills inside a fixed single `Row` risked clipping on smaller screens.
- **Fix Applied:**
  - Updated the mode chip bar in `UniversalScannerScreen.kt` to use `horizontalScroll(rememberScrollState())` with centered spacing.
  - Replaced the fixed badge `Row` in `ObjectDetailsScreen.kt` with a wrapping `FlowRow` and enforced a `48.dp` minimum touch target on the *View Wikipedia Article* action.

### 3. Backward-Compatible Local/Cloud Persistence & Deprecated Icon Warnings
- **Problem Caught:** Storing new landmark regional metadata, certainty tiers, and Wikipedia attribution needed to avoid breaking existing Room JSON rows or violating strict `firestore.rules` top-level field allowlists (`hasOnly`). Kotlin compilation also flagged deprecated `Icons.Outlined.HelpOutline` and redundant smart-cast safe calls.
- **Fix Applied:**
  - Added nullable, default-valued fields in `ScanObjectCodec` (`ScanEntity.kt`) and nested optional `landmarkDetails` / `verification` maps inside each `objects` array entry in `FirestorePayloadMapper` (`FirestoreUserAndScanRepository.kt`) so existing local scans and Firestore rules remain valid without destructive migrations.
  - Migrated warning icons to `Icons.AutoMirrored.Outlined.HelpOutline` and cleaned up redundant safe calls.

---

## (c) Testing & Device Verification Status

### Verified in Automated Build & Local JVM Tests
- **APK Build:** `./gradlew assembleDebug` and `compile_applet` succeeded cleanly, generating `Baluya_MultiScanAI.apk` (34 MB).
- **Unit Test Suite (`MultiScanViewModelsTest` — 18/18 passed, 0 failures):**
  - Verified structured JSON parsing for Philippine landmarks across Luzon (*Mayon Volcano*), Visayas (*Miagao Church*, *San Juanico Bridge*), and Mindanao (*Mount Apo*).
  - Verified `UNCERTAIN` landmark handling (confidence clamped `<= 64%`, missing-clues reason preserved, Wikipedia lookup skipped).
  - Verified `WikimediaParser` Philippine match selection vs. foreign homonym rejection.
  - Verified `ScannerMode.LANDMARK` state updates, Room (`ScanObjectCodec`) and Firestore (`FirestorePayloadMapper`) round-trips, Auth validation, Session restoration, and History sync.
- **Test Environment Note:** `ExampleRobolectricTest` failed in the offline build container because Robolectric attempted an HTTP fetch for its Android framework JAR (`MavenArtifactFetcher`).

### Device Runtime Verification (`NOT TESTED` in Cloud Build Environment)
Because no physical Android phone or ADB-connected emulator is attached to the cloud environment, the following runtime flows are **NOT TESTED** in this container and should be checked directly on your Android device after installing `Baluya_MultiScanAI.apk`:
- [ ] Cold launch, Email/Password login, and Google Sign-In flow on device
- [ ] Live CameraX capture & gallery photo selection using the **Landmark** mode chip
- [ ] Live Gemini Vision inference + live Wikipedia verification badge and link launch
- [ ] Ambiguous/low-light photo scan displaying the **Uncertain** pill and missing-clues note
- [ ] Airplane-mode (offline) startup, Room history/bookmark access, and graceful network-unavailable handling
