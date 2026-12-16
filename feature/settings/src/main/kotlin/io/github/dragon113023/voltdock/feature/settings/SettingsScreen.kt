package io.github.dragon113023.voltdock.feature.settings

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.ui.theme.AppBackgroundBackdropState
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSweepModel
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSweepShaders
import io.github.dragon113023.voltdock.core.ui.theme.LocalAppBackgroundBackdrop
import io.github.dragon113023.voltdock.core.ui.theme.SweepParticleSpot
import io.github.dragon113023.voltdock.core.ui.theme.SweepWaveFront
import io.github.dragon113023.voltdock.core.ui.theme.drawLiquidGlassSweepFallbackWave
import io.github.dragon113023.voltdock.core.ui.theme.drawLiquidGlassSweepParticles
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.pow

@Immutable
data class PermissionHealth(
    val hasOverlayPermission: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val hasNotificationPermission: Boolean,
    val hasFullScreenIntentPermission: Boolean = true,
    val needsOemLockScreenCheck: Boolean = false,
    val hasOemLockScreenPermission: Boolean = true,
) {
    val totalChecks: Int
        get() {
            val base = when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> 4
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> 3
                else -> 2
            }
            return if (needsOemLockScreenCheck) base + 1 else base
        }

    val grantedCount: Int
        get() {
            var count = 0
            if (hasOverlayPermission) count++
            if (isIgnoringBatteryOptimizations) count++
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && hasNotificationPermission) count++
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && hasFullScreenIntentPermission) count++
            if (needsOemLockScreenCheck && hasOemLockScreenPermission) count++
            return count
        }

    val allGranted: Boolean get() = grantedCount == totalChecks
}

private class ProgrammaticScrollRef {
    var job: Job? = null
    var seq: Int = 0
}

private class JobRef {
    var job: Job? = null
}

private val TabScrollSpring = spring<Float>(
    dampingRatio = 0.88f,
    stiffness = 460f,
)
private val StaticFallbackBattery = BatteryStatus()

