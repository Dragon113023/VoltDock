package io.github.dragon113023.voltdock.feature.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassButton
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassRangeSlider
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSkillCard
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSliderSize
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSwitch
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSwitchSize
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import io.github.dragon113023.voltdock.core.ui.theme.mlrPressable
import kotlin.math.roundToInt

private val CosmicTextShadow = Shadow(
    color = Color(0x8C000000),
    offset = Offset(0f, 3f),
    blurRadius = 10f,
)
private val CosmicTextSecondary = Color(0xFFD5DCEE)
private val CosmicTextMuted = Color(0xFFB4BED6)
private val CosmicStatusPositive = Color(0xFF30D158)
private val CosmicStatusWarning = Color(0xFFFFB829)
private val CosmicHairline = Color(0x18FFFFFF)
private val LiquidGlassBlue = Color(0xFF3291FF)
private val RomInsetShape = RoundedCornerShape(18.dp)
private val AppInfoBorderBrush = Brush.linearGradient(
    0.0f to Color.White.copy(alpha = 0.45f),
    0.5f to Color.White.copy(alpha = 0.14f),
    1.0f to Color.White.copy(alpha = 0.30f),
)
private val NightLuxRange = 1f..25f
private val NightBrightnessRange = 0.02f..0.40f
private val SettingsListContentPadding = PaddingValues(
    start = MlrTokens.PagePaddingX,
    end = MlrTokens.PagePaddingX,
    top = 18.dp,
    bottom = 124.dp,
)
private val SettingsPageTitleStyle = TextStyle(
    fontSize = 35.sp,
    fontWeight = FontWeight.Normal,
    letterSpacing = (-1.6).sp,
    lineHeight = 40.sp,
    shadow = CosmicTextShadow,
)
private val SettingsHealthTitleStyle = TextStyle(
    fontSize = 17.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.5).sp,
    shadow = CosmicTextShadow,
)
private val SettingsSectionHeaderStyle = TextStyle(
    fontSize = 14.sp,
    fontWeight = FontWeight.SemiBold,
    shadow = CosmicTextShadow,
)
private val SettingsRowTitleStyle = TextStyle(
    fontSize = 15.sp,
    fontWeight = FontWeight.Medium,
    shadow = CosmicTextShadow,
)
private val SettingsSliderLabelStyle = TextStyle(
    fontSize = 12.5.sp,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
    shadow = CosmicTextShadow,
)

@Immutable
internal data class SettingsTabPrefs(
    val autoLaunchOnCharge: Boolean,
    val requireLandscapeForAutoLaunch: Boolean,
    val autoExitOnUnplug: Boolean,
    val oledBurnInProtection: Boolean,
    val autoNightRedMode: Boolean,
    val nightEnterLuxThreshold: Float,
    val nightBrightness: Float,
    val standbyBrightness: Float,
    val forceNightRedMode: Boolean,
    val proximityDimEnabled: Boolean,
)

internal fun DockSettings.toSettingsTabPrefs(): SettingsTabPrefs = SettingsTabPrefs(
    autoLaunchOnCharge = autoLaunchOnCharge,
    requireLandscapeForAutoLaunch = requireLandscapeForAutoLaunch,
    autoExitOnUnplug = autoExitOnUnplug,
    oledBurnInProtection = oledBurnInProtection,
    autoNightRedMode = autoNightRedMode,
    nightEnterLuxThreshold = nightEnterLuxThreshold,
    nightBrightness = nightBrightness,
    standbyBrightness = standbyBrightness,
    forceNightRedMode = forceNightRedMode,
    proximityDimEnabled = proximityDimEnabled,
)

/**
 * Preferences tab powered by authentic `liquid-glass` skill components over the live Flowing Orion
 * Nebula backdrop:
 * - [LiquidGlassSkillCard] (`GlassCard` — Verb: Hold) for every settings card
 * - [LiquidGlassSwitch] (`Switch` — Verb: Flip) with swelling crystal-clear optical lens knob
 * - [LiquidGlassRangeSlider] (`RangeSlider` — Verb: Slide) with velocity squash-and-stretch lens
 */
