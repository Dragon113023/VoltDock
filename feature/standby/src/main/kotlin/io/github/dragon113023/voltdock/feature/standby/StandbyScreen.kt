package io.github.dragon113023.voltdock.feature.standby

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import io.github.dragon113023.voltdock.core.ui.oled.nightRedTint
import io.github.dragon113023.voltdock.core.ui.oled.oledPixelShift
import io.github.dragon113023.voltdock.core.ui.oled.rememberOledPixelShift
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSweepModel
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSweepShaders
import io.github.dragon113023.voltdock.core.ui.theme.OledBlack
import io.github.dragon113023.voltdock.core.ui.theme.SweepParticle
import io.github.dragon113023.voltdock.core.ui.theme.SweepParticleSpot
import io.github.dragon113023.voltdock.core.ui.theme.SweepWaveFront
import io.github.dragon113023.voltdock.core.ui.theme.VoltCyan
import io.github.dragon113023.voltdock.core.ui.theme.VoltGreen
import io.github.dragon113023.voltdock.core.ui.theme.drawLiquidGlassSweepFallbackWave
import io.github.dragon113023.voltdock.core.ui.theme.drawLiquidGlassSweepParticles
import io.github.dragon113023.voltdock.feature.clocks.VoltDockClockFace
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val BrightnessPillShape = RoundedCornerShape(24.dp)
private val HudBarShape = RoundedCornerShape(28.dp)
private val HudItemShape = RoundedCornerShape(20.dp)

/**
 * Full-screen OLED immersive Standby screen supporting swipeable clock faces,
 * vertical-drag brightness control, next system alarm pill, GPU night-red eye protection,
 * zero-recomposition pixel shifting, and proximity blackout.
 */
