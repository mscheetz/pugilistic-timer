package com.pugilistic.timer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.timer.TimerPhase
import com.pugilistic.timer.timer.TimerSnapshot
import com.pugilistic.timer.timer.formatRemaining

/**
 * Distraction-free timer view shown while a workout is active. Fills the
 * screen, adapts to portrait or landscape, and keeps Pause/Resume, End, and
 * Restore size controls visible at all times.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullscreenTimer(
    settings: AppSettings,
    state: TimerSnapshot,
    callbacks: TimerCallbacks,
    onRequestEnd: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // The chosen accent (also the theme's primary colour) fills the whole
    // screen; everything on top flips to onPrimary for contrast.
    val background = colors.primary
    val foreground = colors.onPrimary
    val isDarkBackground = background.luminance() < 0.5f
    val topColor = lerp(background, Color.White, if (isDarkBackground) 0.06f else 0.05f)
    val bottomColor = lerp(background, Color.Black, 0.08f)
    val backgroundBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to topColor,
            0.45f to background,
            1f to bottomColor,
        ),
    )

    val timeText = formatRemaining(state.remainingMillis)
    val badgeText = phaseBadgeText(state)
    val caption = timerCaption(state)
    val helperText = statusLine(settings, state)
    val description = timerDescription(settings, state, timeText)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .widthIn(max = 1100.dp)
                    .fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    FullscreenRing(
                        timeText = timeText,
                        caption = caption,
                        ringFraction = state.remainingFraction,
                        foreground = foreground,
                        description = description,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(20.dp))
                Column(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PhaseBadge(text = badgeText, accent = foreground)
                            RestoreSizeButton(
                                onClick = onRestore,
                                foreground = foreground,
                            )
                        }
                        if (state.totalRounds <= MAX_VISIBLE_PIPS) {
                            RoundPips(
                                state = state,
                                accent = foreground,
                                trackColor = foreground.copy(alpha = 0.24f),
                            )
                        }
                        Text(
                            text = helperText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = foreground.copy(alpha = 0.86f),
                            textAlign = TextAlign.Start,
                        )
                    }
                    FullscreenControls(
                        state = state,
                        callbacks = callbacks,
                        onRequestEnd = onRequestEnd,
                        foreground = foreground,
                        background = background,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PhaseBadge(text = badgeText, accent = foreground)
                    RestoreSizeButton(
                        onClick = onRestore,
                        foreground = foreground,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    FullscreenRing(
                        timeText = timeText,
                        caption = caption,
                        ringFraction = state.remainingFraction,
                        foreground = foreground,
                        description = description,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (state.totalRounds <= MAX_VISIBLE_PIPS) {
                    Spacer(Modifier.height(8.dp))
                    RoundPips(
                        state = state,
                        accent = foreground,
                        trackColor = foreground.copy(alpha = 0.24f),
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = helperText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = foreground.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(14.dp))

                FullscreenControls(
                    state = state,
                    callbacks = callbacks,
                    onRequestEnd = onRequestEnd,
                    foreground = foreground,
                    background = background,
                )
            }
        }
    }
}

@Composable
private fun FullscreenControls(
    state: TimerSnapshot,
    callbacks: TimerCallbacks,
    onRequestEnd: () -> Unit,
    foreground: Color,
    background: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Inverted button: onPrimary fill with the accent colour as its text.
            PrimaryActionButton(
                text = if (state.isPaused) "RESUME" else "PAUSE",
                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                onClick = if (state.isPaused) callbacks::resumeWorkout else callbacks::pauseWorkout,
                modifier = Modifier.weight(1f),
                minHeight = 62.dp,
                containerColor = foreground,
                contentColor = background,
            )
            OutlinedButton(
                onClick = onRequestEnd,
                modifier = Modifier.heightIn(min = 62.dp),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, foreground.copy(alpha = 0.42f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = foreground.copy(alpha = 0.12f),
                    contentColor = foreground,
                ),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "END",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    ),
                    maxLines = 1,
                )
            }
        }
        if (state.phase == TimerPhase.BREAK) {
            TextButton(
                onClick = callbacks::skipRest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = "SKIP REST",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = foreground,
                )
            }
        } else if (state.phase == TimerPhase.COUNTDOWN) {
            TextButton(
                onClick = callbacks::startNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = "START NOW",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                    ),
                    color = foreground,
                )
            }
        }
    }
}

@Composable
private fun RestoreSizeButton(
    onClick: () -> Unit,
    foreground: Color,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = foreground.copy(alpha = 0.14f),
        contentColor = foreground,
        border = BorderStroke(1.dp, foreground.copy(alpha = 0.32f)),
        modifier = Modifier.semantics {
            contentDescription = "Restore timer size"
        },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.FullscreenExit,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "RESTORE SIZE",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FullscreenRing(
    timeText: String,
    caption: String,
    ringFraction: Float,
    foreground: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val trackColor = foreground.copy(alpha = 0.22f)
    val textColor = foreground
    val captionColor = foreground.copy(alpha = 0.80f)
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val ringSize = minOf(maxWidth - 4.dp, maxHeight - 4.dp, 520.dp).coerceAtLeast(160.dp)
        val fittedSize = ringSize.value * 0.70f /
            (0.47f * timeText.length.coerceAtLeast(1) * fontScale)
        val baseMaxSize = if (timeText.length >= 5) 86f else 98f
        val scaledMaxSize = baseMaxSize * (ringSize.value / 296f)
        val maxTimerSize = minOf(
            scaledMaxSize,
            if (timeText.length >= 5) 132f else 150f,
        )
        val timerSize = minOf(maxTimerSize, fittedSize).coerceAtLeast(28f).sp

        Box(
            modifier = Modifier
                .size(ringSize)
                .clearAndSetSemantics { this.contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                val strokeWidth = (ringSize.toPx() * 0.042f).coerceIn(
                    11.dp.toPx(),
                    19.dp.toPx(),
                )
                val halfStroke = strokeWidth / 2f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(halfStroke, halfStroke)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )

                val fraction = ringFraction.coerceIn(0f, 1f)
                if (fraction > 0f) {
                    val sweepAngle = 360f * fraction
                    drawArc(
                        color = foreground.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(
                            width = strokeWidth + strokeWidth * 0.8f,
                            cap = StrokeCap.Round,
                        ),
                    )
                    drawArc(
                        color = foreground,
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = timerSize,
                        lineHeight = (timerSize.value * 0.9f).sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp,
                    ),
                    color = captionColor,
                    maxLines = 1,
                )
            }
        }
    }
}