@Composable
fun SettingsTabScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    health: PermissionHealth,
    deviceRom: DetectedDeviceRom,
    testCountdownSec: Int,
    onStartWakeTest: () -> Unit,
    onSyncMonitorService: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
) {
    val s = uiState.settings
    val prefs = remember(
        s.autoLaunchOnCharge,
        s.requireLandscapeForAutoLaunch,
        s.autoExitOnUnplug,
        s.oledBurnInProtection,
        s.autoNightRedMode,
        s.nightEnterLuxThreshold,
        s.nightBrightness,
        s.standbyBrightness,
        s.forceNightRedMode,
        s.proximityDimEnabled,
    ) {
        s.toSettingsTabPrefs()
    }
    SettingsTabScreenContent(
        prefs = prefs,
        viewModel = viewModel,
        health = health,
        deviceRom = deviceRom,
        testCountdownSec = testCountdownSec,
        onStartWakeTest = onStartWakeTest,
        onSyncMonitorService = onSyncMonitorService,
        onRequestNotificationPermission = onRequestNotificationPermission,
        modifier = modifier,
        isPageVisible = isPageVisible,
    )
}

@Composable
internal fun SettingsTabScreenContent(
    prefs: SettingsTabPrefs,
    viewModel: SettingsViewModel,
    health: PermissionHealth,
    deviceRom: DetectedDeviceRom,
    testCountdownSec: Int,
    onStartWakeTest: () -> Unit,
    onSyncMonitorService: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
) {
    val onAutoLaunchChange = remember(viewModel, onSyncMonitorService) {
        { enabled: Boolean ->
            viewModel.setAutoLaunch(enabled)
            onSyncMonitorService(enabled)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = SettingsListContentPadding,
        verticalArrangement = Arrangement.spacedBy(MlrTokens.SectionGap),
    ) {
        // 1. Editorial Page Title
        item(key = "settings_header", contentType = "header") {
            Text(
                text = stringResource(R.string.settings_page_title),
                color = Color.White,
                style = SettingsPageTitleStyle,
            )
        }

        // 2. Auto-Wake & ROM Health Card (`GlassCard`)
        item(key = "settings_health", contentType = "health_card") {
            PermissionsHealthCard(
                health = health,
                deviceRom = deviceRom,
                testCountdownSec = testCountdownSec,
                isPageVisible = isPageVisible,
                onStartWakeTest = onStartWakeTest,
            )
        }

        // 3. Auto-Launch & Trigger Card (`GlassCard` + `Switch`)
        item(key = "settings_auto_trigger", contentType = "group_card") {
            AutoTriggerSettingsCard(
                autoLaunchOnCharge = prefs.autoLaunchOnCharge,
                requireLandscapeForAutoLaunch = prefs.requireLandscapeForAutoLaunch,
                autoExitOnUnplug = prefs.autoExitOnUnplug,
                isPageVisible = isPageVisible,
                onAutoLaunchChange = onAutoLaunchChange,
                onRequireLandscapeChange = viewModel::setRequireLandscape,
                onAutoExitChange = viewModel::setAutoExitOnUnplug,
            )
        }

        // 4. OLED Care & Brightness Card (`GlassCard` + `Switch` + `RangeSlider`)
        item(key = "settings_display_care", contentType = "group_card") {
            DisplayCareSettingsCard(
                oledBurnInProtection = prefs.oledBurnInProtection,
                autoNightRedMode = prefs.autoNightRedMode,
                nightEnterLuxThreshold = prefs.nightEnterLuxThreshold,
                nightBrightness = prefs.nightBrightness,
                standbyBrightness = prefs.standbyBrightness,
                forceNightRedMode = prefs.forceNightRedMode,
                proximityDimEnabled = prefs.proximityDimEnabled,
                isPageVisible = isPageVisible,
                onBurnInProtectionChange = viewModel::setBurnInProtection,
                onAutoNightRedChange = viewModel::setAutoNightRed,
                onCommitNightEnterLux = viewModel::setNightEnterLux,
                onCommitNightBrightness = viewModel::setNightBrightness,
                onResetStandbyBrightness = viewModel::resetStandbyBrightness,
                onForceNightRedChange = viewModel::setForceNightRed,
                onProximityDimChange = viewModel::setProximityDim,
            )
        }

        // 5. Permissions Checklist & Native Screen Saver Card (`GlassCard`)
        item(key = "settings_permissions", contentType = "group_card") {
            PermissionsChecklistCard(
                health = health,
                isPageVisible = isPageVisible,
                onRequestNotificationPermission = onRequestNotificationPermission,
            )
        }

        // 6. Subtle Muted Footer
        item(key = "settings_footer", contentType = "footer") {
            Text(
                text = stringResource(R.string.footer_version),
                color = CosmicTextMuted.copy(alpha = 0.78f),
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
            )
        }
    }
}

@Composable
private fun PermissionsHealthCard(
    health: PermissionHealth,
    deviceRom: DetectedDeviceRom,
    testCountdownSec: Int,
    isPageVisible: () -> Boolean,
    onStartWakeTest: () -> Unit,
) {
    val context = LocalContext.current
    val progress = health.grantedCount.toFloat() / health.totalChecks.coerceAtLeast(1)
    val statusColor = if (health.allGranted) CosmicStatusPositive else CosmicStatusWarning

    LiquidGlassSkillCard(
        modifier = Modifier.fillMaxWidth(),
        radius = 38.dp,
        blur = 0.dp,
        veilAlpha = 0f,
        refractScale = 2.0f,
        shouldDraw = isPageVisible,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MlrTokens.CardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (health.allGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (health.allGranted) {
                        stringResource(R.string.onboarding_title_ready, health.grantedCount, health.totalChecks)
                    } else {
                        stringResource(R.string.onboarding_title_incomplete, health.grantedCount, health.totalChecks)
                    },
                    color = Color.White,
                    style = SettingsHealthTitleStyle,
                )
            }

            // Slim translucent progress track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.06f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(statusColor),
                )
            }

            // Tailored OEM ROM advice glass inset
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RomInsetShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RomInsetShape,
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.rom_tip_label, deviceRom.displayLabel),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(deviceRom.tipStringRes),
                    color = CosmicTextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }

            // Actions: Translucent Glass Pill "Open App Info" + Electric Iris LiquidGlassButton "3s Wake Test" (`48dp` row)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(
                            width = 1.dp,
                            brush = AppInfoBorderBrush,
                            shape = CircleShape,
                        )
                        .mlrPressable(pressedScale = 0.965f) {
                            safeStartActivity(
                                context = context,
                                primary = RomHelper.buildOemPermissionSettingsIntent(context),
                                fallback = appDetailsIntent(context),
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsApplications,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.rom_open_app_info),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }

                LiquidGlassButton(
                    onClick = {
                        if (testCountdownSec == 0) onStartWakeTest()
                    },
                    height = 48.dp,
                    tintColor = if (testCountdownSec == 0) Color(0xFF8052FF) else Color(0xFF4B5164),
                    pullEnabled = testCountdownSec == 0,
                    modifier = Modifier.weight(1.25f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (testCountdownSec > 0) {
                                stringResource(R.string.test_wake_countdown_short, testCountdownSec)
                            } else {
                                stringResource(R.string.test_wake_button)
                            },
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoTriggerSettingsCard(
    autoLaunchOnCharge: Boolean,
    requireLandscapeForAutoLaunch: Boolean,
    autoExitOnUnplug: Boolean,
    isPageVisible: () -> Boolean,
    onAutoLaunchChange: (Boolean) -> Unit,
    onRequireLandscapeChange: (Boolean) -> Unit,
    onAutoExitChange: (Boolean) -> Unit,
) {
    SettingsGlassGroupBlock(
        title = stringResource(R.string.section_auto_trigger),
        shouldDraw = isPageVisible,
    ) {
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_auto_launch_title),
            subtitle = stringResource(R.string.setting_auto_launch_desc),
            checked = autoLaunchOnCharge,
            onCheckedChange = onAutoLaunchChange,
        )
        SettingsGlassDivider()
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_landscape_only_title),
            subtitle = stringResource(R.string.setting_landscape_only_desc),
            checked = requireLandscapeForAutoLaunch,
            onCheckedChange = onRequireLandscapeChange,
        )
        SettingsGlassDivider()
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_auto_exit_title),
            subtitle = stringResource(R.string.setting_auto_exit_desc),
            checked = autoExitOnUnplug,
            onCheckedChange = onAutoExitChange,
        )
    }
}