@Composable
fun StandbyScreen(
    uiState: StandbyUiState,
    time: ClockTimeSnapshot?,
    onIntent: (StandbyIntent) -> Unit,
    onOpenSettings: () -> Unit,
    onExitStandby: () -> Unit,
    modifier: Modifier = Modifier,
    revealEntranceSeed: Int = 0,
) {
    val styles = ClockStyle.entries
    val initialPage = remember { styles.indexOf(uiState.settings.selectedClock).coerceAtLeast(0) }
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { styles.size })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val latestState by rememberUpdatedState(uiState)
    val currentOnIntent by rememberUpdatedState(onIntent)
    val currentOnExitStandby by rememberUpdatedState(onExitStandby)
    var lastSyncedStyle by remember { mutableStateOf(uiState.settings.selectedClock) }
    var brightnessBannerVisible by remember { mutableStateOf(false) }
    var displayedBrightness by remember { mutableFloatStateOf(0.5f) }
    var brightnessBannerNightMode by remember { mutableStateOf(false) }
    var isDraggingBrightness by remember { mutableStateOf(false) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }

    // Sync external clock changes (cold-start DataStore load OR SINGLE_TOP re-entry after changing theme)
    LaunchedEffect(uiState.settings.selectedClock) {
        val targetStyle = uiState.settings.selectedClock
        if (targetStyle != lastSyncedStyle) {
            lastSyncedStyle = targetStyle
            val targetIdx = styles.indexOf(targetStyle).coerceAtLeast(0)
            if (pagerState.currentPage != targetIdx) {
                pagerState.scrollToPage(targetIdx)
            }
        }
    }

    // Sync user pager swipes back to persistent user settings
    LaunchedEffect(pagerState.settledPage) {
        val settledStyle = styles[pagerState.settledPage]
        if (settledStyle != lastSyncedStyle) {
            lastSyncedStyle = settledStyle
            currentOnIntent(StandbyIntent.SelectClock(settledStyle))
        }
    }

    // Auto-hide HUD after 4 seconds of inactivity (resets on any HUD interaction)
    LaunchedEffect(uiState.isHudVisible, hudInteractionTick) {
        if (uiState.isHudVisible) {
            delay(4_000L)
            currentOnIntent(StandbyIntent.HideHud)
        }
    }

    // Auto-hide brightness overlay 1.3s after user releases vertical drag
    LaunchedEffect(brightnessBannerVisible, isDraggingBrightness, displayedBrightness) {
        if (brightnessBannerVisible && !isDraggingBrightness) {
            delay(1_300L)
            brightnessBannerVisible = false
        }
    }

    // Keep as State<Offset> (DO NOT delegate with `by`!) so pixelShift is read strictly inside
    // graphicsLayer{} -> 0 recompositions during the 1.2s OLED pixel shift.
    val pixelShiftState = rememberOledPixelShift(
        enabled = uiState.settings.oledBurnInProtection,
    )
    // Memoize nightRedTint modifier so ColorMatrix + Paint are not reallocated on every 1Hz tick
    val nightRedModifier = remember(uiState.isNightRedActive) {
        Modifier.nightRedTint(enabled = uiState.isNightRedActive)
    }

    // Authentic `liquid-glass` Sweep arrival wave completing the seamless slider -> watchface turn
    // Shaders & particles are allocated LAZILY only when revealEntranceSeed > 0.
    val arrivalWave = remember { StandbyArrivalWaveDriver() }
    var isArrivalWavePlaying by remember { mutableStateOf(revealEntranceSeed > 0) }
    var arrivalFrameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(revealEntranceSeed) {
        if (revealEntranceSeed > 0) {
            arrivalWave.preLaunchBlack = true
            arrivalWave.active = true
            arrivalWave.fallbackAlpha = 0f
            isArrivalWavePlaying = true
            arrivalFrameTick++

            // Brief pure-OLED-black settle while portrait -> landscape surface locks invisibly
            delay(75L)

            val style = arrivalWave.style
            val totalSec = style.totalDurationSec
            val d = density.density.coerceAtLeast(1f)
            var startNanos = 0L

            while (true) {
                var finished = false
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    val elapsed = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
                    val w = arrivalWave.rootWidthPx.coerceAtLeast(1f)
                    val h = arrivalWave.rootHeightPx.coerceAtLeast(1f)
                    val k = LiquidGlassSweepModel.screenScale(w, h, d)
                    val ptScale = k * d
                    val vw = w / ptScale
                    val vh = h / ptScale

                    LiquidGlassSweepModel.evaluateCenterWaveFront(
                        elapsedSec = elapsed,
                        originPtX = vw * 0.5f,
                        originPtY = vh * 0.5f,
                        startRadiusPt = arrivalWave.startRadiusPt,
                        widthPt = vw,
                        heightPt = vh,
                        style = style,
                        out = arrivalWave.front,
                    )
                    arrivalWave.preLaunchBlack = false
                    arrivalWave.fallbackAlpha = LiquidGlassSweepModel.smoothstep(0.05f, 0.45f, arrivalWave.front.moved)
                    arrivalFrameTick = frameNanos
                    if (elapsed >= totalSec) {
                        finished = true
                    }
                }
                if (finished) break
            }

            arrivalWave.active = false
            arrivalWave.preLaunchBlack = false
            arrivalWave.fallbackAlpha = 1f
            isArrivalWavePlaying = false
            arrivalFrameTick++
        } else {
            arrivalWave.active = false
            arrivalWave.preLaunchBlack = false
            arrivalWave.fallbackAlpha = 1f
            isArrivalWavePlaying = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OledBlack)
            .onSizeChanged { sz ->
                arrivalWave.rootWidthPx = sz.width.toFloat()
                arrivalWave.rootHeightPx = sz.height.toFloat()
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { currentOnIntent(StandbyIntent.ToggleHud) },
                    onDoubleTap = { currentOnExitStandby() },
                )
            }
            .pointerInput(Unit) {
                var currentLevel = 0.5f
                var maxAllowed = 1.0f
                var adjustingNight = false
                var hasDragged = false

                detectVerticalDragGestures(
                    onDragStart = {
                        adjustingNight = latestState.isNightRedActive
                        maxAllowed = if (adjustingNight) 0.40f else 1.0f
                        currentLevel = when {
                            adjustingNight -> latestState.settings.nightBrightness
                            latestState.effectiveBrightness > 0f -> latestState.effectiveBrightness
                            else -> 0.50f
                        }.coerceIn(0.02f, maxAllowed)
                        hasDragged = false
                        brightnessBannerNightMode = adjustingNight
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val heightPx = size.height.toFloat().coerceAtLeast(320f)
                        val deltaFraction = (-dragAmount / (heightPx * 0.75f)) * maxAllowed
                        currentLevel = (currentLevel + deltaFraction).coerceIn(0.02f, maxAllowed)
                        if (!hasDragged) {
                            hasDragged = true
                            isDraggingBrightness = true
                            brightnessBannerVisible = true
                        }
                        displayedBrightness = currentLevel
                        currentOnIntent(StandbyIntent.PreviewBrightness(currentLevel))
                    },
                    onDragEnd = {
                        isDraggingBrightness = false
                        if (hasDragged) {
                            currentOnIntent(StandbyIntent.CommitBrightness(currentLevel, adjustingNight))
                        }
                    },
                    onDragCancel = {
                        isDraggingBrightness = false
                        if (hasDragged) {
                            currentOnIntent(StandbyIntent.CommitBrightness(currentLevel, adjustingNight))
                        }
                    },
                )
            },
    ) {
        // Main OLED content wrapped in AGSL `LiquidGlassSweep` arrival wave (0% idle overhead once complete!),
        // GPU Night Red tint & zero-recomposition pixel shift
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = arrivalFrameTick
                    if (!arrivalWave.active) {
                        alpha = 1f
                        renderEffect = null
                        return@graphicsLayer
                    }
                    if (arrivalWave.preLaunchBlack) {
                        alpha = 0f
                        renderEffect = null
                        return@graphicsLayer
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        alpha = 1f
                        renderEffect = arrivalWave.getOrCreateShaders().buildWaveEffect(
                            widthPx = size.width,
                            heightPx = size.height,
                            density = density.density.coerceAtLeast(1f),
                            front = arrivalWave.front,
                            style = arrivalWave.style,
                            isArrivalMode = true,
                        )
                    } else {
                        alpha = arrivalWave.fallbackAlpha
                        renderEffect = null
                    }
                }
                .then(nightRedModifier)
                .oledPixelShift { pixelShiftState.value },
        ) {
            if (time != null) {
                HorizontalPager(
                    state = pagerState,
                    key = { styles[it].id },
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    // Only animate the settled active page while idle and unobstructed
                    // so swiping across heavy pyramid/shader pages stays locked at 120fps
                    // and off-screen or proximity-covered pages burn 0% CPU/GPU.
                    val isPageAnimating by remember(page) {
                        derivedStateOf {
                            !pagerState.isScrollInProgress && pagerState.settledPage == page
                        }
                    }
                    VoltDockClockFace(
                        style = styles[page],
                        time = time,
                        battery = uiState.battery,
                        settings = uiState.settings,
                        animate = isPageAnimating && !uiState.shouldBlackoutForProximity,
                    )
                }
            }

            // Next system alarm pill (top-left, zero extra permissions)
            val nextAlarm = uiState.nextAlarm
            if (uiState.settings.showNextAlarm && nextAlarm != null) {
                NextAlarmPill(
                    alarm = nextAlarm,
                    use24Hour = uiState.settings.use24HourFormat,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 18.dp, start = 22.dp),
                )
            }

            // Subtle floating charging telemetry pill (isolated so pagerState.currentPage never recomposes root)
            if (uiState.settings.showBatteryPill) {
                ChargingTelemetryPillOverlay(
                    pagerState = pagerState,
                    battery = uiState.battery,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp, end = 22.dp),
                )
            }
        }

        // Non-blocking twinkling light particle pass (plus API 26-32 fallback wave) during arrival sweep
        if (isArrivalWavePlaying) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = arrivalFrameTick
                if (!arrivalWave.active || arrivalWave.preLaunchBlack) return@Canvas
                val d = density.density.coerceAtLeast(1f)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    drawLiquidGlassSweepFallbackWave(
                        front = arrivalWave.front,
                        style = arrivalWave.style,
                        density = d,
                        isArrivalMode = true,
                    )
                }
                drawLiquidGlassSweepParticles(
                    front = arrivalWave.front,
                    particles = arrivalWave.particles,
                    startRadiusPt = arrivalWave.startRadiusPt,
                    style = arrivalWave.style,
                    density = d,
                    scratchSpot = arrivalWave.scratchSpot,
                )
            }
        }

        // Smooth OLED vertical-swipe brightness indicator
        AnimatedVisibility(
            visible = brightnessBannerVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp),
        ) {
            BrightnessOverlayPill(
                brightness = displayedBrightness,
                isNightMode = brightnessBannerNightMode,
            )
        }

        // Page indicator & floating HUD bar on tap (isolated from 1Hz time ticks & pager swipes)
        AnimatedVisibility(
            visible = uiState.isHudVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.standby_gesture_hint),
                    color = Color(0xFF7D8596),
                    fontSize = 11.sp,
                )
                StandbyHudBar(
                    pagerState = pagerState,
                    isNightRedForced = uiState.settings.forceNightRedMode,
                    onSelectPage = { index ->
                        hudInteractionTick++
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                    onToggleNightRed = {
                        hudInteractionTick++
                        currentOnIntent(StandbyIntent.ToggleManualNightRed)
                    },
                    onOpenSettings = onOpenSettings,
                    onExit = onExitStandby,
                )
            }
        }

        // Proximity cover blackout overlay (consumes accidental pocket/face-down touches)
        AnimatedVisibility(
            visible = uiState.shouldBlackoutForProximity,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(OledBlack)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
    }
}