/**
 * Main VoltDock Control Shell designed with the 「简约-浅色-大圆角」Design System:
 * - #F5F5F5 airy canvas + slow-drifting pastel top atmosphere glow
 * - High-performance [HorizontalPager] keeping all 3 tabs warm in memory for zero-jank
 *   120fps tab switches AND seamless left/right swipe navigation across Home / Themes / Settings
 * - Centered floating pill bottom dock (`h: 56dp, r: 32dp`)
 */
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    viewModel: SettingsViewModel,
    onLaunchStandbyNow: (fromReveal: Boolean) -> Unit,
    onScheduleDelayedWakeTest: (delaySeconds: Int) -> Unit,
    onSyncMonitorService: (Boolean) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val latestLaunchStandbyNow by rememberUpdatedState(onLaunchStandbyNow)
    val latestScheduleDelayedWakeTest by rememberUpdatedState(onScheduleDelayedWakeTest)
    val latestSyncMonitorService by rememberUpdatedState(onSyncMonitorService)
    val latestRequestNotifPerm by rememberUpdatedState(onRequestNotificationPermission)

    val tabs = VoltDockTab.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val programmaticScrollRef = remember { ProgrammaticScrollRef() }
    val programmaticTargetTabState = remember { mutableStateOf<VoltDockTab?>(null) }
    val isPagerDraggedRef = remember { booleanArrayOf(false) }

    // Observe pager drag start/end WITHOUT reading state in SettingsScreen composition!
    // If the user physically starts swiping mid-programmatic scroll, hand control immediately to their finger.
    LaunchedEffect(pagerState) {
        var activeDrags = 0
        pagerState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    activeDrags++
                    isPagerDraggedRef[0] = true
                    if (programmaticTargetTabState.value != null) {
                        programmaticScrollRef.seq += 1
                        programmaticScrollRef.job?.cancel()
                        programmaticScrollRef.job = null
                        programmaticTargetTabState.value = null
                    }
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    activeDrags = (activeDrags - 1).coerceAtLeast(0)
                    isPagerDraggedRef[0] = activeDrags > 0
                }
            }
        }
    }

    var health by remember { mutableStateOf(inspectPermissions(context)) }
    val deviceRom = remember { RomHelper.detectDeviceRom() }
    var testCountdownSec by remember { mutableIntStateOf(0) }
    val initialMetrics = remember(context) { context.resources.displayMetrics }
    var viewportWidthPx by remember { mutableFloatStateOf(initialMetrics.widthPixels.toFloat()) }
    var viewportHeightPx by remember { mutableFloatStateOf(initialMetrics.heightPixels.toFloat()) }
    val isResumedState = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    // Authentic `liquid-glass` Sweep transition state (pullPage -> gather/strike -> Distortion Wave -> OLED black)
    val sweep = remember { SettingsSweepDriver() }
    val sweepShaders = remember { LiquidGlassSweepShaders() }
    var isRevealingStandby by remember { mutableStateOf(false) }
    var sweepFrameTick by remember { mutableLongStateOf(0L) }
    val sweepJobRef = remember { JobRef() }

    // Shared phase-locked clock for Flowing Orion Nebula + live refracting crystal GlassCards.
    // The nebula drifts at 0.052 cycles/s (< 0.1px per 33ms), so publishing ticks at ~60Hz idle
    // and ~30Hz during active HorizontalPager swipes keeps the nebula visually identical while
    // cutting GPU AGSL overdraw by 50–75% so 120/144Hz tab swipes never drop frames!
    val nebulaClock = remember { floatArrayOf(3.0f) }
    var nebulaFrameTick by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isResumedState.value) {
        if (!isResumedState.value) return@LaunchedEffect
        var lastNanos = 0L
        var lastPublishedNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    if (sweep.phase != SettingsSweepPhase.LOCKED_BLACK) {
                        nebulaClock[0] += dt
                    }
                }
                lastNanos = nanos
                if (sweep.phase != SettingsSweepPhase.LOCKED_BLACK) {
                    val minIntervalNanos = if (pagerState.isScrollInProgress) 33_000_000L else 16_000_000L
                    if (lastPublishedNanos == 0L || (nanos - lastPublishedNanos) >= minIntervalNanos) {
                        lastPublishedNanos = nanos
                        nebulaFrameTick = nanos
                    }
                }
            }
        }
    }

    val orionNebulaBitmap = rememberOrionNebulaBitmap()
    val backdropState = remember(
        orionNebulaBitmap,
        viewportWidthPx,
        viewportHeightPx,
    ) {
        AppBackgroundBackdropState(
            nebulaBitmap = orionNebulaBitmap,
            viewportWidthPx = viewportWidthPx,
            viewportHeightPx = viewportHeightPx,
            liveTimeSec = { nebulaClock[0] },
            liveFrameTick = { nebulaFrameTick },
        )
    }

    val resetSweepState = remember(sweep, sweepJobRef) {
        {
            sweepJobRef.job?.cancel()
            sweepJobRef.job = null
            sweep.reset()
            isRevealingStandby = false
            sweepFrameTick++
            Unit
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumedState.value = true
                    health = inspectPermissions(context)
                    if (isRevealingStandby || sweep.phase != SettingsSweepPhase.IDLE) {
                        resetSweepState()
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isResumedState.value = false
                }
                Lifecycle.Event.ON_STOP -> {
                    if (isRevealingStandby || sweep.phase != SettingsSweepPhase.IDLE) {
                        resetSweepState()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Phase 1 (`pullPage`): live page lean-in & ring haze while user drags `GlassSlideToConfirm`
    val onSlidePullProgress = remember(sweep) {
        { progress: Float ->
            if (sweep.phase == SettingsSweepPhase.IDLE) {
                val clamped = progress.coerceIn(0f, 1f)
                sweep.pullProgress = clamped
                if (clamped > 0.002f) {
                    val k = clamped.pow(2.4f)
                    sweep.gather = 0.28f * k
                    sweep.haze = 0.85f * k
                } else {
                    sweep.gather = 0f
                    sweep.haze = 0f
                }
                sweepFrameTick++
            }
        }
    }

    // Phase 2 (`gather -> strike`): starts the exact instant the slider confirms & collapses into its disc
    val onSlideConfirmStarted = remember(sweep, sweepJobRef, scope, resetSweepState) {
        {
            if (sweep.phase == SettingsSweepPhase.IDLE) {
                sweep.phase = SettingsSweepPhase.STRIKE
                sweep.strikeFromGather = sweep.gather
                sweep.strikeFromHaze = sweep.haze
                isRevealingStandby = true
                sweepJobRef.job?.cancel()
                sweepJobRef.job = scope.launch {
                    val strikeDurationSec = 0.38f
                    val failsafeTimeoutSec = strikeDurationSec + 1.2f
                    var startNanos = 0L
                    var timedOut = false
                    while (sweep.phase == SettingsSweepPhase.STRIKE) {
                        withFrameNanos { frameNanos ->
                            if (startNanos == 0L) startNanos = frameNanos
                            val elapsed = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
                            val t = (elapsed / strikeDurationSec).coerceIn(0f, 1f)
                            // Exact `glass-sweep.ts` gather -> blow curve (`ease(t)*t` into `land(t)`)
                            val curve = if (t < 0.45f) {
                                val u = t / 0.45f
                                LiquidGlassSweepModel.ease(u) * u * 0.42f
                            } else {
                                val u = (t - 0.45f) / 0.55f
                                0.42f + 0.58f * LiquidGlassSweepModel.land(u)
                            }
                            sweep.gather = sweep.strikeFromGather + (1.55f - sweep.strikeFromGather) * curve
                            sweep.haze = sweep.strikeFromHaze + (1.0f - sweep.strikeFromHaze) * LiquidGlassSweepModel.ease(t)
                            sweepFrameTick = frameNanos
                            if (elapsed >= failsafeTimeoutSec) {
                                timedOut = true
                            }
                        }
                        if (timedOut) {
                            resetSweepState()
                            break
                        }
                    }
                }
            }
        }
    }

    // Phase 3 (`turnBehindWave`): bursts the Distortion Wave ring from under the confirmed thumb disc
    val launchWithLiquidGlassSweep = remember(sweep, sweepJobRef, scope, density, resetSweepState) {
        {
            if (sweep.phase != SettingsSweepPhase.WAVE && sweep.phase != SettingsSweepPhase.LOCKED_BLACK) {
                sweep.phase = SettingsSweepPhase.WAVE
                sweep.waveFromGather = sweep.gather.coerceAtLeast(1.1f)
                sweep.waveLaunchedStandby = false
                isRevealingStandby = true
                sweepJobRef.job?.cancel()
                sweepJobRef.job = scope.launch {
                    val style = sweep.style
                    val d = density.density.coerceAtLeast(1f)
                    var startNanos = 0L
                    val totalSec = style.totalDurationSec

                    while (sweep.phase == SettingsSweepPhase.WAVE) {
                        withFrameNanos { frameNanos ->
                            if (startNanos == 0L) startNanos = frameNanos
                            val elapsed = ((frameNanos - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
                            val w = sweep.rootWidthPx.coerceAtLeast(1f)
                            val h = sweep.rootHeightPx.coerceAtLeast(1f)
                            val k = LiquidGlassSweepModel.screenScale(w, h, d)
                            val ptScale = k * d
                            val vw = w / ptScale
                            val vh = h / ptScale

                            val originPx = sweep.resolvedOriginPx(w, h, d)
                            val discPx = sweep.discRectPx
                            val startRadiusPt = (((discPx?.width ?: (72f * d)) * 0.5f) / ptScale).coerceAtLeast(12f)
                            sweep.waveStartRadiusPt = startRadiusPt

                            LiquidGlassSweepModel.evaluateCenterWaveFront(
                                elapsedSec = elapsed,
                                originPtX = originPx.x / ptScale,
                                originPtY = originPx.y / ptScale,
                                startRadiusPt = startRadiusPt,
                                widthPt = vw,
                                heightPt = vh,
                                style = style,
                                out = sweep.front,
                            )

                            // Releasing gather lean over `SWEEP.letGo` (240ms)
                            val go = (1f - elapsed / 0.24f).coerceAtLeast(0f)
                            sweep.gather = sweep.waveFromGather * go * go
                            sweep.haze = (sweep.waveFromGather.coerceAtMost(1f)) * go

                            // Keep confirmed thumb disc in front until ring clears it (`glass-sweep.ts:927`)
                            val discR = (discPx?.width ?: (72f * d)) * 0.5f
                            val keepProgress = ((sweep.front.radius * ptScale - discR - 14f * d) / (0.24f * h))
                                .coerceIn(0f, 1f)
                            sweep.underAlpha = 1f - LiquidGlassSweepModel.ease(keepProgress)

                            sweepFrameTick = frameNanos

                            // Launch StandbyActivity the instant the opaque OLED-black wave core covers all 4 corners!
                            if (sweep.front.hasCleared && !sweep.waveLaunchedStandby) {
                                sweep.waveLaunchedStandby = true
                                latestLaunchStandbyNow(true)
                            }
                            if (elapsed >= totalSec) {
                                sweep.phase = SettingsSweepPhase.LOCKED_BLACK
                            }
                        }
                    }

                    // Hold airtight pure OLED black briefly until ON_STOP completes the activity switch;
                    // failsafe reset if the system blocked launching StandbyActivity.
                    delay(750L)
                    if (isRevealingStandby) {
                        resetSweepState()
                    }
                }
            }
        }
    }

    LaunchedEffect(testCountdownSec) {
        if (testCountdownSec > 0) {
            delay(1_000L)
            testCountdownSec -= 1
        }
    }

    val triggerWakeTest = remember {
        {
            if (testCountdownSec == 0) {
                testCountdownSec = 3
                latestScheduleDelayedWakeTest(3)
            }
        }
    }

    val navigateToTab = remember(pagerState, scope, programmaticScrollRef, programmaticTargetTabState) {
        { target: VoltDockTab ->
            val alreadySettled = target.ordinal == pagerState.currentPage &&
                !pagerState.isScrollInProgress &&
                pagerState.currentPageOffsetFraction.absoluteValue < 0.001f
            if (!alreadySettled) {
                programmaticScrollRef.job?.cancel()
                val mySeq = ++programmaticScrollRef.seq
                programmaticTargetTabState.value = target
                programmaticScrollRef.job = scope.launch {
                    try {
                        pagerState.animateScrollToPage(
                            page = target.ordinal,
                            animationSpec = TabScrollSpring,
                        )
                    } finally {
                        if (programmaticScrollRef.seq == mySeq) {
                            programmaticTargetTabState.value = null
                        }
                    }
                }
            }
        }
    }

    val onLaunchDirect = remember { { latestLaunchStandbyNow(false) } }
    val onLaunchWithStyle = remember { { _: ClockStyle -> latestLaunchStandbyNow(false) } }
    val onSyncMonitorStable = remember { { enabled: Boolean -> latestSyncMonitorService(enabled) } }
    val onRequestNotifStable = remember { { latestRequestNotifPerm() } }
    val onOpenThemesTab = remember(navigateToTab) { { navigateToTab(VoltDockTab.THEMES) } }
    val onOpenSettingsTab = remember(navigateToTab) { { navigateToTab(VoltDockTab.SETTINGS) } }
    val onSlideAnchorLayout = remember(sweep) {
        { center: Offset, keepRect: Rect, discRect: Rect ->
            sweep.originPx = center
            sweep.keepRectPx = keepRect
            sweep.discRectPx = discRect
        }
    }

    // Extract narrow settings slices so frequent BatteryStatus ticks from MainActivity NEVER
    // recompose HomeTabScreenContent, ThemesTabScreenContent, or SettingsTabScreenContent!
    val settings = uiState.settings
    val previewSettings = remember(
        settings.use24HourFormat,
        settings.showSeconds,
        settings.showDate,
        settings.showBatteryPill,
    ) {
        settings.toClockPreviewSettings()
    }
    val settingsTabPrefs = remember(
        settings.autoLaunchOnCharge,
        settings.requireLandscapeForAutoLaunch,
        settings.autoExitOnUnplug,
        settings.oledBurnInProtection,
        settings.autoNightRedMode,
        settings.nightEnterLuxThreshold,
        settings.nightBrightness,
        settings.standbyBrightness,
        settings.forceNightRedMode,
        settings.proximityDimEnabled,
    ) {
        settings.toSettingsTabPrefs()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                if (sz.width > 0 && sz.height > 0) {
                    sweep.rootWidthPx = sz.width.toFloat()
                    sweep.rootHeightPx = sz.height.toFloat()
                    viewportWidthPx = sz.width.toFloat()
                    viewportHeightPx = sz.height.toFloat()
                }
            },
    ) {
        // Main Settings UI wrapped in zero-recomposition AGSL `LiquidGlassSweep` RenderEffect
        // (0% idle overhead: `renderEffect == null` whenever `phase == IDLE && gather == 0f`)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    @Suppress("UNUSED_VARIABLE")
                    val tick = sweepFrameTick
                    val w = size.width
                    val h = size.height
                    if (w <= 1f || h <= 1f) {
                        renderEffect = null
                        return@graphicsLayer
                    }
                    val d = this.density.coerceAtLeast(1f)
                    val originPx = sweep.resolvedOriginPx(w, h, d)

                    when (sweep.phase) {
                        SettingsSweepPhase.IDLE,
                        SettingsSweepPhase.STRIKE -> {
                            if (sweep.gather > 0.002f || sweep.haze > 0.002f) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    scaleX = 1f
                                    scaleY = 1f
                                    renderEffect = sweepShaders.buildGatherEffect(
                                        widthPx = w,
                                        heightPx = h,
                                        density = d,
                                        originPx = originPx,
                                        gather = sweep.gather,
                                        haze = sweep.haze,
                                        keepRectPx = sweep.keepRectPx,
                                        keepCornerPx = 44f * d,
                                        keepSoftPx = 18f * d,
                                    )
                                } else {
                                    // API 26-32 fallback: gentle zoom-lean toward slider confirm origin
                                    val s = 1f - 0.032f * sweep.gather.coerceIn(0f, 1.6f)
                                    transformOrigin = TransformOrigin(
                                        (originPx.x / w).coerceIn(0f, 1f),
                                        (originPx.y / h).coerceIn(0f, 1f),
                                    )
                                    scaleX = s
                                    scaleY = s
                                    renderEffect = null
                                }
                            } else {
                                scaleX = 1f
                                scaleY = 1f
                                renderEffect = null
                            }
                        }

                        SettingsSweepPhase.WAVE -> {
                            scaleX = 1f
                            scaleY = 1f
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val disc = sweep.discRectPx
                                renderEffect = sweepShaders.buildWaveEffect(
                                    widthPx = w,
                                    heightPx = h,
                                    density = d,
                                    front = sweep.front,
                                    style = sweep.style,
                                    isArrivalMode = false,
                                    residualGather = sweep.gather,
                                    underRectPx = disc,
                                    underCornerPx = (disc?.width ?: 0f) * 0.5f,
                                    underAlpha = sweep.underAlpha,
                                )
                            } else {
                                renderEffect = null
                            }
                        }

                        SettingsSweepPhase.LOCKED_BLACK -> {
                            scaleX = 1f
                            scaleY = 1f
                            renderEffect = null
                        }
                    }
                },
        ) {
            // Permanent Full-Bleed Flowing Orion Nebula Live Background (0px blur, 0% scrim, +90° portrait)
            OrionNebulaLiveBackground(
                nebulaBitmap = orionNebulaBitmap,
                liveTimeSec = backdropState.liveTimeSec,
                liveFrameTick = backdropState.liveFrameTick,
            )

            CompositionLocalProvider(LocalAppBackgroundBackdrop provides backdropState) {
                // All 3 tabs stay composed in memory (beyondViewportPageCount = 2) -> zero cold-compose lag;
                // pageOffset is read ONLY inside graphicsLayer so horizontal tab swiping has 0 recompositions!
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 2,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) { page ->
                    val isPageActive by remember(pagerState, page) {
                        derivedStateOf { isResumedState.value && pagerState.settledPage == page }
                    }
                    // Strictly `< 0.995f` so off-screen adjacent tabs (distance == 1.0 at rest!)
                    // NEVER execute heavy AGSL LiquidGlassSkillCard shaders behind the active tab!
                    val isPageVisible = remember(pagerState, page) {
                        {
                            val pos = pagerState.currentPage + pagerState.currentPageOffsetFraction
                            (pos - page).absoluteValue < 0.995f
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Scale only (keep alpha = 1f so Android HWUI NEVER allocates two
                                // full-screen 2K offscreen FBOs during horizontal tab swipes!)
                                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                    .absoluteValue
                                    .coerceIn(0f, 1f)
                                val s = 1f - 0.025f * pageOffset
                                scaleX = s
                                scaleY = s
                            },
                    ) {
                        when (tabs[page]) {
                            VoltDockTab.HOME -> HomeTabScreenContent(
                                selectedClock = settings.selectedClock,
                                previewSettings = previewSettings,
                                nextAlarm = uiState.nextAlarm,
                                timeFlow = viewModel.previewTimeFlow,
                                batteryFlow = viewModel.batteryFlow,
                                fallbackBattery = StaticFallbackBattery,
                                isPageActive = isPageActive,
                                isPageVisible = isPageVisible,
                                isRevealingStandby = isRevealingStandby,
                                health = health,
                                testCountdownSec = testCountdownSec,
                                onLaunchStandbyNow = onLaunchDirect,
                                onLaunchStandbyWithReveal = launchWithLiquidGlassSweep,
                                onSlidePullProgress = onSlidePullProgress,
                                onSlideConfirmStarted = onSlideConfirmStarted,
                                onSlideAnchorLayout = onSlideAnchorLayout,
                                onOpenThemesTab = onOpenThemesTab,
                                onOpenSettingsTab = onOpenSettingsTab,
                                onQuickWakeTest = triggerWakeTest,
                            )

                            VoltDockTab.THEMES -> ThemesTabScreenContent(
                                selectedClock = settings.selectedClock,
                                previewSettings = previewSettings,
                                showNextAlarm = settings.showNextAlarm,
                                timeFlow = viewModel.previewTimeFlow,
                                batteryFlow = viewModel.batteryFlow,
                                fallbackBattery = StaticFallbackBattery,
                                nextAlarmFlow = viewModel.nextAlarmFlow,
                                fallbackNextAlarm = null,
                                isPageActive = isPageActive,
                                isPageVisible = isPageVisible,
                                viewModel = viewModel,
                                onLaunchWithStyle = onLaunchWithStyle,
                            )

                            VoltDockTab.SETTINGS -> SettingsTabScreenContent(
                                prefs = settingsTabPrefs,
                                viewModel = viewModel,
                                health = health,
                                deviceRom = deviceRom,
                                testCountdownSec = testCountdownSec,
                                isPageVisible = isPageVisible,
                                onStartWakeTest = triggerWakeTest,
                                onSyncMonitorService = onSyncMonitorStable,
                                onRequestNotificationPermission = onRequestNotifStable,
                            )
                        }
                    }
                }

                // Isolated host so `pagerState.currentPage` flipping mid-swipe ONLY recomposes the
                // bottom tab dock, NEVER `SettingsScreen` or `HorizontalPager`!
                LiquidGlassTabsDockHost(
                    pagerState = pagerState,
                    programmaticTargetTabState = programmaticTargetTabState,
                    isPagerDraggedRef = isPagerDraggedRef,
                    showSettingsAlertDot = !health.allGranted,
                    onSelectTab = navigateToTab,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 16.dp),
                )
            }
        }

        // Top overlay for `LiquidGlassSweep` twinkling light particles (and API 26-32 fallback / OLED black lock)
        if (isRevealingStandby) {
            LiquidGlassSweepParticlesOverlay(
                sweep = sweep,
                frameTick = { sweepFrameTick },
                density = density.density,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(100f),
            )
        }
    }
}