@Composable
private fun DisplayCareSettingsCard(
    oledBurnInProtection: Boolean,
    autoNightRedMode: Boolean,
    nightEnterLuxThreshold: Float,
    nightBrightness: Float,
    standbyBrightness: Float,
    forceNightRedMode: Boolean,
    proximityDimEnabled: Boolean,
    isPageVisible: () -> Boolean,
    onBurnInProtectionChange: (Boolean) -> Unit,
    onAutoNightRedChange: (Boolean) -> Unit,
    onCommitNightEnterLux: (Float) -> Unit,
    onCommitNightBrightness: (Float) -> Unit,
    onResetStandbyBrightness: () -> Unit,
    onForceNightRedChange: (Boolean) -> Unit,
    onProximityDimChange: (Boolean) -> Unit,
) {
    SettingsGlassGroupBlock(
        title = stringResource(R.string.section_display_care),
        shouldDraw = isPageVisible,
    ) {
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_burn_in_title),
            subtitle = stringResource(R.string.setting_burn_in_desc),
            checked = oledBurnInProtection,
            onCheckedChange = onBurnInProtectionChange,
        )
        SettingsGlassDivider()
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_auto_night_title),
            subtitle = stringResource(R.string.setting_auto_night_desc),
            checked = autoNightRedMode,
            onCheckedChange = onAutoNightRedChange,
        )
        if (autoNightRedMode) {
            // Local draft state isolated in leaf composable so 120Hz slider drags NEVER recompose
            // the rest of DisplayCareSettingsCard or SettingsTabScreen!
            NightLuxSliderSection(
                initialLux = nightEnterLuxThreshold,
                onCommit = onCommitNightEnterLux,
            )
        }

        SettingsGlassDivider()

        // Bedside / Night Red brightness `RangeSlider` (draft isolated in leaf composable!)
        NightBrightnessSliderSection(
            initialBrightness = nightBrightness,
            onCommit = onCommitNightBrightness,
        )

        // Vertical-swipe standby brightness status + translucent pill reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (standbyBrightness > 0f) {
                    stringResource(
                        R.string.setting_standby_brightness_label,
                        (standbyBrightness * 100f).roundToInt().coerceIn(2, 100),
                    )
                } else {
                    stringResource(R.string.setting_standby_brightness_auto)
                },
                color = CosmicTextMuted,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
                modifier = Modifier.weight(1f),
            )
            if (standbyBrightness > 0f) {
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(
                            width = 1.dp,
                            color = Color.White.copy(alpha = 0.28f),
                            shape = CircleShape,
                        )
                        .mlrPressable(pressedScale = 0.94f, onClick = onResetStandbyBrightness)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.setting_brightness_reset),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        SettingsGlassDivider()
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_force_night_title),
            subtitle = stringResource(R.string.setting_force_night_desc),
            checked = forceNightRedMode,
            onCheckedChange = onForceNightRedChange,
        )
        SettingsGlassDivider()
        SettingsGlassSwitchRow(
            title = stringResource(R.string.setting_proximity_title),
            subtitle = stringResource(R.string.setting_proximity_desc),
            checked = proximityDimEnabled,
            onCheckedChange = onProximityDimChange,
        )
    }
}