@Composable
private fun ChargingTelemetryPillOverlay(
    pagerState: PagerState,
    battery: BatteryStatus,
    modifier: Modifier = Modifier,
) {
    val showPill by remember(pagerState) {
        derivedStateOf {
            !ClockStyle.entries[pagerState.currentPage].hasBuiltInBatteryDisplay
        }
    }
    if (showPill) {
        ChargingTelemetryPill(
            battery = battery,
            modifier = modifier,
        )
    }
}

@Composable
private fun NextAlarmPill(
    alarm: NextAlarmInfo,
    use24Hour: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = remember(alarm, use24Hour) {
        if (use24Hour) {
            "${alarm.dayPrefix} ${alarm.formatted24h}"
        } else {
            "${alarm.dayPrefix} ${alarm.formatted12h}"
        }
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF14161B).copy(alpha = 0.68f))
            .border(1.dp, Color(0xFF282D38), CircleShape)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Alarm,
            contentDescription = stringResource(R.string.standby_cd_next_alarm),
            tint = Color(0xFFFFB547),
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = Color(0xFFD6DCE8),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun BrightnessOverlayPill(
    brightness: Float,
    isNightMode: Boolean,
) {
    val percent = (brightness * 100f).roundToInt().coerceIn(2, 100)
    val accent = if (isNightMode) Color(0xFFFF453A) else VoltCyan
    val fraction = if (isNightMode) (brightness / 0.40f).coerceIn(0.05f, 1f) else brightness.coerceIn(0.02f, 1f)

    Row(
        modifier = Modifier
            .clip(BrightnessPillShape)
            .background(Color(0xFF14171E).copy(alpha = 0.90f))
            .border(1.dp, Color(0xFF2D3342), BrightnessPillShape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isNightMode) Icons.Rounded.NightsStay else Icons.Rounded.Brightness6,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isNightMode) {
                    stringResource(R.string.standby_night_brightness_label, percent)
                } else {
                    stringResource(R.string.standby_brightness_label, percent)
                },
                color = Color(0xFFF3F5F8),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2B303C)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accent),
                )
            }
        }
    }
}

