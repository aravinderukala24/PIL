package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ai.MemoryAssistantService
import com.example.data.cloud.CloudBackupRepository
import com.example.data.cloud.configureAppCheck
import com.example.data.local.FolioDatabase
import com.example.data.local.FolioPreferences
import com.example.data.repository.DiaryRepository
import com.example.media.AmbientAudioEngine
import com.example.media.VoiceNoteManager
import com.example.model.DarkModePreference
import com.example.model.Diary
import com.example.ui.FolioViewModel
import com.example.ui.screens.AiMemoryAssistantSheet
import com.example.ui.screens.BookshelfScreen
import com.example.ui.screens.CalendarAndTimelineScreen
import com.example.ui.screens.HomeDeskScreen
import com.example.ui.screens.InsideBookScreen
import com.example.ui.screens.MemoryReplayDialog
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TimeCapsuleDialog
import com.example.ui.theme.FolioTheme
import com.google.firebase.firestore.FirebaseFirestore
import java.time.LocalDate

const val ROUTE_HOME_DESK = "home_desk"
const val ROUTE_INSIDE_BOOK = "inside_book"
const val ROUTE_BOOKSHELF = "bookshelf"
const val ROUTE_CALENDAR_TIMELINE = "calendar_timeline"
const val ROUTE_SETTINGS = "settings"

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before rendering UI or creating ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: FolioViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val db = FolioDatabase.getInstance(app)
                        val repo = DiaryRepository(app, db.diaryDao())
                        val prefs = FolioPreferences(app)
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        val cloudRepo = CloudBackupRepository(firestore)
                        FolioViewModel(
                            appContext = app,
                            repository = repo,
                            preferences = prefs,
                            cloudBackupRepository = cloudRepo,
                            memoryAssistantService = MemoryAssistantService(),
                            voiceNoteManager = VoiceNoteManager(app),
                            ambientAudioEngine = AmbientAudioEngine()
                        )
                    }
                }
            )
            FolioAppRoot(viewModel = viewModel)
        }
    }
}

