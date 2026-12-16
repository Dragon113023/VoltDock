package io.github.dragon113023.voltdock.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassBadge
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassButton
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSkillCard
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import io.github.dragon113023.voltdock.core.ui.theme.mlrPressable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

private val HomeCosmicTextShadow = Shadow(
    color = Color(0x8C000000),
    offset = Offset(0f, 3f),
    blurRadius = 10f,
)
private val HomeBrandTitleStyle = TextStyle(
    fontSize = 26.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-1.1).sp,
    lineHeight = 30.sp,
    shadow = HomeCosmicTextShadow,
)
private val HomeMetricLabelStyle = TextStyle(
    fontSize = 12.5.sp,
    fontWeight = FontWeight.SemiBold,
    shadow = HomeCosmicTextShadow,
)
private val HomeAlarmValueStyle = TextStyle(
    fontSize = 31.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = (-1.4).sp,
    fontFeatureSettings = "tnum",
    shadow = HomeCosmicTextShadow,
)
private val HomeWakeStatusStyle = TextStyle(
    fontSize = 12.sp,
    fontWeight = FontWeight.Medium,
    shadow = HomeCosmicTextShadow,
)
private val HomeActiveThemeKickerStyle = TextStyle(
    fontSize = 11.5.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.35.sp,
    shadow = HomeCosmicTextShadow,
)
private val HomeActiveThemeNameStyle = TextStyle(
    fontSize = 20.sp,
    fontWeight = FontWeight.Medium,
    letterSpacing = (-0.7).sp,
    shadow = HomeCosmicTextShadow,
)
private val HomeListContentPadding = PaddingValues(
    start = MlrTokens.PagePaddingX,
    end = MlrTokens.PagePaddingX,
    top = 6.dp,
    bottom = 124.dp,
)

@Composable
fun HomeTabScreen(
    uiState: SettingsUiState,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    isPageActive: Boolean,
    isRevealingStandby: Boolean,
    health: PermissionHealth,
    testCountdownSec: Int,
    onLaunchStandbyNow: () -> Unit,
    onLaunchStandbyWithReveal: () -> Unit,
    onSlidePullProgress: (Float) -> Unit,
    onSlideConfirmStarted: () -> Unit,
    onSlideAnchorLayout: (confirmCenterInRoot: Offset, keepRectInRoot: Rect, discRectInRoot: Rect) -> Unit,
    onOpenThemesTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onQuickWakeTest: () -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
    batteryFlow: StateFlow<BatteryStatus>? = null,
) {
    val settings = uiState.settings
    val previewSettings = remember(
        settings.use24HourFormat,
        settings.showSeconds,
        settings.showDate,
        settings.showBatteryPill,
    ) {
        settings.toClockPreviewSettings()
    }
    HomeTabScreenContent(
        selectedClock = settings.selectedClock,
        previewSettings = previewSettings,
        nextAlarm = uiState.nextAlarm,
        timeFlow = timeFlow,
        batteryFlow = batteryFlow,
        fallbackBattery = uiState.battery,
        isPageActive = isPageActive,
        isRevealingStandby = isRevealingStandby,
        health = health,
        testCountdownSec = testCountdownSec,
        onLaunchStandbyNow = onLaunchStandbyNow,
        onLaunchStandbyWithReveal = onLaunchStandbyWithReveal,
        onSlidePullProgress = onSlidePullProgress,
        onSlideConfirmStarted = onSlideConfirmStarted,
        onSlideAnchorLayout = onSlideAnchorLayout,
        onOpenThemesTab = onOpenThemesTab,
        onOpenSettingsTab = onOpenSettingsTab,
        onQuickWakeTest = onQuickWakeTest,
        modifier = modifier,
        isPageVisible = isPageVisible,
    )
}