@Composable
private fun NightLuxSliderSection(
    initialLux: Float,
    onCommit: (Float) -> Unit,
) {
    var luxDraft by remember(initialLux) { mutableFloatStateOf(initialLux) }
    val exitLuxPreview = (luxDraft + 10f).toInt()
    SettingsGlassSliderBlock(
        label = stringResource(
            R.string.setting_night_lux_label,
            luxDraft.toInt(),
            exitLuxPreview,
        ),
        value = luxDraft,
        onValueChange = { luxDraft = it },
        onValueChangeFinished = { onCommit(luxDraft) },
        valueRange = NightLuxRange,
        step = 1f,
        startIcon = Icons.Rounded.DarkMode,
        endIcon = Icons.Rounded.WbSunny,
    )
}

@Composable
private fun NightBrightnessSliderSection(
    initialBrightness: Float,
    onCommit: (Float) -> Unit,
) {
    var brightnessDraft by remember(initialBrightness) { mutableFloatStateOf(initialBrightness) }
    SettingsGlassSliderBlock(
        label = stringResource(
            R.string.setting_night_brightness_label,
            (brightnessDraft * 100f).roundToInt().coerceIn(2, 40),
        ),
        value = brightnessDraft,
        onValueChange = { brightnessDraft = it },
        onValueChangeFinished = { onCommit(brightnessDraft) },
        valueRange = NightBrightnessRange,
        step = 0f,
        startIcon = Icons.Rounded.BrightnessLow,
        endIcon = Icons.Rounded.BrightnessHigh,
    )
}

