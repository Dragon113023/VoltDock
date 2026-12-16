package io.github.dragon113023.voltdock.service

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import io.github.dragon113023.voltdock.MainActivity
import io.github.dragon113023.voltdock.R
import io.github.dragon113023.voltdock.StandbyActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Single-source-of-truth launcher for waking [StandbyActivity] reliably across:
 * - Screen OFF (deep lock screen)
 * - Screen ON + Keyguard locked
 * - Screen ON + Unlocked (launcher / other apps)
 * - Stock Android 8–17+ (API 26–37), Samsung One UI, Xiaomi HyperOS, Vivo OriginOS, Oppo ColorOS.
 *
 * Critical ordering invariant:
 * When the device is locked or screen-off, we post the Full-Screen Intent notification **BEFORE**
 * acquiring an `ACQUIRE_CAUSES_WAKEUP` wake lock. If the display wakes up first, Android 12–17
 * SystemUI demotes Full-Screen Intents to a heads-up banner instead of launching full-screen.
 */
object StandbyWakeLauncher {

    const val WAKE_CHANNEL_ID = "voltdock_lockscreen_wake_v2"
    const val WAKE_NOTIFICATION_ID = 4097
    private const val WAKE_REQUEST_CODE = 4098

    private val mainHandler = Handler(Looper.getMainLooper())
    private val testScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun ensureWakeChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            WAKE_CHANNEL_ID,
            context.getString(R.string.wake_channel_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.wake_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            runCatching { setBypassDnd(true) }
        }
        manager.createNotificationChannel(channel)
    }

    fun cancelWakeNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(WAKE_NOTIFICATION_ID)
    }

    /**
     * Launches [StandbyActivity] using the optimal strategy for the current screen/lock state.
     * Every launch path is independently guarded so one OEM/API quirk can never abort the others
     * or crash [DockMonitorService].
     */
    fun launchStandby(
        context: Context,
        launchedAutomatically: Boolean,
    ) {
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardManager = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isScreenOff = powerManager?.isInteractive == false
        val isLocked = keyguardManager?.isKeyguardLocked == true
        val isLockedOrScreenOff = isScreenOff || isLocked

        val intent = StandbyActivity.createIntent(
            context = appContext,
            launchedAutomatically = launchedAutomatically,
        )

        if (isLockedOrScreenOff) {
            // Step 1: Fire Full-Screen Intent BEFORE waking the display so SystemUI launches
            // StandbyActivity full-screen over the lock screen instead of showing a banner.
            runCatching {
                ensureWakeChannel(appContext)
                val fullScreenPending = buildCreatorAllowedPendingIntent(appContext, intent)
                val wakeNotif = NotificationCompat.Builder(appContext, WAKE_CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_voltdock_tile)
                    .setContentTitle(appContext.getString(R.string.wake_notif_title))
                    .setContentText(appContext.getString(R.string.wake_notif_text))
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setAutoCancel(true)
                    .setOngoing(false)
                    .setSilent(true)
                    .setTimeoutAfter(8_000L)
                    .setContentIntent(fullScreenPending)
                    .setFullScreenIntent(fullScreenPending, true)
                    .build()
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.notify(WAKE_NOTIFICATION_ID, wakeNotif)
            }

            // Step 2: Direct startActivity (works immediately when Overlay / OEM popup is granted).
            runCatching { appContext.startActivity(intent) }

            // Step 3: Briefly wake the screen ~60ms later so StandbyActivity illuminates the panel
            // reliably even on OEM ROMs where setTurnScreenOn(true) alone can stall.
            mainHandler.postDelayed(
                {
                    runCatching {
                        @Suppress("DEPRECATION")
                        val screenWake = powerManager?.newWakeLock(
                            PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                            "VoltDock:AutoWakeDisplay",
                        )
                        screenWake?.acquire(3_000L)
                    }
                    // Retry direct startActivity once the display is waking if not visible yet
                    if (!StandbyActivity.isCurrentlyVisible) {
                        runCatching { appContext.startActivity(intent) }
                    }
                },
                60L,
            )

            // Safety cleanup so no transient wake notification lingers once StandbyActivity is visible
            mainHandler.postDelayed(
                {
                    if (StandbyActivity.isCurrentlyVisible) {
                        cancelWakeNotification(appContext)
                    }
                },
                3_500L,
            )
        } else {
            // Unlocked, screen ON:
            // Direct launch succeeds whenever Overlay is granted or MainActivity is foreground.
            val canLaunchDirectly = Settings.canDrawOverlays(appContext) || MainActivity.isForeground
            runCatching { appContext.startActivity(intent) }

            if (!canLaunchDirectly) {
                // Fallback for unlocked devices without SYSTEM_ALERT_WINDOW: show a clean
                // auto-expiring 1-tap notification if BAL silently blocked startActivity.
                mainHandler.postDelayed(
                    {
                        if (!StandbyActivity.isCurrentlyVisible) {
                            runCatching {
                                ensureWakeChannel(appContext)
                                val pending = buildCreatorAllowedPendingIntent(appContext, intent)
                                val notif = NotificationCompat.Builder(appContext, WAKE_CHANNEL_ID)
                                    .setSmallIcon(R.drawable.ic_voltdock_tile)
                                    .setContentTitle(appContext.getString(R.string.wake_notif_title))
                                    .setContentText(appContext.getString(R.string.wake_notif_text))
                                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                                    .setCategory(NotificationCompat.CATEGORY_STATUS)
                                    .setAutoCancel(true)
                                    .setSilent(true)
                                    .setTimeoutAfter(8_000L)
                                    .setContentIntent(pending)
                                    .build()
                                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                                nm?.notify(WAKE_NOTIFICATION_ID, notif)
                            }
                        }
                    },
                    250L,
                )
            }
        }
    }

    /**
     * Runs the user-triggered "3s lock-screen wake test" on an app-scoped coroutine with a brief
     * partial wake lock so locking the phone immediately does NOT suspend the countdown, and exercises
     * the exact same lock-screen launch pipeline as automatic charging wake.
     */
    fun scheduleDelayedWakeTest(context: Context, delaySeconds: Int) {
        val appContext = context.applicationContext
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val clampedSeconds = delaySeconds.coerceIn(1, 15)

        testScope.launch {
            val wakeLock = runCatching {
                powerManager?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "VoltDock:WakeTestTimer")
            }.getOrNull()
            runCatching { wakeLock?.acquire((clampedSeconds + 3) * 1_000L) }
            try {
                delay(clampedSeconds * 1_000L)
                launchStandby(appContext, launchedAutomatically = false)
            } finally {
                runCatching {
                    if (wakeLock?.isHeld == true) wakeLock.release()
                }
            }
        }
    }

    /**
     * Creates a [PendingIntent] for [StandbyActivity] using the creator-side API
     * (`setPendingIntentCreatorBackgroundActivityStartMode`, never the sender-side
     * `setPendingIntentBackgroundActivityStartMode` which throws `IllegalArgumentException`
     * during `PendingIntent.getActivity` on Android 14–17+). Always falls back to plain
     * `PendingIntent.getActivity` so it can never throw on any OS version.
     */
    private fun buildCreatorAllowedPendingIntent(
        context: Context,
        intent: Intent,
    ): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val withCreatorOptIn = runCatching {
                val options = ActivityOptions.makeBasic()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                    options.setPendingIntentCreatorBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    options.setPendingIntentCreatorBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                }
                PendingIntent.getActivity(context, WAKE_REQUEST_CODE, intent, flags, options.toBundle())
            }.getOrNull()
            if (withCreatorOptIn != null) return withCreatorOptIn
        }
        return PendingIntent.getActivity(context, WAKE_REQUEST_CODE, intent, flags)
    }
}
