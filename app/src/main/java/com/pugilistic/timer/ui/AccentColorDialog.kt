package com.pugilistic.timer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pugilistic.timer.data.AccentColors
import com.pugilistic.timer.data.HsvColor

/**
 * Accent colour picker: accessible preset swatches plus an HSV panel (tap or
 * drag) and hue slider for custom shades. Changes preview locally and are
 * committed with Done.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccentColorDialog(
    currentColor: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val initial = remember(currentColor) { AccentColors.normalize(currentColor) }
    var draftColor by remember(currentColor) { mutableIntStateOf(initial) }
    var hsv by remember(currentColor) { mutableStateOf(AccentColors.toHsv(initial)) }

    fun chooseArgb(argb: Int) {
        val normalized = AccentColors.normalize(argb)
        draftColor = normalized
        hsv = AccentColors.toHsv(normalized)
    }

    fun chooseHsv(updated: HsvColor) {
        hsv = updated
        draftColor = AccentColors.hsvToArgb(updated.hue, updated.saturation, updated.value)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Accent color",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color(draftColor))
                            .border(1.dp, colors.outlineVariant, CircleShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = AccentColors.displayName(draftColor),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = AccentColors.hex(draftColor),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (!AccentColors.isDefault(draftColor)) {
                        TextButton(
                            onClick = { chooseArgb(AccentColors.DEFAULT_ARGB) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 10.dp,
                                vertical = 4.dp,
                            ),
                        ) {
                            Text(
                                text = "RESET TO RED",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(text = "PRESETS")
                    FlowRow(
                        maxItemsInEachRow = 4,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AccentColors.presets.forEach { preset ->
                            PresetSwatch(
                                name = preset.name,
                                argb = preset.argb,
                                selected = draftColor == preset.argb,
                                onClick = { chooseArgb(preset.argb) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(text = "CUSTOM")
                    SaturationValuePanel(
                        hue = hsv.hue,
                        saturation = hsv.saturation,
                        value = hsv.value,
                        onChange = { saturation, value ->
                            chooseHsv(hsv.copy(saturation = saturation, value = value))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                    )
                    HueSlider(
                        hue = hsv.hue,
                        onChange = { hue -> chooseHsv(hsv.copy(hue = hue)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(draftColor) },
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = "DONE",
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
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PresetSwatch(
    name: String,
    argb: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val checkTint = Color(AccentColors.bestOnColor(argb, AccentColors.LIGHT_ON_ACCENT_ARGB))
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) colors.onSurface else colors.outlineVariant,
                shape = CircleShape,
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { contentDescription = "$name accent" },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = checkTint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SaturationValuePanel(
    hue: Float,
    saturation: Float,
    value: Float,
    onChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hueColor = Color(AccentColors.hsvToArgb(hue, 1f, 1f))
    val currentOnChange by rememberUpdatedState(onChange)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .background(Brush.horizontalGradient(listOf(Color.White, hueColor)))
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnChange(
                        (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                        (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                    )
                }
            }
            .pointerInput(Unit) {
                fun emit(offset: Offset) {
                    currentOnChange(
                        (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                        (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f),
                    )
                }
                detectDragGestures(
                    onDragStart = { offset -> emit(offset) },
                    onDrag = { change, _ ->
                        change.consume()
                        emit(change.position)
                    },
                )
            }
            .semantics { contentDescription = "Saturation and brightness" },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(
                x = saturation.coerceIn(0f, 1f) * size.width,
                y = (1f - value.coerceIn(0f, 1f)) * size.height,
            )
            val radius = 11.dp.toPx()
            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = radius,
                center = center,
                style = Stroke(width = 4.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }
    }
}

@Composable
private fun HueSlider(
    hue: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val normalizedHue = ((hue % 360f) + 360f) % 360f
    val rainbow = listOf(
        Color.Red,
        Color.Yellow,
        Color.Green,
        Color.Cyan,
        Color.Blue,
        Color.Magenta,
        Color.Red,
    )

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                fun emit(x: Float) {
                    val inset = 12.dp.toPx()
                    val usableWidth = (size.width - 2f * inset).coerceAtLeast(1f)
                    currentOnChange(((x - inset) / usableWidth).coerceIn(0f, 1f) * 360f)
                }
                detectTapGestures { offset -> emit(offset.x) }
            }
            .pointerInput(Unit) {
                fun emit(x: Float) {
                    val inset = 12.dp.toPx()
                    val usableWidth = (size.width - 2f * inset).coerceAtLeast(1f)
                    currentOnChange(((x - inset) / usableWidth).coerceIn(0f, 1f) * 360f)
                }
                detectDragGestures(
                    onDragStart = { offset -> emit(offset.x) },
                    onDrag = { change, _ ->
                        change.consume()
                        emit(change.position.x)
                    },
                )
            }
            .semantics {
                contentDescription = "Hue"
                progressBarRangeInfo = ProgressBarRangeInfo(normalizedHue, 0f..360f)
                setProgress { target ->
                    currentOnChange(target.coerceIn(0f, 360f))
                    true
                }
            },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val inset = 12.dp.toPx()
            val trackHeight = 14.dp.toPx()
            val trackTop = (size.height - trackHeight) / 2f
            val trackWidth = (size.width - 2f * inset).coerceAtLeast(1f)

            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = rainbow,
                    startX = inset,
                    endX = size.width - inset,
                ),
                topLeft = Offset(inset, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f),
            )

            val center = Offset(
                x = inset + (normalizedHue / 360f) * trackWidth,
                y = size.height / 2f,
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.2f),
                radius = 12.dp.toPx(),
                center = Offset(center.x, center.y + 1.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = 12.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = Color(AccentColors.hsvToArgb(normalizedHue, 1f, 1f)),
                radius = 9.dp.toPx(),
                center = center,
            )
        }
    }
}
