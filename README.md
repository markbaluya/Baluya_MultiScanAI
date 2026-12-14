# MultiScan AI

**MultiScan AI** is a native Android computer-vision application built with **Kotlin** and **Jetpack Compose (Material Design 3)** that identifies plants, Philippine & global landmarks, products, barcodes, text, animals, and food in real time from a live camera feed or gallery photo.

---

## Project Overview

MultiScan AI combines a **CameraX** universal visual scanner with **Firebase AI Logic (Gemini Vision)** and an offline-capable **Room** persistence layer. Users can capture or pick an image, analyze detected subjects using structured multimodal JSON inference, cross-verify landmark predictions against the **Wikimedia / Wikipedia REST API**, bookmark discoveries, and optionally sync account profiles and scan history metadata to **Cloud Firestore**.

---

## Main Features

- **Universal Visual Scanner**
  - Live **CameraX** preview with flash/torch toggle, front/rear camera switching, animated scanning reticle, and zero-permission **Android Photo Picker** (`PickVisualMedia`) gallery import.
  - Mode selector bar supporting **Auto**, **Plant**, **Landmark**, **Barcode**, and **Text** scanning modes.
- **Gemini Vision via Firebase AI Logic**
  - Structured JSON multimodal analysis via `Firebase.ai` (`gemini-4-hydrogen` primary model with `gemini-3.5-flash-lite` automatic fallback), guarded by **Firebase App Check**.
- **Philippine Landmark Recognition & Anti-Hallucination Safeguards**
  - Recognizes natural wonders, heritage churches, monuments, museums, bridges, and attractions across **Luzon**, **Visayas**, and **Mindanao**.
  - Returns official name, city/municipality, province, region, country, historical background, cultural significance, and interesting facts.
  - Enforces explicit certainty tiers (**High Certainty**, **Moderate Certainty**, **Uncertain**), clamps confidence on inconclusive imagery (`<= 64%`), and displays missing-visual-clue guidance rather than guessing.
  - Cross-checks confident landmark matches against the free **Wikimedia / Wikipedia Search & REST Summary API** while keeping AI-generated summaries visually separated from Wikipedia reference data.
- **Firebase Authentication & Cloud Firestore Sync**
  - Email/Password registration & sign-in, **Google Sign-In** via Jetpack **Credential Manager**, password reset/change, profile editing, and explicit account deletion with reauthentication.
  - Owner-isolated `users/{uid}` and `users/{uid}/scans/{scanId}` collections enforced by strict `firestore.rules`.
- **Offline-Safe Local Storage & Personalization**
  - Local **Room** database (`scan_records`) stores scan history, saved image thumbnails, and bookmarks on device.
  - **Jetpack DataStore** persists Light/Dark/System theme preferences, auto-save behavior, high-accuracy mode, and default scan category.

---

## Technologies Used

- **Language & UI:** Kotlin, Jetpack Compose, Material Design 3, Navigation Compose
- **Camera & Media:** CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`), Android Photo Picker, Coil
- **AI & Reference Verification:** Firebase AI Logic (`firebase-ai`), Firebase App Check (Debug & reCAPTCHA Enterprise providers), OkHttp, Moshi, Wikimedia/Wikipedia REST API
- **Backend & Auth:** Firebase Authentication, Cloud Firestore, Jetpack Credential Manager & Google Identity (`googleid`)
- **Local Persistence:** Room (with KSP), Jetpack DataStore Preferences
- **Testing:** JUnit 4, Kotlin Coroutines Test, Compose UI Test, Robolectric, Firebase Firestore Rules Unit Testing (`@firebase/rules-unit-testing`)

---

## Application Architecture

MultiScan AI follows a clean **MVVM (Model–View–ViewModel)** architecture with unidirectional state flow (`StateFlow`):

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, App Check init, Navigation Compose graph
├── firebase/
│   ├── AppCheckInit.kt              # Debug & release reCAPTCHA App Check initialization
│   └── FirestoreErrorHandler.kt     # Safe Firestore permission & network error mapping
├── model/
│   └── MultiScanModels.kt           # Domain models (ScanRecord, RecognizedObject, LandmarkDetails, Certainty)
├── data/
│   ├── GeminiVisionAnalyzer.kt      # Firebase.ai structured vision inference & response parser
│   ├── WikimediaLandmarkVerifier.kt # Offline-safe Wikimedia/Wikipedia landmark cross-verification
│   ├── FirebaseAuthRepository.kt    # Firebase Auth + Credential Manager session management
│   ├── FirestoreUserAndScanRepository.kt # Firestore user profile & scan metadata sync
│   ├── ScanHistoryRepository.kt     # Offline-first Room persistence + Firestore backup coordination
│   ├── PreferencesRepository.kt     # DataStore user preferences
│   └── local/                       # Room database, DAO, entity & Moshi type codecs
├── viewmodel/
│   └── MultiScanViewModels.kt       # Auth, Scanner, History, Details, and Settings ViewModels
└── ui/
    ├── screens/                     # Splash, Onboarding, Auth, Home, Scanner, Preview, Analyzing, Results, Details, History, Profile, Settings
    ├── components/                  # Reusable Material 3 cards, inputs, dialogs, bottom navigation
    └── theme/                       # Material 3 ColorScheme, Typography, Shapes
```

