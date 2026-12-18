package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DiaryEntry
import com.example.model.MoodCatalog
import com.example.ui.theme.TerracottaWax
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarAndTimelineScreen(
    entries: List<DiaryEntry>,
    selectedDateKey: String,
    onBack: () -> Unit,
    onSelectDateAndOpenBook: (String) -> Unit
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableIntStateOf(0) }
    var displayedMonth by remember {
        mutableStateOf(
            runCatching { YearMonth.from(LocalDate.parse(selectedDateKey)) }
                .getOrDefault(YearMonth.now())
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var selectedMoodFilter by remember { mutableStateOf<String?>(null) }
    var bookmarksOnly by remember { mutableStateOf(false) }

    val entryMap = remember(entries) { entries.associateBy { it.dateKey } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Calendar & Memories", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Calendar") }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Timeline & Search") }
                )
            }

            if (activeTab == 0) {
                CalendarMonthView(
                    displayedMonth = displayedMonth,
                    selectedDateKey = selectedDateKey,
                    entryMap = entryMap,
                    onPrevMonth = { displayedMonth = displayedMonth.minusMonths(1) },
                    onNextMonth = { displayedMonth = displayedMonth.plusMonths(1) },
                    onTapDate = { dateKey -> onSelectDateAndOpenBook(dateKey) }
                )
            } else {
                TimelineAndSearchView(
                    entries = entries,
                    searchQuery = searchQuery,
                    selectedMoodFilter = selectedMoodFilter,
                    bookmarksOnly = bookmarksOnly,
                    onSearchChange = { searchQuery = it },
                    onMoodFilterChange = { selectedMoodFilter = it },
                    onBookmarksToggle = { bookmarksOnly = !bookmarksOnly },
                    onSelectEntry = { onSelectDateAndOpenBook(it.dateKey) }
                )
            }
        }
    }
}

@Composable
private fun CalendarMonthView(
    displayedMonth: YearMonth,
    selectedDateKey: String,
    entryMap: Map<String, DiaryEntry>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onTapDate: (String) -> Unit
) {
    val today = remember { LocalDate.now() }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val firstDayOfMonth = displayedMonth.atDay(1)
    val startOffset = (firstDayOfMonth.dayOfWeek.value % 7) // Sunday = 0
    val daysInMonth = displayedMonth.lengthOfMonth()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
                text = displayedMonth.format(monthFormatter),
                style = MaterialTheme.typography.titleLarge
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val totalCells = startOffset + daysInMonth
        val rows = (totalCells + 6) / 7
        for (row in 0 until rows) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (col in 0..6) {
                    val cellIdx = row * 7 + col
                    val dayNum = cellIdx - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val date = displayedMonth.atDay(dayNum)
                        val key = date.toString()
                        val entry = entryMap[key]
                        val hasContent = entry?.hasMeaningfulContent == true
                        val isFuture = date.isAfter(today)
                        val isSelected = key == selectedDateKey
                        val isToday = date == today

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.95f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        hasContent -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    }
                                )
                                .then(
                                    if (isToday) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                    else Modifier
                                )
                                .clickable(enabled = !isFuture) { onTapDate(key) }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayNum.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isFuture) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                when {
                                    entry?.capsuleLocked == true -> Icon(
                                        Icons.Default.Lock,
                                        contentDescription = "Sealed capsule",
                                        modifier = Modifier.size(11.dp),
                                        tint = TerracottaWax
                                    )
                                    !entry?.moodEmoji.isNullOrBlank() -> Text(
                                        text = entry?.moodEmoji ?: "",
                                        fontSize = 11.sp
                                    )
                                    hasContent -> Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Tap any date up to today to open or backfill that day's page.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimelineAndSearchView(
    entries: List<DiaryEntry>,
    searchQuery: String,
    selectedMoodFilter: String?,
    bookmarksOnly: Boolean,
    onSearchChange: (String) -> Unit,
    onMoodFilterChange: (String?) -> Unit,
    onBookmarksToggle: () -> Unit,
    onSelectEntry: (DiaryEntry) -> Unit
) {
    val filtered = remember(entries, searchQuery, selectedMoodFilter, bookmarksOnly) {
        entries
            .filter { it.hasMeaningfulContent }
            .filter { entry ->
                if (bookmarksOnly && !entry.bookmarked) return@filter false
                if (selectedMoodFilter != null && entry.moodLabel != selectedMoodFilter) return@filter false
                if (searchQuery.isNotBlank()) {
                    val q = searchQuery.trim().lowercase()
                    val matchText = entry.title.lowercase().contains(q) ||
                        entry.bodyText.lowercase().contains(q) ||
                        entry.dateKey.contains(q) ||
                        entry.moodLabel.lowercase().contains(q)
                    if (!matchText) return@filter false
                }
                true
            }
            .sortedByDescending { it.dateKey }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search keywords, dates (2026-12), or mood...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("timeline_search_input")
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = bookmarksOnly,
                onClick = onBookmarksToggle,
                label = { Text("Bookmarked") },
                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            MoodCatalog.all.forEach { mood ->
                val selected = selectedMoodFilter == mood.label
                FilterChip(
                    selected = selected,
                    onClick = { onMoodFilterChange(if (selected) null else mood.label) },
                    label = { Text("${mood.emoji} ${mood.label}") }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No matching pages found yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Card(
                        onClick = { onSelectEntry(entry) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.dateKey,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (entry.moodEmoji.isNotBlank()) {
                                        Text("${entry.moodEmoji} ${entry.moodLabel}", style = MaterialTheme.typography.labelMedium)
                                    }
                                    if (entry.bookmarked) {
                                        Icon(
                                            Icons.Default.Bookmark,
                                            contentDescription = "Bookmarked",
                                            tint = TerracottaWax,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (entry.capsuleLocked) {
                                        Icon(
                                            Icons.Default.Lock,
                                            contentDescription = "Time Capsule",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            if (entry.title.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (entry.capsuleLocked) {
                                    "Sealed until ${entry.capsuleUnlockDate ?: "future date"}"
                                } else {
                                    entry.bodyText.ifBlank {
                                        buildString {
                                            if (entry.photoPaths.isNotEmpty()) append("${entry.photoPaths.size} photo(s) ")
                                            if (entry.voiceNotes.isNotEmpty()) append("${entry.voiceNotes.size} voice note(s) ")
                                            if (entry.doodleStrokes.isNotEmpty()) append("Doodle")
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
