package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CoverStyle
import com.example.model.Diary
import com.example.model.PaperStyle
import com.example.ui.theme.PaperMarginLine
import com.example.ui.theme.PaperRuledLine
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.TerracottaWax
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun Closed3DDiaryBook(
    diary: Diary,
    entryCount: Int,
    isOpening: Boolean,
    onOpenBook: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragTiltY by remember { mutableFloatStateOf(-8f) }
    val animatedTiltY by animateFloatAsState(
        targetValue = dragTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "book_tilt_y"
    )
    val coverSwing by animateFloatAsState(
        targetValue = if (isOpening) -135f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "cover_swing"
    )

    val cover = diary.coverStyle

    Box(
        modifier = modifier
            .width(248.dp)
            .height(332.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragTiltY < -24f) {
                            onOpenBook()
                        }
                        dragTiltY = -8f
                    },
                    onDragCancel = { dragTiltY = -8f },
                    onHorizontalDrag = { _, dragAmount ->
                        dragTiltY = (dragTiltY + dragAmount * 0.25f).coerceIn(-38f, 18f)
                    }
                )
            }
            .testTag("closed_3d_book"),
        contentAlignment = Alignment.Center
    ) {
        // Desk ambient shadow beneath the closed book
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = 14.dp, y = 18.dp)
                .graphicsLayer {
                    rotationY = animatedTiltY * 0.4f
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x481B100B), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(22.dp)
                )
        )

        // Inner cream page block (visible behind swinging cover + on right fore-edge)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 10.dp, top = 6.dp, bottom = 6.dp)
                .graphicsLayer {
                    rotationY = animatedTiltY * 0.65f
                    cameraDistance = 16f * density
                }
                .clip(RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = 6.dp, bottomStart = 6.dp))
                .background(diary.paperStyle.paperColor)
                .drawBehind {
                    // Stacked paper page lines along the right fore-edge
                    val edgeX = size.width - 14.dp.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color(0x285B483A)),
                            startX = edgeX - 8.dp.toPx(),
                            endX = size.width
                        )
                    )
                    for (i in 0..8) {
                        val x = edgeX + i * 1.5.dp.toPx()
                        if (x < size.width) {
                            drawLine(
                                color = Color(0x558B7968),
                                start = Offset(x, 6.dp.toPx()),
                                end = Offset(x, size.height - 6.dp.toPx()),
                                strokeWidth = 0.8.dp.toPx()
                            )
                        }
                    }
                }
        ) {
            // Subtle first endpaper preview when cover swings open
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = diary.title,
                    fontFamily = PlayfairDisplayFontFamily,
                    fontSize = 20.sp,
                    color = Color(0xFF4B3B33),
                    textAlign = TextAlign.Center
                )
            }
        }

        // Front Cover (swings open around the left spine!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 10.dp)
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.03f, 0.5f)
                    rotationY = (animatedTiltY + coverSwing).coerceAtLeast(-145f)
                    rotationX = 4f
                    cameraDistance = 16f * density
                }
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp),
                    ambientColor = Color(0x66000000),
                    spotColor = Color(0x66000000)
                )
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 18.dp, bottomEnd = 18.dp))
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            cover.spineColor,
                            cover.coverColor,
                            cover.coverColor.copy(alpha = 0.94f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(700f, 900f)
                    )
                )
                .clickable { onOpenBook() }
                .drawBehind {
                    // Spine shadow crease & raised leather ribs
                    val spineW = 24.dp.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color(0x55000000), Color.Transparent, Color(0x33000000)),
                            startX = 0f,
                            endX = spineW
                        ),
                        size = Size(spineW, size.height)
                    )
                    listOf(0.18f, 0.38f, 0.62f, 0.82f).forEach { yFrac ->
                        val y = size.height * yFrac
                        drawLine(
                            color = cover.foilColor.copy(alpha = 0.45f),
                            start = Offset(3.dp.toPx(), y),
                            end = Offset(spineW - 2.dp.toPx(), y),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    // Gold/foil embossed inner cover frame
                    val inset = 18.dp.toPx()
                    drawRoundRect(
                        color = cover.foilColor.copy(alpha = 0.65f),
                        topLeft = Offset(spineW + inset * 0.6f, inset),
                        size = Size(size.width - spineW - inset * 1.6f, size.height - inset * 2f),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
        ) {
            // Ribbon bookmark peeking from bottom right
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 34.dp)
                    .width(14.dp)
                    .height(26.dp)
                    .background(
                        color = TerracottaWax,
                        shape = RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp)
                    )
            )

            // Brass strap clasp on the right edge
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(26.dp)
                    .height(36.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(cover.foilColor.copy(alpha = 0.85f), cover.foilColor)
                        ),
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(cover.spineColor)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 38.dp, end = 28.dp, top = 36.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "FOLIO • ${LocalDate.now().year}",
                        color = cover.foilColor.copy(alpha = 0.85f),
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (diary.hasPinLock) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Diary locked",
                            tint = cover.foilColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Decorative foil ornament plate
                    Box(
                        modifier = Modifier
                            .width(140.dp)
                            .border(
                                width = 1.dp,
                                color = cover.foilColor.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = diary.title,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            color = cover.foilColor,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (diary.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = diary.subtitle,
                            color = cover.foilColor.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = if (entryCount == 1) "1 memory page" else "$entryCount memory pages",
                    color = cover.foilColor.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
fun MiniBookSpineCard(
    diary: Diary,
    entryCount: Int,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cover = diary.coverStyle
    Box(
        modifier = modifier
            .width(156.dp)
            .height(216.dp)
            .shadow(if (isActive) 12.dp else 5.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(cover.spineColor, cover.coverColor)
                )
            )
            .then(
                if (isActive) {
                    Modifier.border(
                        2.dp,
                        MaterialTheme.colorScheme.tertiary,
                        RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                    )
                } else Modifier
            )
            .clickable(onClick = onClick)
            .drawBehind {
                val spineW = 16.dp.toPx()
                drawRect(
                    color = Color(0x38000000),
                    size = Size(spineW, size.height)
                )
                drawRoundRect(
                    color = cover.foilColor.copy(alpha = 0.55f),
                    topLeft = Offset(spineW + 10.dp.toPx(), 12.dp.toPx()),
                    size = Size(size.width - spineW - 20.dp.toPx(), size.height - 24.dp.toPx()),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .padding(start = 26.dp, end = 16.dp, top = 20.dp, bottom = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isActive) "OPEN" else "VOLUME",
                    color = cover.foilColor.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.Bold
                )
                if (diary.hasPinLock) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Protected diary",
                        tint = cover.foilColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Text(
                text = diary.title,
                fontFamily = PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                color = cover.foilColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "$entryCount pages",
                color = cover.foilColor.copy(alpha = 0.78f),
                fontSize = 11.sp
            )
        }
    }
}

fun Modifier.paperSurface(
    paperStyle: PaperStyle,
    showSpineShadow: Boolean = true,
    isLeftPage: Boolean = false
): Modifier = this
    .background(paperStyle.paperColor)
    .drawBehind {
        // Subtle tactile paper grain
        val step = 28.dp.toPx()
        var gx = 8f
        while (gx < size.width) {
            var gy = 10f
            while (gy < size.height) {
                drawCircle(
                    color = Color(0x0A5E4B3C),
                    radius = 0.8f,
                    center = Offset(gx, gy)
                )
                gy += step
            }
            gx += step
        }

        when (paperStyle) {
            PaperStyle.CREAM_RULED -> {
                val lineSpacing = 28.dp.toPx()
                var y = 64.dp.toPx()
                while (y < size.height - 24.dp.toPx()) {
                    drawLine(
                        color = PaperRuledLine.copy(alpha = 0.7f),
                        start = Offset(20.dp.toPx(), y),
                        end = Offset(size.width - 20.dp.toPx(), y),
                        strokeWidth = 0.9.dp.toPx()
                    )
                    y += lineSpacing
                }
                drawLine(
                    color = PaperMarginLine.copy(alpha = 0.5f),
                    start = Offset(36.dp.toPx(), 16.dp.toPx()),
                    end = Offset(36.dp.toPx(), size.height - 16.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            PaperStyle.VINTAGE_GRID -> {
                val cell = 22.dp.toPx()
                var x = cell
                while (x < size.width) {
                    drawLine(
                        color = PaperRuledLine.copy(alpha = 0.55f),
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    x += cell
                }
                var y = cell
                while (y < size.height) {
                    drawLine(
                        color = PaperRuledLine.copy(alpha = 0.55f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.7.dp.toPx()
                    )
                    y += cell
                }
            }
            PaperStyle.DOTTED_IVORY -> {
                val cell = 20.dp.toPx()
                var x = cell
                while (x < size.width - 8.dp.toPx()) {
                    var y = cell
                    while (y < size.height - 8.dp.toPx()) {
                        drawCircle(
                            color = Color(0x559B8C7B),
                            radius = 1.2.dp.toPx(),
                            center = Offset(x, y)
                        )
                        y += cell
                    }
                    x += cell
                }
            }
            PaperStyle.WARM_BLANK -> Unit
        }

        if (showSpineShadow) {
            val shadowW = 22.dp.toPx()
            if (isLeftPage) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color(0x28362519)),
                        startX = size.width - shadowW,
                        endX = size.width
                    ),
                    topLeft = Offset(size.width - shadowW, 0f),
                    size = Size(shadowW, size.height)
                )
            } else {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0x28362519), Color.Transparent),
                        startX = 0f,
                        endX = shadowW
                    ),
                    topLeft = Offset(0f, 0f),
                    size = Size(shadowW, size.height)
                )
            }
        }
    }