@Composable
private fun FolioAppRoot(viewModel: FolioViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val diaries by viewModel.diaries.collectAsStateWithLifecycle()
    val activeDiary by viewModel.activeDiary.collectAsStateWithLifecycle()
    val entriesForActiveDiary by viewModel.entriesForActiveDiary.collectAsStateWithLifecycle()
    val allEntries by viewModel.allEntries.collectAsStateWithLifecycle()
    val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val currentEntry by viewModel.currentEntry.collectAsStateWithLifecycle()
    val thisDayPastEntries by viewModel.thisDayPastEntries.collectAsStateWithLifecycle()
    val isAppUnlocked by viewModel.isAppUnlocked.collectAsStateWithLifecycle()
    val unlockedDiaryIds by viewModel.unlockedDiaryIds.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val playingAmbient by viewModel.playingAmbient.collectAsStateWithLifecycle()
    val aiDailyState by viewModel.aiDailyState.collectAsStateWithLifecycle()
    val aiMonthlyState by viewModel.aiMonthlyState.collectAsStateWithLifecycle()
    val cloudUiState by viewModel.cloudUiState.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val isDark = when (settings.darkMode) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    FolioTheme(darkTheme = isDark) {
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(statusMessage) {
            val msg = statusMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearStatusMessage()
            }
        }

        if (settings.hasAppLock && !isAppUnlocked) {
            PinLockScreen(
                title = "Folio is Locked",
                subtitle = "Enter your 4-digit PIN to open your diaries",
                allowBiometric = settings.biometricLockEnabled,
                onVerifyPin = { pin -> viewModel.unlockAppWithPin(pin) },
                onBiometricSuccess = { viewModel.unlockAppViaBiometric() }
            )
            return@FolioTheme
        }

        var diaryPendingUnlock by remember { mutableStateOf<Pair<Diary, () -> Unit>?>(null) }
        var showTimeCapsuleDialog by remember { mutableStateOf(false) }
        var showMemoryReplayDialog by remember { mutableStateOf(false) }
        var showAiSheet by remember { mutableStateOf(false) }
        var flatOverride by remember(settings.flatReadingMode) { mutableStateOf(settings.flatReadingMode) }

        val navController = rememberNavController()

        val openBookSafely: (Diary?) -> Unit = { targetDiary ->
            if (targetDiary != null && targetDiary.hasPinLock && !unlockedDiaryIds.contains(targetDiary.id)) {
                diaryPendingUnlock = targetDiary to {
                    viewModel.selectDate(LocalDate.now().toString())
                    navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
                }
            } else {
                viewModel.selectDate(LocalDate.now().toString())
                navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
            }
        }

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME_DESK
                ) {
                    composable(ROUTE_HOME_DESK) {
                        val todayKey = remember { LocalDate.now().toString() }
                        val todayEntry = entriesForActiveDiary.firstOrNull { it.dateKey == todayKey }
                        val count = entriesForActiveDiary.count { it.hasMeaningfulContent }
                        HomeDeskScreen(
                            diary = activeDiary,
                            todayEntry = todayEntry,
                            entryCount = count,
                            thisDayCount = thisDayPastEntries.size,
                            onOpenBook = { openBookSafely(activeDiary) },
                            onOpenCalendar = {
                                navController.navigate(ROUTE_CALENDAR_TIMELINE) { launchSingleTop = true }
                            },
                            onOpenBookshelf = {
                                navController.navigate(ROUTE_BOOKSHELF) { launchSingleTop = true }
                            },
                            onOpenSettings = {
                                navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                            },
                            onMemoryFlip = {
                                val targetDiary = activeDiary
                                if (targetDiary != null && targetDiary.hasPinLock && !unlockedDiaryIds.contains(targetDiary.id)) {
                                    diaryPendingUnlock = targetDiary to {
                                        if (viewModel.flipToRandomMemory()) {
                                            navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
                                        }
                                    }
                                } else if (viewModel.flipToRandomMemory()) {
                                    navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
                                }
                            }
                        )
                    }

                    composable(ROUTE_INSIDE_BOOK) {
                        val diary = activeDiary
                        val entry = currentEntry
                        if (diary != null && entry != null) {
                            InsideBookScreen(
                                diary = diary,
                                entry = entry,
                                thisDayPastEntries = thisDayPastEntries,
                                flatReadingMode = flatOverride,
                                voiceState = voiceState,
                                playingAmbient = playingAmbient,
                                onToggleFlatReadingMode = { flatOverride = !flatOverride },
                                onCloseBook = {
                                    viewModel.stopAllAudio()
                                    navController.popBackStack()
                                },
                                onOpenCalendar = {
                                    navController.navigate(ROUTE_CALENDAR_TIMELINE) { launchSingleTop = true }
                                },
                                onStepDate = { delta -> viewModel.stepDate(delta) },
                                onJumpToDate = { key -> viewModel.selectDate(key) },
                                onSaveEntry = { title, body, font, size, bookmarked, stickers ->
                                    viewModel.saveEntryContent(
                                        title = title,
                                        bodyText = body,
                                        fontStyle = font,
                                        fontSizeSp = size,
                                        bookmarked = bookmarked,
                                        stickers = stickers
                                    )
                                },
                                onSelectMood = { mood ->
                                    if (mood == null) {
                                        viewModel.saveEntryContent(clearMood = true)
                                    } else {
                                        viewModel.saveEntryContent(mood = mood)
                                    }
                                },
                                onAddPhotos = { uris -> viewModel.addPickedPhotos(uris) },
                                onPrepareCameraUri = { viewModel.prepareCameraUri() },
                                onCameraPhotoResult = { ok -> viewModel.onCameraPhotoCaptured(ok) },
                                onRemovePhoto = { path -> viewModel.removePhoto(path) },
                                onStartRecording = { viewModel.startVoiceRecording() },
                                onStopRecording = { viewModel.stopVoiceRecording() },
                                onToggleVoicePlay = { note -> viewModel.toggleVoicePlayback(note) },
                                onDeleteVoiceNote = { note -> viewModel.deleteVoiceNote(note) },
                                onSaveDoodle = { strokes ->
                                    viewModel.saveEntryContent(doodleStrokes = strokes)
                                },
                                onToggleAmbient = { track -> viewModel.toggleAmbient(track) },
                                onOpenTimeCapsule = { showTimeCapsuleDialog = true },
                                onOpenReplay = { showMemoryReplayDialog = true },
                                onOpenAiAssistant = { showAiSheet = true },
                                onShowMessage = { msg -> viewModel.showMessage(msg) }
                            )
                        }
                    }

                    composable(ROUTE_BOOKSHELF) {
                        BookshelfScreen(
                            diaries = diaries,
                            activeDiaryId = activeDiary?.id,
                            allEntries = allEntries,
                            onBack = { navController.popBackStack() },
                            onSelectDiary = { chosen ->
                                if (chosen.hasPinLock && !unlockedDiaryIds.contains(chosen.id)) {
                                    diaryPendingUnlock = chosen to {
                                        viewModel.selectDiary(chosen.id)
                                        navController.popBackStack()
                                    }
                                } else {
                                    viewModel.selectDiary(chosen.id)
                                    navController.popBackStack()
                                }
                            },
                            onCreateDiary = { title, sub, cover, paper, pin ->
                                viewModel.createDiary(title, sub, cover, paper, pin)
                            },
                            onUpdateDiary = { diary, title, sub, cover, paper, newPin, removePin ->
                                viewModel.updateDiary(diary, title, sub, cover, paper, newPin, removePin)
                            },
                            onDeleteDiary = { id -> viewModel.deleteDiary(id) }
                        )
                    }

                    composable(ROUTE_CALENDAR_TIMELINE) {
                        CalendarAndTimelineScreen(
                            entries = entriesForActiveDiary,
                            selectedDateKey = selectedDateKey,
                            onBack = { navController.popBackStack() },
                            onSelectDateAndOpenBook = { dateKey ->
                                val target = activeDiary
                                if (target != null && target.hasPinLock && !unlockedDiaryIds.contains(target.id)) {
                                    diaryPendingUnlock = target to {
                                        viewModel.selectDate(dateKey)
                                        navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
                                    }
                                } else {
                                    viewModel.selectDate(dateKey)
                                    navController.navigate(ROUTE_INSIDE_BOOK) { launchSingleTop = true }
                                }
                            }
                        )
                    }

                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            activeDiary = activeDiary,
                            cloudUiState = cloudUiState,
                            onBack = { navController.popBackStack() },
                            onSetDarkMode = { viewModel.setDarkMode(it) },
                            onSetFlatReadingDefault = { viewModel.setFlatReadingMode(it) },
                            onSetAppPin = { viewModel.setAppPin(it) },
                            onSetBiometric = { viewModel.setBiometricEnabled(it) },
                            onSetAiOptIn = { viewModel.setAiAssistantOptIn(it) },
                            onSetReminder = { enabled, h, m -> viewModel.setReminder(enabled, h, m) },
                            onExportPdfToUri = { uri -> viewModel.exportActiveDiaryToUri(uri) },
                            onExportAndSharePdf = { cb -> viewModel.exportAndShareActiveDiary(cb) },
                            onBackupToCloud = { pass -> viewModel.backupToCloud(pass) },
                            onRestoreFromCloud = { pass -> viewModel.restoreFromCloud(pass) },
                            onResetCloudMessage = { viewModel.resetCloudMessage() },
                            onShowMessage = { msg -> viewModel.showMessage(msg) }
                        )
                    }
                }

                // Per-diary PIN Lock overlay
                diaryPendingUnlock?.let { (lockedDiary, onSuccess) ->
                    PinLockScreen(
                        title = "Unlock \"${lockedDiary.title}\"",
                        subtitle = "This diary has a separate 4-digit PIN lock",
                        allowBiometric = false,
                        showCancel = true,
                        onCancel = { diaryPendingUnlock = null },
                        onVerifyPin = { pin ->
                            val ok = viewModel.unlockDiaryWithPin(lockedDiary, pin)
                            if (ok) {
                                diaryPendingUnlock = null
                                onSuccess()
                            }
                            ok
                        },
                        onBiometricSuccess = {}
                    )
                }

                // Signature Feature Dialogs
                val entrySnapshot = currentEntry
                if (showTimeCapsuleDialog && entrySnapshot != null) {
                    TimeCapsuleDialog(
                        entry = entrySnapshot,
                        onDismiss = { showTimeCapsuleDialog = false },
                        onSeal = { unlockDate ->
                            viewModel.saveEntryContent(capsuleLocked = true, capsuleUnlockDate = unlockDate)
                            viewModel.showMessage("Time Capsule sealed until $unlockDate")
                        },
                        onUnsealEarly = {
                            viewModel.saveEntryContent(capsuleLocked = false)
                            viewModel.showMessage("Time Capsule unsealed")
                        }
                    )
                }

                if (showMemoryReplayDialog && entrySnapshot != null) {
                    MemoryReplayDialog(
                        entry = entrySnapshot,
                        voiceState = voiceState,
                        onToggleVoicePlay = { note -> viewModel.toggleVoicePlayback(note) },
                        onStopVoice = { viewModel.stopAllAudio() },
                        onDismiss = { showMemoryReplayDialog = false }
                    )
                }

                if (showAiSheet && entrySnapshot != null) {
                    AiMemoryAssistantSheet(
                        aiOptIn = settings.aiAssistantOptIn,
                        entry = entrySnapshot,
                        dailyState = aiDailyState,
                        monthlyState = aiMonthlyState,
                        onToggleOptIn = { viewModel.setAiAssistantOptIn(it) },
                        onGenerateDailySummary = { viewModel.generateDailySummary() },
                        onGenerateMonthlyRecap = { ym -> viewModel.generateMonthlyRecap(ym) },
                        onDismiss = { showAiSheet = false }
                    )
                }
            }
        }
    }
}