@Composable
internal fun HomeTabScreenContent(
    selectedClock: ClockStyle,
    previewSettings: DockSettings,
    nextAlarm: NextAlarmInfo?,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    batteryFlow: StateFlow<BatteryStatus>?,
    fallbackBattery: BatteryStatus,
    isPageActive: Boolean,
    isRevealingStandby: Boolean,
    health: PermissionHealth,
    testCountdownSec: Int,
    onLaunchStandbyNow: () -> Unit,
    onLaunchStandbyWithReveal: () -> Unit,
    onSlidePullProgress: (Float) -> Unit,
    onSlideConfirmStarted: () -> Unit,
    onSlideAnchorLayout: (confirmCenterInRoot: Offset, keepRectInRoot: Rect, discRectInRoot: Rect) -> Unit,
    onOpenThemesTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    onQuickWakeTest: () -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
) {
    // When the user taps "Apply" on the Themes tab while Home is off-screen, defer swapping
    // Home's MiniStandbyPhonePreview face by 180ms so the Apply animation on Themes never stalls
    // behind a synchronous off-screen VoltDockClockFace teardown/cold-compose!
    var displayedClock by remember { mutableStateOf(selectedClock) }
    LaunchedEffect(selectedClock, isPageActive) {
        if (isPageActive) {
            displayedClock = selectedClock
        } else if (displayedClock != selectedClock) {
            delay(180L)
            displayedClock = selectedClock
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = HomeListContentPadding,
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        // 1. Home Top Bar — `liquid-glass` layout rule ("One height per row: 44dp" + single shared `GlassButtonGroup`!)
        item(key = "home_top_bar", contentType = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PlayBlocksBrandLogo(
                        modifier = Modifier.size(44.dp),
                        cornerRadius = 14.dp,
                    )
                    Column {
                        Text(
                            text = "VoltDock",
                            color = Color.White,
                            style = HomeBrandTitleStyle,
                        )
                        if (testCountdownSec > 0) {
                            Text(
                                text = stringResource(R.string.test_wake_countdown, testCountdownSec),
                                color = Color(0xFFFFB829),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                // 1:1 Axia liquid-chrome prismatic pill (`(5) X 上的 Axia ...mp4`)
                AxiaChromeActionPill(
                    testCountdownSec = testCountdownSec,
                    showPermissionDot = !health.allGranted,
                    isLive = isPageActive,
                    onQuickWakeTest = onQuickWakeTest,
                    onOpenSettingsTab = onOpenSettingsTab,
                    shouldDraw = isPageVisible,
                )
            }
        }

        // 2. Dual Telemetry Metric Cards (Preserved 100% untouched: Battery & Power + Next Alarm)
        item(key = "home_metrics", contentType = "metrics") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MlrTokens.StackGapSm),
            ) {
                // Left: Ocean-Wave Liquid Battery Card (isolated leaf collector so battery ticks
                // never recompose the rest of HomeTabScreen!)
                HomeBatteryCardSlot(
                    batteryFlow = batteryFlow,
                    fallbackBattery = fallbackBattery,
                    isLive = isPageActive,
                    shouldDraw = isPageVisible,
                    modifier = Modifier.weight(1f),
                )

                // Right: Next Alarm Card — Crystal-clear `GlassCard` refracting the live Flowing Orion Nebula
                val wakeAccent = if (health.allGranted) Color(0xFF30D158) else Color(0xFFFF6B3D)
                LiquidGlassSkillCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(132.dp),
                    radius = 38.dp,
                    blur = 0.dp,
                    veilAlpha = 0f,
                    refractScale = 2.0f,
                    shouldDraw = isPageVisible,
                    onClick = onOpenSettingsTab,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = Color(0xFFE6EAF5).copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.home_metric_alarm),
                                color = Color(0xFFE6EAF5).copy(alpha = 0.88f),
                                style = HomeMetricLabelStyle,
                            )
                        }

                        val alarmText = nextAlarm?.let { alarm ->
                            if (previewSettings.use24HourFormat) alarm.formatted24h else alarm.formatted12h
                        } ?: "--:--"

                        Text(
                            text = alarmText,
                            color = if (nextAlarm != null) Color.White else Color(0xFFD2D8E6),
                            style = HomeAlarmValueStyle,
                            maxLines = 1,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .height(13.dp)
                                    .clip(CircleShape)
                                    .background(wakeAccent),
                            )
                            Text(
                                text = if (health.allGranted) {
                                    stringResource(R.string.home_wake_ready_short)
                                } else {
                                    stringResource(R.string.home_wake_setup_short, health.grantedCount, health.totalChecks)
                                },
                                color = Color(0xFFE8ECF6),
                                style = HomeWakeStatusStyle,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // 3. Active Clock Hero Preview Card — Crystal-clear `GlassCard` + Electric Iris `GlassButton` + `GlassBadge`
        item(key = "home_hero_preview", contentType = "hero_preview") {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.home_active_theme_label),
                                color = Color(0xFFFFB829),
                                style = HomeActiveThemeKickerStyle,
                            )
                            Text(
                                text = selectedClock.displayName,
                                color = Color.White,
                                style = HomeActiveThemeNameStyle,
                            )
                        }

                        // Electric Iris `#8052FF` signature pill CTA
                        LiquidGlassButton(
                            onClick = onOpenThemesTab,
                            height = 40.dp,
                            tintColor = Color(0xFF8052FF),
                            pullEnabled = true,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_switch_theme_link),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Live 16:9 landscape clock preview with corner flowing refractive `GlassBadge` ("Live" / "实时")
                    Box(modifier = Modifier.fillMaxWidth()) {
                        MiniStandbyPhonePreview(
                            style = displayedClock,
                            timeFlow = timeFlow,
                            battery = fallbackBattery,
                            batteryFlow = batteryFlow,
                            settings = previewSettings,
                            isLive = isPageActive,
                            modifier = Modifier.mlrPressable(pressedScale = 0.985f, onClick = onLaunchStandbyNow),
                        )

                        LiquidGlassBadge(
                            text = stringResource(R.string.home_live_badge),
                            isLive = isPageActive,
                            backgroundColor = Color(0xFFFF5A1F),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-8).dp),
                        )
                    }
                }
            }
        }

        // 4. Authentic `GlassSlideToConfirm` refracting the live Flowing Orion Nebula
        item(key = "home_slide_confirm", contentType = "slide_confirm") {
            GlassSlideToConfirm(
                isLive = isPageActive,
                isRevealing = isRevealingStandby,
                shouldDraw = isPageVisible,
                onLaunchTriggered = onLaunchStandbyWithReveal,
                onPullProgress = onSlidePullProgress,
                onConfirmStarted = onSlideConfirmStarted,
                onAnchorLayout = onSlideAnchorLayout,
            )
        }
    }
}

@Composable
private fun HomeBatteryCardSlot(
    batteryFlow: StateFlow<BatteryStatus>?,
    fallbackBattery: BatteryStatus,
    isLive: Boolean,
    shouldDraw: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val battery = if (batteryFlow != null) {
        batteryFlow.collectAsStateWithLifecycle().value
    } else {
        fallbackBattery
    }
    OceanWaveBatteryCard(
        battery = battery,
        isLive = isLive,
        modifier = modifier,
        shouldDraw = shouldDraw,
    )
}
