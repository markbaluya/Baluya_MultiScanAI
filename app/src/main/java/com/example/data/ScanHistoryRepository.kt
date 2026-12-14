package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.ScanHistoryDao
import com.example.data.local.ScanObjectCodec
import com.example.model.ImageSource
import com.example.model.ScanRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

interface ScanHistoryRepository {
    val allScans: Flow<List<ScanRecord>>
    suspend fun seedIfNeeded()
    suspend fun saveScan(scan: ScanRecord)
    suspend fun toggleObjectBookmark(objectId: String)
    suspend fun clearAllHistory()
    suspend fun restoreSampleScans()
}

class InMemoryScanHistoryRepository(
    private val sampleRepository: SampleScanRepository
) : ScanHistoryRepository {

    private val _scans = MutableStateFlow(sampleRepository.initialScans())
    override val allScans: Flow<List<ScanRecord>> = _scans.asStateFlow()

    override suspend fun seedIfNeeded() = Unit

    override suspend fun saveScan(scan: ScanRecord) {
        val saved = scan.copy(isSavedToHistory = true)
        _scans.update { list ->
            if (list.any { it.id == saved.id }) {
                list.map { if (it.id == saved.id) saved else it }
            } else {
                listOf(saved) + list
            }
        }
    }

    override suspend fun toggleObjectBookmark(objectId: String) {
        _scans.update { list ->
            list.map { scan ->
                scan.copy(
                    objects = scan.objects.map { obj ->
                        if (obj.id == objectId) obj.copy(isBookmarked = !obj.isBookmarked) else obj
                    }
                )
            }
        }
    }

    override suspend fun clearAllHistory() {
        _scans.value = emptyList()
    }

    override suspend fun restoreSampleScans() {
        _scans.value = sampleRepository.initialScans()
    }
}

class RoomScanHistoryRepository(
    context: Context,
    private val dao: ScanHistoryDao,
    private val prefs: PreferencesRepository,
    private val sampleRepository: SampleScanRepository
) : ScanHistoryRepository {

    private val appContext = context.applicationContext
    private val seedMutex = Mutex()

    override val allScans: Flow<List<ScanRecord>> = dao.observeAllScans().map { entities ->
        entities.map { ScanObjectCodec.toDomain(it, appContext) }
    }

    override suspend fun seedIfNeeded() {
        seedMutex.withLock {
            if (!prefs.isRoomHistorySeeded() && dao.getAllScansOnce().isEmpty()) {
                val baseTime = System.currentTimeMillis()
                val samples = sampleRepository.initialScans()
                val entities = samples.mapIndexed { index, scan ->
                    ScanObjectCodec.toEntity(
                        scan = scan,
                        createdAtMillis = baseTime - (index * 60_000L),
                        context = appContext
                    )
                }
                dao.upsertScans(entities)
                prefs.markRoomHistorySeeded(true)
            }
        }
    }

    override suspend fun saveScan(scan: ScanRecord) {
        val durableScan = persistScanImageIfNeeded(scan.copy(isSavedToHistory = true))
        val existingTimestamp = dao.getScanById(durableScan.id)?.createdAtMillis
        val timestamp = existingTimestamp ?: System.currentTimeMillis()
        dao.upsertScan(
            ScanObjectCodec.toEntity(
                scan = durableScan,
                createdAtMillis = timestamp,
                context = appContext
            )
        )
    }

    override suspend fun toggleObjectBookmark(objectId: String) {
        val entities = dao.getAllScansOnce()
        entities.forEach { entity ->
            val domain = ScanObjectCodec.toDomain(entity, appContext)
            if (domain.objects.any { it.id == objectId }) {
                val updatedDomain = domain.copy(
                    objects = domain.objects.map { obj ->
                        if (obj.id == objectId) obj.copy(isBookmarked = !obj.isBookmarked) else obj
                    }
                )
                dao.upsertScan(
                    ScanObjectCodec.toEntity(
                        scan = updatedDomain,
                        createdAtMillis = entity.createdAtMillis,
                        context = appContext
                    )
                )
            }
        }
    }

    override suspend fun clearAllHistory() {
        prefs.markRoomHistorySeeded(true)
        dao.clearAll()
        withContext(Dispatchers.IO) {
            val imagesDir = File(appContext.filesDir, "scan_images")
            if (imagesDir.exists()) {
                imagesDir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    override suspend fun restoreSampleScans() {
        val baseTime = System.currentTimeMillis()
        val entities = sampleRepository.initialScans().mapIndexed { index, scan ->
            ScanObjectCodec.toEntity(
                scan = scan,
                createdAtMillis = baseTime - (index * 60_000L),
                context = appContext
            )
        }
        dao.clearAll()
        dao.upsertScans(entities)
        prefs.markRoomHistorySeeded(true)
    }

    private suspend fun persistScanImageIfNeeded(scan: ScanRecord): ScanRecord {
        val uriSource = scan.imageSource as? ImageSource.UriString ?: return scan
        val imagesDir = File(appContext.filesDir, "scan_images")
        val targetFile = File(imagesDir, "${scan.id}.jpg")
        val targetUriString = Uri.fromFile(targetFile).toString()

        if (uriSource.uri == targetUriString || uriSource.uri.contains("/scan_images/")) {
            return scan
        }

        val copiedUri = withContext(Dispatchers.IO) {
            runCatching {
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }
                val parsed = Uri.parse(uriSource.uri)
                val inputStream = if (parsed.scheme == "file" && parsed.path != null) {
                    val candidate = File(parsed.path!!).canonicalFile
                    val allowedRoots = listOf(appContext.filesDir.canonicalPath, appContext.cacheDir.canonicalPath)
                    val isInsideAllowedDir = allowedRoots.any { root ->
                        candidate.path.startsWith(root + File.separator)
                    }
                    if (isInsideAllowedDir) candidate.inputStream() else null
                } else {
                    appContext.contentResolver.openInputStream(parsed)
                }
                inputStream?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                    Uri.fromFile(targetFile).toString()
                }
            }.getOrNull()
        } ?: return scan

        val durableSource = ImageSource.UriString(copiedUri)
        return scan.copy(
            imageSource = durableSource,
            objects = scan.objects.map { obj ->
                if (obj.imageSource is ImageSource.UriString) {
                    obj.copy(imageSource = durableSource)
                } else {
                    obj
                }
            }
        )
    }
}
