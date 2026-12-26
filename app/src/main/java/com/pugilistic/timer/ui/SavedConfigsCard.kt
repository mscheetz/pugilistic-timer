package com.pugilistic.timer.ui

import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.widget.EditText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.insertTextAtCursor
import androidx.compose.ui.semantics.isEditable
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.pugilistic.timer.data.AccentColors
import com.pugilistic.timer.data.SavedTimerConfig
import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.formatDuration

/** Card that lists saved timer configurations and lets the user save/load/delete them. */
@Composable
fun SavedConfigsCard(
    savedConfigs: List<SavedTimerConfig>,
    callbacks: TimerCallbacks,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var showSaveDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SavedTimerConfig?>(null) }

    if (showSaveDialog) {
        SaveConfigDialog(
            existingNames = savedConfigs.map { it.name },
            onConfirm = { name ->
                showSaveDialog = false
                callbacks.saveCurrentConfig(name)
            },
            onDismiss = { showSaveDialog = false },
        )
    }

    pendingDelete?.let { config ->
        DeleteConfigDialog(
            configName = config.name,
            onConfirm = {
                pendingDelete = null
                callbacks.deleteSavedConfig(config.id)
            },
            onDismiss = { pendingDelete = null },
        )
    }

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
                        text = "SAVED TIMERS",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                        letterSpacing = 1.8.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Your configurations",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.onSurface,
                    )
                }
                TextButton(
                    onClick = { showSaveDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.semantics {
                        contentDescription = "Save current timer configuration"
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "SAVE",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
            }

            if (savedConfigs.isEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Save your current setup to reuse it later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.height(6.dp))
                savedConfigs.forEachIndexed { index, config ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            thickness = 1.dp,
                            color = colors.outlineVariant.copy(alpha = 0.5f),
                        )
                    }
                    SavedConfigRow(
                        config = config,
                        onApply = { callbacks.applySavedConfig(config.id) },
                        onDelete = { pendingDelete = config },
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedConfigRow(
    config: SavedTimerConfig,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onApply,
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            contentColor = colors.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Load ${config.name}"
                },
        ) {
            Row(
                modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(22.dp),
                    shape = CircleShape,
                    color = Color(config.accentColor),
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                    content = {},
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = config.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = configSummary(config),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(
            onClick = onDelete,
        ) {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = "Delete ${config.name}",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun SaveConfigDialog(
    existingNames: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var pendingOverwrite by remember { mutableStateOf<String?>(null) }
    val trimmed = name.trim()

    pendingOverwrite?.let { overwriteName ->
        OverwriteConfigDialog(
            configName = overwriteName,
            onConfirm = {
                pendingOverwrite = null
                onConfirm(overwriteName)
            },
            onDismiss = { pendingOverwrite = null },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Save,
                contentDescription = null,
                tint = colors.primary,
            )
        },
        title = {
            Text(
                text = "Save timer configuration",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column {
                Text(
                    text = "Name this round setup so you can load it again.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                NameInputField(
                    name = name,
                    onNameChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val duplicate = existingNames.any { it.equals(trimmed, ignoreCase = true) }
                    if (duplicate) {
                        pendingOverwrite = trimmed
                    } else {
                        onConfirm(trimmed)
                    }
                },
                enabled = trimmed.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = "SAVE CONFIG",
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
private fun DeleteConfigDialog(
    configName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = null,
                tint = colors.error,
            )
        },
        title = {
            Text(
                text = "Delete saved timer?",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = "Delete \"$configName\"? This can't be undone.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onError,
                ),
            ) {
                Text(
                    text = "DELETE",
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
private fun OverwriteConfigDialog(
    configName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Save,
                contentDescription = null,
                tint = colors.primary,
            )
        },
        title = {
            Text(
                text = "Overwrite saved timer?",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = "A saved timer named \"$configName\" already exists. Replace it with the current setup?",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = "OVERWRITE",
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
                    text = "KEEP EDITING",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    ),
                )
            }
        },
    )
}

/**
 * Dialog name input backed by a plain Android EditText. Keeping the cursor
 * animation out of Compose also keeps the dialog from blocking Compose tests
 * on the never-ending cursor-blink frame loop.
 */
@Composable
private fun NameInputField(
    name: String,
    onNameChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var editText by remember { mutableStateOf<EditText?>(null) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.8f)),
    ) {
        AndroidView(
            factory = { context ->
                EditText(context).apply {
                    background = null
                    isSingleLine = true
                    setPadding(0, 0, 0, 0)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    setTextColor(colors.onSurface.toArgb())
                    setHintTextColor(colors.onSurfaceVariant.toArgb())
                    hint = "e.g. Sparring rounds"
                    addTextChangedListener(
                        object : TextWatcher {
                            override fun beforeTextChanged(
                                s: CharSequence?,
                                start: Int,
                                count: Int,
                                after: Int,
                            ) = Unit

                            override fun onTextChanged(
                                s: CharSequence?,
                                start: Int,
                                before: Int,
                                count: Int,
                            ) = Unit

                            override fun afterTextChanged(s: Editable?) {
                                val value = s?.toString().orEmpty()
                                if (value != name) onNameChange(value)
                            }
                        },
                    )
                    editText = this
                }
            },
            update = { view ->
                if (view.text.toString() != name) {
                    view.setText(name)
                    view.setSelection(name.length)
                }
                view.setTextColor(colors.onSurface.toArgb())
                view.setHintTextColor(colors.onSurfaceVariant.toArgb())
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .semantics {
                    contentDescription = "Configuration name"
                    editableText = AnnotatedString(name)
                    isEditable = true
                    setText { newText ->
                        onNameChange(newText.text)
                        editText?.let {
                            it.setText(newText.text)
                            it.setSelection(newText.text.length)
                        }
                        true
                    }
                    insertTextAtCursor { newText ->
                        val updated = name + newText.text
                        onNameChange(updated)
                        editText?.let {
                            it.setText(updated)
                            it.setSelection(updated.length)
                        }
                        true
                    }
                    requestFocus { editText?.requestFocus() ?: false }
                    focused = editText?.isFocused == true
                },
        )
    }
}

internal fun configSummary(config: SavedTimerConfig): String {
    val roundsLabel = if (config.rounds == 1) "1 round" else "${config.rounds} rounds"
    return buildList {
        add(formatDuration(config.roundSeconds))
        add(roundsLabel)
        add(
            if (config.skipRest) {
                "rest skipped"
            } else {
                "${formatDuration(config.breakSeconds)} rest"
            },
        )
        add(
            if (config.warningMode == WarningMode.INTERVAL) {
                "${config.warningSeconds}s interval"
            } else {
                "${config.warningSeconds}s backoff"
            },
        )
        add("${formatDuration(config.countdownSeconds)} start")
        add(AccentColors.displayName(config.accentColor))
        if (!config.soundEnabled) add("Sound off")
        if (config.vibrationEnabled) add("Vibration on")
    }.joinToString(" · ")
}
