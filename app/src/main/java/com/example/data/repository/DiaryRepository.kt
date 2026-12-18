package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.DiaryDao
import com.example.data.local.DiaryEntity
import com.example.data.local.DiaryEntryEntity
import com.example.model.AmbientTrack
import com.example.model.CoverStyle
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.EntryFontStyle
import com.example.model.PaperStyle
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class DiaryRepository(
    private val context: Context,
    private val diaryDao: DiaryDao
) {
    private val appContext = context.applicationContext

    fun observeDiaries(): Flow<List<Diary>> =
        diaryDao.observeDiaries().map { list -> list.map { it.toDomain() } }

    fun observeEntriesForDiary(diaryId: String): Flow<List<DiaryEntry>> =
        diaryDao.observeEntriesForDiary(diaryId).map { list -> list.map { it.toDomain() } }

    fun observeAllEntries(): Flow<List<DiaryEntry>> =
        diaryDao.observeAllEntries().map { list -> list.map { it.toDomain() } }

    fun observeThisDayInPastYears(todayKey: String): Flow<List<DiaryEntry>> {
        val monthDaySuffix = if (todayKey.length >= 10) "%${todayKey.substring(4)}" else "%-01-01"
        return diaryDao.observeThisDayInPastYears(monthDaySuffix, todayKey)
            .map { list -> list.map { it.toDomain() } }
    }

    suspend fun ensureDefaultDiaryAndTodayPage(): Diary {
        val existing = diaryDao.getAllDiariesSync()
        val active = if (existing.isEmpty()) {
            val now = System.currentTimeMillis()
            val starter = Diary(
                id = "diary_daily",
                title = "Daily Journal",
                subtitle = "Quiet pages for everyday life",
                coverStyle = CoverStyle.CLASSIC_MAHOGANY,
                paperStyle = PaperStyle.CREAM_RULED,
                hasPinLock = false,
                pinHash = "",
                sortOrder = 0,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            diaryDao.upsertDiary(DiaryEntity.fromDomain(starter))
            starter
        } else {
            existing.first().toDomain()
        }
        ensureEntryForDate(active.id, LocalDate.now().toString())
        return active
    }

    suspend fun getOrCreateEntryForDate(diaryId: String, dateKey: String): DiaryEntry {
        return ensureEntryForDate(diaryId, dateKey)
    }

    private suspend fun ensureEntryForDate(diaryId: String, dateKey: String): DiaryEntry {
        val existing = diaryDao.getEntryByDate(diaryId, dateKey)
        if (existing != null) return existing.toDomain()
        val now = System.currentTimeMillis()
        val entry = DiaryEntry(
            id = "${diaryId}_${dateKey}",
            diaryId = diaryId,
            dateKey = dateKey,
            title = "",
            bodyText = "",
            moodEmoji = "",
            moodLabel = "",
            fontStyle = EntryFontStyle.SERIF,
            fontSizeSp = 17,
            bookmarked = false,
            capsuleLocked = false,
            capsuleUnlockDate = null,
            photoPaths = emptyList(),
            voiceNotes = emptyList(),
            doodleStrokes = emptyList(),
            stickers = emptyList(),
            ambientTrack = AmbientTrack.NONE,
            aiSummary = null,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        diaryDao.upsertEntry(DiaryEntryEntity.fromDomain(entry))
        return entry
    }

    suspend fun saveEntry(entry: DiaryEntry) {
        val updated = entry.copy(updatedAtMillis = System.currentTimeMillis())
        diaryDao.upsertEntry(DiaryEntryEntity.fromDomain(updated))
    }

    suspend fun createDiary(
        title: String,
        subtitle: String,
        coverStyle: CoverStyle,
        paperStyle: PaperStyle,
        pinHash: String = ""
    ): Diary {
        val existingCount = diaryDao.getAllDiariesSync().size
        val now = System.currentTimeMillis()
        val diary = Diary(
            id = "diary_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = title.trim().ifBlank { "Untitled Diary" }.take(80),
            subtitle = subtitle.trim().take(140),
            coverStyle = coverStyle,
            paperStyle = paperStyle,
            hasPinLock = pinHash.isNotBlank(),
            pinHash = pinHash,
            sortOrder = existingCount,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        diaryDao.upsertDiary(DiaryEntity.fromDomain(diary))
        ensureEntryForDate(diary.id, LocalDate.now().toString())
        return diary
    }

    suspend fun updateDiary(diary: Diary) {
        diaryDao.upsertDiary(DiaryEntity.fromDomain(diary.copy(updatedAtMillis = System.currentTimeMillis())))
    }

    suspend fun deleteDiary(diaryId: String) {
        diaryDao.deleteDiaryById(diaryId)
        ensureDefaultDiaryAndTodayPage()
    }

    suspend fun copyPickedImageToInternalStorage(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val photosDir = File(appContext.filesDir, "photos").apply { mkdirs() }
            val dest = File(photosDir, "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
        }.getOrNull()
    }

    suspend fun createCameraTempFile(): Pair<File, Uri> = withContext(Dispatchers.IO) {
        val cacheDir = File(appContext.cacheDir, "camera").apply { mkdirs() }
        val file = File(cacheDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        file to uri
    }

    suspend fun persistCameraPhoto(tempFile: File): String? = withContext(Dispatchers.IO) {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        val photosDir = File(appContext.filesDir, "photos").apply { mkdirs() }
        val dest = File(photosDir, "photo_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        tempFile.copyTo(dest, overwrite = true)
        tempFile.delete()
        dest.absolutePath
    }

    fun createVoiceNoteFile(): File {
        val dir = File(appContext.filesDir, "voice_notes").apply { mkdirs() }
        return File(dir, "vn_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a")
    }

    suspend fun getAllDiariesSync(): List<Diary> = diaryDao.getAllDiariesSync().map { it.toDomain() }

    suspend fun getAllEntriesSync(): List<DiaryEntry> = diaryDao.getAllEntriesSync().map { it.toDomain() }

    suspend fun mergeCloudRestore(diaries: List<Diary>, entries: List<DiaryEntry>) {
        diaries.forEach { cloudDiary ->
            val local = diaryDao.getDiaryById(cloudDiary.id)
            if (local == null || cloudDiary.updatedAtMillis > local.updatedAtMillis) {
                diaryDao.upsertDiary(DiaryEntity.fromDomain(cloudDiary))
            }
        }
        entries.forEach { cloudEntry ->
            val local = diaryDao.getEntryById(cloudEntry.id)
            if (local == null) {
                diaryDao.upsertEntry(DiaryEntryEntity.fromDomain(cloudEntry))
            } else {
                // Preserve local media references while updating text/metadata if cloud copy is newer
                val merged = if (cloudEntry.updatedAtMillis > local.updatedAtMillis) {
                    cloudEntry.copy(
                        photoPaths = local.toDomain().photoPaths,
                        voiceNotes = local.toDomain().voiceNotes
                    )
                } else {
                    local.toDomain()
                }
                diaryDao.upsertEntry(DiaryEntryEntity.fromDomain(merged))
            }
        }
    }
}
