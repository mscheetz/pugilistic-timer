package com.pugilistic.timer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.timer.TimerPhase
import com.pugilistic.timer.timer.TimerSnapshot
import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.formatDuration
import com.pugilistic.timer.timer.formatRemaining

internal const val MAX_VISIBLE_PIPS = 10

/**
 * The centerpiece card: phase badge, circular countdown, round pips, a short
 * coaching line, and the primary action(s) for the current phase. While a
 * workout is active, an expand button offers the distraction-free full screen.
 */
@Composable
fun TimerHero(
    settings: AppSettings,
    state: TimerSnapshot,
    callbacks: TimerCallbacks,
    onRequestStart: () -> Unit,
    onRequestEnd: () -> Unit,
    onEnterFullscreen: () -> Unit,
    onEditRoundTime: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val palette = LocalTimerPalette.current
    val accent = phaseAccent(state, palette)
    val isIdle = state.phase == TimerPhase.IDLE
    val isFinished = state.phase == TimerPhase.FINISHED
    val isActive = state.isActive

    val timeText = if (isIdle) {
        formatDuration(settings.roundSeconds)
    } else {
        formatRemaining(state.remainingMillis)
    }
    val ringFraction = when {
        isIdle || isFinished -> 1f
        else -> state.remainingFraction
    }
    val badgeText = phaseBadgeText(state)
    val caption = timerCaption(state)
    val helperText = statusLine(settings, state)
    val description = timerDescription(settings, state, timeText)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(colors.surfaceContainerLow, colors.surfaceContainer),
                    ),
                )
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isIdle) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    PhaseBadge(
                        text = badgeText,
                        accent = accent,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    if (isActive) {
                        FullscreenIconButton(
                            onClick = onEnterFullscreen,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            } else {
                Spacer(Modifier.height(6.dp))
            }

            TimerRing(
                timeText = timeText,
                caption = caption,
                ringFraction = ringFraction,
                accent = accent,
                description = description,
                exposeTimeText = isIdle,
                onClick = if (isIdle) onEditRoundTime else null,
            )

            if (state.phase != TimerPhase.IDLE && state.totalRounds <= MAX_VISIBLE_PIPS) {
                Spacer(Modifier.height(16.dp))
                RoundPips(state = state, accent = accent)
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = helperText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Spacer(Modifier.height(20.dp))

            when {
                isIdle -> {
                    PrimaryActionButton(
                        text = "START WORKOUT",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = onRequestStart,
                    )
                }

                isActive -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PrimaryActionButton(
                                text = if (state.isPaused) "RESUME" else "PAUSE",
                                icon = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                onClick = if (state.isPaused) callbacks::resumeWorkout else callbacks::pauseWorkout,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = onRequestEnd,
                                modifier = Modifier.heightIn(min = 58.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, colors.outlineVariant),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = colors.surfaceContainerHigh.copy(alpha = 0.6f),
                                    contentColor = colors.onSurface,
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(7.dp))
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
                                    color = colors.primary,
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
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }

                isFinished -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PrimaryActionButton(
                            text = "GO AGAIN",
                            icon = Icons.Rounded.Refresh,
                            onClick = onRequestStart,
                        )
                        OutlinedButton(
                            onClick = callbacks::oneMoreRound,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, colors.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.surfaceContainerHigh.copy(alpha = 0.6f),
                                contentColor = colors.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = "ONE MORE ROUND",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                ),
                                maxLines = 1,
                            )
                        }
                        TextButton(
                            onClick = callbacks::endWorkout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(
                                text = "ADJUST SETTINGS",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.4.sp,
                                ),
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PhaseBadge(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        contentColor = accent,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.8.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FullscreenIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        contentColor = colors.onSurface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .size(40.dp)
            .semantics { contentDescription = "Enter full screen" },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = null,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun TimerRing(
    timeText: String,
    caption: String,
    ringFraction: Float,
    accent: Color,
    description: String,
    exposeTimeText: Boolean,
    onClick: (() -> Unit)? = null,
) {
    val trackColor = LocalTimerPalette.current.ringTrack
    val textColor = MaterialTheme.colorScheme.onSurface
    val captionColor = MaterialTheme.colorScheme.onSurfaceVariant

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val ringSize = minOf(maxWidth - 12.dp, 296.dp).coerceAtLeast(160.dp)
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        // Keep the time inside the ring even with large accessibility font scales.
        val fittedSize = ringSize.value * 0.72f /
            (0.47f * timeText.length.coerceAtLeast(1) * fontScale)
        val maxTimerSize = if (timeText.length >= 5) 78f else 88f
        val timerSize = minOf(maxTimerSize, fittedSize).coerceAtLeast(28f).sp

        val interactionModifier = if (onClick != null) {
            Modifier.clickable(role = Role.Button, onClick = onClick)
        } else {
            Modifier
        }
        val semanticsModifier = if (onClick != null || exposeTimeText) {
            Modifier.semantics(mergeDescendants = true) {
                this.contentDescription = description
            }
        } else {
            Modifier.clearAndSetSemantics { this.contentDescription = description }
        }
        Box(
            modifier = Modifier
                .size(ringSize)
                .then(interactionModifier)
                .then(semanticsModifier),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.matchParentSize()) {
                val strokeWidth = 11.dp.toPx()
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
                    // Soft glow underlay gives the ring a lit, gym-sign feel.
                    drawArc(
                        color = accent.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth + 12.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = accent,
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
                Spacer(Modifier.height(4.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.2.sp),
                    color = captionColor,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun RoundPips(
    state: TimerSnapshot,
    accent: Color,
    trackColor: Color? = null,
) {
    val total = state.totalRounds
    val pipTrackColor = trackColor ?: LocalTimerPalette.current.ringTrack
    val completed = when (state.phase) {
        TimerPhase.ROUND -> state.round - 1
        TimerPhase.BREAK -> state.round
        TimerPhase.FINISHED -> total
        else -> 0
    }.coerceIn(0, total)
    val current = if (state.phase == TimerPhase.ROUND) state.round else 0

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (round in 1..total) {
            val isDone = round <= completed
            val isCurrent = round == current
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (isCurrent) 22.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (isDone || isCurrent) accent else pipTrackColor),
            )
        }
    }
}

@Composable
internal fun PrimaryActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 58.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val resolvedContainer = containerColor ?: MaterialTheme.colorScheme.primary
    val resolvedContent = contentColor ?: MaterialTheme.colorScheme.onPrimary
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = resolvedContainer,
            contentColor = resolvedContent,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
internal fun phaseAccent(state: TimerSnapshot, palette: TimerPalette): Color = when {
    state.phase == TimerPhase.FINISHED -> palette.complete
    state.isPaused -> palette.paused
    else -> when (state.phase) {
        TimerPhase.IDLE -> palette.round
        TimerPhase.COUNTDOWN -> palette.countdown
        TimerPhase.ROUND -> palette.round
        TimerPhase.BREAK -> palette.rest
        TimerPhase.FINISHED -> palette.complete
    }
}

internal fun phaseBadgeText(state: TimerSnapshot): String = when (state.phase) {
    TimerPhase.IDLE -> ""
    TimerPhase.COUNTDOWN -> if (state.isPaused) "PAUSED" else "GET READY"
    TimerPhase.ROUND -> if (state.isPaused) "PAUSED" else "ROUND ${state.round} OF ${state.totalRounds}"
    TimerPhase.BREAK -> if (state.isPaused) "PAUSED" else "REST"
    TimerPhase.FINISHED -> "WORKOUT COMPLETE"
}

internal fun timerCaption(state: TimerSnapshot): String {
    if (state.isActive && state.isPaused) return "PAUSED"
    return when (state.phase) {
        TimerPhase.IDLE -> "ROUND LENGTH"
        TimerPhase.COUNTDOWN -> "STARTING IN"
        TimerPhase.ROUND -> "REMAINING"
        TimerPhase.BREAK -> "REST"
        TimerPhase.FINISHED -> "TIME"
    }
}

internal fun statusLine(settings: AppSettings, state: TimerSnapshot): String = when (state.phase) {
    TimerPhase.IDLE -> idleSummary(settings)

    TimerPhase.COUNTDOWN -> if (state.isPaused) {
        "Countdown paused at ${formatRemaining(state.remainingMillis)}"
    } else {
        "First round starts at the bell"
    }

    TimerPhase.ROUND -> if (state.isPaused) {
        "Round ${state.round} of ${state.totalRounds} paused"
    } else {
        roundStatus(state)
    }

    TimerPhase.BREAK -> if (state.isPaused) {
        "Rest paused · Round ${state.round + 1} of ${state.totalRounds} is next"
    } else {
        "Next: Round ${state.round + 1} of ${state.totalRounds}"
    }

    TimerPhase.FINISHED -> if (state.totalRounds == 1) {
        "1 round in the books. Nice work."
    } else {
        "${state.totalRounds} rounds in the books. Nice work."
    }
}

private fun idleSummary(settings: AppSettings): String {
    val roundsLabel = if (settings.rounds == 1) "1 round" else "${settings.rounds} rounds"
    val restLabel = when {
        settings.skipRest -> "rest skipped"
        settings.breakSeconds == 0 -> "no rest"
        else -> "${formatDuration(settings.breakSeconds)} rest"
    }
    val countdownLabel = if (settings.countdownSeconds == 0) {
        "no countdown"
    } else {
        "${formatDuration(settings.countdownSeconds)} countdown"
    }
    return "$roundsLabel · $restLabel · $countdownLabel"
}

private fun roundStatus(state: TimerSnapshot): String {
    val warningMillis = state.config.warningSeconds * 1000L
    val isFinalRound = state.round >= state.totalRounds
    if (warningMillis <= 0L) {
        return if (isFinalRound) {
            "Final round · ends with five bells"
        } else {
            "Round ends at the bell"
        }
    }

    if (state.config.warningMode == WarningMode.INTERVAL) {
        val elapsed = (state.phaseDurationMillis - state.remainingMillis).coerceAtLeast(0L)
        val untilNextClapper = warningMillis - (elapsed % warningMillis)
        return if (untilNextClapper >= state.remainingMillis) {
            if (isFinalRound) "Final seconds · finish strong" else "Final seconds · hold your form"
        } else {
            "Warning in ${formatRemaining(untilNextClapper)}"
        }
    }

    val untilClapper = state.remainingMillis - warningMillis
    return when {
        untilClapper > 0L -> "Warning in ${formatRemaining(untilClapper)}"
        isFinalRound -> "Final seconds · finish strong"
        else -> "Final seconds · hold your form"
    }
}

internal fun timerDescription(settings: AppSettings, state: TimerSnapshot, timeText: String): String {
    val pausedSuffix = if (state.isActive && state.isPaused) " Paused." else ""
    return when (state.phase) {
        TimerPhase.IDLE -> {
            val roundsLabel = if (settings.rounds == 1) "1 round" else "${settings.rounds} rounds"
            val restLabel = when {
                settings.skipRest -> "rest skipped"
                settings.breakSeconds == 0 -> "no rest"
                else -> "${formatDuration(settings.breakSeconds)} rest"
            }
            "Round length $timeText. $roundsLabel, $restLabel, " +
                "${formatDuration(settings.countdownSeconds)} countdown."
        }

        TimerPhase.COUNTDOWN -> "Get ready. $timeText until Round 1.$pausedSuffix"

        TimerPhase.ROUND -> "Round ${state.round} of ${state.totalRounds}. $timeText remaining.$pausedSuffix"

        TimerPhase.BREAK -> "Rest. $timeText until Round ${state.round + 1} of ${state.totalRounds}.$pausedSuffix"

        TimerPhase.FINISHED -> "Workout complete. ${state.totalRounds} rounds finished."
    }
}
