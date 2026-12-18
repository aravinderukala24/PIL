package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CoverStyle
import com.example.model.Diary
import com.example.model.DiaryEntry
import com.example.model.PaperStyle
import com.example.ui.components.MiniBookSpineCard

private val DIARY_PRESETS = listOf(
    "Personal" to "Private daily thoughts",
    "Travel Memories" to "Journeys & postcards",
    "College Life" to "Campus chapters & milestones",
    "Gratitude" to "Small joys each day"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookshelfScreen(
    diaries: List<Diary>,
    activeDiaryId: String?,
    allEntries: List<DiaryEntry>,
    onBack: () -> Unit,
    onSelectDiary: (Diary) -> Unit,
    onCreateDiary: (title: String, subtitle: String, cover: CoverStyle, paper: PaperStyle, pin: String?) -> Unit,
    onUpdateDiary: (diary: Diary, title: String, subtitle: String, cover: CoverStyle, paper: PaperStyle, newPin: String?, removePin: Boolean) -> Unit,
    onDeleteDiary: (String) -> Unit
) {
    BackHandler { onBack() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingDiary by remember { mutableStateOf<Diary?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Bookshelf", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("new_diary_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create New Diary")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            // Illustrated Bookshelf Header Banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                Box {
                    Image(
                        painter = painterResource(id = R.drawable.img_bookshelf_header),
                        contentDescription = "Sunlit bookshelf illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "${diaries.size} ${if (diaries.size == 1) "volume" else "volumes"} on your shelf",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 160.dp),
                contentPadding = PaddingValues(bottom = 88.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(diaries, key = { it.id }) { diary ->
                    val count = allEntries.count { it.diaryId == diary.id && it.hasMeaningfulContent }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MiniBookSpineCard(
                            diary = diary,
                            entryCount = count,
                            isActive = diary.id == activeDiaryId,
                            onClick = { onSelectDiary(diary) }
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            IconButton(onClick = { editingDiary = diary }) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Customize ${diary.title}",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (diaries.size > 1) {
                                IconButton(onClick = { onDeleteDiary(diary.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete ${diary.title}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        DiaryEditorDialog(
            initialDiary = null,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, subtitle, cover, paper, pin, _ ->
                onCreateDiary(title, subtitle, cover, paper, pin)
                showCreateDialog = false
            }
        )
    }

    editingDiary?.let { target ->
        DiaryEditorDialog(
            initialDiary = target,
            onDismiss = { editingDiary = null },
            onConfirm = { title, subtitle, cover, paper, pin, removePin ->
                onUpdateDiary(target, title, subtitle, cover, paper, pin, removePin)
                editingDiary = null
            }
        )
    }
}

@Composable
private fun DiaryEditorDialog(
    initialDiary: Diary?,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        subtitle: String,
        cover: CoverStyle,
        paper: PaperStyle,
        pin: String?,
        removePin: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf(initialDiary?.title ?: "") }
    var subtitle by remember { mutableStateOf(initialDiary?.subtitle ?: "") }
    var coverStyle by remember { mutableStateOf(initialDiary?.coverStyle ?: CoverStyle.SAGE_LINEN) }
    var paperStyle by remember { mutableStateOf(initialDiary?.paperStyle ?: PaperStyle.CREAM_RULED) }
    var pinInput by remember { mutableStateOf("") }
    var removePin by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initialDiary == null) "New Diary Volume" else "Customize Diary")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialDiary == null) {
                    Text("Quick Presets", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DIARY_PRESETS.forEach { (presetTitle, presetSub) ->
                            FilterChip(
                                selected = title == presetTitle,
                                onClick = {
                                    title = presetTitle
                                    subtitle = presetSub
                                },
                                label = { Text(presetTitle) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Diary Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(140) },
                    label = { Text("Subtitle (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Cover Material", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CoverStyle.entries.forEach { style ->
                        val selected = coverStyle == style
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { coverStyle = style }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(style.coverColor)
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                            )
                            Text(
                                text = style.displayName.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Text("Paper Texture", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaperStyle.entries.forEach { style ->
                        FilterChip(
                            selected = paperStyle == style,
                            onClick = { paperStyle = style },
                            label = { Text(style.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        pinInput = digits
                        if (digits.isNotEmpty()) removePin = false
                    },
                    label = {
                        Text(
                            if (initialDiary?.hasPinLock == true) "New 4-Digit Diary PIN (optional)"
                            else "Separate 4-Digit PIN (optional)"
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initialDiary?.hasPinLock == true) {
                    OutlinedButton(onClick = {
                        removePin = !removePin
                        if (removePin) pinInput = ""
                    }) {
                        Text(if (removePin) "PIN will be removed" else "Remove Diary PIN Lock")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validPin = pinInput.takeIf { it.length == 4 }
                    onConfirm(title, subtitle, coverStyle, paperStyle, validPin, removePin)
                },
                enabled = title.isNotBlank()
            ) {
                Text(if (initialDiary == null) "Create Book" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