---

## Firebase and Gemini AI Integration Overview

- **No Hardcoded Gemini API Key:** MultiScan AI does **not** store or call a raw `GEMINI_API_KEY` inside Kotlin files, `BuildConfig`, `local.properties`, or XML resources (values compiled into `BuildConfig` or XML can still be extracted from a distributed APK). All Gemini Vision requests run through the **Firebase AI Logic SDK** (`Firebase.ai`) verified by **Firebase App Check**. If you ever migrate away from Firebase AI Logic to direct Gemini REST calls, route requests through a protected backend proxy (such as Cloud Functions or Cloud Run) where the key stays server-side.
- **Client Configuration & Git Safety:** `app/google-services.json` is excluded via `.gitignore` so Firebase project API keys do not trigger public secret-scanning alerts; a safe placeholder template is provided at `app/google-services.json.example`. `app/src/main/res/values/firebase_applet_config.xml` stores non-secret client identifiers (named Firestore database ID and public reCAPTCHA Enterprise site key). Neither file contains private Firebase Admin SDK or service-account credentials.
- **Zero-Trust Firestore Rules (`firestore.rules`) & Device Backup Hardening:**
  - Default-deny catch-all rule (`allow read, write: if false`).
  - Owner-only access (`request.auth != null && request.auth.uid == uid`) on `users/{uid}` and `users/{uid}/scans/{scanId}`.
  - Strict field allowlists (`hasOnly`), string length bounds, bounded `objects` lists (`<= 25`), server-timestamp validation (`<= request.time`), and immutable ownership/creation fields (`uid`, `userId`, `createdAt`).
  - `android:allowBackup="false"` is configured in `AndroidManifest.xml` so local scan history and cached account metadata are not exported via Android cloud auto-backup.

---

## Installation Instructions

1. **Clone the repository:**
   ```bash
   git clone YOUR_GITHUB_REPOSITORY_URL
   cd MultiScan-AI
   ```
2. **Open in Android Studio:**
   - Open the root directory in **Android Studio** (JDK 17+ / Android SDK 36).
   - Let Gradle sync dependencies automatically.
3. **Run on an Android Device or Emulator (`minSdk 26`+):**
   - Connect a physical Android device with USB Debugging enabled, or start an Android Emulator, and click **Run (`▶`)**.
4. **Build a Debug APK:**
   - Use **Build → Build Bundle(s) / APK(s) → Build APK(s)** in Android Studio, or run:
     ```bash
     ./gradlew assembleDebug
     ```

---

## Configuration Instructions (Without Exposing Credentials)

1. **Debug Keystore (`debug.keystore`):**
   - Keystores (`*.keystore`, `*.jks`, `*.keystore.base64`) are excluded from Git via `.gitignore`.
   - If Gradle reports a missing `debug.keystore` at `:app:validateSigningDebug`, copy your local Android debug keystore or generate a new local one at the project root:
     ```powershell
     if (Test-Path "$env:USERPROFILE\.android\debug.keystore") {
       Copy-Item "$env:USERPROFILE\.android\debug.keystore" "$PWD\debug.keystore"
     } else {
       keytool -genkeypair -keystore "$PWD\debug.keystore" -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
     }
     ```
2. **Release Signing Credentials:**
   - Never commit `.jks` files or keystore passwords. Release builds in `app/build.gradle.kts` read `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` strictly from environment variables (`System.getenv(...)`).
3. **Firebase Project & Google Sign-In:**
   - Download your own `google-services.json` from **Firebase Console → Project Settings** (or copy `app/google-services.json.example` to `app/google-services.json` and fill in your Firebase project values) for `com.aistudio.multiscan.vktzqw`.
   - Register your local debug/release keystore **SHA-1** and **SHA-256** fingerprints in **Firebase Console → Project Settings → Your Apps** so Google Sign-In (`CredentialManager`) succeeds on your machine.
   - No `.env` file or `GEMINI_API_KEY` is required (see `.env.example`).
   - Never commit `google-services.json`, `service-account*.json`, `*firebase-adminsdk*.json`, `credentials.json`, `keystore.properties`, or `.env`.

---

## Verification & Testing

Run local JVM unit tests (ViewModels, Gemini parser, Philippine landmark certainty rules, Wikimedia verification, Room/Firestore payload mapping, and auth validation):

```bash
./gradlew :app:testDebugUnitTest --tests com.example.MultiScanViewModelsTest --tests com.example.ExampleUnitTest
```

Additional prompt/verification notes are documented in [`AI_LOG.md`](./AI_LOG.md).

---

## Screenshots

> Add clean Android emulator or device screenshots under `docs/screenshots/` after building locally (avoid uploading screenshots containing local desktop paths or personal browser tabs).

| Home Dashboard | Universal Scanner (Landmark Mode) | Scan Results & Certainty Badge | Object Details & Wikipedia Attribution |
| :---: | :---: | :---: | :---: |
| *Add screenshot* | *Add screenshot* | *Add screenshot* | *Add screenshot* |

---

## Developer & Academic Project Information

- **Project Name:** MultiScan AI
- **Course:** ITMSD1 – Introduction to Mobile Design and Tools
- **Track:** Track B – Computer Vision
- **Academic Year:** 2026–2027
- **Developer:** Mark Kevin Baluya
