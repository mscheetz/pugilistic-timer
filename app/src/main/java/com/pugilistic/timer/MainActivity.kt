package com.pugilistic.timer

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pugilistic.timer.ui.MainViewModel
import com.pugilistic.timer.ui.PugilisticTheme
import com.pugilistic.timer.ui.TimerScreen
import com.pugilistic.timer.ui.shouldUseDarkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.factory((application as PugilisticApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val savedConfigs by viewModel.savedConfigs.collectAsStateWithLifecycle()
            val timerState by viewModel.timerState.collectAsStateWithLifecycle()
            val darkTheme = shouldUseDarkTheme(settings.themeMode)

            PugilisticTheme(
                darkTheme = darkTheme,
                accentColor = settings.accentColor,
            ) {
                val view = LocalView.current
                SideEffect {
                    val window = (view.context as? Activity)?.window ?: return@SideEffect
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }

                TimerScreen(
                    settings = settings,
                    state = timerState,
                    callbacks = viewModel,
                    savedConfigs = savedConfigs,
                )
            }
        }
    }
}