@Composable
private fun LiquidGlassTabsDockHost(
    pagerState: PagerState,
    programmaticTargetTabState: State<VoltDockTab?>,
    isPagerDraggedRef: BooleanArray,
    showSettingsAlertDot: Boolean,
    onSelectTab: (VoltDockTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = VoltDockTab.entries
    val selectedTab by remember(pagerState, programmaticTargetTabState) {
        derivedStateOf { programmaticTargetTabState.value ?: tabs[pagerState.currentPage] }
    }
    val pagerPosition = remember(pagerState, tabs) {
        {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (tabs.size - 1).toFloat())
        }
    }
    val isUserPagerSwiping = remember(pagerState, programmaticTargetTabState) {
        { pagerState.isScrollInProgress && programmaticTargetTabState.value == null }
    }
    val isUserPagerDragging = remember(isPagerDraggedRef) {
        { isPagerDraggedRef[0] }
    }

    LiquidGlassTabsDock(
        selectedTab = selectedTab,
        showSettingsAlertDot = showSettingsAlertDot,
        onSelectTab = onSelectTab,
        pagerPosition = pagerPosition,
        isUserPagerSwiping = isUserPagerSwiping,
        isUserPagerDragging = isUserPagerDragging,
        modifier = modifier,
    )
}

private enum class SettingsSweepPhase {
    IDLE,
    STRIKE,
    WAVE,
    LOCKED_BLACK,
}

