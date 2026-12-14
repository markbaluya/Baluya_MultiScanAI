package com.example

import com.example.data.AppPreferences
import com.example.data.AuthGateway
import com.example.data.AuthSessionUser
import com.example.data.AuthValidator
import com.example.data.CloudScanBackupGateway
import com.example.data.FirestorePayloadMapper
import com.example.data.GeminiResponseParser
import com.example.data.InMemoryScanHistoryRepository
import com.example.data.SampleScanRepository
import com.example.data.VisionScanAnalyzer
import com.example.data.WikimediaParser
import com.example.data.local.ScanObjectCodec
import com.example.model.AppSettings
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
import com.example.model.SessionBootstrap
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.model.VerificationStatus
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.HistoryViewModel
import com.example.viewmodel.ScannerViewModel
import com.example.viewmodel.SessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MultiScanViewModelsTest {

    private lateinit var repository: SampleScanRepository

    @Before
    fun setUp() {
        repository = SampleScanRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `history filters by category search query and toggles bookmarks`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val viewModel = HistoryViewModel(repository)
        advanceUntilIdle()

        assertEquals(6, viewModel.allScans.value.size)

        viewModel.selectCategoryFilter(ScanCategory.LANDMARK)
        advanceUntilIdle()
        assertEquals(1, viewModel.filteredScans.value.size)
        assertEquals("Gothic Cathedral", viewModel.filteredScans.value.first().title)

        viewModel.selectCategoryFilter(null)
        viewModel.onSearchQueryChange("Aloe")
        advanceUntilIdle()
        assertTrue(viewModel.filteredScans.value.any { it.title == "Aloe Vera" })

        viewModel.toggleObjectBookmark("obj_aloe_vera")
        advanceUntilIdle()
        val (_, updatedObj) = viewModel.findObject("scan_aloe_solo", "obj_aloe_vera")
        assertNotNull(updatedObj)
        assertTrue(updatedObj!!.isBookmarked)

        viewModel.clearAllHistory()
        advanceUntilIdle()
        assertTrue(viewModel.allScans.value.isEmpty())
        assertTrue(viewModel.filteredScans.value.isEmpty())

        viewModel.restoreSampleScans()
        advanceUntilIdle()
        assertEquals(6, viewModel.allScans.value.size)
    }

    @Test
    fun `scanner default category and mode update preview objects and analysis`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val viewModel = ScannerViewModel(repository)

        viewModel.applyDefaultCategory(ScanCategory.PLANT)
        assertEquals(ScannerMode.PLANT, viewModel.uiState.value.selectedMode)
        assertEquals(1, viewModel.uiState.value.previewObjects.size)
        assertEquals("Aloe Vera", viewModel.uiState.value.previewObjects.first().name)

        viewModel.selectMode(ScannerMode.AUTO)
        viewModel.preparePreviewFromUri("content://media/sample/photo.jpg", ScanCategory.FOOD)
        assertFalse(viewModel.uiState.value.previewHasError)
        assertTrue(viewModel.uiState.value.previewObjects.isEmpty())

        var completedTitle: String? = null
        viewModel.startAnalysis(
            autoSave = true,
            defaultCategory = ScanCategory.FOOD,
            highAccuracyMode = false
        ) { scan ->
            completedTitle = scan.title
        }
        advanceUntilIdle()
        assertEquals("Fruit Bowl", completedTitle)
        assertTrue(viewModel.uiState.value.activeResultScan?.objects?.first()?.confidencePercent!! < 92)
    }

    @Test
    fun `scanner marks empty uri as preview error and resets on preset`() {
        val viewModel = ScannerViewModel(repository)
        viewModel.preparePreviewFromUri("")
        assertTrue(viewModel.uiState.value.previewHasError)

        viewModel.preparePreviewFromCurrentPreset()
        assertFalse(viewModel.uiState.value.previewHasError)
        assertEquals(4, viewModel.uiState.value.previewObjects.size)
    }

    @Test
    fun `user profile initials and session bootstrap defaults behave cleanly`() {
        val profile = UserProfile(fullName = "Elena Vance")
        assertEquals("EV", profile.initials)

        val bootstrap = SessionBootstrap()
        assertFalse(bootstrap.isLoaded)
        assertFalse(bootstrap.isLoggedIn)
        assertFalse(bootstrap.onboardingCompleted)

        val scan = repository.analyzeSource(
            imageSource = ImageSource.UriString("content://media/1"),
            presetId = null,
            mode = ScannerMode.BARCODE,
            autoSave = false
        )
        assertEquals("Nova X5 Pro", scan.title)
        assertFalse(scan.isSavedToHistory)
    }

    @Test
    fun `scanner surfaces analyzer errors and clears error on retry`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)

        var shouldFail = true
        val flakyAnalyzer = object : VisionScanAnalyzer {
            override suspend fun analyze(
                imageSource: ImageSource,
                presetId: String?,
                mode: ScannerMode,
                autoSave: Boolean,
                defaultCategory: ScanCategory?,
                highAccuracyMode: Boolean,
                onProgress: (Float) -> Unit
            ): ScanRecord {
                if (shouldFail) {
                    throw IllegalStateException("App Check attestation failed (403)")
                }
                return repository.analyzeSource(
                    imageSource = imageSource,
                    presetId = presetId,
                    mode = mode,
                    autoSave = autoSave,
                    defaultCategory = defaultCategory,
                    highAccuracyMode = highAccuracyMode
                )
            }
        }

        val viewModel = ScannerViewModel(repository, flakyAnalyzer)
        var completed = false
        viewModel.startAnalysis(autoSave = true) { completed = true }
        advanceUntilIdle()

        assertFalse(completed)
        assertFalse(viewModel.uiState.value.isAnalyzing)
        assertEquals("App Check attestation failed (403)", viewModel.uiState.value.analysisError)

        shouldFail = false
        viewModel.startAnalysis(autoSave = true) { completed = true }
        advanceUntilIdle()

        assertTrue(completed)
        assertEquals(null, viewModel.uiState.value.analysisError)
        assertNotNull(viewModel.uiState.value.activeResultScan)
    }

    @Test
    fun `gemini parser handles multi object categories and labels food nutrition as estimates`() {
        val sampleJson = """
            {
              "sceneTitle": "Garden Lunch",
              "objects": [
                {
                  "name": "Monstera",
                  "subtitle": "Monstera deliciosa",
                  "category": "PLANT",
                  "confidencePercent": 94,
                  "aboutText": "Split-leaf tropical houseplant with glossy foliage.",
                  "factSectionTitle": "Characteristics & Care",
                  "servingNote": "",
                  "facts": [
                    {"label": "Scientific Name", "value": "Monstera deliciosa"},
                    {"label": "Watering", "value": "Weekly when topsoil dries"}
                  ],
                  "tipText": "Provide bright, indirect sunlight."
                },
                {
                  "name": "Avocado Toast",
                  "subtitle": "Sourdough bread, avocado, cherry tomatoes",
                  "category": "FOOD",
                  "confidencePercent": 91,
                  "aboutText": "Open-faced toast topped with mashed avocado.",
                  "factSectionTitle": "Nutrition",
                  "servingNote": "1 slice (approx. 180 g)",
                  "facts": [
                    {"label": "Ingredients", "value": "Bread, avocado, tomato"},
                    {"label": "Calories", "value": "~290 kcal"},
                    {"label": "Protein", "value": "~7 g"},
                    {"label": "Carbohydrates", "value": "~28 g"},
                    {"label": "Fat", "value": "~17 g"}
                  ],
                  "tipText": "Portion sizes vary."
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseAndValidate(
            jsonString = sampleJson,
            imageSource = ImageSource.UriString("content://media/lunch.jpg"),
            autoSave = true,
            timeNow = "12:30",
            idSuffix = "999"
        )

        assertEquals("Garden Lunch", parsed.title)
        assertEquals(2, parsed.objects.size)
        assertEquals(ScanCategory.PLANT, parsed.objects[0].category)
        assertTrue(parsed.objects[0].factBlock is ObjectFactBlock.FactGrid)

        val food = parsed.objects[1]
        assertEquals(ScanCategory.FOOD, food.category)
        val nutrition = food.factBlock as ObjectFactBlock.NutritionTable
        assertTrue(nutrition.servingNote.contains("Estimated", ignoreCase = true))
        assertTrue(nutrition.rows.any { it.label == "Est. Calories" && it.value == "~290 kcal" })
        assertTrue(food.tipText.contains("estimate", ignoreCase = true))
    }

    @Test
    fun `gemini parser rejects empty invalid or objectless payloads`() {
        val badPayloads = listOf(
            "",
            "{not valid json",
            """{"sceneTitle":"Empty","objects":[]}"""
        )
        badPayloads.forEach { payload ->
            var threw = false
            try {
                GeminiResponseParser.parseAndValidate(
                    jsonString = payload,
                    imageSource = ImageSource.UriString("content://media/test.jpg"),
                    autoSave = false
                )
            } catch (_: IllegalStateException) {
                threw = true
            }
            assertTrue("Expected failure for payload: $payload", threw)
        }
    }

    @Test
    fun `room codec round trips scan records and bookmarks cleanly`() {
        val original = repository.initialScans().first().let { scan ->
            scan.copy(
                imageSource = ImageSource.UriString("file:///data/user/0/app/files/scan_images/test.jpg"),
                objects = scan.objects.mapIndexed { idx, obj ->
                    if (idx == 0) obj.copy(isBookmarked = true) else obj
                }
            )
        }

        val entity = ScanObjectCodec.toEntity(original, createdAtMillis = 123456789L)
        val restored = ScanObjectCodec.toDomain(entity)

        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.imageSource, restored.imageSource)
        assertEquals(original.objects.size, restored.objects.size)
        assertTrue(restored.objects.first().isBookmarked)
        assertTrue(restored.objects.last().factBlock is ObjectFactBlock.NutritionTable)
    }

    @Test
    fun `gemini parser supports all five categories and preserves uncertain identification`() {
        val allCategoriesJson = """
            {
              "sceneTitle": "Mixed Field Study",
              "objects": [
                {
                  "name": "Fern",
                  "subtitle": "Not clearly identifiable",
                  "category": "PLANT",
                  "confidencePercent": 78,
                  "aboutText": "Green feathered fronds in shaded soil.",
                  "factSectionTitle": "Characteristics & Care",
                  "servingNote": "",
                  "facts": [
                    {"label": "Scientific Name", "value": "Not clearly identifiable"},
                    {"label": "Care", "value": "Keep soil lightly moist in indirect light"}
                  ],
                  "tipText": "Mist foliage occasionally."
                },
                {
                  "name": "Stone Arch Bridge",
                  "subtitle": "Location not clearly identifiable",
                  "category": "LANDMARK",
                  "confidencePercent": 82,
                  "aboutText": "Historic multi-arch masonry bridge.",
                  "factSectionTitle": "History & Facts",
                  "servingNote": "",
                  "facts": [
                    {"label": "Location", "value": "Not clearly identifiable"},
                    {"label": "Architecture", "value": "Cut-stone arch span"}
                  ],
                  "tipText": "Weathered stonework suggests 19th-century construction."
                },
                {
                  "name": "Ceramic Travel Mug",
                  "subtitle": "Travel Mug · Brand not clearly visible",
                  "category": "PRODUCT",
                  "confidencePercent": 88,
                  "aboutText": "Insulated reusable drinkware with silicone lid.",
                  "factSectionTitle": "Product Details",
                  "servingNote": "",
                  "facts": [
                    {"label": "Type", "value": "Insulated mug"},
                    {"label": "Brand", "value": "Not clearly visible"},
                    {"label": "Uses", "value": "Hot or cold beverages"}
                  ],
                  "tipText": "Hand wash recommended for matte glaze."
                },
                {
                  "name": "Red Fox",
                  "subtitle": "Vulpes vulpes",
                  "category": "ANIMAL",
                  "confidencePercent": 93,
                  "aboutText": "Slender omnivorous mammal with russet coat and white-tipped tail.",
                  "factSectionTitle": "Characteristics & Habitat",
                  "servingNote": "",
                  "facts": [
                    {"label": "Species", "value": "Vulpes vulpes"},
                    {"label": "Habitat", "value": "Woodlands, grasslands, and urban edges"}
                  ],
                  "tipText": "Most active at dawn and dusk."
                },
                {
                  "name": "Berry Parfait",
                  "subtitle": "Yogurt, granola, blueberries",
                  "category": "FOOD",
                  "confidencePercent": 89,
                  "aboutText": "Layered yogurt cup topped with granola and fresh berries.",
                  "factSectionTitle": "Estimated Nutrition",
                  "servingNote": "1 cup (~220 g)",
                  "facts": [
                    {"label": "Ingredients", "value": "Yogurt, granola, blueberries"},
                    {"label": "Calories", "value": "~260 kcal"},
                    {"label": "Protein", "value": "~11 g"},
                    {"label": "Carbohydrates", "value": "~36 g"},
                    {"label": "Fat", "value": "~7 g"}
                  ],
                  "tipText": "Visual estimate only."
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseAndValidate(
            jsonString = allCategoriesJson,
            imageSource = ImageSource.UriString("file:///cache/capture_1.jpg"),
            autoSave = true
        )

        assertEquals(5, parsed.objects.size)
        assertEquals(
            listOf(
                ScanCategory.PLANT,
                ScanCategory.LANDMARK,
                ScanCategory.PRODUCT,
                ScanCategory.ANIMAL,
                ScanCategory.FOOD
            ),
            parsed.objects.map { it.category }
        )
        assertTrue(parsed.id.startsWith("scan_"))
        assertEquals("Not clearly identifiable", parsed.objects[0].subtitle)
        assertTrue(parsed.objects[1].factBlock is ObjectFactBlock.FactGrid)
        assertTrue(parsed.objects[2].factBlock is ObjectFactBlock.FactGrid)
        assertTrue(parsed.objects[3].factBlock is ObjectFactBlock.FactGrid)
        val foodBlock = parsed.objects[4].factBlock as ObjectFactBlock.NutritionTable
        assertTrue(foodBlock.servingNote.contains("Estimated", ignoreCase = true))
        assertTrue(foodBlock.rows.any { it.label == "Est. Protein" && it.value == "~11 g" })
        assertTrue(foodBlock.rows.any { it.label == "Est. Carbohydrates" && it.value == "~36 g" })
        assertTrue(foodBlock.rows.any { it.label == "Est. Fat" && it.value == "~7 g" })
    }

    @Test
    fun `preparing new preview clears stale analysis error and previous result scan`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val viewModel = ScannerViewModel(repository)

        viewModel.startAnalysis(autoSave = true) {}
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.activeResultScan)

        viewModel.preparePreviewFromUri("content://media/next.jpg")
        assertEquals(null, viewModel.uiState.value.activeResultScan)
        assertEquals(null, viewModel.uiState.value.analysisError)

        val failingAnalyzer = object : VisionScanAnalyzer {
            override suspend fun analyze(
                imageSource: ImageSource,
                presetId: String?,
                mode: ScannerMode,
                autoSave: Boolean,
                defaultCategory: ScanCategory?,
                highAccuracyMode: Boolean,
                onProgress: (Float) -> Unit
            ): ScanRecord {
                throw IllegalStateException("Network unavailable")
            }
        }
        val failingVm = ScannerViewModel(repository, failingAnalyzer)
        failingVm.startAnalysis(autoSave = true) {}
        advanceUntilIdle()
        assertEquals("Network unavailable", failingVm.uiState.value.analysisError)

        failingVm.preparePreviewFromCurrentPreset()
        assertEquals(null, failingVm.uiState.value.analysisError)
        assertEquals(null, failingVm.uiState.value.activeResultScan)
    }

    @Test
    fun `auth validator enforces email password and confirmation rules`() {
        assertFalse(AuthValidator.isValidEmail("not-an-email"))
        assertTrue(AuthValidator.isValidEmail("user.name+tag@example.com"))

        val invalidReg = AuthValidator.validateRegistration(
            fullName = "A",
            email = "bad",
            password = "short",
            confirmPassword = "different",
            agreedToTerms = false
        )
        assertFalse(invalidReg.isValid)
        assertNotNull(invalidReg.fullNameError)
        assertNotNull(invalidReg.emailError)
        assertNotNull(invalidReg.passwordError)
        assertNotNull(invalidReg.confirmPasswordError)
        assertNotNull(invalidReg.termsError)

        val validReg = AuthValidator.validateRegistration(
            fullName = "Maya Lin",
            email = "maya@example.com",
            password = "Password1",
            confirmPassword = "Password1",
            agreedToTerms = true
        )
        assertTrue(validReg.isValid)
    }

    @Test
    fun `firestore payload mapper preserves createdAt and round trips scans safely`() {
        val createUser = FirestorePayloadMapper.createUserPayload(
            uid = "uid_123",
            fullName = "Maya Lin",
            email = "maya@example.com",
            provider = "password",
            photoUrl = null,
            username = "@mayalin",
            bio = "Plant lover",
            memberSince = "2026"
        )
        assertEquals("uid_123", createUser["uid"])
        assertEquals("mayalin", createUser["username"])
        assertFalse(createUser.containsKey("photoUrl"))
        assertTrue(createUser.containsKey("createdAt"))
        assertTrue(createUser.containsKey("lastLoginAt"))
        assertTrue(createUser.containsKey("updatedAt"))

        val loginUpdate = FirestorePayloadMapper.loginUpdatePayload(
            provider = "google.com",
            email = "maya@example.com",
            displayName = "Google Name",
            photoUrl = "https://example.com/p.jpg",
            existingHasFullName = true,
            existingHasPhotoUrl = false
        )
        assertFalse(loginUpdate.containsKey("uid"))
        assertFalse(loginUpdate.containsKey("createdAt"))
        assertFalse(loginUpdate.containsKey("fullName"))
        assertEquals("https://example.com/p.jpg", loginUpdate["photoUrl"])

        val scan = ScanRecord(
            id = "scan_test_1",
            title = "Espresso & Croissant",
            dayLabel = "Today",
            timeLabel = "09:15",
            imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
            objects = listOf(
                RecognizedObject(
                    id = "obj_1",
                    name = "Croissant",
                    subtitle = "Pastry",
                    category = ScanCategory.FOOD,
                    confidencePercent = 93,
                    imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
                    aboutText = "Flaky laminated pastry.",
                    factBlock = ObjectFactBlock.NutritionTable(
                        sectionTitle = "Estimated Nutrition",
                        servingNote = "Estimated per 1 piece",
                        rows = listOf(FactItem("Est. Calories", "~270 kcal"))
                    ),
                    tipText = "Visual estimate.",
                    isBookmarked = true
                )
            ),
            isSavedToHistory = true
        )

        val scanCreate = FirestorePayloadMapper.scanCreatePayload("uid_123", scan)
        assertFalse(scanCreate.containsKey("id"))
        assertEquals("uid_123", scanCreate["userId"])
        assertTrue(scanCreate["objects"] is List<*>)
        assertTrue(scanCreate.containsKey("createdAt"))

        val scanUpdate = FirestorePayloadMapper.scanUpdatePayload(scan)
        assertFalse(scanUpdate.containsKey("userId"))
        assertFalse(scanUpdate.containsKey("createdAt"))

        val restored = FirestorePayloadMapper.scanRecordFromRawMap(
            docId = "scan_test_1",
            data = scanCreate,
            defaultDrawableResId = R.drawable.img_living_room
        )
        assertNotNull(restored)
        assertEquals("Espresso & Croissant", restored!!.title)
        assertTrue(restored.objects.first().isBookmarked)
        assertTrue(restored.objects.first().factBlock is ObjectFactBlock.NutritionTable)
    }

    @Test
    fun `auth viewmodel starts empty rejects bad input and signs in on firebase success`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val prefs = FakeAppPreferences()
        val auth = FakeAuthGateway()
        val authVm = AuthViewModel(prefs, auth)

        assertEquals("", authVm.loginState.value.email)
        assertEquals("", authVm.loginState.value.password)

        var loginNavigated = false
        authVm.submitLogin { loginNavigated = true }
        assertFalse(loginNavigated)
        assertNotNull(authVm.loginState.value.emailError)
        assertEquals(0, auth.loginAttempts)

        auth.nextError = IllegalStateException("Invalid credentials")
        authVm.onLoginEmailChange("maya@example.com")
        authVm.onLoginPasswordChange("Secret123")
        authVm.submitLogin { loginNavigated = true }
        advanceUntilIdle()
        assertFalse(loginNavigated)
        assertEquals(1, auth.loginAttempts)
        assertNotNull(authVm.loginState.value.formErrorSubtitle)

        auth.nextError = null
        authVm.submitLogin { loginNavigated = true }
        advanceUntilIdle()
        assertTrue(loginNavigated)
        assertEquals("", authVm.loginState.value.password)
        assertNotNull(auth.currentUser)

        var registerNavigated = false
        authVm.onCreateNameChange("Maya Lin")
        authVm.onCreateEmailChange("maya.new@example.com")
        authVm.onCreatePasswordChange("Password1")
        authVm.onCreateConfirmPasswordChange("Password2")
        authVm.onCreateTermsChange(true)
        authVm.submitCreateAccount { registerNavigated = true }
        assertFalse(registerNavigated)
        assertEquals("Passwords do not match", authVm.createState.value.confirmPasswordError)

        authVm.onCreateConfirmPasswordChange("Password1")
        authVm.submitCreateAccount { registerNavigated = true }
        advanceUntilIdle()
        assertTrue(registerNavigated)
        assertEquals(1, auth.registerAttempts)

        var googleNavigated = false
        authVm.signInWithGoogleIdToken("fake_google_id_token") { googleNavigated = true }
        advanceUntilIdle()
        assertTrue(googleNavigated)
        assertEquals(1, auth.googleSignInAttempts)
    }

    @Test
    fun `session viewmodel restores auth ensures missing profile syncs updates and signs out`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val prefs = FakeAppPreferences()
        val initialUser = AuthSessionUser(
            uid = "uid_abc",
            email = "sam@example.com",
            displayName = "Sam Patel",
            photoUrl = null,
            providers = setOf("password")
        )
        val auth = FakeAuthGateway(initialUser = initialUser, initialProfile = null)
        val sessionVm = SessionViewModel(prefs, auth)
        advanceUntilIdle()

        assertTrue(sessionVm.sessionBootstrap.value.isLoaded)
        assertTrue(sessionVm.sessionBootstrap.value.isLoggedIn)
        assertEquals("uid_abc", sessionVm.sessionBootstrap.value.currentUid)
        assertTrue(sessionVm.canChangePassword.value)
        assertFalse(sessionVm.isGoogleOnlyAccount.value)
        assertTrue(auth.ensureProfileCalls >= 1)

        var updateResult: Result<Unit>? = null
        sessionVm.updateProfile("Samir Patel", "@samir", "Explorer", null) { updateResult = it }
        advanceUntilIdle()
        assertTrue(updateResult?.isSuccess == true)
        assertEquals("Samir Patel", sessionVm.userProfile.value.fullName)

        var signedOutCallback = false
        sessionVm.signOut { signedOutCallback = true }
        advanceUntilIdle()
        assertTrue(signedOutCallback)
        assertFalse(sessionVm.sessionBootstrap.value.isLoggedIn)
        assertNull(sessionVm.sessionBootstrap.value.currentUid)
        assertEquals("", sessionVm.userProfile.value.uid)
    }

    @Test
    fun `history viewmodel syncs cloud backups and preserves room storage`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val cloudGateway = FakeCloudScanBackupGateway()
        val remoteOnlyScan = ScanRecord(
            id = "scan_cloud_1",
            title = "Cloud Bonsai",
            dayLabel = "Cloud",
            timeLabel = "10:00",
            imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
            objects = listOf(
                RecognizedObject(
                    id = "obj_cloud_1",
                    name = "Juniper Bonsai",
                    subtitle = "Juniperus procumbens",
                    category = ScanCategory.PLANT,
                    confidencePercent = 95,
                    imageSource = ImageSource.DrawableRes(R.drawable.img_living_room),
                    aboutText = "Miniature evergreen bonsai.",
                    factBlock = ObjectFactBlock.FactGrid("Care", listOf(FactItem("Light", "Full sun"))),
                    tipText = "Keep outdoors."
                )
            ),
            isSavedToHistory = true
        )
        cloudGateway.remoteScans["scan_cloud_1"] = remoteOnlyScan

        val historyVm = HistoryViewModel(
            repository = repository,
            historyRepository = InMemoryScanHistoryRepository(repository),
            cloudBackupGateway = cloudGateway,
            currentUid = "uid_cloud"
        )
        advanceUntilIdle()

        assertTrue(historyVm.allScans.value.any { it.id == "scan_cloud_1" })
        assertTrue(cloudGateway.remoteScans.size >= 7)

        historyVm.toggleObjectBookmark("obj_cloud_1")
        advanceUntilIdle()
        assertTrue(cloudGateway.remoteScans["scan_cloud_1"]?.objects?.first()?.isBookmarked == true)

        historyVm.clearAllHistory()
        advanceUntilIdle()
        assertTrue(historyVm.allScans.value.isEmpty())
        assertTrue(cloudGateway.remoteScans.isEmpty())
    }

    @Test
    fun `gemini parser extracts structured Philippine landmarks across Luzon Visayas and Mindanao`() {
        val phJson = """
            {
              "sceneTitle": "Philippine Landmarks",
              "objects": [
                {
                  "name": "Mayon Volcano",
                  "subtitle": "Daraga, Albay, Philippines",
                  "category": "LANDMARK",
                  "confidencePercent": 96,
                  "certaintyLevel": "HIGH",
                  "uncertaintyReason": "",
                  "cityMunicipality": "Daraga / Legazpi",
                  "province": "Albay",
                  "region": "Bicol Region (Region V)",
                  "country": "Philippines",
                  "historicalBackground": "Active stratovolcano documented since early 17th-century eruptions, including the major 1814 eruption.",
                  "culturalSignificance": "Cultural icon of Bicol celebrated in Bikolano folklore of Daragang Magayon.",
                  "interestingFacts": [
                    "Renowned worldwide for its nearly symmetrical conical silhouette.",
                    "Cagsawa Ruins in Daraga sits at its southern foothills."
                  ],
                  "aboutText": "Symmetrical stratovolcano rising above Albay Gulf.",
                  "factSectionTitle": "Location & Details",
                  "servingNote": "",
                  "facts": [
                    {"label": "Type", "value": "Active Stratovolcano"}
                  ],
                  "tipText": "Renowned worldwide for its symmetrical volcanic cone."
                },
                {
                  "name": "Miagao Church",
                  "subtitle": "Miagao, Iloilo, Philippines",
                  "category": "LANDMARK",
                  "confidencePercent": 94,
                  "certaintyLevel": "HIGH",
                  "uncertaintyReason": "",
                  "cityMunicipality": "Miagao",
                  "province": "Iloilo",
                  "region": "Western Visayas (Region VI)",
                  "country": "Philippines",
                  "historicalBackground": "Completed in 1797 on high ground to serve as both parish church and fortress against raids.",
                  "culturalSignificance": "UNESCO World Heritage Site under Baroque Churches of the Philippines featuring localized tropical facade reliefs.",
                  "interestingFacts": [
                    "Built from yellowish-ochre coral stone and sandstone.",
                    "Carved pediment depicts St. Christopher amid coconut and papaya trees."
                  ],
                  "aboutText": "Fortress Baroque church with twin asymmetrical belfries and sculpted pediment.",
                  "factSectionTitle": "Location & Details",
                  "servingNote": "",
                  "facts": [
                    {"label": "Architectural Style", "value": "Earthquake Baroque"}
                  ],
                  "tipText": "Look closely at the coconut tree relief carved into its central pediment."
                },
                {
                  "name": "San Juanico Bridge",
                  "subtitle": "Tacloban / Santa Rita, Philippines",
                  "category": "LANDMARK",
                  "confidencePercent": 93,
                  "certaintyLevel": "HIGH",
                  "uncertaintyReason": "",
                  "cityMunicipality": "Tacloban City & Santa Rita",
                  "province": "Leyte / Samar",
                  "region": "Eastern Visayas (Region VIII)",
                  "country": "Philippines",
                  "historicalBackground": "Constructed from 1969 to 1973 spanning San Juanico Strait between Leyte and Samar islands.",
                  "culturalSignificance": "Signature engineering landmark linking Eastern Visayas along the Pan-Philippine Highway.",
                  "interestingFacts": [
                    "Spans 2.16 kilometers across the San Juanico Strait."
                  ],
                  "aboutText": "Long steel truss arch bridge linking Leyte and Samar.",
                  "factSectionTitle": "Location & Details",
                  "servingNote": "",
                  "facts": [],
                  "tipText": "Illuminated in shifting colors along the strait at night."
                },
                {
                  "name": "Mount Apo",
                  "subtitle": "Davao del Sur / Cotabato, Philippines",
                  "category": "LANDMARK",
                  "confidencePercent": 91,
                  "certaintyLevel": "HIGH",
                  "uncertaintyReason": "",
                  "cityMunicipality": "Digos / Kidapawan border",
                  "province": "Davao del Sur & Cotabato",
                  "region": "Davao Region (Region XI) / SOCCSKSARGEN",
                  "country": "Philippines",
                  "historicalBackground": "Dormant stratovolcano first summited in 1880 and declared a protected natural park in 1936.",
                  "culturalSignificance": "Sacred ancestral peak revered by Lumad indigenous communities in Mindanao and habitat of the Philippine Eagle.",
                  "interestingFacts": [
                    "Highest mountain in the Philippines at 2,954 meters above sea level."
                  ],
                  "aboutText": "Highest volcanic peak in Mindanao towering over southern plateaus.",
                  "factSectionTitle": "Location & Details",
                  "servingNote": "",
                  "facts": [],
                  "tipText": "Home to mossy forests and critical Philippine Eagle nesting grounds."
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseAndValidate(
            jsonString = phJson,
            imageSource = ImageSource.UriString("content://media/ph_landmarks.jpg"),
            autoSave = true
        )

        assertEquals(4, parsed.objects.size)
        val mayon = parsed.objects[0]
        assertEquals(IdentificationCertainty.HIGH, mayon.certainty)
        assertNull(mayon.uncertaintyReason)
        assertEquals("Albay", mayon.landmarkDetails?.province)
        assertEquals("Bicol Region (Region V)", mayon.landmarkDetails?.region)
        assertEquals("Philippines", mayon.landmarkDetails?.country)
        assertEquals(2, mayon.landmarkDetails?.interestingFacts?.size)
        assertEquals(VerificationStatus.AI_ONLY, mayon.verification?.status)

        val miagao = parsed.objects[1]
        assertEquals("Western Visayas (Region VI)", miagao.landmarkDetails?.region)
        assertTrue(miagao.landmarkDetails?.culturalSignificance?.contains("UNESCO") == true)
        val miagaoGrid = miagao.factBlock as ObjectFactBlock.FactGrid
        assertTrue(miagaoGrid.items.any { it.label == "City / Municipality" && it.value == "Miagao" })
        assertTrue(miagaoGrid.items.any { it.label == "Province" && it.value == "Iloilo" })

        val apo = parsed.objects[3]
        assertEquals("Mindanao", if (apo.landmarkDetails?.region?.contains("Davao") == true) "Mindanao" else "")
        assertTrue(apo.landmarkDetails?.interestingFacts?.first()?.contains("2,954") == true)
    }

    @Test
    fun `gemini parser enforces uncertain landmarks and clamps confidence cleanly`() {
        val uncertainJson = """
            {
              "sceneTitle": "Historic Stone Facade",
              "objects": [
                {
                  "name": "Spanish Colonial Church (Unidentified)",
                  "subtitle": "Location not clearly identifiable",
                  "category": "LANDMARK",
                  "confidencePercent": 88,
                  "certaintyLevel": "UNCERTAIN",
                  "uncertaintyReason": "Only a close-up coral stone doorway is visible; the full facade pediment, bell tower, and street signage are out of frame.",
                  "cityMunicipality": "Not clearly identifiable",
                  "province": "Not clearly identifiable",
                  "region": "Not clearly identifiable",
                  "country": "Philippines",
                  "historicalBackground": "Not clearly identifiable",
                  "culturalSignificance": "Not clearly identifiable",
                  "interestingFacts": [],
                  "aboutText": "Partial view of a weathered heritage stone wall and arched portal.",
                  "factSectionTitle": "Location & Details",
                  "servingNote": "",
                  "facts": [],
                  "tipText": "Step back to frame the full church facade and belfry for a more exact match."
                }
              ]
            }
        """.trimIndent()

        val parsed = GeminiResponseParser.parseAndValidate(
            jsonString = uncertainJson,
            imageSource = ImageSource.UriString("content://media/cropped_wall.jpg"),
            autoSave = false
        )

        val obj = parsed.objects.single()
        assertEquals(IdentificationCertainty.UNCERTAIN, obj.certainty)
        assertTrue("Confidence should be clamped <= 64 when UNCERTAIN", obj.confidencePercent <= 64)
        assertTrue(obj.uncertaintyReason!!.contains("coral stone doorway"))
        assertEquals("Not clearly identifiable", obj.landmarkDetails?.province)
        assertTrue(obj.verification?.note?.contains("skipped", ignoreCase = true) == true)
    }

    @Test
    fun `wikimedia parser selects Philippine match rejects foreign homonym and round trips room and firestore`() {
        val searchJson = """
            {
              "query": {
                "search": [
                  {
                    "title": "San Agustin Church, Mexico",
                    "snippet": "A church building in Salamanca, Guanajuato, Mexico."
                  },
                  {
                    "title": "San Agustin Church (Manila)",
                    "snippet": "Historic Roman Catholic church in Intramuros, Manila, Philippines."
                  }
                ]
              }
            }
        """.trimIndent()

        val hits = WikimediaParser.parseSearchHits(searchJson)
        val bestTitle = WikimediaParser.selectBestSearchTitle(
            hits = hits,
            landmarkName = "San Agustin Church",
            cityMunicipality = "Manila",
            province = "Metro Manila",
            region = "NCR",
            country = "Philippines"
        )
        assertEquals("San Agustin Church (Manila)", bestTitle)

        val phSummaryJson = """
            {
              "type": "standard",
              "title": "San Agustin Church (Manila)",
              "description": "Roman Catholic church in Manila, Philippines",
              "extract": "San Agustin Church is a Roman Catholic church located inside the historic walled city of Intramuros in Manila, Philippines.",
              "content_urls": {
                "desktop": {
                  "page": "https://en.wikipedia.org/wiki/San_Agustin_Church_(Manila)"
                }
              }
            }
        """.trimIndent()
        val verified = WikimediaParser.parseSummaryAndVerify(
            json = phSummaryJson,
            landmarkName = "San Agustin Church",
            cityMunicipality = "Manila",
            province = "Metro Manila",
            region = "NCR",
            country = "Philippines"
        )
        assertNotNull(verified)
        assertEquals(VerificationStatus.VERIFIED_WIKIPEDIA, verified!!.status)
        assertEquals("https://en.wikipedia.org/wiki/San_Agustin_Church_(Manila)", verified.referenceUrl)

        val foreignSummaryJson = """
            {
              "type": "standard",
              "title": "San Agustin Church",
              "description": "Church in Salamanca, Mexico",
              "extract": "San Agustin Church is an 18th-century church located in Guanajuato, Mexico."
            }
        """.trimIndent()
        val rejected = WikimediaParser.parseSummaryAndVerify(
            json = foreignSummaryJson,
            landmarkName = "San Agustin Church",
            cityMunicipality = "Manila",
            province = "Metro Manila",
            region = "NCR",
            country = "Philippines"
        )
        assertNull(rejected)

        val scannerVm = ScannerViewModel(repository)
        scannerVm.applyDefaultCategory(ScanCategory.LANDMARK)
        assertEquals(ScannerMode.LANDMARK, scannerVm.uiState.value.selectedMode)

        val landmarkRecord = ScanRecord(
            id = "scan_ph_1",
            title = "San Agustin Church",
            dayLabel = "Today",
            timeLabel = "15:10",
            imageSource = ImageSource.DrawableRes(R.drawable.img_gothic_cathedral),
            objects = listOf(
                RecognizedObject(
                    id = "obj_ph_1",
                    name = "San Agustin Church",
                    subtitle = "Manila, Metro Manila, Philippines",
                    category = ScanCategory.LANDMARK,
                    confidencePercent = 95,
                    imageSource = ImageSource.DrawableRes(R.drawable.img_gothic_cathedral),
                    aboutText = "Oldest stone church still standing in the Philippines.",
                    factBlock = ObjectFactBlock.FactGrid(
                        sectionTitle = "Location & Details",
                        items = listOf(FactItem("City / Municipality", "Manila"), FactItem("Region", "NCR"))
                    ),
                    tipText = "Declared a UNESCO World Heritage Site in 1993.",
                    certainty = IdentificationCertainty.HIGH,
                    landmarkDetails = LandmarkDetails(
                        cityMunicipality = "Manila",
                        province = "Metro Manila",
                        region = "NCR",
                        country = "Philippines",
                        historicalBackground = "Completed in 1607 inside Intramuros.",
                        culturalSignificance = "Oldest stone church in the Philippines and UNESCO heritage site.",
                        interestingFacts = listOf("Survived seven major earthquakes and WWII bombings.")
                    ),
                    verification = verified
                )
            ),
            isSavedToHistory = true
        )

        val entity = ScanObjectCodec.toEntity(landmarkRecord, createdAtMillis = 999L)
        val roomRestored = ScanObjectCodec.toDomain(entity)
        val roomObj = roomRestored.objects.single()
        assertEquals(IdentificationCertainty.HIGH, roomObj.certainty)
        assertEquals("Manila", roomObj.landmarkDetails?.cityMunicipality)
        assertEquals("NCR", roomObj.landmarkDetails?.region)
        assertEquals(VerificationStatus.VERIFIED_WIKIPEDIA, roomObj.verification?.status)
        assertEquals(verified.referenceUrl, roomObj.verification?.referenceUrl)

        val firestorePayload = FirestorePayloadMapper.scanCreatePayload("uid_ph", landmarkRecord)
        val firestoreRestored = FirestorePayloadMapper.scanRecordFromRawMap(
            docId = "scan_ph_1",
            data = firestorePayload,
            defaultDrawableResId = R.drawable.img_gothic_cathedral
        )!!
        val fsObj = firestoreRestored.objects.single()
        assertEquals("Philippines", fsObj.landmarkDetails?.country)
        assertEquals(VerificationStatus.VERIFIED_WIKIPEDIA, fsObj.verification?.status)
        assertEquals("San Agustin Church (Manila)", fsObj.verification?.matchedTitle)
    }
}

private class FakeAppPreferences : AppPreferences {
    private val _onboarding = MutableStateFlow(false)
    private val _settings = MutableStateFlow(AppSettings())

    override val onboardingCompleted: Flow<Boolean> = _onboarding.asStateFlow()
    override val settings: Flow<AppSettings> = _settings.asStateFlow()

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        _onboarding.value = completed
    }

    override suspend fun updateThemeMode(mode: ThemeMode) {
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    override suspend fun setAutoSaveScans(enabled: Boolean) {
        _settings.value = _settings.value.copy(autoSaveScans = enabled)
    }

    override suspend fun setHighAccuracyMode(enabled: Boolean) {
        _settings.value = _settings.value.copy(highAccuracyMode = enabled)
    }

    override suspend fun setDefaultCategory(category: ScanCategory?) {
        _settings.value = _settings.value.copy(defaultCategory = category)
    }

    override suspend fun setPushNotifications(enabled: Boolean) {
        _settings.value = _settings.value.copy(pushNotifications = enabled)
    }

    override suspend fun setWeeklyInsightSummary(enabled: Boolean) {
        _settings.value = _settings.value.copy(weeklyInsightSummary = enabled)
    }

    override suspend fun clearCache() {
        _settings.value = _settings.value.copy(cacheSizeMb = 0.0)
    }
}

private class FakeAuthGateway(
    initialUser: AuthSessionUser? = null,
    initialProfile: UserProfile? = null
) : AuthGateway {

    private val _authState = MutableStateFlow(initialUser)
    private val _profile = MutableStateFlow(initialProfile)

    var nextError: Throwable? = null
    var loginAttempts = 0
    var registerAttempts = 0
    var googleSignInAttempts = 0
    var ensureProfileCalls = 0

    override val authStateFlow: Flow<AuthSessionUser?> = _authState.asStateFlow()
    override val currentUser: AuthSessionUser?
        get() = _authState.value

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSessionUser> {
        registerAttempts++
        nextError?.let { return Result.failure(it) }
        val user = AuthSessionUser("uid_reg", email, fullName, null, setOf("password"))
        _authState.value = user
        _profile.value = UserProfile(uid = user.uid, fullName = fullName, email = email, provider = "password")
        return Result.success(user)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthSessionUser> {
        loginAttempts++
        nextError?.let { return Result.failure(it) }
        val user = AuthSessionUser("uid_login", email, email.substringBefore("@"), null, setOf("password"))
        _authState.value = user
        _profile.value = UserProfile(uid = user.uid, fullName = user.displayName, email = email, provider = "password")
        return Result.success(user)
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthSessionUser> {
        googleSignInAttempts++
        nextError?.let { return Result.failure(it) }
        val user = AuthSessionUser("uid_google", "google@example.com", "Google User", null, setOf("google.com"))
        _authState.value = user
        _profile.value = UserProfile(uid = user.uid, fullName = user.displayName, email = user.email, provider = "google.com")
        return Result.success(user)
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        return Result.success(Unit)
    }

    override suspend fun updatePassword(currentPassword: String, newPassword: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?
    ): Result<String?> {
        nextError?.let { return Result.failure(it) }
        val current = _profile.value ?: UserProfile(uid = uid, email = _authState.value?.email.orEmpty())
        _profile.value = current.copy(
            fullName = fullName,
            username = username.removePrefix("@"),
            bio = bio,
            photoUri = photoUri
        )
        return Result.success(photoUri)
    }

    override fun observeUserProfile(user: AuthSessionUser): Flow<Result<UserProfile?>> {
        return _profile.map { profile ->
            Result.success(profile?.takeIf { it.uid == user.uid })
        }
    }

    override suspend fun ensureUserProfileExists(user: AuthSessionUser): Result<Unit> {
        ensureProfileCalls++
        if (_profile.value == null) {
            _profile.value = UserProfile(
                uid = user.uid,
                fullName = user.displayName,
                email = user.email,
                provider = user.providerLabel
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteAccountWithPassword(password: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        _profile.value = null
        _authState.value = null
        return Result.success(Unit)
    }

    override suspend fun deleteAccountWithGoogleIdToken(idToken: String): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        _profile.value = null
        _authState.value = null
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        _authState.value = null
        _profile.value = null
    }
}

private class FakeCloudScanBackupGateway : CloudScanBackupGateway {
    val remoteScans = linkedMapOf<String, ScanRecord>()

    override suspend fun backupScan(uid: String, scan: ScanRecord): Result<Unit> {
        remoteScans[scan.id] = scan
        return Result.success(Unit)
    }

    override suspend fun fetchScanBackups(uid: String): Result<List<ScanRecord>> {
        return Result.success(remoteScans.values.toList())
    }

    override suspend fun clearAllScanBackups(uid: String): Result<Unit> {
        remoteScans.clear()
        return Result.success(Unit)
    }
}