@Composable
private fun PermissionsChecklistCard(
    health: PermissionHealth,
    isPageVisible: () -> Boolean,
    onRequestNotificationPermission: () -> Unit,
) {
    val context = LocalContext.current
    SettingsGlassGroupBlock(
        title = stringResource(R.string.section_permissions),
        shouldDraw = isPageVisible,
    ) {
        if (health.needsOemLockScreenCheck) {
            SettingsGlassPermissionRow(
                title = stringResource(R.string.perm_oem_lock_title),
                subtitle = stringResource(
                    if (health.hasOemLockScreenPermission) {
                        R.string.perm_oem_lock_granted
                    } else {
                        R.string.perm_oem_lock_missing
                    },
                ),
                granted = health.hasOemLockScreenPermission,
                onClick = {
                    safeStartActivity(
                        context = context,
                        primary = RomHelper.buildOemPermissionSettingsIntent(context),
                        fallback = appDetailsIntent(context),
                    )
                },
            )
            SettingsGlassDivider()
        }
        SettingsGlassPermissionRow(
            title = stringResource(R.string.perm_overlay_title),
            subtitle = stringResource(
                if (health.hasOverlayPermission) R.string.perm_overlay_granted else R.string.perm_overlay_missing,
            ),
            granted = health.hasOverlayPermission,
            onClick = {
                safeStartActivity(
                    context = context,
                    primary = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}"),
                    ),
                    fallback = appDetailsIntent(context),
                )
            },
        )
        SettingsGlassDivider()
        SettingsGlassPermissionRow(
            title = stringResource(R.string.perm_battery_title),
            subtitle = stringResource(
                if (health.isIgnoringBatteryOptimizations) R.string.perm_battery_granted else R.string.perm_battery_missing,
            ),
            granted = health.isIgnoringBatteryOptimizations,
            onClick = {
                safeStartActivity(
                    context = context,
                    primary = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    ),
                    fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                )
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SettingsGlassDivider()
            SettingsGlassPermissionRow(
                title = stringResource(R.string.perm_notif_title),
                subtitle = stringResource(
                    if (health.hasNotificationPermission) R.string.perm_notif_granted else R.string.perm_notif_missing,
                ),
                granted = health.hasNotificationPermission,
                onClick = onRequestNotificationPermission,
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            SettingsGlassDivider()
            SettingsGlassPermissionRow(
                title = stringResource(R.string.perm_fsi_title),
                subtitle = stringResource(
                    if (health.hasFullScreenIntentPermission) R.string.perm_fsi_granted else R.string.perm_fsi_missing,
                ),
                granted = health.hasFullScreenIntentPermission,
                onClick = {
                    safeStartActivity(
                        context = context,
                        primary = Intent(
                            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                            Uri.parse("package:${context.packageName}"),
                        ),
                        fallback = appDetailsIntent(context),
                    )
                },
            )
        }
        SettingsGlassDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .mlrPressable(pressedScale = 0.985f) {
                    safeStartActivity(
                        context = context,
                        primary = Intent(Settings.ACTION_DREAM_SETTINGS),
                        fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS),
                    )
                }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.perm_dream_title),
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.perm_dream_desc),
                    color = CosmicTextMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsGlassGroupBlock(
    title: String,
    shouldDraw: () -> Boolean = { true },
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color(0xFFFFB829),
            style = SettingsSectionHeaderStyle,
            modifier = Modifier.padding(start = 6.dp),
        )
        LiquidGlassSkillCard(
            modifier = Modifier.fillMaxWidth(),
            radius = 38.dp,
            blur = 0.dp,
            veilAlpha = 0f,
            refractScale = 2.0f,
            shouldDraw = shouldDraw,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MlrTokens.CardPadding, vertical = 10.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsGlassSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labelInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(
                    interactionSource = labelInteraction,
                    indication = null,
                    onClick = { onCheckedChange(!checked) },
                ),
        ) {
            Text(
                text = title,
                color = Color.White,
                style = SettingsRowTitleStyle,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = CosmicTextMuted,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            size = LiquidGlassSwitchSize.MD,
            accentColor = LiquidGlassBlue,
            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            contentDescriptionText = title,
        )
    }
}

@Composable
private fun SettingsGlassSliderBlock(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    startIcon: ImageVector,
    endIcon: ImageVector,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = CosmicTextSecondary,
            style = SettingsSliderLabelStyle,
        )
        LiquidGlassRangeSlider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            step = step,
            size = LiquidGlassSliderSize.MD,
            accentColor = LiquidGlassBlue,
            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            startIcon = startIcon,
            endIcon = endIcon,
            iconTint = Color(0xFFDCE2F2).copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun SettingsGlassPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .mlrPressable(pressedScale = 0.985f, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (granted) CosmicStatusPositive else CosmicStatusWarning,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = CosmicTextMuted,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsGlassDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(CosmicHairline),
    )
}

private fun appDetailsIntent(context: Context): Intent = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    Uri.parse("package:${context.packageName}"),
)

private fun safeStartActivity(
    context: Context,
    primary: Intent,
    fallback: Intent? = null,
) {
    val launched = runCatching { context.startActivity(primary) }.isSuccess
    if (!launched && fallback != null) {
        runCatching { context.startActivity(fallback) }
    }
}
