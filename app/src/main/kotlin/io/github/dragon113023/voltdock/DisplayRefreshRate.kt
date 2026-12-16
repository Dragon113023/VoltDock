package io.github.dragon113023.voltdock

import android.app.Activity
import android.os.Build
import android.view.Display

/**
 * Unlocks the display's maximum supported native refresh rate (e.g. 120Hz / 144Hz / 165Hz)
 * with NO OS frame-rate cap:
 * - Selects the highest-Hz display mode matching the active physical resolution
 * - On Android 15+ (API 35+), disables Adaptive Refresh Rate power-saving throttling
 *   (`setFrameRatePowerSavingsBalanced(false)`), enables touch boost, and votes directly
 *   for `maxHz` on `decorView`
 * - Returns `maxHz` so Compose's `Modifier.preferredFrameRate(maxHz)` votes for the exact
 *   same uncapped refresh rate on every frame.
 */
fun Activity.requestHighestRefreshRate(): Float {
    val activeDisplay: Display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display
    } else {
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay
    } ?: return 120f

    val currentMode = activeDisplay.mode
    val bestMode = activeDisplay.supportedModes
        .filter { mode ->
            mode.physicalWidth == currentMode.physicalWidth &&
                mode.physicalHeight == currentMode.physicalHeight
        }
        .maxByOrNull { it.refreshRate }
        ?: currentMode

    val maxHz = bestMode.refreshRate.coerceAtLeast(60f)

    val attrs = window.attributes
    var needsUpdate = false
    if (attrs.preferredDisplayModeId != bestMode.modeId ||
        attrs.preferredRefreshRate != maxHz
    ) {
        attrs.preferredDisplayModeId = bestMode.modeId
        attrs.preferredRefreshRate = maxHz
        needsUpdate = true
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        runCatching {
            if (attrs.isFrameRatePowerSavingsBalanced) {
                attrs.setFrameRatePowerSavingsBalanced(false)
                needsUpdate = true
            }
            if (!attrs.frameRateBoostOnTouchEnabled) {
                attrs.setFrameRateBoostOnTouchEnabled(true)
                needsUpdate = true
            }
        }
    }

    if (needsUpdate) {
        window.attributes = attrs
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        runCatching {
            window.setFrameRatePowerSavingsBalanced(false)
            window.setFrameRateBoostOnTouchEnabled(true)
            window.decorView.requestedFrameRate = maxHz
        }
    }

    return maxHz
}
