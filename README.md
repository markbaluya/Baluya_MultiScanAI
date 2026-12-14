# MultiScan AI

MultiScan AI is an Android computer-vision app built with **Kotlin** and **Jetpack Compose (Material 3)**. It identifies plants, landmarks, products, barcodes, text, animals, and food from a live camera feed or gallery photo, and keeps your scan history accessible offline.

## What It Does

- **Universal Camera & Gallery Scanner:** Uses **CameraX** with flash toggle, front/rear switching, an animated reticle, and Android's zero-permission **Photo Picker** (`PickVisualMedia`). Supports **Auto**, **Plant**, **Landmark**, **Barcode**, and **Text** modes.
- **Gemini Vision via Firebase AI Logic:** Runs structured JSON multimodal recognition through `Firebase.ai` (`gemini-4-hydrogen` with automatic fallback to `gemini-3.5-flash-lite`) protected by **Firebase App Check**.
- **Philippine Landmark Recognition & Wikipedia Cross-Check:** Identifies landmarks across Luzon, Visayas, and Mindanao with location details, historical context, cultural significance, and interesting facts. Results include explicit certainty tiers (**High**, **Moderate**, **Uncertain**), clamp confidence when clues are missing, and cross-check confident matches against the public **Wikimedia / Wikipedia REST API** while keeping AI summaries clearly labeled apart from Wikipedia reference snippets.
- **Accounts & Cloud Sync:** Supports Email/Password sign-up/login and Google Sign-In via Jetpack **Credential Manager**, password reset/update, profile editing, and reauthenticated account deletion. User profiles (`users/{uid}`) and scan metadata (`users/{uid}/scans/{scanId}`) sync with **Cloud Firestore**.
- **Offline-First History & Settings:** Stores scans, thumbnails, and bookmarks locally in **Room** (`scan_records`), with theme (Light/Dark/System), auto-save, high-accuracy mode, and default scan category persisted via **Jetpack DataStore**.

## Tech Stack

| Layer | Technologies |
| --- | --- |
| UI & Navigation | Kotlin, Jetpack Compose, Material Design 3, Navigation Compose |
| Architecture | MVVM, `ViewModel`, Kotlin Coroutines, `StateFlow` |
| Camera & Images | CameraX, Android Photo Picker, Coil |
| AI & Verification | Firebase AI Logic (`firebase-ai`), Firebase App Check (Debug & reCAPTCHA Enterprise), OkHttp, Moshi, Wikimedia REST API |
| Auth & Cloud | Firebase Authentication, Cloud Firestore, Jetpack Credential Manager |
| Local Storage | Room (KSP), Jetpack DataStore Preferences |
| Testing | JUnit 4, Kotlin Coroutines Test, Robolectric, Compose UI Test |

## Architecture Overview

MultiScan AI follows an **MVVM** architecture under `app/src/main/java/com/example/`:

- `MainActivity.kt` — Edge-to-edge host, App Check initialization, and Compose navigation graph.
- `model/` — Immutable domain models (`ScanRecord`, `RecognizedObject`, `LandmarkDetails`, `IdentificationCertainty`, `ReferenceVerification`).
- `data/` — `GeminiVisionAnalyzer`, `WikimediaLandmarkVerifier`, `FirebaseAuthRepository`, `FirestoreUserAndScanRepository`, `RoomScanHistoryRepository`, `PreferencesRepository`, and `local/` (Room database, DAO, entity codecs).
- `firebase/` — `AppCheckInit` and `FirestoreErrorHandler`.
- `viewmodel/` — `SessionViewModel`, `AuthViewModel`, `HistoryViewModel`, and `ScannerViewModel`.
- `ui/` — Material 3 screens (`Splash`, `Onboarding`, `Auth`, `Home`, `UniversalScanner`, `ImagePreview`, `AiAnalyzing`, `ScanResults`, `ObjectDetails`, `ScanHistory`, `Profile`, `Settings`), reusable components, and theme tokens.

## Security & Firebase Setup

- **No Embedded Gemini Key:** MultiScan AI does not place a raw `GEMINI_API_KEY` in Kotlin code, `BuildConfig`, `local.properties`, or XML resources (values compiled into an APK can still be extracted). Gemini requests authenticate through **Firebase AI Logic** and **Firebase App Check**.
- **Excluded Local Configs:** `google-services.json`, keystores (`*.keystore`, `*.jks`, `*.keystore.base64`), `.env`, and build outputs are ignored by `.gitignore`. A safe placeholder file is provided at `app/google-services.json.example`.
- **Owner-Only Firestore Rules:** `firestore.rules` enforces default-deny, authenticated owner checks (`request.auth.uid == uid`), strict field allowlists (`hasOnly`), bounded payloads, and immutable ownership/timestamp fields.
- **Device Backup Hardening:** `android:allowBackup="false"` is set in `AndroidManifest.xml` so local scan history is excluded from Android cloud auto-backup.

## Getting Started

1. **Clone the repository**
   ```bash
   git clone https://github.com/markbaluya/Baluya_MultiScanAI.git
   cd Baluya_MultiScanAI
   ```

2. **Add your local Firebase config**
   - Download `google-services.json` from **Firebase Console → Project Settings** for `com.aistudio.multiscan.vktzqw` (or copy `app/google-services.json.example` to `app/google-services.json` and fill in your project values).
   - Register your local debug/release keystore **SHA-1** and **SHA-256** fingerprints in Firebase Console if testing Google Sign-In.

3. **Set up your local debug keystore (if needed)**
   If Android Studio reports a missing `debug.keystore` at `:app:validateSigningDebug`, copy your local Android debug keystore or generate one at the project root:
   ```powershell
   if (Test-Path "$env:USERPROFILE\.android\debug.keystore") {
     Copy-Item "$env:USERPROFILE\.android\debug.keystore" "$PWD\debug.keystore"
   } else {
     keytool -genkeypair -keystore "$PWD\debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   }
   ```
   *(Release builds read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` from environment variables.)*

4. **Build and run**
   Open the folder in **Android Studio** (SDK 36, `minSdk 26`), let Gradle sync, and run on a physical Android device or emulator—or build an APK from the terminal:
   ```bash
   ./gradlew assembleDebug
   ```

## Running Tests

Run the local JVM unit tests (ViewModels, Gemini parser, Philippine landmark certainty checks, Wikimedia verification, Room/Firestore payload mapping, and auth validation):

```bash
./gradlew :app:testDebugUnitTest --tests com.example.MultiScanViewModelsTest --tests com.example.ExampleUnitTest
```

Prompt and verification notes are also available in [`AI_LOG.md`](./AI_LOG.md).

## Academic & Developer Information

- **Project Name:** MultiScan AI
- **Faculty:** Faculty of Computing, Engineering, and Technology
- **Course:** ITMSD1 – Introduction to Mobile Design and Tools
- **Academic Year:** 2026–2027
- **Developer:** Mark Kevin Baluya