@Composable
fun PageFlip3DContainer(
    pageKey: String,
    flipDirection: Int, // -1 = turned backward (prev), 1 = turned forward (next), 0 = none
    coverStyle: CoverStyle,
    onSwipePrevious: () -> Unit,
    onSwipeNext: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val flipAnim = remember { Animatable(0f) }
    var liveDragOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pageKey) {
        if (flipDirection != 0) {
            flipAnim.snapTo(if (flipDirection > 0) 1f else -1f)
            flipAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
    }

    val effectiveProgress = (flipAnim.value + (liveDragOffset / 520f)).coerceIn(-1f, 1f)
    val rotationAngle = effectiveProgress * -42f
    val shadowAlpha = (abs(effectiveProgress) * 0.35f).coerceIn(0f, 0.35f)

    Box(
        modifier = modifier
            .pointerInput(pageKey) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            liveDragOffset < -90f -> onSwipeNext()
                            liveDragOffset > 90f -> onSwipePrevious()
                        }
                        liveDragOffset = 0f
                        scope.launch {
                            flipAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    },
                    onDragCancel = { liveDragOffset = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        liveDragOffset = (liveDragOffset + dragAmount).coerceIn(-360f, 360f)
                    }
                )
            }
            .shadow(14.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(coverStyle.coverColor)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = if (effectiveProgress >= 0f) {
                        TransformOrigin(0f, 0.5f)
                    } else {
                        TransformOrigin(1f, 0.5f)
                    }
                    rotationY = rotationAngle
                    cameraDistance = 18f * density
                }
                .clip(RoundedCornerShape(12.dp))
        ) {
            content()

            // Page bend dynamic shading & corner curl overlay during flips
            if (abs(effectiveProgress) > 0.02f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val curlW = size.width * 0.25f * abs(effectiveProgress)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0x00000000),
                                Color.Black.copy(alpha = shadowAlpha),
                                Color.White.copy(alpha = shadowAlpha * 0.7f),
                                Color(0x00000000)
                            ),
                            startX = size.width * 0.5f - curlW,
                            endX = size.width * 0.5f + curlW
                        )
                    )
                    // Subtle page-bend highlight curve at corner
                    val cornerPath = Path().apply {
                        if (effectiveProgress > 0f) {
                            moveTo(size.width - curlW * 1.4f, size.height)
                            quadraticTo(
                                size.width - curlW * 0.6f,
                                size.height - curlW * 0.6f,
                                size.width,
                                size.height - curlW * 1.4f
                            )
                            lineTo(size.width, size.height)
                            close()
                        } else {
                            moveTo(0f, size.height - curlW * 1.4f)
                            quadraticTo(
                                curlW * 0.6f,
                                size.height - curlW * 0.6f,
                                curlW * 1.4f,
                                size.height
                            )
                            lineTo(0f, size.height)
                            close()
                        }
                    }
                    drawPath(cornerPath, color = Color(0x38D5C4A8))
                }
            }
        }
    }
}
