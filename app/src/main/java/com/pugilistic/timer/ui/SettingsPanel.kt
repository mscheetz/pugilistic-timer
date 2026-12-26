package com.pugilistic.timer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.WorkoutConfig
import com.pugilistic.timer.timer.formatDuration

/**
 * Scrollable settings card shown while no workout is active. Each control
 * applies immediately; MainViewModel clamps values and persists them.
 */
@Composable
fun SettingsPanel(
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onEditTime: (TimeField) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "WORKOUT SETTINGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        letterSpacing = 1.8.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Dial in your session",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface,
                    )
                }
                TextButton(
                    onClick = callbacks::resetDefaults,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.semantics {
                        contentDescription = "Reset workout settings to defaults"
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "RESET",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }

            SettingsDivider()
            RoundSetting(settings, callbacks, onEditTime)
            SettingsDivider()
            RoundsSetting(settings, callbacks)
            SettingsDivider()
            RestSetting(settings, callbacks, onEditTime)
            SettingsDivider()
            WarningSetting(settings, callbacks, onEditTime)
            SettingsDivider()
            CountdownSetting(settings, callbacks, onEditTime)
            SettingsDivider()
            ToggleSetting(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                title = "Sounds",
                subtitle = "Play bell and clapper cues",
                checked = settings.soundEnabled,
                toggleDescription = "Sound cues",
                onCheckedChange = callbacks::setSoundsEnabled,
            )
            SettingsDivider()
            ToggleSetting(
                icon = Icons.Rounded.Vibration,
                title = "Vibration",
                subtitle = "Vibrate on sound cues",
                checked = settings.vibrationEnabled,
                toggleDescription = "Vibration",
                onCheckedChange = callbacks::setVibrationEnabled,
            )
            SettingsDivider()
            ToggleSetting(
                icon = Icons.Rounded.Tune,
                title = "Advanced settings",
                subtitle = "Granular time pickers and interval backoff",
                checked = settings.advancedSettingsEnabled,
                toggleDescription = "Advanced settings",
                onCheckedChange = callbacks::setAdvancedSettingsEnabled,
            )
        }
    }
}

