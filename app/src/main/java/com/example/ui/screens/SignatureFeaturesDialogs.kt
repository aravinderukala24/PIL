package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.media.VoicePlayerState
import com.example.model.DiaryEntry
import com.example.model.VoiceNoteItem
import com.example.ui.AiUiState
import com.example.ui.MonthlyRecapUiState
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.delay

@Composable
fun TimeCapsuleDialog(
    entry: DiaryEntry,
    onDismiss: () -> Unit,
    onSeal: (unlockDate: String) -> Unit,
    onUnsealEarly: () -> Unit
) {
    val today = remember { LocalDate.now() }
    val presets = remember {
        listOf(
            "1 Month" to today.plusMonths(1).toString(),
            "6 Months" to today.plusMonths(6).toString(),
            "1 Year" to today.plusYears(1).toString(),
            "5 Years" to today.plusYears(5).toString()
        )
    }
    var selectedDate by remember {
        mutableStateOf(entry.capsuleUnlockDate ?: presets[2].second)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (entry.capsuleLocked) "Time Capsule Sealed" else "Seal Time Capsule")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_time_capsule_seal),
                    contentDescription = "Time capsule wax seal",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (entry.capsuleLocked) {
                    Text(
                        text = "This memory is locked until ${entry.capsuleUnlockDate}. You can keep it sealed or unseal it now.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = "Write a letter to your future self and lock this page until a chosen date.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    presets.forEach { (label, dateStr) ->
                        FilterChip(
                            selected = selectedDate == dateStr,
                            onClick = { selectedDate = dateStr },
                            label = { Text("$label  •  $dateStr") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (entry.capsuleLocked) {
                Button(onClick = {
                    onUnsealEarly()
                    onDismiss()
                }) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unseal Now")
                }
            } else {
                Button(
                    onClick = {
                        onSeal(selectedDate)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("seal_capsule_confirm_button")
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Seal Until $selectedDate")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun MemoryReplayDialog(
    entry: DiaryEntry,
    voiceState: VoicePlayerState,
    onToggleVoicePlay: (VoiceNoteItem) -> Unit,
    onStopVoice: () -> Unit,
    onDismiss: () -> Unit
) {
    var photoIndex by remember { mutableIntStateOf(0) }
    var voiceIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(entry.photoPaths.size) {
        if (entry.photoPaths.size > 1) {
            while (true) {
                delay(4000L)
                photoIndex = (photoIndex + 1) % entry.photoPaths.size
            }
        }
    }

    LaunchedEffect(entry.voiceNotes) {
        if (entry.voiceNotes.isNotEmpty()) {
            onToggleVoicePlay(entry.voiceNotes.first())
        }
    }

    val infinite = rememberInfiniteTransition(label = "ken_burns")
    val zoom by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(tween(5500), RepeatMode.Reverse),
        label = "ken_burns_zoom"
    )

    Dialog(
        onDismissRequest = {
            onStopVoice()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF140F0D))
        ) {
            if (entry.photoPaths.isNotEmpty()) {
                val path = entry.photoPaths[photoIndex % entry.photoPaths.size]
                AsyncImage(
                    model = File(path),
                    contentDescription = "Memory replay photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                        }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.6f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            IconButton(
                onClick = {
                    onStopVoice()
                    onDismiss()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Exit Replay", tint = Color.White)
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "${entry.dateKey}  ${entry.moodEmoji}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFFE3BC75)
                )
                if (entry.title.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                }
                if (entry.bodyText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = entry.bodyText.take(260),
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                if (entry.voiceNotes.isNotEmpty()) {
                    val activeNote = entry.voiceNotes[voiceIndex % entry.voiceNotes.size]
                    val isPlaying = voiceState.activeNoteId == activeNote.id && voiceState.isPlaying
                    Spacer(modifier = Modifier.height(16.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onToggleVoicePlay(activeNote) }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.White
                                    )
                                }
                                Text(
                                    text = "${activeNote.label} (${voiceIndex + 1}/${entry.voiceNotes.size})",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (entry.voiceNotes.size > 1) {
                                IconButton(onClick = {
                                    voiceIndex = (voiceIndex + 1) % entry.voiceNotes.size
                                    onToggleVoicePlay(entry.voiceNotes[voiceIndex])
                                }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next voice note", tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiMemoryAssistantSheet(
    aiOptIn: Boolean,
    entry: DiaryEntry,
    dailyState: AiUiState,
    monthlyState: MonthlyRecapUiState,
    onToggleOptIn: (Boolean) -> Unit,
    onGenerateDailySummary: () -> Unit,
    onGenerateMonthlyRecap: (YearMonth) -> Unit,
    onDismiss: () -> Unit
) {
    val activeMonth = remember(entry.dateKey) {
        runCatching { YearMonth.from(LocalDate.parse(entry.dateKey)) }.getOrDefault(YearMonth.now())
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("AI Memory Assistant", style = MaterialTheme.typography.titleLarge)
                }
                Switch(
                    checked = aiOptIn,
                    onCheckedChange = onToggleOptIn,
                    modifier = Modifier.testTag("ai_opt_in_switch")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (aiOptIn) {
                    "Enabled (opt-in). Selected journal text is sent securely via Firebase AI Logic to craft reflections."
                } else {
                    "Off by default for your privacy. Toggle on above only if you want Gemini-powered daily summaries and monthly recaps."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (aiOptIn) {
                Spacer(modifier = Modifier.height(16.dp))

                // 1. Daily Reflection Summary
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Daily Page Reflection", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        when (dailyState) {
                            AiUiState.Idle -> {
                                val existing = entry.aiSummary
                                if (!existing.isNullOrBlank()) {
                                    Text(existing, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                Button(
                                    onClick = onGenerateDailySummary,
                                    modifier = Modifier.testTag("generate_daily_summary_button")
                                ) {
                                    Text("Summarize This Page")
                                }
                            }
                            AiUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Reflecting on your page...")
                                }
                            }
                            is AiUiState.Streaming -> {
                                Text(dailyState.text, style = MaterialTheme.typography.bodyMedium)
                            }
                            is AiUiState.Success -> {
                                Text(dailyState.text, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = onGenerateDailySummary) {
                                    Text("Regenerate")
                                }
                            }
                            is AiUiState.Error -> {
                                Text(
                                    text = dailyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = onGenerateDailySummary) {
                                    Text("Try Again")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Monthly Recap & Recurring Topics
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Monthly Recap ($activeMonth)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        when (monthlyState) {
                            MonthlyRecapUiState.Idle -> {
                                Button(
                                    onClick = { onGenerateMonthlyRecap(activeMonth) },
                                    modifier = Modifier.testTag("generate_monthly_recap_button")
                                ) {
                                    Text("Analyze Month & Topics")
                                }
                            }
                            MonthlyRecapUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Gathering monthly highlights...")
                                }
                            }
                            is MonthlyRecapUiState.Success -> {
                                val recap = monthlyState.result
                                Text(recap.headline, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(recap.narrative, style = MaterialTheme.typography.bodyMedium)
                                if (recap.recurringTopics.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text("Recurring Topics", style = MaterialTheme.typography.labelLarge)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        recap.recurringTopics.forEach { topic ->
                                            AssistChip(onClick = {}, label = { Text(topic) })
                                        }
                                    }
                                }
                                if (recap.highlights.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("Highlights", style = MaterialTheme.typography.labelLarge)
                                    recap.highlights.forEach { h ->
                                        Text("• $h", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = { onGenerateMonthlyRecap(activeMonth) }) {
                                    Text("Refresh Recap")
                                }
                            }
                            is MonthlyRecapUiState.Error -> {
                                Text(
                                    text = monthlyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(onClick = { onGenerateMonthlyRecap(activeMonth) }) {
                                    Text("Try Again")
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { onToggleOptIn(true) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enable AI Memory Assistant")
                }
            }
        }
    }
}
