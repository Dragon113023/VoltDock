package io.github.dragon113023.voltdock

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.preferredFrameRate
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.dragon113023.voltdock.core.ui.theme.VoltDockLightTheme
import io.github.dragon113023.voltdock.feature.settings.SettingsScreen
import io.github.dragon113023.voltdock.feature.settings.SettingsViewModel
import io.github.dragon113023.voltdock.service.DockMonitorService
import io.github.dragon113023.voltdock.service.StandbyWakeLauncher

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: SettingsViewModel by viewModels()
    private var maxDisplayRefreshHz by mutableFloatStateOf(120f)

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Permission health card refreshes automatically on resume */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        maxDisplayRefreshHz = requestHighestRefreshRate()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            VoltDockLightTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                // Ensure monitor service is running if user opens app while already charging
                LaunchedEffect(uiState.settings.autoLaunchOnCharge, uiState.battery.isCharging) {
                    if (uiState.settings.autoLaunchOnCharge && uiState.battery.isCharging) {
                        runCatching { DockMonitorService.start(this@MainActivity) }
                    }
                }

                SettingsScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    modifier = Modifier.preferredFrameRate(maxDisplayRefreshHz),
                    onLaunchStandbyNow = { fromReveal ->
                        StandbyActivity.launch(
                            context = this,
                            launchedAutomatically = false,
                            fromReveal = fromReveal,
                        )
                    },
                    onScheduleDelayedWakeTest = { delaySeconds ->
                        StandbyWakeLauncher.scheduleDelayedWakeTest(
                            context = applicationContext,
                            delaySeconds = delaySeconds,
                        )
                    },
                    onSyncMonitorService = { enabled ->
                        if (enabled && uiState.battery.isCharging) {
                            runCatching { DockMonitorService.start(this) }
                        } else if (!enabled) {
                            DockMonitorService.stop(this)
                        }
                    },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
        maxDisplayRefreshHz = requestHighestRefreshRate()
    }

    override fun onPause() {
        isForeground = false
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            maxDisplayRefreshHz = requestHighestRefreshRate()
        }
    }

    companion object {
        @Volatile
        var isForeground: Boolean = false
            private set
    }
}
