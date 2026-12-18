package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MemoryAssistantService
import com.example.ai.MonthlyRecapResult
import com.example.data.cloud.CloudBackupRepository
import com.example.data.local.FolioPreferences
import com.example.data.local.FolioSettings
import com.example.data.repository.DiaryRepository
import com.example.export.DiaryPdfExporter
import com.example.media.AmbientAudioEngine
import com.example.media.VoiceNoteManager
import com.example.media.VoicePlayerState
import com.example.model.AmbientTrack
import com.example.model.CoverStyle
import com.example.model.DarkModePreference
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.DoodleStroke
import com.example.model.EntryFontStyle
import com.example.model.MoodOption
import com.example.model.PaperStyle
import com.example.model.StickerItem
import com.example.model.VoiceNoteItem
import com.example.notifications.DailyReminderScheduler
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "FolioViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface MonthlyRecapUiState {
    data object Idle : MonthlyRecapUiState
    data object Loading : MonthlyRecapUiState
    data class Success(val result: MonthlyRecapResult) : MonthlyRecapUiState
    data class Error(val message: String) : MonthlyRecapUiState
}

sealed interface CloudUiState {
    data object Idle : CloudUiState
    data class Working(val label: String) : CloudUiState
    data class Message(val text: String) : CloudUiState
    data class Error(val message: String) : CloudUiState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class FolioViewModel(
    private val appContext: Context,
    private val repository: DiaryRepository,
    private val preferences: FolioPreferences,
    private val cloudBackupRepository: CloudBackupRepository,
    private val memoryAssistantService: MemoryAssistantService,
    private val voiceNoteManager: VoiceNoteManager,
    private val ambientAudioEngine: AmbientAudioEngine
) : ViewModel() {

    val settings: StateFlow<FolioSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), FolioSettings())

    val diaries: StateFlow<List<Diary>> = repository.observeDiaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeDiary: StateFlow<Diary?> = combine(diaries, settings) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeDiaryId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val entriesForActiveDiary: StateFlow<List<DiaryEntry>> = activeDiary
        .flatMapLatest { diary ->
            if (diary == null) flowOf(emptyList()) else repository.observeEntriesForDiary(diary.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allEntries: StateFlow<List<DiaryEntry>> = repository.observeAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedDateKey = MutableStateFlow(LocalDate.now().toString())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    val thisDayPastEntries: StateFlow<List<DiaryEntry>> = _selectedDateKey
        .flatMapLatest { key -> repository.observeThisDayInPastYears(key) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val currentEntry: StateFlow<DiaryEntry?> = combine(
        activeDiary,
        _selectedDateKey,
        entriesForActiveDiary
    ) { diary, dateKey, entries ->
        if (diary == null) return@combine null
        entries.firstOrNull { it.dateKey == dateKey }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _isAppUnlocked = MutableStateFlow(false)
    val isAppUnlocked: StateFlow<Boolean> = _isAppUnlocked.asStateFlow()

    private val _unlockedDiaryIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockedDiaryIds: StateFlow<Set<String>> = _unlockedDiaryIds.asStateFlow()

    val voiceState: StateFlow<VoicePlayerState> = voiceNoteManager.state
    val playingAmbient: StateFlow<AmbientTrack> = ambientAudioEngine.playingTrack

    private val _aiDailyState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiDailyState: StateFlow<AiUiState> = _aiDailyState.asStateFlow()

    private val _aiMonthlyState = MutableStateFlow<MonthlyRecapUiState>(MonthlyRecapUiState.Idle)
    val aiMonthlyState: StateFlow<MonthlyRecapUiState> = _aiMonthlyState.asStateFlow()

    private val _cloudUiState = MutableStateFlow<CloudUiState>(CloudUiState.Idle)
    val cloudUiState: StateFlow<CloudUiState> = _cloudUiState.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private var pendingCameraFile: File? = null

    init {
        viewModelScope.launch {
            val initialSettings = preferences.settingsFlow.first()
            _isAppUnlocked.value = !initialSettings.hasAppLock
            val starter = repository.ensureDefaultDiaryAndTodayPage()
            if (initialSettings.activeDiaryId.isBlank()) {
                preferences.setActiveDiaryId(starter.id)
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _aiDailyState.value = AiUiState.Idle
        viewModelScope.launch {
            val diary = activeDiary.value ?: repository.ensureDefaultDiaryAndTodayPage()
            val entry = repository.getOrCreateEntryForDate(diary.id, dateKey)
            // Auto-unseal Time Capsule if target unlock date has arrived
            if (entry.capsuleLocked && !entry.capsuleUnlockDate.isNullOrBlank()) {
                val unlockDate = runCatching { LocalDate.parse(entry.capsuleUnlockDate) }.getOrNull()
                if (unlockDate != null && !LocalDate.now().isBefore(unlockDate)) {
                    repository.saveEntry(entry.copy(capsuleLocked = false))
                    _statusMessage.value = "A Time Capsule from ${entry.dateKey} has unlocked!"
                }
            }
        }
    }

    fun stepDate(deltaDays: Long) {
        val current = runCatching { LocalDate.parse(_selectedDateKey.value) }.getOrDefault(LocalDate.now())
        val next = current.plusDays(deltaDays)
        if (!next.isAfter(LocalDate.now())) {
            selectDate(next.toString())
        }
    }

    fun flipToRandomMemory(): Boolean {
        val candidates = entriesForActiveDiary.value
            .filter { it.hasMeaningfulContent && it.dateKey != _selectedDateKey.value && !it.capsuleLocked }
        if (candidates.isEmpty()) {
            _statusMessage.value = "Write across a few days first to unlock Memory Flip!"
            return false
        }
        val chosen = candidates.random()
        selectDate(chosen.dateKey)
        return true
    }

    fun selectDiary(diaryId: String) {
        viewModelScope.launch {
            preferences.setActiveDiaryId(diaryId)
            repository.getOrCreateEntryForDate(diaryId, _selectedDateKey.value)
        }
    }

    fun isDiaryUnlocked(diary: Diary): Boolean {
        return !diary.hasPinLock || _unlockedDiaryIds.value.contains(diary.id)
    }

    fun unlockDiaryWithPin(diary: Diary, pin: String): Boolean {
        val matches = FolioPreferences.hashPin(pin) == diary.pinHash
        if (matches) {
            _unlockedDiaryIds.value = _unlockedDiaryIds.value + diary.id
        }
        return matches
    }

    fun unlockAppWithPin(pin: String): Boolean {
        val expected = settings.value.appPinHash
        if (expected.isBlank() || FolioPreferences.hashPin(pin) == expected) {
            _isAppUnlocked.value = true
            return true
        }
        return false
    }

    fun unlockAppViaBiometric() {
        _isAppUnlocked.value = true
    }

    fun lockAppNow() {
        if (settings.value.hasAppLock) {
            _isAppUnlocked.value = false
        }
    }

    fun saveEntryContent(
        title: String? = null,
        bodyText: String? = null,
        mood: MoodOption? = null,
        clearMood: Boolean = false,
        fontStyle: EntryFontStyle? = null,
        fontSizeSp: Int? = null,
        bookmarked: Boolean? = null,
        doodleStrokes: List<DoodleStroke>? = null,
        stickers: List<StickerItem>? = null,
        ambientTrack: AmbientTrack? = null,
        capsuleLocked: Boolean? = null,
        capsuleUnlockDate: String? = null
    ) {
        viewModelScope.launch {
            val diary = activeDiary.value ?: repository.ensureDefaultDiaryAndTodayPage()
            val base = currentEntry.value ?: repository.getOrCreateEntryForDate(diary.id, _selectedDateKey.value)
            val updated = base.copy(
                title = title ?: base.title,
                bodyText = bodyText ?: base.bodyText,
                moodEmoji = if (clearMood) "" else mood?.emoji ?: base.moodEmoji,
                moodLabel = if (clearMood) "" else mood?.label ?: base.moodLabel,
                fontStyle = fontStyle ?: base.fontStyle,
                fontSizeSp = (fontSizeSp ?: base.fontSizeSp).coerceIn(12, 32),
                bookmarked = bookmarked ?: base.bookmarked,
                doodleStrokes = doodleStrokes ?: base.doodleStrokes,
                stickers = stickers ?: base.stickers,
                ambientTrack = ambientTrack ?: base.ambientTrack,
                capsuleLocked = capsuleLocked ?: base.capsuleLocked,
                capsuleUnlockDate = if (capsuleLocked == false) null else capsuleUnlockDate ?: base.capsuleUnlockDate
            )
            repository.saveEntry(updated)
        }
    }

    fun addPickedPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val diary = activeDiary.value ?: repository.ensureDefaultDiaryAndTodayPage()
            val base = currentEntry.value ?: repository.getOrCreateEntryForDate(diary.id, _selectedDateKey.value)
            val copied = uris.mapNotNull { repository.copyPickedImageToInternalStorage(it) }
            if (copied.isNotEmpty()) {
                repository.saveEntry(base.copy(photoPaths = base.photoPaths + copied))
            }
        }
    }

    suspend fun prepareCameraUri(): Uri {
        val (file, uri) = repository.createCameraTempFile()
        pendingCameraFile = file
        return uri
    }

    fun onCameraPhotoCaptured(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) return
        viewModelScope.launch {
            val savedPath = repository.persistCameraPhoto(file) ?: return@launch
            val diary = activeDiary.value ?: repository.ensureDefaultDiaryAndTodayPage()
            val base = currentEntry.value ?: repository.getOrCreateEntryForDate(diary.id, _selectedDateKey.value)
            repository.saveEntry(base.copy(photoPaths = base.photoPaths + savedPath))
        }
    }

    fun removePhoto(path: String) {
        viewModelScope.launch {
            val base = currentEntry.value ?: return@launch
            repository.saveEntry(base.copy(photoPaths = base.photoPaths.filterNot { it == path }))
            runCatching { File(path).delete() }
        }
    }

    fun startVoiceRecording() {
        val file = repository.createVoiceNoteFile()
        val started = voiceNoteManager.startRecording(file, viewModelScope)
        if (!started) {
            _statusMessage.value = "Could not start microphone recording."
        }
    }

    fun stopVoiceRecording() {
        val result = voiceNoteManager.stopRecording() ?: return
        val (file, durationMs) = result
        viewModelScope.launch {
            val diary = activeDiary.value ?: repository.ensureDefaultDiaryAndTodayPage()
            val base = currentEntry.value ?: repository.getOrCreateEntryForDate(diary.id, _selectedDateKey.value)
            val count = base.voiceNotes.size + 1
            val item = VoiceNoteItem(
                id = "vn_${UUID.randomUUID().toString().take(8)}",
                filePath = file.absolutePath,
                durationMs = durationMs,
                label = "Voice Note #$count",
                createdAtMillis = System.currentTimeMillis()
            )
            repository.saveEntry(base.copy(voiceNotes = base.voiceNotes + item))
        }
    }

    fun toggleVoicePlayback(note: VoiceNoteItem) {
        voiceNoteManager.togglePlayback(note.id, note.filePath, viewModelScope)
    }

    fun deleteVoiceNote(note: VoiceNoteItem) {
        if (voiceState.value.activeNoteId == note.id) {
            voiceNoteManager.stopPlayback()
        }
        viewModelScope.launch {
            val base = currentEntry.value ?: return@launch
            repository.saveEntry(base.copy(voiceNotes = base.voiceNotes.filterNot { it.id == note.id }))
            runCatching { File(note.filePath).delete() }
        }
    }

    fun toggleAmbient(track: AmbientTrack) {
        ambientAudioEngine.toggle(track, viewModelScope)
        saveEntryContent(ambientTrack = if (playingAmbient.value == track) AmbientTrack.NONE else track)
    }

    fun stopAllAudio() {
        voiceNoteManager.stopPlayback()
        ambientAudioEngine.stop()
    }

    fun createDiary(
        title: String,
        subtitle: String,
        coverStyle: CoverStyle,
        paperStyle: PaperStyle,
        pin: String?
    ) {
        viewModelScope.launch {
            val hash = if (!pin.isNullOrBlank()) FolioPreferences.hashPin(pin) else ""
            val created = repository.createDiary(title, subtitle, coverStyle, paperStyle, hash)
            preferences.setActiveDiaryId(created.id)
            if (created.hasPinLock) {
                _unlockedDiaryIds.value = _unlockedDiaryIds.value + created.id
            }
            _statusMessage.value = "Created \"${created.title}\""
        }
    }

    fun updateDiary(
        diary: Diary,
        title: String,
        subtitle: String,
        coverStyle: CoverStyle,
        paperStyle: PaperStyle,
        newPin: String?,
        removePin: Boolean
    ) {
        viewModelScope.launch {
            val updatedPinHash = when {
                removePin -> ""
                !newPin.isNullOrBlank() -> FolioPreferences.hashPin(newPin)
                else -> diary.pinHash
            }
            val updated = diary.copy(
                title = title.trim().ifBlank { diary.title }.take(80),
                subtitle = subtitle.trim().take(140),
                coverStyle = coverStyle,
                paperStyle = paperStyle,
                hasPinLock = updatedPinHash.isNotBlank(),
                pinHash = updatedPinHash
            )
            repository.updateDiary(updated)
            _statusMessage.value = "Updated \"${updated.title}\""
        }
    }

    fun deleteDiary(diaryId: String) {
        viewModelScope.launch {
            repository.deleteDiary(diaryId)
            val fallback = repository.getAllDiariesSync().firstOrNull()
            if (fallback != null) {
                preferences.setActiveDiaryId(fallback.id)
            }
        }
    }

    fun setDarkMode(mode: DarkModePreference) {
        viewModelScope.launch { preferences.setDarkMode(mode) }
    }

    fun setFlatReadingMode(enabled: Boolean) {
        viewModelScope.launch { preferences.setFlatReadingMode(enabled) }
    }

    fun setAppPin(pin: String?) {
        viewModelScope.launch {
            preferences.setAppPin(pin)
            if (pin.isNullOrBlank()) _isAppUnlocked.value = true
            _statusMessage.value = if (pin.isNullOrBlank()) "App PIN removed" else "App PIN saved"
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBiometricEnabled(enabled) }
    }

    fun setAiAssistantOptIn(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAiAssistantOptIn(enabled)
            if (!enabled) {
                _aiDailyState.value = AiUiState.Idle
                _aiMonthlyState.value = MonthlyRecapUiState.Idle
            }
        }
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferences.setReminder(enabled, hour, minute)
            if (enabled) {
                DailyReminderScheduler.schedule(appContext, hour, minute)
                _statusMessage.value = "Daily reminder scheduled for %02d:%02d".format(hour, minute)
            } else {
                DailyReminderScheduler.cancel(appContext)
                _statusMessage.value = "Daily reminder turned off"
            }
        }
    }

    fun generateDailySummary() {
        if (!settings.value.aiAssistantOptIn) {
            _aiDailyState.value = AiUiState.Error("Enable AI Memory Assistant in Settings first.")
            return
        }
        val entry = currentEntry.value
        if (entry == null || entry.bodyText.isBlank()) {
            _aiDailyState.value = AiUiState.Error("Write a few words on this page first to summarize.")
            return
        }
        if (entry.capsuleLocked) {
            _aiDailyState.value = AiUiState.Error("This page is sealed as a Time Capsule.")
            return
        }

        viewModelScope.launch {
            _aiDailyState.value = AiUiState.Loading
            try {
                var finalText = ""
                memoryAssistantService.streamDailySummary(entry).collect { partial ->
                    finalText = partial
                    _aiDailyState.value = AiUiState.Streaming(partial)
                }
                if (finalText.isNotBlank()) {
                    _aiDailyState.value = AiUiState.Success(finalText)
                    repository.saveEntry(entry.copy(aiSummary = finalText))
                } else {
                    _aiDailyState.value = AiUiState.Error("AI returned an empty summary.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily summary timed out", e)
                _aiDailyState.value = AiUiState.Error("AI summary timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily summary failed", e)
                _aiDailyState.value = AiUiState.Error(e.localizedMessage ?: "Failed to generate summary.")
            }
        }
    }

    fun generateMonthlyRecap(yearMonth: YearMonth) {
        if (!settings.value.aiAssistantOptIn) {
            _aiMonthlyState.value = MonthlyRecapUiState.Error("Enable AI Memory Assistant in Settings first.")
            return
        }
        val prefix = yearMonth.toString()
        val monthEntries = entriesForActiveDiary.value.filter {
            it.dateKey.startsWith(prefix) && it.hasMeaningfulContent && !it.capsuleLocked
        }
        if (monthEntries.isEmpty()) {
            _aiMonthlyState.value = MonthlyRecapUiState.Error("No unsealed entries found for $prefix.")
            return
        }

        viewModelScope.launch {
            _aiMonthlyState.value = MonthlyRecapUiState.Loading
            try {
                val recap = memoryAssistantService.generateMonthlyRecap(prefix, monthEntries)
                _aiMonthlyState.value = MonthlyRecapUiState.Success(recap)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Monthly recap timed out", e)
                _aiMonthlyState.value = MonthlyRecapUiState.Error("Monthly recap timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Monthly recap failed", e)
                _aiMonthlyState.value = MonthlyRecapUiState.Error(e.localizedMessage ?: "Failed to generate recap.")
            }
        }
    }

    fun backupToCloud(passphrase: String? = null) {
        viewModelScope.launch {
            _cloudUiState.value = CloudUiState.Working("Backing up diaries to your private cloud...")
            val allDiaries = repository.getAllDiariesSync()
            val allStoredEntries = repository.getAllEntriesSync()
            val result = cloudBackupRepository.backupAll(allDiaries, allStoredEntries, passphrase)
            result.fold(
                onSuccess = { summary ->
                    preferences.setLastCloudBackupMillis(System.currentTimeMillis())
                    _cloudUiState.value = CloudUiState.Message(
                        "Backed up ${summary.diariesCount} diaries and ${summary.entriesCount} pages."
                    )
                },
                onFailure = { error ->
                    _cloudUiState.value = CloudUiState.Error(
                        error.localizedMessage ?: "Cloud backup failed."
                    )
                }
            )
        }
    }

    fun restoreFromCloud(passphrase: String? = null) {
        viewModelScope.launch {
            _cloudUiState.value = CloudUiState.Working("Restoring diaries from your private cloud...")
            val result = cloudBackupRepository.restoreAll(passphrase)
            result.fold(
                onSuccess = { (cloudDiaries, cloudEntries) ->
                    repository.mergeCloudRestore(cloudDiaries, cloudEntries)
                    _cloudUiState.value = CloudUiState.Message(
                        "Restored ${cloudDiaries.size} diaries and ${cloudEntries.size} pages."
                    )
                },
                onFailure = { error ->
                    _cloudUiState.value = CloudUiState.Error(
                        error.localizedMessage ?: "Cloud restore failed."
                    )
                }
            )
        }
    }

    fun resetCloudMessage() {
        _cloudUiState.value = CloudUiState.Idle
    }

    fun exportActiveDiaryToUri(uri: Uri) {
        val diary = activeDiary.value ?: return
        viewModelScope.launch {
            val entries = entriesForActiveDiary.value
            val result = DiaryPdfExporter.exportDiaryToUri(appContext, diary, entries, uri)
            result.fold(
                onSuccess = { count ->
                    _statusMessage.value = "Exported $count pages to PDF."
                },
                onFailure = { error ->
                    _statusMessage.value = error.localizedMessage ?: "PDF export failed."
                }
            )
        }
    }

    fun exportAndShareActiveDiary(onFileReady: (File) -> Unit) {
        val diary = activeDiary.value ?: return
        viewModelScope.launch {
            val entries = entriesForActiveDiary.value
            val result = DiaryPdfExporter.exportDiaryToShareFile(appContext, diary, entries)
            result.fold(
                onSuccess = { file -> onFileReady(file) },
                onFailure = { error ->
                    _statusMessage.value = error.localizedMessage ?: "PDF export failed."
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceNoteManager.release()
        ambientAudioEngine.stop()
    }
}