/**
 * Mutable draw-phase controller for `SettingsScreen`'s `liquid-glass` Sweep transition
 * (read strictly inside `graphicsLayer` and `Canvas` -> 0 Compose recompositions per frame).
 */
private class SettingsSweepDriver {
    var phase: SettingsSweepPhase = SettingsSweepPhase.IDLE
    var rootWidthPx: Float = 0f
    var rootHeightPx: Float = 0f
    var pullProgress: Float = 0f
    var originPx: Offset = Offset.Unspecified
    var keepRectPx: Rect? = null
    var discRectPx: Rect? = null

    var gather: Float = 0f
    var haze: Float = 0f
    var strikeFromGather: Float = 0f
    var strikeFromHaze: Float = 0f
    var waveFromGather: Float = 0f
    var waveStartRadiusPt: Float = 28f
    var underAlpha: Float = 1f
    var waveLaunchedStandby: Boolean = false

    val style = LiquidGlassSweepModel.ExitWaveStyle
    val front = SweepWaveFront()
    val particles = LiquidGlassSweepModel.makeParticles(style)
    val scratchSpot = SweepParticleSpot()

    fun resolvedOriginPx(w: Float, h: Float, density: Float): Offset {
        if (originPx != Offset.Unspecified) return originPx
        return Offset(w - 56f * density, h - 160f * density)
    }

