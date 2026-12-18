package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.DoodlePoint
import com.example.model.DoodleStroke
import com.example.model.PaperStyle
import com.example.model.StickerCatalog
import com.example.model.StickerItem
import kotlin.math.hypot
import kotlin.math.roundToInt

private val DOODLE_INK_COLORS = listOf(
    0xFF231A16L, // Espresso Ink
    0xFFB85D43L, // Terracotta
    0xFF475E49L, // Botanical Sage
    0xFF2B4C7EL, // Fountain Blue
    0xFFC89B4BL, // Antique Gold
    0xFF7D4E6DL  // Plum
)

@Composable
fun DoodlePreviewCanvas(
    strokes: List<DoodleStroke>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        strokes.forEach { stroke ->
            if (stroke.points.size < 2) return@forEach
            val path = Path().apply {
                val first = stroke.points.first()
                moveTo(first.x * size.width, first.y * size.height)
                stroke.points.drop(1).forEach { pt ->
                    lineTo(pt.x * size.width, pt.y * size.height)
                }
            }
            drawPath(
                path = path,
                color = Color(stroke.colorArgb).copy(alpha = if (stroke.isHighlighter) 0.35f else 1f),
                style = Stroke(
                    width = stroke.strokeWidth,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }
}

@Composable
fun DoodleStudioDialog(
    initialStrokes: List<DoodleStroke>,
    paperStyle: PaperStyle,
    onDismiss: () -> Unit,
    onSave: (List<DoodleStroke>) -> Unit
) {
    val strokes = remember(initialStrokes) {
        mutableStateListOf<DoodleStroke>().apply { addAll(initialStrokes) }
    }
    var activeColor by remember { mutableStateOf(DOODLE_INK_COLORS.first()) }
    var isHighlighter by remember { mutableStateOf(false) }
    var isEraser by remember { mutableStateOf(false) }
    var strokeWidth by remember { mutableFloatStateOf(6f) }
    val activePoints = remember { mutableStateListOf<DoodlePoint>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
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
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel doodle")
                    }
                    Text(
                        text = "Page Doodle",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row {
                        IconButton(
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                            enabled = strokes.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke")
                        }
                        IconButton(
                            onClick = { strokes.clear() },
                            enabled = strokes.isNotEmpty()
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Clear doodle")
                        }
                        IconButton(
                            onClick = { onSave(strokes.toList()) },
                            modifier = Modifier.testTag("save_doodle_button")
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "Save doodle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Tool bar: Pen / Highlighter / Eraser
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !isHighlighter && !isEraser,
                        onClick = { isHighlighter = false; isEraser = false },
                        label = { Text("Pen") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = isHighlighter && !isEraser,
                        onClick = { isHighlighter = true; isEraser = false },
                        label = { Text("Highlighter") },
                        leadingIcon = { Icon(Icons.Default.Brush, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = isEraser,
                        onClick = { isEraser = true },
                        label = { Text("Eraser") }
                    )
                }

                // Color & size controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DOODLE_INK_COLORS.forEach { hex ->
                            val selected = activeColor == hex && !isEraser
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                        else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    )
                                    .clickable {
                                        activeColor = hex
                                        isEraser = false
                                    }
                            )
                        }
                    }
                    Slider(
                        value = strokeWidth,
                        onValueChange = { strokeWidth = it },
                        valueRange = 3f..24f,
                        modifier = Modifier.width(100.dp)
                    )
                }

                // Interactive Paper Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                        .paperSurface(paperStyle, showSpineShadow = false)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeColor, isHighlighter, isEraser, strokeWidth) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val norm = DoodlePoint(
                                            (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                        if (isEraser) {
                                            strokes.removeAll { s ->
                                                s.points.any { pt ->
                                                    hypot(pt.x - norm.x, pt.y - norm.y) < 0.055f
                                                }
                                            }
                                        } else {
                                            activePoints.clear()
                                            activePoints.add(norm)
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val norm = DoodlePoint(
                                            (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                        if (isEraser) {
                                            strokes.removeAll { s ->
                                                s.points.any { pt ->
                                                    hypot(pt.x - norm.x, pt.y - norm.y) < 0.055f
                                                }
                                            }
                                        } else {
                                            activePoints.add(norm)
                                        }
                                    },
                                    onDragEnd = {
                                        if (!isEraser && activePoints.size >= 2) {
                                            val width = if (isHighlighter) (strokeWidth * 2.5f) else strokeWidth
                                            strokes.add(
                                                DoodleStroke(
                                                    colorArgb = activeColor,
                                                    strokeWidth = width,
                                                    isHighlighter = isHighlighter,
                                                    points = activePoints.toList()
                                                )
                                            )
                                        }
                                        activePoints.clear()
                                    },
                                    onDragCancel = { activePoints.clear() }
                                )
                            }
                    ) {
                        strokes.forEach { stroke ->
                            if (stroke.points.size < 2) return@forEach
                            val path = Path().apply {
                                val first = stroke.points.first()
                                moveTo(first.x * size.width, first.y * size.height)
                                stroke.points.drop(1).forEach { pt ->
                                    lineTo(pt.x * size.width, pt.y * size.height)
                                }
                            }
                            drawPath(
                                path = path,
                                color = Color(stroke.colorArgb).copy(alpha = if (stroke.isHighlighter) 0.35f else 1f),
                                style = Stroke(
                                    width = stroke.strokeWidth,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }

                        if (activePoints.size >= 2) {
                            val path = Path().apply {
                                val first = activePoints.first()
                                moveTo(first.x * size.width, first.y * size.height)
                                activePoints.drop(1).forEach { pt ->
                                    lineTo(pt.x * size.width, pt.y * size.height)
                                }
                            }
                            val width = if (isHighlighter) (strokeWidth * 2.5f) else strokeWidth
                            drawPath(
                                path = path,
                                color = Color(activeColor).copy(alpha = if (isHighlighter) 0.35f else 1f),
                                style = Stroke(
                                    width = width,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StickerOverlayLayer(
    stickers: List<StickerItem>,
    editable: Boolean,
    onUpdateSticker: (StickerItem) -> Unit,
    onRemoveSticker: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedId by remember { mutableStateOf<String?>(null) }

    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        stickers.forEach { item ->
            val isSelected = selectedId == item.id && editable
            val offsetX = (item.xNorm * widthPx - 28f).roundToInt()
            val offsetY = (item.yNorm * heightPx - 28f).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .then(
                        if (editable) {
                            Modifier
                                .pointerInput(item.id, widthPx, heightPx) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val nextX = (item.xNorm + dragAmount.x / widthPx).coerceIn(0.06f, 0.92f)
                                        val nextY = (item.yNorm + dragAmount.y / heightPx).coerceIn(0.06f, 0.92f)
                                        onUpdateSticker(item.copy(xNorm = nextX, yNorm = nextY))
                                    }
                                }
                                .clickable {
                                    selectedId = if (selectedId == item.id) null else item.id
                                }
                        } else Modifier
                    )
                    .then(
                        if (isSelected) {
                            Modifier
                                .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                        } else Modifier
                    )
                    .padding(4.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = item.emoji,
                        fontSize = (28f * item.scale).coerceIn(18f, 52f).sp
                    )
                    if (isSelected) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val nextScale = if (item.scale >= 1.5f) 0.8f else item.scale + 0.25f
                                    onUpdateSticker(item.copy(scale = nextScale))
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Size", fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedId = null
                                    onRemoveSticker(item.id)
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("Del", fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerPickerSheet(
    onDismiss: () -> Unit,
    onPickSticker: (String) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Add Sticker to Page",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Drag stickers anywhere on your page, or tap to resize.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(220.dp)
            ) {
                items(StickerCatalog.all) { emoji ->
                    Surface(
                        onClick = {
                            onPickSticker(emoji)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 26.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close")
            }
        }
    }
}
