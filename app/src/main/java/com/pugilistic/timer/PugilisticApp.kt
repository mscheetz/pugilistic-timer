package com.pugilistic.timer

import android.app.Application
import android.content.Context
import com.pugilistic.timer.data.SettingsRepository
import com.pugilistic.timer.timer.AndroidHaptics
import com.pugilistic.timer.timer.AndroidSoundPlayer
import com.pugilistic.timer.timer.Haptics
import com.pugilistic.timer.timer.SoundPlayer
import com.pugilistic.timer.timer.TimerController

/** Manual dependency container; the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val soundPlayer: SoundPlayer = AndroidSoundPlayer(appContext)
    val haptics: Haptics = AndroidHaptics(appContext)
    val timerController: TimerController = TimerController(soundPlayer, haptics)
}

class PugilisticApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
