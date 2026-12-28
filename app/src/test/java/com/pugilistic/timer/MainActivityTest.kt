package com.pugilistic.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Looper
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.pugilistic.timer.timer.TimerPhase
import com.pugilistic.timer.timer.WarningMode
import com.pugilistic.timer.timer.TimerService
import java.time.Duration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowPowerManager

/**
 * End-to-end JVM tests around the real MainActivity, ViewModel, persistent
 * settings, foreground TimerService, notification, and wake lock.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MainActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private val app: PugilisticApp
        get() = composeRule.activity.application as PugilisticApp

    private fun activeNotification(id: Int): Notification? {
        val manager = app.getSystemService(NotificationManager::class.java)
        return shadowOf(manager).activeNotifications
            .firstOrNull { it.id == id }
            ?.notification
    }

    @Test
    fun launch_showsIdleTimerWithDefaults() {
        composeRule.onNodeWithText("START WORKOUT").assertIsDisplayed()
        composeRule.onNodeWithText("5 rounds · 1:00 rest · 0:10 countdown").assertIsDisplayed()
    }

    @Test
    fun startButton_submitsForegroundServiceIntentWithDefaults() {
        composeRule.onNodeWithText("START WORKOUT").performClick()
        composeRule.waitForIdle()

        val intent = shadowOf(app).nextStartedService
        assertNotNull(intent)
        assertEquals("com.pugilistic.timer.action.START_WORKOUT", intent.action)
        assertEquals(180, intent.getIntExtra("round_seconds", -1))
        assertEquals(10, intent.getIntExtra("warning_seconds", -1))
        assertEquals(10, intent.getIntExtra("countdown_seconds", -1))
        assertEquals(5, intent.getIntExtra("rounds", -1))
        assertEquals(60, intent.getIntExtra("break_seconds", -1))
    }

    @Test
    fun startPauseResumeEnd_updatesUiNotificationWakeLockAndService() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        composeRule.waitForIdle()

        // 1. Start from the UI and deliver the captured intent to a real service instance.
        composeRule.onNodeWithText("START WORKOUT").performClick()
        composeRule.waitForIdle()
        val startIntent = shadowOf(app).nextStartedService
        assertNotNull(startIntent)

        val serviceController = Robolectric.buildService(TimerService::class.java).create()
        val service = serviceController.get()
        try {
            assertEquals(Service.START_NOT_STICKY, service.onStartCommand(startIntent, 0, 1))
            composeRule.waitForIdle()

            val controller = app.container.timerController
            val shadowService = shadowOf(service)
            val notificationManager = app.getSystemService(NotificationManager::class.java)

            composeRule.onNodeWithText("GET READY").assertIsDisplayed()
            composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()
            assertEquals(TimerPhase.COUNTDOWN, controller.state.value.phase)
            assertTrue(controller.state.value.isRunning)

            assertEquals(1001, shadowService.lastForegroundNotificationId)
            val foregroundTypeField = shadowService.javaClass
                .getDeclaredField("foregroundServiceType")
                .apply { isAccessible = true }
            assertEquals(
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                foregroundTypeField.getInt(shadowService),
            )
            val initialNotification = activeNotification(1001)
            assertNotNull(initialNotification)
            assertEquals("Get ready", initialNotification!!.extras.getString(Notification.EXTRA_TITLE))
            assertEquals("0:10 until Round 1", initialNotification.extras.getString(Notification.EXTRA_TEXT))
            assertEquals(2, initialNotification.actions.size)
            assertEquals("Pause", initialNotification.actions[0].title.toString())
            assertEquals("End", initialNotification.actions[1].title.toString())

            assertNotNull(ShadowPowerManager.getLatestWakeLock())
            assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
            assertFalse(shadowService.isStoppedBySelf)

            // 2. Pause from the UI: notification and wake lock follow.
            composeRule.onNodeWithText("PAUSE").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
            composeRule.onNodeWithText("RESUME").assertIsDisplayed()
            assertTrue(controller.state.value.isPaused)
            assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)

            val pausedNotification = activeNotification(1001)
            assertNotNull(pausedNotification)
            assertEquals("Countdown paused", pausedNotification!!.extras.getString(Notification.EXTRA_TITLE))
            assertEquals("0:10 until Round 1", pausedNotification.extras.getString(Notification.EXTRA_TEXT))
            assertEquals("Resume", pausedNotification.actions[0].title.toString())
            assertFalse(shadowService.isStoppedBySelf)

            // 3. Resume: timer and wake lock come back.
            composeRule.onNodeWithText("RESUME").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("GET READY").assertIsDisplayed()
            assertFalse(controller.state.value.isPaused)
            assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
            val resumedNotification = activeNotification(1001)
            assertNotNull(resumedNotification)
            assertEquals("Get ready", resumedNotification!!.extras.getString(Notification.EXTRA_TITLE))

            // 4. End with confirmation: service tears down and notification is removed.
            composeRule.onNodeWithText("END").performClick()
            composeRule.onNodeWithText("END WORKOUT").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithText("START WORKOUT").assertIsDisplayed()
            assertEquals(TimerPhase.IDLE, controller.state.value.phase)
            assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
            assertTrue(shadowService.isStoppedBySelf)
            assertTrue(shadowService.isForegroundStopped)
            assertNull(activeNotification(1001))
        } finally {
            serviceController.destroy()
        }
    }

    @Test
    fun workoutFinishingInService_showsCompletionNotificationAndFinishedUi() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        composeRule.waitForIdle()

        // One 15-second round, no countdown, no rest: finishing takes 15 seconds.
        val startIntent = Intent(app, TimerService::class.java).apply {
            action = "com.pugilistic.timer.action.START_WORKOUT"
            putExtra("round_seconds", 15)
            putExtra("warning_seconds", 5)
            putExtra("countdown_seconds", 0)
            putExtra("rounds", 1)
            putExtra("break_seconds", 0)
        }

        val serviceController = Robolectric.buildService(TimerService::class.java).create()
        val service = serviceController.get()
        try {
            assertEquals(Service.START_NOT_STICKY, service.onStartCommand(startIntent, 0, 1))
            composeRule.waitForIdle()

            composeRule.onNodeWithText("ROUND 1 OF 1").assertIsDisplayed()
            composeRule.onNodeWithText("Warning in 0:10").assertIsDisplayed()
            assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)

            // Enter full screen; finishing the workout must drop back to the normal screen.
            composeRule.onNodeWithContentDescription("Enter full screen").performClick()
            composeRule.onNodeWithText("RESTORE SIZE").assertIsDisplayed()
            composeRule.onNodeWithText("PUGILISTIC").assertDoesNotExist()

            // Let the main looper and the monotonic clock run past the closing bell.
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(16))
            composeRule.waitForIdle()

            val controller = app.container.timerController
            val shadowService = shadowOf(service)
            assertEquals(TimerPhase.FINISHED, controller.state.value.phase)
            assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
            assertTrue(shadowService.isStoppedBySelf)
            assertTrue(shadowService.isForegroundStopped)

            composeRule.onNodeWithText("RESTORE SIZE").assertDoesNotExist()
            composeRule.onNodeWithText("PUGILISTIC").assertIsDisplayed()
            composeRule.onNodeWithText("WORKOUT COMPLETE").assertIsDisplayed()
            composeRule.onNodeWithText("1 round in the books. Nice work.").assertIsDisplayed()
            composeRule.onNodeWithText("GO AGAIN").assertIsDisplayed()
            composeRule.onNodeWithText("ONE MORE ROUND").assertIsDisplayed()
            composeRule.onNodeWithText("ADJUST SETTINGS").assertIsDisplayed()

            // Ongoing notification is gone; a dismissible completion notification remains.
            assertNull(activeNotification(1001))
            val completion = activeNotification(1002)
            assertNotNull(completion)
            assertEquals("Workout complete", completion!!.extras.getString(Notification.EXTRA_TITLE))
            assertEquals("1 round complete. Nice work.", completion.extras.getString(Notification.EXTRA_TEXT))
            assertTrue(completion.flags and Notification.FLAG_AUTO_CANCEL != 0)
        } finally {
            serviceController.destroy()
        }
    }

    @Test
    fun fullscreenMode_pauseResumeRestoreSizeAndEndWorkflow() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        composeRule.waitForIdle()

        val startIntent = Intent(app, TimerService::class.java).apply {
            action = "com.pugilistic.timer.action.START_WORKOUT"
            putExtra("round_seconds", 30)
            putExtra("warning_seconds", 10)
            putExtra("countdown_seconds", 0)
            putExtra("rounds", 2)
            putExtra("break_seconds", 20)
        }
        val serviceController = Robolectric.buildService(TimerService::class.java).create()
        val service = serviceController.get()
        try {
            service.onStartCommand(startIntent, 0, 1)
            composeRule.waitForIdle()

            val controller = app.container.timerController
            val shadowService = shadowOf(service)
            composeRule.onNodeWithText("ROUND 1 OF 2").assertIsDisplayed()

            // Enter full screen.
            composeRule.onNodeWithContentDescription("Enter full screen").performClick()
            composeRule.onNodeWithText("RESTORE SIZE").assertIsDisplayed()
            composeRule.onNodeWithText("PAUSE").assertIsDisplayed()
            composeRule.onNodeWithText("END").assertIsDisplayed()
            composeRule.onNodeWithText("PUGILISTIC").assertDoesNotExist()
            composeRule.onNodeWithText("WORKOUT SETTINGS").assertDoesNotExist()

            // Pause in full screen: Resume takes Pause's place, other controls stay.
            composeRule.onNodeWithText("PAUSE").performClick()
            composeRule.waitForIdle()
            assertTrue(controller.state.value.isPaused)
            composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
            composeRule.onNodeWithText("RESUME").assertIsDisplayed()
            composeRule.onNodeWithText("Round 1 of 2 paused").assertIsDisplayed()
            composeRule.onNodeWithText("END").assertIsDisplayed()
            composeRule.onNodeWithText("RESTORE SIZE").assertIsDisplayed()

            // Restore size while paused returns to the regular screen, still paused.
            composeRule.onNodeWithContentDescription("Restore timer size").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("RESTORE SIZE").assertDoesNotExist()
            composeRule.onNodeWithText("PUGILISTIC").assertIsDisplayed()
            composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
            composeRule.onNodeWithText("RESUME").assertIsDisplayed()
            composeRule.onNodeWithContentDescription("Enter full screen").assertExists()

            // Go full screen again, resume, then end through the confirmation dialog.
            composeRule.onNodeWithContentDescription("Enter full screen").performClick()
            composeRule.onNodeWithText("RESTORE SIZE").assertIsDisplayed()
            composeRule.onNodeWithText("RESUME").performClick()
            composeRule.waitForIdle()
            assertFalse(controller.state.value.isPaused)

            composeRule.onNodeWithText("END").performClick()
            composeRule.onNodeWithText("End this workout?").assertIsDisplayed()
            composeRule.onNodeWithText("END WORKOUT").performClick()
            composeRule.waitForIdle()

            // Ending resets the workout and exits full screen automatically.
            assertEquals(TimerPhase.IDLE, controller.state.value.phase)
            composeRule.onNodeWithText("RESTORE SIZE").assertDoesNotExist()
            composeRule.onNodeWithText("START WORKOUT").assertIsDisplayed()
            composeRule.onNodeWithText("PUGILISTIC").assertIsDisplayed()
            assertTrue(shadowService.isStoppedBySelf)
            assertTrue(shadowService.isForegroundStopped)
            assertNull(activeNotification(1001))
        } finally {
            serviceController.destroy()
        }
    }

    @Test
    fun notificationActions_pauseResumeAndEndTheWorkout() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        composeRule.waitForIdle()

        val startIntent = Intent(app, TimerService::class.java).apply {
            action = "com.pugilistic.timer.action.START_WORKOUT"
            putExtra("round_seconds", 30)
            putExtra("warning_seconds", 10)
            putExtra("countdown_seconds", 0)
            putExtra("rounds", 2)
            putExtra("break_seconds", 20)
        }
        val serviceController = Robolectric.buildService(TimerService::class.java).create()
        val service = serviceController.get()
        try {
            service.onStartCommand(startIntent, 0, 1)
            composeRule.waitForIdle()

            val controller = app.container.timerController
            val shadowService = shadowOf(service)
            composeRule.onNodeWithText("ROUND 1 OF 2").assertIsDisplayed()
            assertEquals("Round 1 of 2", activeNotification(1001)!!.extras.getString(Notification.EXTRA_TITLE))
            assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)

            // Pause action from the notification.
            val pause = Intent(app, TimerService::class.java)
                .setAction("com.pugilistic.timer.action.PAUSE_WORKOUT")
            service.onStartCommand(pause, 0, 2)
            composeRule.waitForIdle()

            assertTrue(controller.state.value.isPaused)
            assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
            composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
            composeRule.onNodeWithText("Round 1 of 2 paused").assertIsDisplayed()
            val pausedNotification = activeNotification(1001)!!
            assertEquals("Paused · Round 1 of 2", pausedNotification.extras.getString(Notification.EXTRA_TITLE))
            assertEquals("Resume", pausedNotification.actions[0].title.toString())

            // Resume action from the notification.
            val resume = Intent(app, TimerService::class.java)
                .setAction("com.pugilistic.timer.action.RESUME_WORKOUT")
            service.onStartCommand(resume, 0, 3)
            composeRule.waitForIdle()

            assertFalse(controller.state.value.isPaused)
            assertTrue(ShadowPowerManager.getLatestWakeLock().isHeld)
            composeRule.onNodeWithText("ROUND 1 OF 2").assertIsDisplayed()
            assertEquals("Round 1 of 2", activeNotification(1001)!!.extras.getString(Notification.EXTRA_TITLE))

            // End action from the notification (no UI confirmation needed there).
            val stop = Intent(app, TimerService::class.java)
                .setAction("com.pugilistic.timer.action.STOP_WORKOUT")
            service.onStartCommand(stop, 0, 4)
            composeRule.waitForIdle()

            assertEquals(TimerPhase.IDLE, controller.state.value.phase)
            assertFalse(ShadowPowerManager.getLatestWakeLock().isHeld)
            assertTrue(shadowService.isStoppedBySelf)
            assertTrue(shadowService.isForegroundStopped)
            assertNull(activeNotification(1001))
            composeRule.onNodeWithText("START WORKOUT").assertIsDisplayed()
        } finally {
            serviceController.destroy()
        }
    }

    @Test
    fun settingsChangesAndReset_flowThroughViewModelToIdleTimerConfig() {
        composeRule.onNodeWithText("5:00").performScrollTo().performClick()
        composeRule.onAllNodesWithText("5:00").assertCountEquals(3)
        assertEquals(300, app.container.timerController.state.value.config.roundSeconds)

        composeRule.onNodeWithContentDescription("Increase rounds by one")
            .performScrollTo()
            .performClick()
        assertEquals(6, app.container.timerController.state.value.config.rounds)

        composeRule.onNodeWithContentDescription("Increase warning backoff by 5 seconds")
            .performScrollTo()
            .performClick()
        assertEquals(15, app.container.timerController.state.value.config.warningSeconds)

        composeRule.onNodeWithContentDescription("Reset workout settings to defaults")
            .performScrollTo()
            .performClick()

        composeRule.onAllNodesWithText("3:00").assertCountEquals(3)
        composeRule.onNodeWithText("5 rounds · 1:00 rest · 0:10 countdown").assertExists()
        val resetConfig = app.container.timerController.state.value.config
        assertEquals(180, resetConfig.roundSeconds)
        assertEquals(10, resetConfig.warningSeconds)
        assertEquals(10, resetConfig.countdownSeconds)
        assertEquals(5, resetConfig.rounds)
        assertEquals(60, resetConfig.breakSeconds)
        assertTrue(resetConfig.soundEnabled)
        assertFalse(resetConfig.vibrationEnabled)
    }

    @Test
    fun soundAndVibrationToggles_flowThroughSettingsAndServiceIntent() {
        composeRule.onNodeWithContentDescription("Sound cues").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Vibration").performScrollTo().performClick()

        val config = app.container.timerController.state.value.config
        assertFalse(config.soundEnabled)
        assertTrue(config.vibrationEnabled)

        composeRule.onNodeWithText("START WORKOUT").performScrollTo().performClick()
        composeRule.waitForIdle()

        val intent = shadowOf(app).nextStartedService
        assertNotNull(intent)
        assertFalse(intent!!.getBooleanExtra("sound_enabled", true))
        assertTrue(intent.getBooleanExtra("vibration_enabled", false))
    }

    @Test
    fun savedConfig_saveApplyDeleteAndPersistThroughViewModel() {
        composeRule.onNodeWithText("5:00").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Increase rounds by one")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithContentDescription("Sound cues").performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Vibration").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription("Save current timer configuration")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithContentDescription("Configuration name").performTextInput("Sparring")
        composeRule.onNodeWithText("SAVE CONFIG").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sparring").performScrollTo().assertIsDisplayed()

        val stored = runBlocking {
            withTimeout(5_000L) {
                app.container.settingsRepository.savedConfigs.first { it.size == 1 }
            }
        }.single()
        assertEquals("Sparring", stored.name)
        assertEquals(300, stored.roundSeconds)
        assertEquals(6, stored.rounds)
        assertFalse(stored.soundEnabled)
        assertTrue(stored.vibrationEnabled)

        composeRule.onNodeWithContentDescription("Reset workout settings to defaults")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithContentDescription("Load Sparring")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        val appliedConfig = app.container.timerController.state.value.config
        assertEquals(300, appliedConfig.roundSeconds)
        assertEquals(6, appliedConfig.rounds)
        assertFalse(appliedConfig.soundEnabled)
        assertTrue(appliedConfig.vibrationEnabled)

        // The applied configuration is persisted as the most recent settings.
        val persistedSettings = runBlocking {
            withTimeout(5_000L) {
                app.container.settingsRepository.settings.first {
                    it.roundSeconds == 300 && it.rounds == 6
                }
            }
        }
        assertFalse(persistedSettings.soundEnabled)
        assertTrue(persistedSettings.vibrationEnabled)

        composeRule.onNodeWithContentDescription("Delete Sparring")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Delete saved timer?").assertIsDisplayed()
        composeRule.onNodeWithText("DELETE").performClick()
        composeRule.waitForIdle()
        val remaining = runBlocking {
            withTimeout(5_000L) {
                app.container.settingsRepository.savedConfigs.first { it.isEmpty() }
            }
        }
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun advancedSettings_intervalWarningFlowsThroughSettingsAndServiceIntent() {
        composeRule.onNodeWithContentDescription("Advanced settings")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithText("Every N seconds")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(
            WarningMode.INTERVAL,
            app.container.timerController.state.value.config.warningMode,
        )

        composeRule.onNodeWithText("START WORKOUT").performScrollTo().performClick()
        composeRule.waitForIdle()

        val intent = shadowOf(app).nextStartedService
        assertNotNull(intent)
        assertEquals("interval", intent!!.getStringExtra("warning_mode"))
        assertEquals(10, intent.getIntExtra("warning_seconds", -1))
    }
}
