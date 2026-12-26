package com.pugilistic.timer.ui

import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.timer.WorkoutConfig
import com.pugilistic.timer.timer.formatDuration
import java.util.Locale

/** Settings values that open the scrolling time editor. */
enum class TimeField {
    ROUND,
    WARNING,
    COUNTDOWN,
    REST,
}

internal fun TimeField.title(): String = when (this) {
    TimeField.ROUND -> "Round timer"
    TimeField.WARNING -> "Warning backoff"
    TimeField.COUNTDOWN -> "Start countdown"
    TimeField.REST -> "Rest between rounds"
}

internal fun TimeField.currentSeconds(settings: AppSettings): Int = when (this) {
    TimeField.ROUND -> settings.roundSeconds
    TimeField.WARNING -> settings.warningSeconds
    TimeField.COUNTDOWN -> settings.countdownSeconds
    TimeField.REST -> settings.breakSeconds
}

internal fun TimeField.minSeconds(): Int = when (this) {
    TimeField.ROUND -> WorkoutConfig.MIN_ROUND_SECONDS
    else -> 0
}

internal fun TimeField.maxSeconds(settings: AppSettings): Int = when (this) {
    TimeField.ROUND -> WorkoutConfig.MAX_ROUND_SECONDS
    TimeField.WARNING ->
        (settings.roundSeconds - WorkoutConfig.MIN_WARNING_GAP_SECONDS)
            .coerceAtLeast(0)
            .coerceAtMost(WorkoutConfig.MAX_WARNING_SECONDS)
    TimeField.COUNTDOWN -> WorkoutConfig.MAX_COUNTDOWN_SECONDS
    TimeField.REST -> WorkoutConfig.MAX_BREAK_SECONDS
}

/** Round/rest/countdown expose 99:59:59 wheels; warning keeps minute/second wheels. */
internal fun TimeField.usesHoursWheels(): Boolean = this != TimeField.WARNING

@Composable
internal fun TimeEditorDialog(
    field: TimeField,
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val initial = field.currentSeconds(settings)
    val minSeconds = field.minSeconds()
    val maxSeconds = field.maxSeconds(settings)
    val usesHours = field.usesHoursWheels()
    var hours by remember(field) { mutableIntStateOf(initial / 3600) }
    var minutes by remember(field) {
        mutableIntStateOf(if (usesHours) (initial % 3600) / 60 else initial / 60)
    }
    var seconds by remember(field) { mutableIntStateOf(initial % 60) }
    var totalSecondsInput by remember(field) { mutableStateOf(initial.toString()) }

    val maxMinutes = if (usesHours) 59 else maxSeconds / 60
    val maxSecondForMinutes = if (usesHours || minutes < maxMinutes) 59 else maxSeconds % 60
    val totalSeconds = if (usesHours) {
        hours * 3600 + minutes * 60 + seconds
    } else {
        minutes * 60 + seconds.coerceAtMost(maxSecondForMinutes)
    }

    if (field == TimeField.ROUND) {
        LaunchedEffect(totalSeconds) {
            if (totalSecondsInput.toIntOrNull() != totalSeconds) {
                totalSecondsInput = totalSeconds.toString()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = field.title(),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (usesHours) {
                        "Scroll to set hours, minutes, and seconds."
                    } else {
                        "Scroll to set minutes and seconds."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                if (field == TimeField.ROUND) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Total seconds",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.onSurfaceVariant,
                        )
                        WholeNumberInputField(
                            value = totalSecondsInput,
                            onValueChange = { input ->
                                val digits = input.filter(Char::isDigit).take(6)
                                totalSecondsInput = digits
                                val parsed = digits.toIntOrNull()
                                if (parsed != null) {
                                    val clamped = parsed.coerceIn(minSeconds, maxSeconds)
                                    hours = clamped / 3600
                                    minutes = (clamped % 3600) / 60
                                    seconds = clamped % 60
                                }
                            },
                            placeholder = "e.g. 180",
                            description = "Total seconds input",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "Enter any whole number of seconds",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (usesHours) {
                        WheelColumn(
                            label = "HRS",
                            value = hours,
                            minValue = 0,
                            maxValue = 99,
                            onValueChange = { hours = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    WheelColumn(
                        label = "MIN",
                        value = minutes.coerceAtMost(maxMinutes),
                        minValue = 0,
                        maxValue = maxMinutes,
                        onValueChange = { newMinutes ->
                            minutes = newMinutes
                            if (!usesHours) {
                                val newMax = if (newMinutes >= maxMinutes) maxSeconds % 60 else 59
                                if (seconds > newMax) seconds = newMax
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    WheelColumn(
                        label = "SEC",
                        value = if (usesHours) seconds else seconds.coerceAtMost(maxSecondForMinutes),
                        minValue = 0,
                        maxValue = if (usesHours) 59 else maxSecondForMinutes.coerceAtLeast(0),
                        onValueChange = { seconds = it },
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "Selected: ${formatDuration(totalSeconds.coerceIn(minSeconds, maxSeconds))}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.primary,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clamped = totalSeconds.coerceIn(minSeconds, maxSeconds)
                    val current = field.currentSeconds(settings)
                    when (field) {
                        TimeField.ROUND -> callbacks.adjustRound(clamped - current)
                        TimeField.WARNING -> callbacks.adjustWarning(clamped - current)
                        TimeField.COUNTDOWN -> callbacks.adjustCountdown(clamped - current)
                        TimeField.REST -> callbacks.adjustBreak(clamped - current)
                    }
                    onDismiss()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = "SET",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "CANCEL",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
            }
        },
    )
}

@Composable
private fun WheelColumn(
    label: String,
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AndroidView(
            factory = { context ->
                NumberPicker(context).apply {
                    descendantFocusability = NumberPicker.FOCUS_BLOCK_DESCENDANTS
                    wrapSelectorWheel = true
                    setFormatter { String.format(Locale.US, "%02d", it) }
                    this.minValue = minValue
                    this.maxValue = maxValue.coerceAtLeast(minValue)
                    this.value = value.coerceIn(minValue, maxValue.coerceAtLeast(minValue))
                    setOnValueChangedListener { _, _, newValue -> onValueChange(newValue) }
                }
            },
            update = { picker ->
                val safeMax = maxValue.coerceAtLeast(minValue)
                val safeValue = value.coerceIn(minValue, safeMax)
                if (picker.minValue != minValue) picker.minValue = minValue
                if (picker.maxValue != safeMax) picker.maxValue = safeMax
                if (picker.value != safeValue) picker.value = safeValue
            },
            modifier = Modifier.height(170.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp,
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
