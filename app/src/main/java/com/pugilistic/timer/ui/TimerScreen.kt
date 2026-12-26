package com.pugilistic.timer.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pugilistic.timer.R
import com.pugilistic.timer.data.AccentColors
import com.pugilistic.timer.data.AppSettings
import com.pugilistic.timer.data.SavedTimerConfig
import com.pugilistic.timer.data.ThemeMode
import com.pugilistic.timer.timer.TimerPhase
import com.pugilistic.timer.timer.TimerSnapshot

/**
 * Single-screen experience: the hero card is always visible, while workout
 * settings appear beneath it whenever the timer is idle.
 */
@Composable
fun TimerScreen(
    settings: AppSettings,
    state: TimerSnapshot,
    callbacks: TimerCallbacks,
    savedConfigs: List<SavedTimerConfig> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    var showEndDialog by rememberSaveable { mutableStateOf(false) }
    var showAccentDialog by rememberSaveable { mutableStateOf(false) }
    var askedForNotifications by rememberSaveable { mutableStateOf(false) }
    var fullscreenRequested by rememberSaveable { mutableStateOf(false) }
    var editingTimeField by remember { mutableStateOf<TimeField?>(null) }
    val isFullscreen = fullscreenRequested && state.isActive

    // The launcher is required to show the system dialog on Android 13+.
    // The workout starts immediately either way; if permission is denied the
    // timer still runs, only the notification is hidden by the system.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val requestStart: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !askedForNotifications &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            askedForNotifications = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        callbacks.startWorkout()
    }

    if (showEndDialog) {
        EndWorkoutDialog(
            onConfirm = {
                showEndDialog = false
                callbacks.endWorkout()
            },
            onDismiss = { showEndDialog = false },
        )
    }

    if (showAccentDialog) {
        AccentColorDialog(
            currentColor = settings.accentColor,
            onDismiss = { showAccentDialog = false },
            onConfirm = { color ->
                showAccentDialog = false
                callbacks.selectAccentColor(color)
            },
        )
    }

    editingTimeField?.let { field ->
        TimeEditorDialog(
            field = field,
            settings = settings,
            callbacks = callbacks,
            onDismiss = { editingTimeField = null },
        )
    }

    // Full screen only exists while a workout is active. If the workout ends
    // (finished or reset), drop back to the normal screen automatically.
    LaunchedEffect(state.isActive) {
        if (!state.isActive) fullscreenRequested = false
    }

    BackHandler(enabled = isFullscreen) {
        fullscreenRequested = false
    }

    // Hide the system bars and keep the display awake while in full screen;
    // restore both when leaving, including on Activity disposal or backgrounding.
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(isFullscreen, lifecycleOwner) {
        val window = view.context.findActivity()?.window
        if (window == null) {
            onDispose { }
        } else {
            fun applyImmersive(immersive: Boolean) {
                val controller = WindowCompat.getInsetsController(window, view)
                if (immersive) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) applyImmersive(isFullscreen)
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            applyImmersive(isFullscreen)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                if (isFullscreen) applyImmersive(false)
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(state.phase) {
        // Each phase switch is a new screen context (idle -> active -> idle),
        // so always start it from the top.
        scrollState.scrollTo(0)
    }

    if (isFullscreen) {
        FullscreenTimer(
            settings = settings,
            state = state,
            callbacks = callbacks,
            onRequestEnd = { showEndDialog = true },
            onRestore = { fullscreenRequested = false },
            modifier = modifier,
        )
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding(),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                TopBar(
                    themeMode = settings.themeMode,
                    accentColor = settings.accentColor,
                    onThemeSelected = callbacks::selectTheme,
                    onAccentClick = { showAccentDialog = true },
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    TimerHero(
                        settings = settings,
                        state = state,
                        callbacks = callbacks,
                        onRequestStart = requestStart,
                        onRequestEnd = { showEndDialog = true },
                        onEnterFullscreen = { fullscreenRequested = true },
                        onEditRoundTime = if (settings.advancedSettingsEnabled) {
                            { editingTimeField = TimeField.ROUND }
                        } else {
                            null
                        },
                    )

                    if (state.phase == TimerPhase.IDLE) {
                        SettingsPanel(
                            settings = settings,
                            callbacks = callbacks,
                            onEditTime = { editingTimeField = it },
                        )
                        SavedConfigsCard(
                            savedConfigs = savedConfigs,
                            callbacks = callbacks,
                        )
                        AppVersionLabel()
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    themeMode: ThemeMode,
    accentColor: Int,
    onThemeSelected: (ThemeMode) -> Unit,
    onAccentClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_boxing_glove),
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "PUGILISTIC",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                ),
                color = colors.onBackground,
                maxLines = 1,
            )
            Text(
                text = "ROUND TIMER",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.2.sp),
                color = colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        AccentButton(accentColor = accentColor, onClick = onAccentClick)
        Spacer(Modifier.width(8.dp))
        ThemeMenu(themeMode = themeMode, onThemeSelected = onThemeSelected)
    }
}

@Composable
private fun AccentButton(
    accentColor: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        contentColor = colors.primary,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier
            .size(44.dp)
            .semantics {
                contentDescription =
                    "Accent color: ${AccentColors.displayName(accentColor)}. Tap to change."
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Palette,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun ThemeMenu(
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    Box {
        Surface(
            onClick = { expanded = true },
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    contentDescription = "Theme: ${themeLabel(themeMode)}. Tap to change."
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = themeIcon(themeMode),
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surfaceContainerHigh,
        ) {
            ThemeMode.entries.forEach { mode ->
                val selected = mode == themeMode
                DropdownMenuItem(
                    text = {
                        Text(
                            text = themeLabel(mode),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = themeIcon(mode),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        expanded = false
                        onThemeSelected(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun EndWorkoutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = null,
                tint = colors.error,
            )
        },
        title = {
            Text(
                text = "End this workout?",
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Text(
                text = "The timer will stop and your round settings will be available again.",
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
                    text = "END WORKOUT",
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
                    text = "KEEP GOING",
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
private fun AppVersionLabel() {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.0"
    }
    Text(
        text = "Version $versionName",
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
    )
}

private fun themeIcon(mode: ThemeMode): ImageVector = when (mode) {
    ThemeMode.SYSTEM -> Icons.Rounded.Contrast
    ThemeMode.LIGHT -> Icons.Rounded.LightMode
    ThemeMode.DARK -> Icons.Rounded.DarkMode
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "System default"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