@Composable
private fun ChargingTelemetryPill(
    battery: BatteryStatus,
    modifier: Modifier = Modifier,
) {
    val accent = if (battery.isCharging) VoltGreen else Color(0xFF9EA5B5)
    val wattsLabel = remember(battery.isCharging, battery.estimatedWatts) {
        if (battery.isCharging && battery.estimatedWatts > 0.5f) {
            " · ${"%.1f".format(battery.estimatedWatts)}W"
        } else null
    }
    val tempLabel = remember(battery.temperatureCelsius) {
        if (battery.temperatureCelsius > 0f) {
            " · ${"%.0f".format(battery.temperatureCelsius)}°C"
        } else null
    }

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xFF14161B).copy(alpha = 0.72f))
            .border(1.dp, Color(0xFF282D38), CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (battery.isCharging) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.standby_cd_charging),
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(2.dp))
        }
        Text(
            text = "${battery.levelPercent}%",
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
        )
        if (wattsLabel != null) {
            Text(
                text = wattsLabel,
                color = Color(0xFFB7C0CF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        if (tempLabel != null) {
            Text(
                text = tempLabel,
                color = Color(0xFF8C94A4),
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun StandbyHudBar(
    pagerState: PagerState,
    isNightRedForced: Boolean,
    onSelectPage: (Int) -> Unit,
    onToggleNightRed: () -> Unit,
    onOpenSettings: () -> Unit,
    onExit: () -> Unit,
) {
    val styles = ClockStyle.entries
    val activeIndex by remember(pagerState) { derivedStateOf { pagerState.currentPage } }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (activeIndex - 1).coerceAtLeast(0))

    LaunchedEffect(activeIndex) {
        listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
    }

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .clip(HudBarShape)
            .background(Color(0xFF181B22).copy(alpha = 0.92f))
            .border(1.dp, Color(0xFF303543), HudBarShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(
                items = styles,
                key = { _, style -> style.id },
            ) { index, style ->
                val selected = index == activeIndex
                Text(
                    text = style.displayName,
                    color = if (selected) Color.Black else Color(0xFFC5CBD8),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .clip(HudItemShape)
                        .background(if (selected) VoltCyan else Color.Transparent)
                        .clickable { onSelectPage(index) }
                        .padding(horizontal = 11.dp, vertical = 7.dp),
                )
            }
        }

        IconButton(onClick = onToggleNightRed, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.NightsStay,
                contentDescription = stringResource(R.string.standby_cd_night_red),
                tint = if (isNightRedForced) Color(0xFFFF453A) else Color(0xFFC5CBD8),
                modifier = Modifier.size(19.dp),
            )
        }

        IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.standby_cd_settings),
                tint = Color(0xFFC5CBD8),
                modifier = Modifier.size(19.dp),
            )
        }

        IconButton(onClick = onExit, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.standby_cd_exit),
                tint = Color(0xFFFF6961),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Mutable draw-phase controller for `StandbyScreen`'s `liquid-glass` Sweep arrival wave
 * (zero Compose recompositions per frame; lazy shader/particle init; clears `renderEffect` once finished).
 */
private class StandbyArrivalWaveDriver {
    var active: Boolean = false
    var preLaunchBlack: Boolean = false
    var fallbackAlpha: Float = 1f
    var rootWidthPx: Float = 0f
    var rootHeightPx: Float = 0f
    val startRadiusPt: Float = 18f

    val style = LiquidGlassSweepModel.ArrivalWaveStyle
    val front = SweepWaveFront()
    val particles: List<SweepParticle> by lazy(LazyThreadSafetyMode.NONE) {
        LiquidGlassSweepModel.makeParticles(style)
    }
    val scratchSpot = SweepParticleSpot()

    private var shaders: LiquidGlassSweepShaders? = null

    fun getOrCreateShaders(): LiquidGlassSweepShaders =
        shaders ?: LiquidGlassSweepShaders().also { shaders = it }
}
