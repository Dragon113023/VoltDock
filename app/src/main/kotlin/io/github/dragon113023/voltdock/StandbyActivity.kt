package io.github.dragon113023.voltdock

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.preferredFrameRate
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.dragon113023.voltdock.core.ui.theme.VoltDockTheme
import io.github.dragon113023.voltdock.feature.standby.StandbyScreen
import io.github.dragon113023.voltdock.feature.standby.StandbyViewModel
import io.github.dragon113023.voltdock.service.StandbyWakeLauncher

/**
 * Full-screen landscape-locked OLED Standby Activity capable of appearing reliably
 * above the lock screen across stock Android and OEM ROMs (OriginOS / HyperOS / ColorOS / One UI).
 */
@AndroidEntryPoint
class StandbyActivity : ComponentActivity() {

    private val viewModel: StandbyViewModel by viewModels()
    private var launchedAutoState by mutableStateOf(false)
    private var sessionSeed by mutableIntStateOf(0)
    private var revealEntranceSeed by mutableIntStateOf(0)
    private var maxDisplayRefreshHz by mutableFloatStateOf(120f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val launchedFromReveal = intent.getBooleanExtra(EXTRA_FROM_REVEAL, false)
        if (launchedFromReveal) {
            revealEntranceSeed += 1
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            }
        }
        maxDisplayRefreshHz = requestHighestRefreshRate()
        enableEdgeToEdge()
        configureLockScreenAndKeepAwake()
        hideSystemBars()

        launchedAutoState = intent.getBooleanExtra(EXTRA_LAUNCHED_AUTO, false)

        setContent {
            VoltDockTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val time by viewModel.timeFlow.collectAsStateWithLifecycle()
                var observedCharging by remember(sessionSeed) {
                    mutableStateOf(uiState.battery.isCharging)
                }

                // Edge-triggered unplug exit: only exit after charging was actually observed
                // in the current session and then transitions to unplugged (eliminates any startup race).
                LaunchedEffect(
                    uiState.battery.isCharging,
                    uiState.settings.autoExitOnUnplug,
                    launchedAutoState,
                    sessionSeed,
                ) {
                    if (uiState.battery.isCharging) {
                        observedCharging = true
                    } else if (launchedAutoState && observedCharging && uiState.settings.autoExitOnUnplug) {
                        finish()
                    }
                }

                // Apply unified effective brightness (proximity blackout / swipe drag / night red / custom / Nixie soft glow)
                LaunchedEffect(uiState.effectiveBrightness) {
                    val lp = window.attributes
                    val target = if (uiState.effectiveBrightness < 0f) {
                        WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    } else {
                        uiState.effectiveBrightness.coerceIn(0.01f, 1.0f)
                    }
                    if (lp.screenBrightness != target) {
                        lp.screenBrightness = target
                        window.attributes = lp
                    }
                }

                StandbyScreen(
                    uiState = uiState,
                    time = time,
                    onIntent = viewModel::onIntent,
                    onOpenSettings = { openSettingsSafely() },
                    onExitStandby = { finish() },
                    modifier = Modifier.preferredFrameRate(maxDisplayRefreshHz),
                    revealEntranceSeed = revealEntranceSeed,
                )
            }
        }
    }

    private fun openSettingsSafely() {
        val settingsIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager?.isKeyguardLocked == true) {
            keyguardManager.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        startActivity(settingsIntent)
                        finish()
                    }
                },
            )
        } else {
            startActivity(settingsIntent)
            finish()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        StandbyWakeLauncher.cancelWakeNotification(this)
        launchedAutoState = intent.getBooleanExtra(EXTRA_LAUNCHED_AUTO, false)
        sessionSeed += 1
        if (intent.getBooleanExtra(EXTRA_FROM_REVEAL, false)) {
            revealEntranceSeed += 1
        }
        configureLockScreenAndKeepAwake()
        hideSystemBars()
    }

    override fun onResume() {
        super.onResume()
        isCurrentlyVisible = true
        lastVisibleElapsedMs = SystemClock.elapsedRealtime()
        maxDisplayRefreshHz = requestHighestRefreshRate()
        if (!isFinishing) {
            StandbyWakeLauncher.cancelWakeNotification(this)
        }
        hideSystemBars()
    }

    override fun onPause() {
        isCurrentlyVisible = false
        lastVisibleElapsedMs = SystemClock.elapsedRealtime()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            StandbyWakeLauncher.cancelWakeNotification(this)
            maxDisplayRefreshHz = requestHighestRefreshRate()
            hideSystemBars()
        }
    }

    private fun configureLockScreenAndKeepAwake() {
        // Apply BOTH modern APIs and legacy Window flags simultaneously for maximum OEM ROM compatibility
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON,
        )
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    companion object {
        private const val EXTRA_LAUNCHED_AUTO = "extra_launched_auto"
        private const val EXTRA_FROM_REVEAL = "extra_from_reveal"

        @Volatile
        var isCurrentlyVisible: Boolean = false
            private set

        @Volatile
        private var lastVisibleElapsedMs: Long = 0L

        fun wasRecentlyVisible(withinMs: Long): Boolean {
            if (isCurrentlyVisible) return true
            val last = lastVisibleElapsedMs
            return last > 0L && (SystemClock.elapsedRealtime() - last) <= withinMs
        }

        fun createIntent(
            context: Context,
            launchedAutomatically: Boolean,
            fromReveal: Boolean = false,
        ): Intent =
            Intent(context, StandbyActivity::class.java).apply {
                putExtra(EXTRA_LAUNCHED_AUTO, launchedAutomatically)
                putExtra(EXTRA_FROM_REVEAL, fromReveal)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
            }

        fun launch(
            context: Context,
            launchedAutomatically: Boolean,
            fromReveal: Boolean = false,
        ) {
            val intent = createIntent(context, launchedAutomatically, fromReveal)
            if (fromReveal) {
                val options = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
                context.startActivity(intent, options)
            } else {
                context.startActivity(intent)
            }
        }
    }
}
