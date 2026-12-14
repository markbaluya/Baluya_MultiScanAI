package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.FactItem
import com.example.model.IdentificationCertainty
import com.example.model.ImageSource
import com.example.model.LandmarkDetails
import com.example.model.ObjectFactBlock
import com.example.model.RecognizedObject
import com.example.model.ReferenceVerification
import com.example.model.ScanCategory
import com.example.model.ScanRecord
import com.example.model.UserProfile
import com.example.model.VerificationStatus
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FirestorePayloadMapper {

    fun createUserPayload(
        uid: String,
        fullName: String,
        email: String,
        provider: String,
        photoUrl: String?,
        username: String,
        bio: String,
        memberSince: String,
        planLabel: String = "MultiScan Member",
        createdAtValue: Any = FieldValue.serverTimestamp(),
        lastLoginAtValue: Any = FieldValue.serverTimestamp(),
        updatedAtValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        val cleanName = fullName.trim().ifEmpty {
            email.substringBefore("@").ifBlank { "Explorer" }
        }.take(100)
        val cleanEmail = email.trim().take(160)
        val cleanPhoto = photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
        val cleanProvider = provider.trim().ifEmpty { "password" }.take(64)
        val cleanUsername = username.trim().removePrefix("@").take(60)
        val cleanBio = bio.trim().take(300)

        return mapOf(
            "uid" to uid,
            "fullName" to cleanName,
            "email" to cleanEmail,
            "photoUrl" to cleanPhoto,
            "provider" to cleanProvider,
            "username" to cleanUsername.takeIf { it.isNotEmpty() },
            "bio" to cleanBio.takeIf { it.isNotEmpty() },
            "memberSince" to memberSince.takeIf { it.isNotBlank() }?.take(16),
            "planLabel" to planLabel.takeIf { it.isNotBlank() }?.take(40),
            "createdAt" to createdAtValue,
            "lastLoginAt" to lastLoginAtValue,
            "updatedAt" to updatedAtValue
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun loginUpdatePayload(
        provider: String,
        email: String?,
        displayName: String?,
        photoUrl: String?,
        existingHasFullName: Boolean,
        existingHasPhotoUrl: Boolean,
        lastLoginAtValue: Any = FieldValue.serverTimestamp(),
        updatedAtValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        // Never includes uid or createdAt so original creation metadata stays immutable.
        val map = mutableMapOf<String, Any>(
            "provider" to provider.trim().ifEmpty { "password" }.take(64),
            "lastLoginAt" to lastLoginAtValue,
            "updatedAt" to updatedAtValue
        )
        if (!email.isNullOrBlank()) {
            map["email"] = email.trim().take(160)
        }
        if (!existingHasFullName && !displayName.isNullOrBlank()) {
            map["fullName"] = displayName.trim().take(100)
        }
        if (!existingHasPhotoUrl && !photoUrl.isNullOrBlank()) {
            map["photoUrl"] = photoUrl.trim().take(1000)
        }
        return map
    }

    fun profileEditUpdatePayload(
        fullName: String,
        username: String,
        bio: String,
        photoUrl: String?,
        updatedAtValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        // Never includes uid or createdAt so original creation metadata stays immutable.
        return mapOf(
            "fullName" to fullName.trim().take(100),
            "username" to username.trim().removePrefix("@").take(60),
            "bio" to bio.trim().take(300),
            "photoUrl" to photoUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "updatedAt" to updatedAtValue
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    fun userProfileFromRawMap(
        uid: String,
        data: Map<String, Any?>,
        fallbackEmail: String = "",
        fallbackName: String = "",
        fallbackPhoto: String? = null,
        fallbackProvider: String = ""
    ): UserProfile {
        val email = (data["email"] as? String).orEmpty().ifBlank { fallbackEmail }
        val fullName = (data["fullName"] as? String).orEmpty().ifBlank {
            fallbackName.ifBlank { email.substringBefore("@").ifBlank { "Explorer" } }
        }
        val username = (data["username"] as? String).orEmpty().ifBlank {
            fullName.lowercase(Locale.US).replace(Regex("[^a-z0-9]"), "")
                .ifBlank { email.substringBefore("@") }
        }
        val createdTs = data["createdAt"] as? Timestamp
        val derivedYear = createdTs?.let {
            SimpleDateFormat("yyyy", Locale.US).format(Date(it.seconds * 1000L))
        } ?: Calendar.getInstance().get(Calendar.YEAR).toString()

        return UserProfile(
            uid = (data["uid"] as? String).orEmpty().ifBlank { uid },
            fullName = fullName,
            email = email,
            username = username,
            bio = (data["bio"] as? String).orEmpty(),
            memberSince = (data["memberSince"] as? String).orEmpty().ifBlank { derivedYear },
            planLabel = (data["planLabel"] as? String).orEmpty().ifBlank { "MultiScan Member" },
            photoUri = (data["photoUrl"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackPhoto,
            provider = (data["provider"] as? String).orEmpty().ifBlank { fallbackProvider }
        )
    }

    fun scanCreatePayload(
        uid: String,
        scan: ScanRecord,
        createdAtValue: Any = FieldValue.serverTimestamp(),
        updatedAtValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        val base = scanMutableFields(scan)
        return (base + mapOf(
            "userId" to uid,
            "createdAt" to createdAtValue,
            "updatedAt" to updatedAtValue
        )).filterValues { it != null }.mapValues { it.value!! }
    }

    fun scanUpdatePayload(
        scan: ScanRecord,
        updatedAtValue: Any = FieldValue.serverTimestamp()
    ): Map<String, Any> {
        // Preserves userId and createdAt immutably.
        return (scanMutableFields(scan) + mapOf(
            "updatedAt" to updatedAtValue
        )).filterValues { it != null }.mapValues { it.value!! }
    }

    private fun scanMutableFields(scan: ScanRecord): Map<String, Any?> {
        val imageRef = when (val img = scan.imageSource) {
            is ImageSource.UriString -> img.uri.take(500)
            is ImageSource.DrawableRes -> "drawable:${img.resId}"
        }
        val objectMaps = scan.objects.take(25).map { obj ->
            val sectionTitle: String
            val servingNote: String
            val factType: String
            val factsList: List<Map<String, String>>
            when (val block = obj.factBlock) {
                is ObjectFactBlock.NutritionTable -> {
                    factType = "NUTRITION"
                    sectionTitle = block.sectionTitle.take(80)
                    servingNote = block.servingNote.take(80)
                    factsList = block.rows.take(12).map {
                        mapOf("label" to it.label.take(60), "value" to it.value.take(140))
                    }
                }
                is ObjectFactBlock.FactGrid -> {
                    factType = "GRID"
                    sectionTitle = block.sectionTitle.take(80)
                    servingNote = ""
                    factsList = block.items.take(12).map {
                        mapOf("label" to it.label.take(60), "value" to it.value.take(140))
                    }
                }
            }
            buildMap<String, Any> {
                put("objectId", obj.id.take(100))
                put("name", obj.name.take(120))
                put("subtitle", obj.subtitle.take(140))
                put("category", obj.category.name)
                put("confidencePercent", obj.confidencePercent.coerceIn(0, 100))
                put("aboutText", obj.aboutText.take(600))
                put("tipText", obj.tipText.take(400))
                put("bookmarked", obj.isBookmarked)
                put("factType", factType)
                put("factSectionTitle", sectionTitle)
                put("servingNote", servingNote)
                put("facts", factsList)
                put("certainty", obj.certainty.name)
                obj.uncertaintyReason?.takeIf { it.isNotBlank() }?.let {
                    put("uncertaintyReason", it.take(300))
                }
                obj.landmarkDetails?.let { lm ->
                    val lmMap = buildMap<String, Any> {
                        if (lm.cityMunicipality.isNotBlank()) put("cityMunicipality", lm.cityMunicipality.take(120))
                        if (lm.province.isNotBlank()) put("province", lm.province.take(120))
                        if (lm.region.isNotBlank()) put("region", lm.region.take(120))
                        if (lm.country.isNotBlank()) put("country", lm.country.take(80))
                        if (lm.historicalBackground.isNotBlank()) put("historicalBackground", lm.historicalBackground.take(500))
                        if (lm.culturalSignificance.isNotBlank()) put("culturalSignificance", lm.culturalSignificance.take(500))
                        if (lm.interestingFacts.isNotEmpty()) put("interestingFacts", lm.interestingFacts.take(5).map { it.take(200) })
                    }
                    if (lmMap.isNotEmpty()) put("landmarkDetails", lmMap)
                }
                obj.verification?.let { v ->
                    val vMap = buildMap<String, Any> {
                        put("status", v.status.name)
                        put("sourceName", v.sourceName.take(80))
                        v.matchedTitle?.takeIf { it.isNotBlank() }?.let { put("matchedTitle", it.take(140)) }
                        v.summarySnippet?.takeIf { it.isNotBlank() }?.let { put("summarySnippet", it.take(400)) }
                        v.referenceUrl?.takeIf { it.isNotBlank() }?.let { put("referenceUrl", it.take(300)) }
                        v.note?.takeIf { it.isNotBlank() }?.let { put("note", it.take(220)) }
                    }
                    put("verification", vMap)
                }
            }
        }
        return mapOf(
            "title" to scan.title.ifBlank { "MultiScan Capture" }.take(160),
            "dayLabel" to scan.dayLabel.take(40),
            "timeLabel" to scan.timeLabel.take(40),
            "categorySummary" to scan.categorySummary.take(120),
            "objectCount" to scan.objects.size.coerceIn(0, 50),
            "averageConfidence" to scan.averageConfidence.coerceIn(0, 100),
            "savedToHistory" to scan.isSavedToHistory,
            "hasBookmarkedObject" to scan.objects.any { it.isBookmarked },
            "imageRef" to imageRef,
            "objects" to objectMaps
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun scanRecordFromRawMap(
        docId: String,
        data: Map<String, Any?>,
        defaultDrawableResId: Int
    ): ScanRecord? {
        val title = (data["title"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val imageRef = (data["imageRef"] as? String).orEmpty()
        val resolvedImageSource: ImageSource = resolveImageSourceFromRef(imageRef, defaultDrawableResId)

        val rawObjects = data["objects"] as? List<*> ?: emptyList<Any?>()
        val objects = rawObjects.mapIndexedNotNull { idx, rawItem ->
            val objMap = rawItem as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val categoryName = (objMap["category"] as? String).orEmpty()
            val category = ScanCategory.entries.firstOrNull { it.name == categoryName }
                ?: ScanCategory.PRODUCT
            val factType = (objMap["factType"] as? String).orEmpty()
            val sectionTitle = (objMap["factSectionTitle"] as? String).orEmpty().ifBlank { "Details" }
            val servingNote = (objMap["servingNote"] as? String).orEmpty().ifBlank { "Estimated per serving" }
            val rawFacts = objMap["facts"] as? List<*> ?: emptyList<Any?>()
            val factItems = rawFacts.mapNotNull { rawFact ->
                val fMap = rawFact as? Map<String, Any?> ?: return@mapNotNull null
                val label = (fMap["label"] as? String).orEmpty()
                val value = (fMap["value"] as? String).orEmpty()
                if (label.isBlank() && value.isBlank()) null else FactItem(label, value)
            }
            val factBlock = if (factType == "NUTRITION") {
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
            val certaintyName = (objMap["certainty"] as? String).orEmpty()
            val certainty = IdentificationCertainty.entries.firstOrNull { it.name == certaintyName }
                ?: IdentificationCertainty.HIGH
            val uncertaintyReason = (objMap["uncertaintyReason"] as? String)?.takeIf { it.isNotBlank() }
            val lmMap = objMap["landmarkDetails"] as? Map<String, Any?>
            val landmarkDetails = lmMap?.let { lm ->
                val factsRaw = (lm["interestingFacts"] as? List<*>)?.mapNotNull { (it as? String)?.takeIf(String::isNotBlank) }.orEmpty()
                LandmarkDetails(
                    cityMunicipality = (lm["cityMunicipality"] as? String).orEmpty(),
                    province = (lm["province"] as? String).orEmpty(),
                    region = (lm["region"] as? String).orEmpty(),
                    country = (lm["country"] as? String).orEmpty(),
                    historicalBackground = (lm["historicalBackground"] as? String).orEmpty(),
                    culturalSignificance = (lm["culturalSignificance"] as? String).orEmpty(),
                    interestingFacts = factsRaw
                )
            }
            val vMap = objMap["verification"] as? Map<String, Any?>
            val verification = vMap?.let { v ->
                val statusName = (v["status"] as? String).orEmpty()
                val status = VerificationStatus.entries.firstOrNull { it.name == statusName }
                    ?: VerificationStatus.AI_ONLY
                ReferenceVerification(
                    status = status,
                    sourceName = (v["sourceName"] as? String).orEmpty().ifBlank { "Gemini Vision" },
                    matchedTitle = (v["matchedTitle"] as? String)?.takeIf { it.isNotBlank() },
                    summarySnippet = (v["summarySnippet"] as? String)?.takeIf { it.isNotBlank() },
                    referenceUrl = (v["referenceUrl"] as? String)?.takeIf { it.isNotBlank() },
                    note = (v["note"] as? String)?.takeIf { it.isNotBlank() }
                )
            }

            RecognizedObject(
                id = (objMap["objectId"] as? String).orEmpty().ifBlank { "${docId}_obj_$idx" },
                name = (objMap["name"] as? String).orEmpty().ifBlank { "Object" },
                subtitle = (objMap["subtitle"] as? String).orEmpty().ifBlank { category.singularLabel },
                category = category,
                confidencePercent = ((objMap["confidencePercent"] as? Number)?.toInt() ?: 85).coerceIn(0, 100),
                imageSource = resolvedImageSource,
                aboutText = (objMap["aboutText"] as? String).orEmpty(),
                factBlock = factBlock,
                tipText = (objMap["tipText"] as? String).orEmpty(),
                isBookmarked = (objMap["bookmarked"] as? Boolean) ?: false,
                certainty = certainty,
                uncertaintyReason = uncertaintyReason,
                landmarkDetails = landmarkDetails,
                verification = verification
            )
        }

        return ScanRecord(
            id = docId,
            title = title,
            dayLabel = (data["dayLabel"] as? String).orEmpty().ifBlank { "Synced" },
            timeLabel = (data["timeLabel"] as? String).orEmpty().ifBlank { "Cloud" },
            imageSource = resolvedImageSource,
            objects = objects,
            isSavedToHistory = (data["savedToHistory"] as? Boolean) ?: true
        )
    }

    private fun resolveImageSourceFromRef(imageRef: String, defaultDrawableResId: Int): ImageSource {
        if (imageRef.startsWith("drawable:")) {
            val parsedId = imageRef.removePrefix("drawable:").toIntOrNull()
            if (parsedId != null && parsedId != 0) {
                return ImageSource.DrawableRes(parsedId)
            }
        }
        if (imageRef.startsWith("file://")) {
            val filePath = runCatching { Uri.parse(imageRef).path }.getOrNull()
            if (filePath != null && File(filePath).exists()) {
                return ImageSource.UriString(imageRef)
            }
        }
        return ImageSource.DrawableRes(defaultDrawableResId)
    }
}

interface CloudScanBackupGateway {
    suspend fun backupScan(uid: String, scan: ScanRecord): Result<Unit>
    suspend fun fetchScanBackups(uid: String): Result<List<ScanRecord>>
    suspend fun clearAllScanBackups(uid: String): Result<Unit>
}

class FirestoreUserAndScanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null
) : CloudScanBackupGateway {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = Firebase.auth,
        appContext = context.applicationContext
    )

    companion object {
        private const val TAG = "FirestoreRepo"
        private const val WRITE_TIMEOUT_MS = 10_000L
    }

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Cloud Firestore.")
        if (expectedUid != null && uid != expectedUid) {
            throw IllegalStateException("Authenticated user mismatch; refusing cross-user Firestore operation.")
        }
        return uid
    }

    suspend fun createUserProfileOnRegistration(
        user: FirebaseUser,
        fullName: String,
        provider: String
    ): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            val cleanName = fullName.trim().ifEmpty {
                user.displayName.orEmpty().ifBlank { user.email.orEmpty().substringBefore("@") }
            }
            val username = cleanName.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")
                .ifBlank { user.email.orEmpty().substringBefore("@") }
            val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()

            val payload = FirestorePayloadMapper.createUserPayload(
                uid = uid,
                fullName = cleanName,
                email = user.email.orEmpty(),
                provider = provider,
                photoUrl = user.photoUrl?.toString(),
                username = username,
                bio = "Exploring the world around me with MultiScan AI.",
                memberSince = currentYear
            )
            withTimeout(WRITE_TIMEOUT_MS) {
                db.collection("users").document(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncUserProfileOnLogin(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            val docRef = db.collection("users").document(uid)
            val snapshot = withTimeout(WRITE_TIMEOUT_MS) {
                docRef.get().await()
            }
            val providerString = resolveProviderString(user)

            if (!snapshot.exists()) {
                val cleanName = user.displayName.orEmpty().trim().ifEmpty {
                    user.email.orEmpty().substringBefore("@").ifBlank { "Explorer" }
                }
                val username = cleanName.lowercase(Locale.US)
                    .replace(Regex("[^a-z0-9]"), "")
                    .ifBlank { user.email.orEmpty().substringBefore("@") }
                val currentYear = Calendar.getInstance().get(Calendar.YEAR).toString()

                val createPayload = FirestorePayloadMapper.createUserPayload(
                    uid = uid,
                    fullName = cleanName,
                    email = user.email.orEmpty(),
                    provider = providerString,
                    photoUrl = user.photoUrl?.toString(),
                    username = username,
                    bio = "Exploring the world around me with MultiScan AI.",
                    memberSince = currentYear
                )
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.set(createPayload).await()
                }
            } else {
                val existingData = snapshot.data.orEmpty()
                val updatePayload = FirestorePayloadMapper.loginUpdatePayload(
                    provider = providerString,
                    email = user.email,
                    displayName = user.displayName,
                    photoUrl = user.photoUrl?.toString(),
                    existingHasFullName = !(existingData["fullName"] as? String).isNullOrBlank(),
                    existingHasPhotoUrl = !(existingData["photoUrl"] as? String).isNullOrBlank()
                )
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.update(updatePayload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(user: FirebaseUser): Flow<Result<UserProfile?>> = flow {
        val uid = user.uid
        if (uid.isBlank()) {
            emit(Result.success(null))
            return@flow
        }
        val path = "users/$uid"
        val fallbackProvider = resolveProviderString(user)
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        Result.success<UserProfile?>(null)
                    } else {
                        val ts = snapshot.getTimestamp(
                            "createdAt",
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                        val rawData = snapshot.data.orEmpty().toMutableMap().apply {
                            if (ts != null) put("createdAt", ts)
                        }
                        val profile = FirestorePayloadMapper.userProfileFromRawMap(
                            uid = uid,
                            data = rawData,
                            fallbackEmail = user.email.orEmpty(),
                            fallbackName = user.displayName.orEmpty(),
                            fallbackPhoto = user.photoUrl?.toString(),
                            fallbackProvider = fallbackProvider
                        )
                        Result.success<UserProfile?>(profile)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(Result.failure(firestoreError ?: error))
                }
        )
    }

    suspend fun updateUserProfile(
        uid: String,
        fullName: String,
        username: String,
        bio: String,
        photoUri: String?
    ): Result<String?> {
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            val persistedPhoto = persistAvatarIfLocalContentUri(uid, photoUri)
            val docRef = db.collection("users").document(uid)
            val snapshot = withTimeout(WRITE_TIMEOUT_MS) {
                docRef.get().await()
            }
            if (!snapshot.exists()) {
                val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
                val createPayload = FirestorePayloadMapper.createUserPayload(
                    uid = uid,
                    fullName = fullName,
                    email = user.email.orEmpty(),
                    provider = resolveProviderString(user),
                    photoUrl = persistedPhoto,
                    username = username,
                    bio = bio,
                    memberSince = Calendar.getInstance().get(Calendar.YEAR).toString()
                )
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.set(createPayload).await()
                }
            } else {
                val updatePayload = FirestorePayloadMapper.profileEditUpdatePayload(
                    fullName = fullName,
                    username = username,
                    bio = bio,
                    photoUrl = persistedPhoto
                )
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.update(updatePayload).await()
                }
            }
            Result.success(persistedPhoto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun backupScan(uid: String, scan: ScanRecord): Result<Unit> {
        val safeScanId = AuthValidator.sanitizeFirestoreId(scan.id)
        val path = "users/$uid/scans/$safeScanId"
        return try {
            requireUserId(uid)
            val docRef = db.collection("users").document(uid)
                .collection("scans").document(safeScanId)
            val existingSnap = withTimeout(WRITE_TIMEOUT_MS) {
                docRef.get().await()
            }
            if (existingSnap.exists()) {
                val payload = FirestorePayloadMapper.scanUpdatePayload(scan)
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.update(payload).await()
                }
            } else {
                val payload = FirestorePayloadMapper.scanCreatePayload(uid, scan)
                withTimeout(WRITE_TIMEOUT_MS) {
                    docRef.set(payload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun fetchScanBackups(uid: String): Result<List<ScanRecord>> {
        val path = "users/$uid/scans"
        return try {
            requireUserId(uid)
            val snapshot = withTimeout(WRITE_TIMEOUT_MS) {
                db.collection("users").document(uid).collection("scans").get().await()
            }
            val records = snapshot.documents.mapNotNull { doc ->
                FirestorePayloadMapper.scanRecordFromRawMap(
                    docId = doc.id,
                    data = doc.data.orEmpty(),
                    defaultDrawableResId = R.drawable.img_living_room
                )
            }
            Result.success(records)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    override suspend fun clearAllScanBackups(uid: String): Result<Unit> {
        val path = "users/$uid/scans"
        return try {
            requireUserId(uid)
            val docs = withTimeout(WRITE_TIMEOUT_MS) {
                db.collection("users").document(uid).collection("scans").get().await().documents
            }
            deleteDocumentListInBatches(docs.map { it.reference })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        val path = "users/$uid"
        return try {
            requireUserId(uid)
            val scanDocs = withTimeout(WRITE_TIMEOUT_MS) {
                db.collection("users").document(uid).collection("scans").get().await().documents
            }
            deleteDocumentListInBatches(scanDocs.map { it.reference })
            withTimeout(WRITE_TIMEOUT_MS) {
                db.collection("users").document(uid).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDocumentListInBatches(refs: List<com.google.firebase.firestore.DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            withTimeout(WRITE_TIMEOUT_MS) {
                batch.commit().await()
            }
        }
    }

    private suspend fun persistAvatarIfLocalContentUri(uid: String, photoUri: String?): String? {
        if (photoUri.isNullOrBlank()) return null
        val ctx = appContext ?: return photoUri
        if (!photoUri.startsWith("content://")) return photoUri

        return withContext(Dispatchers.IO) {
            runCatching {
                val avatarsDir = File(ctx.filesDir, "avatars")
                if (!avatarsDir.exists()) avatarsDir.mkdirs()
                val targetFile = File(avatarsDir, "${AuthValidator.sanitizeFirestoreId(uid)}.jpg")
                ctx.contentResolver.openInputStream(Uri.parse(photoUri))?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                    Uri.fromFile(targetFile).toString()
                }
            }.onFailure {
                Log.w(TAG, "Failed to persist picked avatar photo locally: ${it.message}")
            }.getOrNull() ?: photoUri
        }
    }

    private fun resolveProviderString(user: FirebaseUser): String {
        val providers = user.providerData
            .map { it.providerId }
            .filter { it != "firebase" && it.isNotBlank() }
            .distinct()
        return if (providers.isEmpty()) "password" else providers.joinToString(",")
    }
}
