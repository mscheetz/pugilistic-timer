package com.pugilistic.timer.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.pugilistic.timer.MainActivity
import com.pugilistic.timer.PugilisticApp
import com.pugilistic.timer.R
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps an ongoing workout alive in the background.
 *
 * The service owns three things while the timer is running:
 *  - a mediaPlayback foreground notification with Pause/Resume and End actions,
 *  - a partial wake lock so bells and clappers fire on time with the screen off,
 *  - the service lifecycle itself, tearing down when the workout ends.
 *
 * Timing still lives in [TimerController]; this class only reacts to its state.
 */
class TimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var controller: TimerController
    private lateinit var notificationManager: NotificationManagerCompat

    private var isForeground = false
    private var lastOngoingKey: String? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        controller = (application as PugilisticApp).container.timerController
        notificationManager = NotificationManagerCompat.from(this)
        createNotificationChannels()

        serviceScope.launch {
            controller.state.collect { state -> handleState(state) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val config = intent.toWorkoutConfig()
                if (config != null && !controller.state.value.isActive) {
                    notificationManager.cancel(COMPLETION_NOTIFICATION_ID)
                    controller.start(config)
                }
                val state = controller.state.value
                if (state.isActive) {
                    promoteToForeground(state)
                } else {
                    stopSelf(startId)
                }
            }

            ACTION_PAUSE -> {
                controller.pause()
                ensureForegroundIfActive(startId)
            }

            ACTION_RESUME -> {
                controller.resume()
                ensureForegroundIfActive(startId)
            }

            ACTION_ONE_MORE_ROUND -> {
                notificationManager.cancel(COMPLETION_NOTIFICATION_ID)
                controller.oneMoreRound()
                val state = controller.state.value
                if (state.isActive) {
                    promoteToForeground(state)
                } else {
                    stopSelf(startId)
                }
            }

            ACTION_STOP -> {
                controller.end()
                // The state collector normally tears the service down on IDLE;
                // do it here too so a notification tap can never leave a ghost.
                if (!controller.state.value.isActive) {
                    releaseWakeLock()
                    if (isForeground) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        isForeground = false
                    }
                    stopSelf(startId)
                }
            }

            else -> {
                // Restarted without a command (or an unknown action): only stay
                // alive if a workout is actually active in this process.
                if (!controller.state.value.isActive) stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        // If the service is torn down while a workout is still active (for
        // example, the system stopped the service), end the workout instead of
        // leaving an invisible timer running without its notification.
        if (::controller.isInitialized && controller.state.value.isActive) {
            controller.end()
        }
        serviceScope.cancel()
        releaseWakeLock()
        if (isForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForeground = false
        }
        super.onDestroy()
    }

    private fun promoteToForeground(state: TimerSnapshot) {
        val foregroundType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            ONGOING_NOTIFICATION_ID,
            buildOngoingNotification(state),
            foregroundType,
        )
        isForeground = true
        lastOngoingKey = ongoingNotificationKey(state)
        updateWakeLock(state)
    }

    private fun ensureForegroundIfActive(startId: Int) {
        val state = controller.state.value
        when {
            !state.isActive -> stopSelf(startId)
            !isForeground -> promoteToForeground(state)
        }
    }

    private fun handleState(state: TimerSnapshot) {
        if (!isForeground) return

        when {
            state.phase == TimerPhase.FINISHED -> completeWorkout(state)

            !state.isActive -> {
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                isForeground = false
                lastOngoingKey = null
                stopSelf()
            }

            else -> {
                updateWakeLock(state)
                val key = ongoingNotificationKey(state)
                if (key != lastOngoingKey) {
                    lastOngoingKey = key
                    if (notificationManager.areNotificationsEnabled()) {
                        runCatching {
                            notificationManager.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(state))
                        }
                    }
                }
            }
        }
    }

    private fun completeWorkout(state: TimerSnapshot) {
        releaseWakeLock()
        if (isForeground) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            isForeground = false
        }
        lastOngoingKey = null
        showCompletionNotification(state)
        stopSelf()
    }

    private fun updateWakeLock(state: TimerSnapshot) {
        if (state.isRunning) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PugilisticTimer:WorkoutTimer",
        ).apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    private fun createNotificationChannels() {
        val systemManager = getSystemService(NotificationManager::class.java) ?: return

        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            getString(R.string.timer_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.timer_channel_description)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val completeChannel = NotificationChannel(
            CHANNEL_COMPLETE,
            getString(R.string.complete_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = getString(R.string.complete_channel_description)
            setSound(null, null)
            enableVibration(false)
        }

        systemManager.createNotificationChannels(listOf(ongoingChannel, completeChannel))
    }

    private fun buildOngoingNotification(state: TimerSnapshot): Notification {
        val (title, text) = notificationCopy(state)
        val toggleAction = if (state.isPaused) {
            NotificationCompat.Action(
                R.drawable.ic_notification_play,
                getString(R.string.notification_resume),
                servicePendingIntent(ACTION_RESUME, REQUEST_RESUME),
            )
        } else {
            NotificationCompat.Action(
                R.drawable.ic_notification_pause,
                getString(R.string.notification_pause),
                servicePendingIntent(ACTION_PAUSE, REQUEST_PAUSE),
            )
        }
        val endAction = NotificationCompat.Action(
            R.drawable.ic_notification_stop,
            getString(R.string.notification_end),
            servicePendingIntent(ACTION_STOP, REQUEST_STOP),
        )

        val elapsedFraction = if (state.phaseDurationMillis > 0L) {
            1f - state.remainingFraction
        } else {
            0f
        }
        val progress = (elapsedFraction * PROGRESS_MAX).roundToInt().coerceIn(0, PROGRESS_MAX)

        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_glove)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentPendingIntent())
            .setColor(ContextCompat.getColor(this, R.color.notification_accent))
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(PROGRESS_MAX, progress, false)
            .addAction(toggleAction)
            .addAction(endAction)
            .build()
    }

    private fun notificationCopy(state: TimerSnapshot): Pair<String, String> {
        val time = formatRemaining(state.remainingMillis)
        return when (state.phase) {
            TimerPhase.COUNTDOWN -> {
                val title = if (state.isPaused) {
                    getString(R.string.notification_countdown_paused)
                } else {
                    getString(R.string.notification_get_ready)
                }
                title to getString(R.string.notification_countdown_text, time)
            }

            TimerPhase.ROUND -> {
                val title = if (state.isPaused) {
                    getString(R.string.notification_paused_round, state.round, state.totalRounds)
                } else {
                    getString(R.string.notification_round, state.round, state.totalRounds)
                }
                title to getString(R.string.notification_round_text, time)
            }

            TimerPhase.BREAK -> {
                val title = if (state.isPaused) {
                    getString(R.string.notification_paused_rest)
                } else {
                    getString(R.string.notification_rest)
                }
                title to getString(
                    R.string.notification_rest_text,
                    time,
                    state.round + 1,
                    state.totalRounds,
                )
            }

            else -> "" to ""
        }
    }

    private fun showCompletionNotification(state: TimerSnapshot) {
        if (!notificationManager.areNotificationsEnabled()) return

        val text = resources.getQuantityString(
            R.plurals.notification_complete_text,
            state.round,
            state.round,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_COMPLETE)
            .setSmallIcon(R.drawable.ic_stat_glove)
            .setContentTitle(getString(R.string.notification_complete_title))
            .setContentText(text)
            .setContentIntent(contentPendingIntent())
            .setColor(ContextCompat.getColor(this, R.color.notification_accent))
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setSilent(true)
            .setShowWhen(true)
            .build()

        runCatching {
            notificationManager.notify(COMPLETION_NOTIFICATION_ID, notification)
        }
    }

    private fun ongoingNotificationKey(state: TimerSnapshot): String {
        val totalSeconds = (state.remainingMillis.coerceAtLeast(0L) + 999L) / 1000L
        return "${state.phase.ordinal}|${state.round}|${state.isPaused}|$totalSeconds|${state.totalRounds}"
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, TimerService::class.java).setAction(action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun contentPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CONTENT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun Intent.toWorkoutConfig(): WorkoutConfig? {
        if (!hasExtra(EXTRA_ROUND_SECONDS)) return null
        return WorkoutConfig(
            roundSeconds = getIntExtra(EXTRA_ROUND_SECONDS, WorkoutConfig.DEFAULT_ROUND_SECONDS),
            warningSeconds = getIntExtra(EXTRA_WARNING_SECONDS, WorkoutConfig.DEFAULT_WARNING_SECONDS),
            warningMode = WarningMode.fromStorage(getStringExtra(EXTRA_WARNING_MODE)),
            countdownSeconds = getIntExtra(EXTRA_COUNTDOWN_SECONDS, WorkoutConfig.DEFAULT_COUNTDOWN_SECONDS),
            rounds = getIntExtra(EXTRA_ROUNDS, WorkoutConfig.DEFAULT_ROUNDS),
            breakSeconds = getIntExtra(EXTRA_BREAK_SECONDS, WorkoutConfig.DEFAULT_BREAK_SECONDS),
            soundEnabled = getBooleanExtra(EXTRA_SOUND_ENABLED, true),
            vibrationEnabled = getBooleanExtra(EXTRA_VIBRATION_ENABLED, false),
            skipRest = getBooleanExtra(EXTRA_SKIP_REST, false),
        ).sanitized()
    }

    companion object {
        private const val ACTION_START = "com.pugilistic.timer.action.START_WORKOUT"
        private const val ACTION_PAUSE = "com.pugilistic.timer.action.PAUSE_WORKOUT"
        private const val ACTION_RESUME = "com.pugilistic.timer.action.RESUME_WORKOUT"
        private const val ACTION_ONE_MORE_ROUND = "com.pugilistic.timer.action.ONE_MORE_ROUND"
        private const val ACTION_STOP = "com.pugilistic.timer.action.STOP_WORKOUT"

        private const val EXTRA_ROUND_SECONDS = "round_seconds"
        private const val EXTRA_WARNING_SECONDS = "warning_seconds"
        private const val EXTRA_WARNING_MODE = "warning_mode"
        private const val EXTRA_COUNTDOWN_SECONDS = "countdown_seconds"
        private const val EXTRA_ROUNDS = "rounds"
        private const val EXTRA_BREAK_SECONDS = "break_seconds"
        private const val EXTRA_SOUND_ENABLED = "sound_enabled"
        private const val EXTRA_VIBRATION_ENABLED = "vibration_enabled"
        private const val EXTRA_SKIP_REST = "skip_rest"

        private const val ONGOING_NOTIFICATION_ID = 1001
        private const val COMPLETION_NOTIFICATION_ID = 1002

        private const val REQUEST_CONTENT = 10
        private const val REQUEST_PAUSE = 11
        private const val REQUEST_RESUME = 12
        private const val REQUEST_STOP = 13

        private const val CHANNEL_ONGOING = "workout_timer"
        private const val CHANNEL_COMPLETE = "workout_complete"

        private const val PROGRESS_MAX = 1_000

        /** Starts (or ensures) the foreground service and kicks off a new workout. */
        fun start(context: Context, config: WorkoutConfig) {
            val safe = config.sanitized()
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_ROUND_SECONDS, safe.roundSeconds)
                putExtra(EXTRA_WARNING_SECONDS, safe.warningSeconds)
                putExtra(EXTRA_WARNING_MODE, safe.warningMode.storageKey)
                putExtra(EXTRA_COUNTDOWN_SECONDS, safe.countdownSeconds)
                putExtra(EXTRA_ROUNDS, safe.rounds)
                putExtra(EXTRA_BREAK_SECONDS, safe.breakSeconds)
                putExtra(EXTRA_SOUND_ENABLED, safe.soundEnabled)
                putExtra(EXTRA_VIBRATION_ENABLED, safe.vibrationEnabled)
                putExtra(EXTRA_SKIP_REST, safe.skipRest)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        /** Restarts the foreground service for a one-more-round extension. */
        fun oneMoreRound(context: Context) {
            val intent = Intent(context, TimerService::class.java).apply {
                action = ACTION_ONE_MORE_ROUND
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
