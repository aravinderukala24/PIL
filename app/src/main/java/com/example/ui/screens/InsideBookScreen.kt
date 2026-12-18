package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.media.VoicePlayerState
import com.example.model.AmbientTrack
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.EntryFontStyle
import com.example.model.MoodCatalog
import com.example.model.StickerItem
import com.example.model.VoiceNoteItem
import com.example.ui.components.DoodlePreviewCanvas
import com.example.ui.components.DoodleStudioDialog
import com.example.ui.components.PageFlip3DContainer
import com.example.ui.components.StickerOverlayLayer
import com.example.ui.components.StickerPickerSheet
import com.example.ui.components.paperSurface
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.DeepEspresso
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.MutedUmber
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.TerracottaWax
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsideBookScreen(
    diary: Diary,
    entry: DiaryEntry,
    thisDayPastEntries: List<DiaryEntry>,
    flatReadingMode: Boolean,
    voiceState: VoicePlayerState,
    playingAmbient: AmbientTrack,
    onToggleFlatReadingMode: () -> Unit,
    onCloseBook: () -> Unit,
    onOpenCalendar: () -> Unit,
    onStepDate: (Long) -> Unit,
    onJumpToDate: (String) -> Unit,
    onSaveEntry: (
        title: String?,
        bodyText: String?,
        fontStyle: EntryFontStyle?,
        fontSizeSp: Int?,
        bookmarked: Boolean?,
        stickers: List<StickerItem>?
    ) -> Unit,
    onSelectMood: (com.example.model.MoodOption?) -> Unit,
    onAddPhotos: (List<android.net.Uri>) -> Unit,
    onPrepareCameraUri: suspend () -> android.net.Uri,
    onCameraPhotoResult: (Boolean) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onToggleVoicePlay: (VoiceNoteItem) -> Unit,
    onDeleteVoiceNote: (VoiceNoteItem) -> Unit,
    onSaveDoodle: (List<com.example.model.DoodleStroke>) -> Unit,
    onToggleAmbient: (AmbientTrack) -> Unit,
    onOpenTimeCapsule: () -> Unit,
    onOpenReplay: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler { onCloseBook() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Local draft states synced cleanly when switching dates or diaries
    var titleDraft by remember(entry.id, entry.updatedAtMillis) { mutableStateOf(entry.title) }
    var bodyDraft by remember(entry.id, entry.updatedAtMillis) { mutableStateOf(entry.bodyText) }

    LaunchedEffect(entry.id) {
        titleDraft = entry.title
        bodyDraft = entry.bodyText
    }

    var flipDirection by remember { mutableIntStateOf(0) }
    var showDoodleDialog by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showAmbientSheet by remember { mutableStateOf(false) }
    var enlargedPhotoPath by remember { mutableStateOf<String?>(null) }

    // Android Photo Picker (zero storage permission)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) onAddPhotos(uris)
    }

    // Camera capture launcher
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        onCameraPhotoResult(success)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val uri = onPrepareCameraUri()
                takePictureLauncher.launch(uri)
            }
        } else {
            onShowMessage("Camera permission is needed to take a photo for this page.")
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onShowMessage("Microphone permission is needed to record voice notes.")
        }
    }

    val todayKey = remember { LocalDate.now().toString() }
    val isToday = entry.dateKey == todayKey
    val prettyDate = remember(entry.dateKey) {
        runCatching {
            LocalDate.parse(entry.dateKey).format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy"))
        }.getOrDefault(entry.dateKey)
    }

    val isSealedCapsule = remember(entry.capsuleLocked, entry.capsuleUnlockDate) {
        if (!entry.capsuleLocked) false
        else {
            val unlock = entry.capsuleUnlockDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            unlock == null || LocalDate.now().isBefore(unlock)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        // Top Book Chrome
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCloseBook,
                    modifier = Modifier.testTag("close_book_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close Book"
                    )
                }
                Surface(
                    onClick = onOpenCalendar,
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("page_date_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = prettyDate,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSaveEntry(null, null, null, null, !entry.bookmarked, null) },
                    modifier = Modifier.testTag("bookmark_button")
                ) {
                    Icon(
                        imageVector = if (entry.bookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark page",
                        tint = if (entry.bookmarked) TerracottaWax else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onOpenTimeCapsule,
                    modifier = Modifier.testTag("time_capsule_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Time Capsule",
                        tint = if (isSealedCapsule) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (entry.photoPaths.isNotEmpty() || entry.voiceNotes.isNotEmpty()) {
                    IconButton(
                        onClick = onOpenReplay,
                        modifier = Modifier.testTag("memory_replay_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Slideshow,
                            contentDescription = "Memory Replay"
                        )
                    }
                }
                IconButton(
                    onClick = onOpenAiAssistant,
                    modifier = Modifier.testTag("ai_assistant_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "AI Memory Assistant",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(
                    onClick = onToggleFlatReadingMode,
                    modifier = Modifier.testTag("flat_mode_toggle")
                ) {
                    Icon(
                        imageVector = if (flatReadingMode) Icons.AutoMirrored.Filled.MenuBook else Icons.Default.ViewAgenda,
                        contentDescription = if (flatReadingMode) "Switch to 3D Book View" else "Switch to Flat Reading Mode"
                    )
                }
            }
        }

        // Main Book Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = if (flatReadingMode) 8.dp else 12.dp)
        ) {
            if (isSealedCapsule) {
                SealedCapsulePage(
                    unlockDate = entry.capsuleUnlockDate ?: "future date",
                    onOpenOptions = onOpenTimeCapsule
                )
            } else {
                val pageContent: @Composable (Boolean) -> Unit = { isTwoPageSpread ->
                    if (isTwoPageSpread) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // Left Book Page: Date, Mood, This Day, Photos, Voice, Ambient
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .paperSurface(diary.paperStyle, showSpineShadow = true, isLeftPage = true)
                            ) {
                                LeftMemoriesPage(
                                    entry = entry,
                                    thisDayPastEntries = thisDayPastEntries,
                                    voiceState = voiceState,
                                    playingAmbient = playingAmbient,
                                    onSelectMood = onSelectMood,
                                    onJumpToDate = onJumpToDate,
                                    onEnlargePhoto = { enlargedPhotoPath = it },
                                    onRemovePhoto = onRemovePhoto,
                                    onToggleVoicePlay = onToggleVoicePlay,
                                    onDeleteVoiceNote = onDeleteVoiceNote,
                                    onOpenAmbientSheet = { showAmbientSheet = true }
                                )
                                StickerOverlayLayer(
                                    stickers = entry.stickers,
                                    editable = true,
                                    onUpdateSticker = { updated ->
                                        val list = entry.stickers.map { if (it.id == updated.id) updated else it }
                                        onSaveEntry(null, null, null, null, null, list)
                                    },
                                    onRemoveSticker = { id ->
                                        val list = entry.stickers.filterNot { it.id == id }
                                        onSaveEntry(null, null, null, null, null, list)
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Center Spine Crease
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(diary.coverStyle.spineColor.copy(alpha = 0.35f))
                            )

                            // Right Book Page: Heading, Writing Area, Doodle Preview
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .paperSurface(diary.paperStyle, showSpineShadow = true, isLeftPage = false)
                            ) {
                                RightWritingPage(
                                    entry = entry,
                                    titleDraft = titleDraft,
                                    bodyDraft = bodyDraft,
                                    onTitleChange = {
                                        titleDraft = it
                                        onSaveEntry(it, null, null, null, null, null)
                                    },
                                    onBodyChange = {
                                        bodyDraft = it
                                        onSaveEntry(null, it, null, null, null, null)
                                    },
                                    onOpenDoodle = { showDoodleDialog = true }
                                )
                            }
                        }
                    } else {
                        // Single-column tactile page (Phone portrait / Flat Reading Mode)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .paperSurface(diary.paperStyle, showSpineShadow = !flatReadingMode, isLeftPage = false)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 16.dp)
                            ) {
                                CompactPageHeaderAndMood(
                                    entry = entry,
                                    onSelectMood = onSelectMood
                                )

                                if (thisDayPastEntries.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    ThisDayRecallCard(
                                        entries = thisDayPastEntries,
                                        onJumpToDate = onJumpToDate
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                EntryTitleAndBodyEditor(
                                    entry = entry,
                                    titleDraft = titleDraft,
                                    bodyDraft = bodyDraft,
                                    onTitleChange = {
                                        titleDraft = it
                                        onSaveEntry(it, null, null, null, null, null)
                                    },
                                    onBodyChange = {
                                        bodyDraft = it
                                        onSaveEntry(null, it, null, null, null, null)
                                    }
                                )

                                if (entry.doodleStrokes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Surface(
                                        onClick = { showDoodleDialog = true },
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                                    ) {
                                        DoodlePreviewCanvas(
                                            strokes = entry.doodleStrokes,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                if (entry.photoPaths.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    PhotoStrip(
                                        photoPaths = entry.photoPaths,
                                        onEnlarge = { enlargedPhotoPath = it },
                                        onRemove = onRemovePhoto
                                    )
                                }

                                if (entry.voiceNotes.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    VoiceNotesList(
                                        notes = entry.voiceNotes,
                                        voiceState = voiceState,
                                        onTogglePlay = onToggleVoicePlay,
                                        onDelete = onDeleteVoiceNote
                                    )
                                }

                                if (playingAmbient != AmbientTrack.NONE) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    AmbientStatusPill(
                                        track = playingAmbient,
                                        onClick = { showAmbientSheet = true }
                                    )
                                }

                                if (!entry.aiSummary.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    AiSummaryInlineCard(summary = entry.aiSummary)
                                }

                                Spacer(modifier = Modifier.height(32.dp))
                            }

                            StickerOverlayLayer(
                                stickers = entry.stickers,
                                editable = true,
                                onUpdateSticker = { updated ->
                                    val list = entry.stickers.map { if (it.id == updated.id) updated else it }
                                    onSaveEntry(null, null, null, null, null, list)
                                },
                                onRemoveSticker = { id ->
                                    val list = entry.stickers.filterNot { it.id == id }
                                    onSaveEntry(null, null, null, null, null, list)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWideSpread = maxWidth >= 680.dp && !flatReadingMode
                    if (flatReadingMode) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            pageContent(false)
                        }
                    } else {
                        PageFlip3DContainer(
                            pageKey = entry.dateKey,
                            flipDirection = flipDirection,
                            coverStyle = diary.coverStyle,
                            onSwipePrevious = {
                                flipDirection = -1
                                onStepDate(-1L)
                            },
                            onSwipeNext = {
                                if (!isToday) {
                                    flipDirection = 1
                                    onStepDate(1L)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            pageContent(isWideSpread)
                        }
                    }
                }
            }
        }

        // Live Voice Recording Banner
        if (voiceState.isRecording) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val secs = (voiceState.recordingDurationMs / 1000L).toInt()
                        Text(
                            text = "Recording %02d:%02d".format(secs / 60, secs % 60),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    Button(
                        onClick = onStopRecording,
                        modifier = Modifier.testTag("stop_recording_button")
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Note")
                    }
                }
            }
        }

        // Bottom Navigation & Page Tools Bar
        Surface(
            tonalElevation = 3.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        flipDirection = -1
                        onStepDate(-1L)
                    },
                    modifier = Modifier.testTag("prev_page_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day")
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("add_gallery_photo_button")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = "Add Photo from Gallery")
                    }
                    IconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                scope.launch {
                                    val uri = onPrepareCameraUri()
                                    takePictureLauncher.launch(uri)
                                }
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.testTag("take_camera_photo_button")
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Take Photo")
                    }
                    IconButton(
                        onClick = {
                            if (voiceState.isRecording) {
                                onStopRecording()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onStartRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.testTag("record_voice_button")
                    ) {
                        Icon(
                            imageVector = if (voiceState.isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (voiceState.isRecording) "Stop Recording" else "Record Voice Note",
                            tint = if (voiceState.isRecording) TerracottaWax else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showDoodleDialog = true },
                        modifier = Modifier.testTag("open_doodle_button")
                    ) {
                        Icon(Icons.Default.Draw, contentDescription = "Draw Doodle")
                    }
                    IconButton(
                        onClick = { showStickerSheet = true },
                        modifier = Modifier.testTag("open_stickers_button")
                    ) {
                        Icon(Icons.Default.EmojiEmotions, contentDescription = "Add Sticker")
                    }
                    IconButton(
                        onClick = { showAmbientSheet = true },
                        modifier = Modifier.testTag("open_ambient_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "Ambient Soundscape",
                            tint = if (playingAmbient != AmbientTrack.NONE) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { showFontSheet = true },
                        modifier = Modifier.testTag("open_font_button")
                    ) {
                        Icon(Icons.Default.FormatSize, contentDescription = "Typography Options")
                    }
                }

                IconButton(
                    onClick = {
                        if (!isToday) {
                            flipDirection = 1
                            onStepDate(1L)
                        }
                    },
                    enabled = !isToday,
                    modifier = Modifier.testTag("next_page_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day")
                }
            }
        }
    }

    if (showDoodleDialog) {
        DoodleStudioDialog(
            initialStrokes = entry.doodleStrokes,
            paperStyle = diary.paperStyle,
            onDismiss = { showDoodleDialog = false },
            onSave = { updatedStrokes ->
                onSaveDoodle(updatedStrokes)
                showDoodleDialog = false
            }
        )
    }

    if (showStickerSheet) {
        StickerPickerSheet(
            onDismiss = { showStickerSheet = false },
            onPickSticker = { emoji ->
                val newItem = StickerItem(
                    id = "st_${UUID.randomUUID().toString().take(6)}",
                    emoji = emoji,
                    xNorm = 0.72f,
                    yNorm = 0.22f,
                    scale = 1f
                )
                onSaveEntry(null, null, null, null, null, entry.stickers + newItem)
            }
        )
    }

    if (showFontSheet) {
        ModalBottomSheet(onDismissRequest = { showFontSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Page Typography", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntryFontStyle.entries.forEach { style ->
                        FilterChip(
                            selected = entry.fontStyle == style,
                            onClick = { onSaveEntry(null, null, style, null, null, null) },
                            label = { Text(style.displayName) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("Text Size: ${entry.fontSizeSp}sp", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = entry.fontSizeSp.toFloat(),
                    onValueChange = { onSaveEntry(null, null, null, it.toInt(), null, null) },
                    valueRange = 14f..24f
                )
            }
        }
    }

    if (showAmbientSheet) {
        ModalBottomSheet(onDismissRequest = { showAmbientSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text("Memory Soundscape", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Attach a gentle ambient atmosphere to this page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))
                AmbientTrack.entries.forEach { track ->
                    val isPlaying = playingAmbient == track && track != AmbientTrack.NONE
                    Surface(
                        onClick = { onToggleAmbient(track) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${track.emoji}  ${track.displayName}", style = MaterialTheme.typography.titleSmall)
                            if (isPlaying) {
                                Text("Playing", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }

    enlargedPhotoPath?.let { path ->
        Dialog(
            onDismissRequest = { enlargedPhotoPath = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { enlargedPhotoPath = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = File(path),
                    contentDescription = "Enlarged memory photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )
                IconButton(
                    onClick = { enlargedPhotoPath = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close photo", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CompactPageHeaderAndMood(
    entry: DiaryEntry,
    onSelectMood: (com.example.model.MoodOption?) -> Unit
) {
    val fullDate = remember(entry.dateKey) {
        runCatching {
            LocalDate.parse(entry.dateKey).format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
        }.getOrDefault(entry.dateKey)
    }
    Text(
        text = fullDate,
        style = MaterialTheme.typography.headlineMedium,
        color = DeepEspresso
    )
    Spacer(modifier = Modifier.height(10.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MoodCatalog.all.forEach { mood ->
            val selected = entry.moodLabel == mood.label
            FilterChip(
                selected = selected,
                onClick = { onSelectMood(if (selected) null else mood) },
                label = { Text("${mood.emoji} ${mood.label}") }
            )
        }
    }
}

@Composable
private fun EntryTitleAndBodyEditor(
    entry: DiaryEntry,
    titleDraft: String,
    bodyDraft: String,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit
) {
    val bodyFamily = when (entry.fontStyle) {
        EntryFontStyle.SERIF -> LoraFontFamily
        EntryFontStyle.HANDWRITING -> CaveatFontFamily
        EntryFontStyle.SANS -> PlusJakartaSansFontFamily
    }

    BasicTextField(
        value = titleDraft,
        onValueChange = onTitleChange,
        textStyle = TextStyle(
            fontFamily = PlayfairDisplayFontFamily,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = DeepEspresso
        ),
        cursorBrush = SolidColor(TerracottaWax),
        decorationBox = { inner ->
            if (titleDraft.isEmpty()) {
                Text(
                    text = "Title for today's page...",
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 22.sp,
                        color = MutedUmber.copy(alpha = 0.55f)
                    )
                )
            }
            inner()
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("entry_title_input")
    )

    Spacer(modifier = Modifier.height(10.dp))
    HorizontalDivider(color = MutedUmber.copy(alpha = 0.2f))
    Spacer(modifier = Modifier.height(12.dp))

    BasicTextField(
        value = bodyDraft,
        onValueChange = onBodyChange,
        textStyle = TextStyle(
            fontFamily = bodyFamily,
            fontSize = entry.fontSizeSp.sp,
            lineHeight = (entry.fontSizeSp + 10).sp,
            color = DeepEspresso
        ),
        cursorBrush = SolidColor(TerracottaWax),
        decorationBox = { inner ->
            if (bodyDraft.isEmpty()) {
                Text(
                    text = "Dear diary,\nBegin writing today's memory, or attach photos, voice notes, and doodles below...",
                    style = TextStyle(
                        fontFamily = bodyFamily,
                        fontSize = entry.fontSizeSp.sp,
                        lineHeight = (entry.fontSizeSp + 10).sp,
                        color = MutedUmber.copy(alpha = 0.55f)
                    )
                )
            }
            inner()
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 210.dp)
            .testTag("entry_body_input")
    )
}

@Composable
private fun LeftMemoriesPage(
    entry: DiaryEntry,
    thisDayPastEntries: List<DiaryEntry>,
    voiceState: VoicePlayerState,
    playingAmbient: AmbientTrack,
    onSelectMood: (com.example.model.MoodOption?) -> Unit,
    onJumpToDate: (String) -> Unit,
    onEnlargePhoto: (String) -> Unit,
    onRemovePhoto: (String) -> Unit,
    onToggleVoicePlay: (VoiceNoteItem) -> Unit,
    onDeleteVoiceNote: (VoiceNoteItem) -> Unit,
    onOpenAmbientSheet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        CompactPageHeaderAndMood(entry = entry, onSelectMood = onSelectMood)

        if (thisDayPastEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            ThisDayRecallCard(entries = thisDayPastEntries, onJumpToDate = onJumpToDate)
        }

        if (entry.photoPaths.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            PhotoStrip(
                photoPaths = entry.photoPaths,
                onEnlarge = onEnlargePhoto,
                onRemove = onRemovePhoto
            )
        }

        if (entry.voiceNotes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            VoiceNotesList(
                notes = entry.voiceNotes,
                voiceState = voiceState,
                onTogglePlay = onToggleVoicePlay,
                onDelete = onDeleteVoiceNote
            )
        }

        if (playingAmbient != AmbientTrack.NONE) {
            Spacer(modifier = Modifier.height(12.dp))
            AmbientStatusPill(track = playingAmbient, onClick = onOpenAmbientSheet)
        }

        if (!entry.aiSummary.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            AiSummaryInlineCard(summary = entry.aiSummary)
        }
    }
}

@Composable
private fun RightWritingPage(
    entry: DiaryEntry,
    titleDraft: String,
    bodyDraft: String,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onOpenDoodle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EntryTitleAndBodyEditor(
            entry = entry,
            titleDraft = titleDraft,
            bodyDraft = bodyDraft,
            onTitleChange = onTitleChange,
            onBodyChange = onBodyChange
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedButton(onClick = onOpenDoodle) {
            Icon(Icons.Default.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(if (entry.doodleStrokes.isEmpty()) "Add Page Doodle" else "Edit Doodle (${entry.doodleStrokes.size} strokes)")
        }
        if (entry.doodleStrokes.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .border(1.dp, MutedUmber.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenDoodle)
            ) {
                DoodlePreviewCanvas(strokes = entry.doodleStrokes, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun PhotoStrip(
    photoPaths: List<String>,
    onEnlarge: (String) -> Unit,
    onRemove: (String) -> Unit
) {
    Text(
        text = "Photos (${photoPaths.size})",
        style = MaterialTheme.typography.titleSmall,
        color = DeepEspresso
    )
    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(photoPaths) { path ->
            // Polaroid style photo frame
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .width(134.dp)
                    .clickable { onEnlarge(path) }
            ) {
                Column(modifier = Modifier.padding(7.dp)) {
                    Box {
                        AsyncImage(
                            model = File(path),
                            contentDescription = "Attached diary photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                        IconButton(
                            onClick = { onRemove(path) },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap to enlarge",
                        fontSize = 10.sp,
                        color = MutedUmber,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceNotesList(
    notes: List<VoiceNoteItem>,
    voiceState: VoicePlayerState,
    onTogglePlay: (VoiceNoteItem) -> Unit,
    onDelete: (VoiceNoteItem) -> Unit
) {
    Text(
        text = "Voice Notes",
        style = MaterialTheme.typography.titleSmall,
        color = DeepEspresso
    )
    Spacer(modifier = Modifier.height(6.dp))
    notes.forEach { note ->
        val isActive = voiceState.activeNoteId == note.id
        val isPlaying = isActive && voiceState.isPlaying
        val secs = (note.durationMs / 1000L).toInt().coerceAtLeast(1)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFEFE5D5),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onTogglePlay(note) }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                                tint = TerracottaWax
                            )
                        }
                        Column {
                            Text(note.label, style = MaterialTheme.typography.titleSmall, color = DeepEspresso)
                            Text(
                                text = "%d:%02d".format(secs / 60, secs % 60),
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedUmber
                            )
                        }
                    }
                    IconButton(onClick = { onDelete(note) }) {
                        Icon(
                            Icons.Default.DeleteOutline,
                            contentDescription = "Delete voice note",
                            tint = MutedUmber
                        )
                    }
                }
                if (isActive) {
                    LinearProgressIndicator(
                        progress = { voiceState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        color = TerracottaWax
                    )
                }
            }
        }
    }
}

@Composable
private fun ThisDayRecallCard(
    entries: List<DiaryEntry>,
    onJumpToDate: (String) -> Unit
) {
    val first = entries.first()
    Card(
        onClick = { onJumpToDate(first.dateKey) },
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E6CE)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.History, contentDescription = null, tint = TerracottaWax)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "This Day in My Life (${first.dateKey.take(4)})",
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepEspresso
                )
                Text(
                    text = first.title.ifBlank { first.bodyText }.ifBlank { "Tap to revisit this memory" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedUmber,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AmbientStatusPill(track: AmbientTrack, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text("${track.emoji} ${track.displayName} playing") },
        leadingIcon = { Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
    )
}

@Composable
private fun AiSummaryInlineCard(summary: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE4D4)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = TerracottaWax,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("AI Reflection", style = MaterialTheme.typography.labelLarge, color = DeepEspresso)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                color = DeepEspresso
            )
        }
    }
}

@Composable
private fun SealedCapsulePage(
    unlockDate: String,
    onOpenOptions: () -> Unit
) {
    val daysRemaining = remember(unlockDate) {
        runCatching {
            ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(unlockDate)).coerceAtLeast(0L)
        }.getOrDefault(0L)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_time_capsule_seal),
                contentDescription = "Wax-sealed time capsule",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .width(240.dp)
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "Time Capsule Sealed",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "This letter to your future self unlocks on $unlockDate ($daysRemaining days remaining).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            OutlinedButton(onClick = onOpenOptions) {
                Text("Manage Time Capsule")
            }
        }
    }
}