@Composable
private fun ToggleSetting(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    toggleDescription: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.semantics { contentDescription = toggleDescription },
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 15.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SettingHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: String,
    onValueClick: (() -> Unit)? = null,
    valueDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(21.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (onValueClick != null) {
            Surface(
                onClick = onValueClick,
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceContainerHigh,
                contentColor = colors.onSurface,
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.semantics {
                    contentDescription = valueDescription ?: "Edit $title"
                },
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoundSetting(
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onEditTime: (TimeField) -> Unit,
) {
    SettingHeader(
        icon = Icons.Rounded.Timer,
        title = "Round timer",
        subtitle = "Length of each round",
        value = formatDuration(settings.roundSeconds),
        onValueClick = if (settings.advancedSettingsEnabled) {
            { onEditTime(TimeField.ROUND) }
        } else {
            null
        },
        valueDescription = "Edit round timer",
    )
    // FlowRow lets the steppers drop onto a second line on narrow screens or
    // with large accessibility font scales instead of clipping.
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppSettings.ROUND_PRESETS_SECONDS.forEach { preset ->
                ChoiceChip(
                    label = formatDuration(preset),
                    selected = settings.roundSeconds == preset,
                    onClick = { callbacks.selectRoundPreset(preset) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StepButton(
                label = "-15",
                description = "Decrease round timer by 15 seconds",
                enabled = settings.roundSeconds > WorkoutConfig.MIN_ROUND_SECONDS,
                onClick = { callbacks.adjustRound(-AppSettings.ROUND_STEP_SECONDS) },
            )
            StepButton(
                label = "+15",
                description = "Increase round timer by 15 seconds",
                enabled = settings.roundSeconds < WorkoutConfig.MAX_ROUND_SECONDS,
                onClick = { callbacks.adjustRound(AppSettings.ROUND_STEP_SECONDS) },
            )
        }
    }
}

@Composable
private fun RoundsSetting(settings: AppSettings, callbacks: TimerCallbacks) {
    var editingRounds by remember { mutableStateOf(false) }
    SettingHeader(
        icon = Icons.Rounded.Repeat,
        title = "Rounds",
        subtitle = "Rounds in the workout",
        value = settings.rounds.toString(),
        onValueClick = if (settings.advancedSettingsEnabled) {
            { editingRounds = true }
        } else {
            null
        },
        valueDescription = "Edit rounds",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (settings.advancedSettingsEnabled) {
                "Any whole number of rounds"
            } else {
                "Any number of rounds"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        StepButton(
            label = "-1",
            description = "Decrease rounds by one",
            enabled = settings.rounds > 1,
            onClick = { callbacks.adjustRounds(-1) },
        )
        Spacer(Modifier.width(6.dp))
        StepButton(
            label = "+1",
            description = "Increase rounds by one",
            enabled = true,
            onClick = { callbacks.adjustRounds(1) },
        )
    }
    if (editingRounds) {
        RoundsEditorDialog(
            currentRounds = settings.rounds,
            onDismiss = { editingRounds = false },
            onConfirm = { rounds ->
                callbacks.adjustRounds(rounds - settings.rounds)
                editingRounds = false
            },
        )
    }
}

@Composable
private fun RoundsEditorDialog(
    currentRounds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var input by remember(currentRounds) { mutableStateOf(currentRounds.toString()) }
    val parsedRounds = input.toLongOrNull()
        ?.takeIf { it >= 1L }
        ?.coerceAtMost(Int.MAX_VALUE.toLong())
        ?.toInt()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rounds",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Enter any whole number of rounds.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Rounds",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                WholeNumberInputField(
                    value = input,
                    onValueChange = { value ->
                        input = value.filter(Char::isDigit).take(10)
                    },
                    placeholder = currentRounds.toString(),
                    description = "Rounds input",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsedRounds?.let(onConfirm) },
                enabled = parsedRounds != null,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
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
private fun RestSetting(
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onEditTime: (TimeField) -> Unit,
) {
    SettingHeader(
        icon = Icons.Rounded.Bedtime,
        title = "Rest between rounds",
        subtitle = "Recovery time after each round",
        value = formatDuration(settings.breakSeconds),
        onValueClick = if (settings.advancedSettingsEnabled) {
            { onEditTime(TimeField.REST) }
        } else {
            null
        },
        valueDescription = "Edit rest between rounds",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (settings.breakSeconds == 0) {
                "Back-to-back rounds"
            } else {
                "Up to ${formatDuration(WorkoutConfig.MAX_BREAK_SECONDS)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        StepButton(
            label = "-15",
            description = "Decrease rest between rounds by 15 seconds",
            enabled = settings.breakSeconds > 0,
            onClick = { callbacks.adjustBreak(-AppSettings.BREAK_STEP_SECONDS) },
        )
        Spacer(Modifier.width(6.dp))
        StepButton(
            label = "+15",
            description = "Increase rest between rounds by 15 seconds",
            enabled = settings.breakSeconds < WorkoutConfig.MAX_BREAK_SECONDS,
            onClick = { callbacks.adjustBreak(AppSettings.BREAK_STEP_SECONDS) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WarningSetting(
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onEditTime: (TimeField) -> Unit,
) {
    val advanced = settings.advancedSettingsEnabled
    val intervalMode = settings.warningMode == WarningMode.INTERVAL
    val maxWarning = (settings.roundSeconds - WorkoutConfig.MIN_WARNING_GAP_SECONDS)
        .coerceAtLeast(0)
        .coerceAtMost(WorkoutConfig.MAX_WARNING_SECONDS)
    val hint = when {
        settings.warningSeconds == 0 -> "No warning"
        intervalMode -> "Every ${settings.warningSeconds}s during the round"
        else -> "Up to ${formatDuration(maxWarning)}"
    }
    SettingHeader(
        icon = Icons.Rounded.NotificationsActive,
        title = if (intervalMode) "Warning interval" else "Warning backoff",
        subtitle = if (intervalMode) {
            "Double clapper every N seconds"
        } else {
            "Wooden clapper before the round ends"
        },
        value = if (settings.warningSeconds == 0) "0s" else "${settings.warningSeconds}s",
        onValueClick = if (advanced) {
            { onEditTime(TimeField.WARNING) }
        } else {
            null
        },
        valueDescription = "Edit warning backoff",
    )
    if (advanced) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoiceChip(
                label = "End of round",
                selected = settings.warningMode == WarningMode.END_OF_ROUND,
                onClick = { callbacks.selectWarningMode(WarningMode.END_OF_ROUND) },
            )
            ChoiceChip(
                label = "Every N seconds",
                selected = intervalMode,
                onClick = { callbacks.selectWarningMode(WarningMode.INTERVAL) },
            )
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (advanced) 10.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        StepButton(
            label = "-5",
            description = "Decrease warning backoff by 5 seconds",
            enabled = settings.warningSeconds > 0,
            onClick = { callbacks.adjustWarning(-AppSettings.WARNING_STEP_SECONDS) },
        )
        Spacer(Modifier.width(6.dp))
        StepButton(
            label = "+5",
            description = "Increase warning backoff by 5 seconds",
            enabled = settings.warningSeconds < maxWarning,
            onClick = { callbacks.adjustWarning(AppSettings.WARNING_STEP_SECONDS) },
        )
    }
}

@Composable
private fun CountdownSetting(
    settings: AppSettings,
    callbacks: TimerCallbacks,
    onEditTime: (TimeField) -> Unit,
) {
    SettingHeader(
        icon = Icons.Rounded.HourglassEmpty,
        title = "Start countdown",
        subtitle = "Lead-in before the first bell",
        value = formatDuration(settings.countdownSeconds),
        onValueClick = if (settings.advancedSettingsEnabled) {
            { onEditTime(TimeField.COUNTDOWN) }
        } else {
            null
        },
        valueDescription = "Edit start countdown",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (settings.countdownSeconds == 0) {
                "Starts immediately"
            } else {
                "Up to ${formatDuration(WorkoutConfig.MAX_COUNTDOWN_SECONDS)}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        StepButton(
            label = "-5",
            description = "Decrease start countdown by 5 seconds",
            enabled = settings.countdownSeconds > 0,
            onClick = { callbacks.adjustCountdown(-AppSettings.COUNTDOWN_STEP_SECONDS) },
        )
        Spacer(Modifier.width(6.dp))
        StepButton(
            label = "+5",
            description = "Increase start countdown by 5 seconds",
            enabled = settings.countdownSeconds < WorkoutConfig.MAX_COUNTDOWN_SECONDS,
            onClick = { callbacks.adjustCountdown(AppSettings.COUNTDOWN_STEP_SECONDS) },
        )
    }
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val containerColor = when {
        !enabled -> colors.surfaceContainerHigh.copy(alpha = 0.45f)
        selected -> colors.primary
        else -> colors.surfaceContainerHigh
    }
    val contentColor = when {
        !enabled -> colors.onSurface.copy(alpha = 0.35f)
        selected -> colors.onPrimary
        else -> colors.onSurface
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = if (!selected && enabled) {
            BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
        } else {
            null
        },
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun StepButton(
    label: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
            .semantics { contentDescription = description },
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) {
            colors.surfaceContainerHigh
        } else {
            colors.surfaceContainerHigh.copy(alpha = 0.45f)
        },
        contentColor = if (enabled) {
            colors.onSurface
        } else {
            colors.onSurface.copy(alpha = 0.35f)
        },
        border = if (enabled) {
            BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.65f))
        } else {
            null
        },
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