    fun reset() {
        phase = SettingsSweepPhase.IDLE
        pullProgress = 0f
        gather = 0f
        haze = 0f
        strikeFromGather = 0f
        strikeFromHaze = 0f
        waveFromGather = 0f
        underAlpha = 1f
        waveLaunchedStandby = false
    }
}

/**
 * Pointer-absorbing particle pass for `LiquidGlassSweep` (`glass-wave-model.ts` `WaveParticles`),
 * plus graceful API 26–32 fallback wave and airtight OLED black lock-in during Activity handoff.
 */
@Composable
private fun LiquidGlassSweepParticlesOverlay(
    sweep: SettingsSweepDriver,
    frameTick: () -> Long,
    density: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.pointerInput(Unit) {
            // Absorb taps during sweep so user cannot trigger duplicate launches
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                }
            }
        },
    ) {
        @Suppress("UNUSED_VARIABLE")
        val tick = frameTick()

        when (sweep.phase) {
            SettingsSweepPhase.WAVE -> {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    drawLiquidGlassSweepFallbackWave(
                        front = sweep.front,
                        style = sweep.style,
                        density = density,
                        isArrivalMode = false,
                    )
                }
                drawLiquidGlassSweepParticles(
                    front = sweep.front,
                    particles = sweep.particles,
                    startRadiusPt = sweep.waveStartRadiusPt,
                    style = sweep.style,
                    density = density,
                    scratchSpot = sweep.scratchSpot,
                )
            }
            SettingsSweepPhase.LOCKED_BLACK -> {
                drawRect(color = Color.Black)
            }
            else -> Unit
        }
    }
}

private fun inspectPermissions(context: Context): PermissionHealth {
    val overlay = Settings.canDrawOverlays(context)
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryExempt = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    val notif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
    val fullScreenIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.canUseFullScreenIntent() == true
    } else {
        true
    }
    val oemLockStatus = RomHelper.inspectOemLockScreenPermission(context)
    return PermissionHealth(
        hasOverlayPermission = overlay,
        isIgnoringBatteryOptimizations = batteryExempt,
        hasNotificationPermission = notif,
        hasFullScreenIntentPermission = fullScreenIntent,
        needsOemLockScreenCheck = oemLockStatus.isRequiredOnThisRom,
        hasOemLockScreenPermission = oemLockStatus.allGranted,
    )
}
