package io.github.dragon113023.voltdock.feature.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.model.NextAlarmInfo
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassButton
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassSkillCard
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import io.github.dragon113023.voltdock.core.ui.theme.mlrPressable
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign

private val ThemesCosmicTextShadow = Shadow(
    color = Color(0x9A000000),
    offset = Offset(0f, 3f),
    blurRadius = 10f,
)
private val ThemesCardTitleStyle = TextStyle(
    fontSize = 19.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = (-0.7).sp,
    shadow = ThemesCosmicTextShadow,
)
private val ThemesCardDescStyle = TextStyle(
    fontSize = 12.sp,
    shadow = ThemesCosmicTextShadow,
)
private val ThemesHeaderBtnBorder = Brush.linearGradient(
    0.0f to Color.White.copy(alpha = 0.50f),
    0.5f to Color.White.copy(alpha = 0.16f),
    1.0f to Color.White.copy(alpha = 0.34f),
)
private val ThemesPlayBtnBorder = Brush.linearGradient(
    0.0f to Color.White.copy(alpha = 0.56f),
    0.5f to Color.White.copy(alpha = 0.18f),
    1.0f to Color.White.copy(alpha = 0.36f),
)
private val ThemesActivePillBorder = Brush.linearGradient(
    0.0f to Color(0xFF86EFAC).copy(alpha = 0.80f),
    0.5f to Color(0xFF4ADE80).copy(alpha = 0.35f),
    1.0f to Color(0xFF86EFAC).copy(alpha = 0.65f),
)
private val ThemesSheetShape = RoundedCornerShape(
    topStart = MlrTokens.RadiusCardLg,
    topEnd = MlrTokens.RadiusCardLg,
)
private val ThemesDepthVeilColor = Color(0xFF060812)
private val ThemesDeckSnapSpring = spring<Float>(
    dampingRatio = 0.80f,
    stiffness = 360f,
)
private val VerticalDotHeightSpring = spring<Dp>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow,
)

/**
 * Dedicated Clock Theme Gallery featuring a silky 3D Vertical Stacked Card Deck
 * modeled directly after the layered Coverflow deck transition in X-2.mp4.
 *
 * - Continuous circular vertical swiping with 1:1 finger tracking, velocity fling physics,
 *   dynamic z-index handoff at midpoint, 0.86x peeking neighbors, subtle 3D perspective tilt,
 *   and GPU-only [graphicsLayer] transforms for zero-jank 60/120fps motion.
 */
@Composable
fun ThemesTabScreen(
    uiState: SettingsUiState,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    isPageActive: Boolean,
    viewModel: SettingsViewModel,
    onLaunchWithStyle: (ClockStyle) -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
    batteryFlow: StateFlow<BatteryStatus>? = null,
    nextAlarmFlow: StateFlow<NextAlarmInfo?>? = null,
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
    ThemesTabScreenContent(
        selectedClock = settings.selectedClock,
        previewSettings = previewSettings,
        showNextAlarm = settings.showNextAlarm,
        timeFlow = timeFlow,
        batteryFlow = batteryFlow,
        fallbackBattery = uiState.battery,
        nextAlarmFlow = nextAlarmFlow,
        fallbackNextAlarm = uiState.nextAlarm,
        isPageActive = isPageActive,
        viewModel = viewModel,
        onLaunchWithStyle = onLaunchWithStyle,
        modifier = modifier,
        isPageVisible = isPageVisible,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemesTabScreenContent(
    selectedClock: ClockStyle,
    previewSettings: DockSettings,
    showNextAlarm: Boolean,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    batteryFlow: StateFlow<BatteryStatus>?,
    fallbackBattery: BatteryStatus,
    nextAlarmFlow: StateFlow<NextAlarmInfo?>?,
    fallbackNextAlarm: NextAlarmInfo?,
    isPageActive: Boolean,
    viewModel: SettingsViewModel,
    onLaunchWithStyle: (ClockStyle) -> Unit,
    modifier: Modifier = Modifier,
    isPageVisible: () -> Boolean = { true },
) {
    val styles = ClockStyle.entries
    val count = styles.size
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val initialIndex = remember { styles.indexOf(selectedClock).coerceAtLeast(0) }
    val deckPosition = remember { Animatable(initialIndex.toFloat()) }
    var hasUserInteractedWithDeck by remember { mutableStateOf(false) }
    var lastHapticIndex by remember { mutableIntStateOf(initialIndex) }
    var showPrefsSheet by remember { mutableStateOf(false) }

    // Sync deck position when DataStore loads the persisted clock after cold start (until user drags)
    LaunchedEffect(selectedClock) {
        if (!hasUserInteractedWithDeck) {
            val savedIdx = styles.indexOf(selectedClock).coerceAtLeast(0)
            if (positiveMod(deckPosition.value.roundToInt(), count) != savedIdx) {
                lastHapticIndex = savedIdx
                deckPosition.snapTo(savedIdx.toFloat())
            }
        }
    }

    // DerivedStateOf ensures ThemesTabScreen does NOT recompose 144x/sec during vertical drags!
    val activeCenteredIndex by remember {
        derivedStateOf { positiveMod(deckPosition.value.roundToInt(), count) }
    }
    LaunchedEffect(activeCenteredIndex, isPageActive) {
        if (activeCenteredIndex != lastHapticIndex) {
            lastHapticIndex = activeCenteredIndex
            if (isPageActive) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    val openPrefsSheet = remember { { showPrefsSheet = true } }
    val selectClock = remember(viewModel) { viewModel::selectClock }
    val selectIndicatorIndex = remember(scope, deckPosition, count) {
        { targetIdx: Int ->
            hasUserInteractedWithDeck = true
            val delta = shortestCircularDelta(targetIdx, deckPosition.value, count)
            scope.launch {
                deckPosition.animateTo(
                    targetValue = deckPosition.value + delta,
                    animationSpec = ThemesDeckSnapSpring,
                )
            }
            Unit
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 14.dp, bottom = 92.dp),
    ) {
        // 1. Minimalist Secondary-Page Header: Editorial Title + Right 44dp Display Options Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MlrTokens.PagePaddingX),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.themes_page_title),
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-1.5).sp,
                lineHeight = 39.sp,
                modifier = Modifier.weight(1f),
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Crystal-clear circular glass button matching the cosmic Themes header
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF141826).copy(alpha = 0.36f))
                    .border(
                        width = 1.dp,
                        brush = ThemesHeaderBtnBorder,
                        shape = CircleShape,
                    )
                    .mlrPressable(pressedScale = 0.93f, onClick = openPrefsSheet),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.themes_display_options_cd),
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 2. Full-Height Conflict-Free 3D Vertical Stacked Deck (Zero scroll fighting!)
        // IMPORTANT: deckOriginState is NEVER read during composition! It is read strictly inside
        // each card's draw-phase `explicitOriginInRoot` lambda so horizontal HorizontalPager swipes
        // (which change root X every frame at 120Hz) trigger ZERO recompositions of the 9 cards!
        val deckOriginState = remember { mutableStateOf(Offset.Zero) }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    if (pos != deckOriginState.value) {
                        deckOriginState.value = pos
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val deckHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(360f) }
            val startPadPx = with(density) { MlrTokens.PagePaddingX.toPx() }
            // Keep card comfortably proportioned so top & bottom neighbors peek ~26% behind center
            val cardHeightDp = (maxHeight * 0.56f).coerceIn(258.dp, 336.dp)
            val cardHeightPx = with(density) { cardHeightDp.toPx() }
            val dragUnitPx = (cardHeightPx * 0.58f).coerceAtLeast(180f)
            val localCardOffsetY = (deckHeightPx - cardHeightPx) * 0.5f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count, dragUnitPx) {
                        val velocityTracker = VelocityTracker()
                        var dragStartPos = 0f

                        detectVerticalDragGestures(
                            onDragStart = {
                                hasUserInteractedWithDeck = true
                                velocityTracker.resetTracking()
                                dragStartPos = deckPosition.value
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    deckPosition.stop()
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                // Swipe UP (negative dragAmount) advances to NEXT card (+1)
                                val deltaCards = -dragAmount / dragUnitPx
                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                    deckPosition.snapTo(deckPosition.value + deltaCards)
                                }
                            },
                            onDragEnd = {
                                val velocityY = velocityTracker.calculateVelocity().y
                                val currentPos = deckPosition.value
                                val moved = currentPos - dragStartPos

                                val targetIndex = when {
                                    // Crisp upward fling -> next card from current position
                                    velocityY < -420f -> floor(currentPos).toInt() + 1
                                    // Crisp downward fling -> previous card from current position
                                    velocityY > 420f -> ceil(currentPos).toInt() - 1
                                    // Deliberate partial drag past 22% threshold -> commit direction
                                    moved > 0.22f -> ceil(currentPos).toInt()
                                    moved < -0.22f -> floor(currentPos).toInt()
                                    else -> currentPos.roundToInt()
                                }

                                scope.launch {
                                    deckPosition.animateTo(
                                        targetValue = targetIndex.toFloat(),
                                        animationSpec = ThemesDeckSnapSpring,
                                    )
                                }
                            },
                            onDragCancel = {
                                val target = deckPosition.value.roundToInt().toFloat()
                                scope.launch {
                                    deckPosition.animateTo(target, animationSpec = ThemesDeckSnapSpring)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Keep ALL clock cards permanently composed (zero cold-composition stalls mid-swipe!)
                // and drive every 3D transform & depth veil purely in GPU graphicsLayer / drawBehind phase!
                styles.forEachIndexed { index, style ->
                    key(style) {
                        ThemeDeckCard(
                            index = index,
                            style = style,
                            count = count,
                            deckPosition = deckPosition,
                            cardHeightDp = cardHeightDp,
                            cardHeightPx = cardHeightPx,
                            localCardOffsetY = localCardOffsetY,
                            startPadPx = startPadPx,
                            deckOriginState = deckOriginState,
                            isSelected = selectedClock == style,
                            isPageActive = isPageActive,
                            isPageVisible = isPageVisible,
                            timeFlow = timeFlow,
                            batteryFlow = batteryFlow,
                            fallbackBattery = fallbackBattery,
                            previewSettings = previewSettings,
                            onSelectClock = selectClock,
                            onLaunchWithStyle = onLaunchWithStyle,
                            onTapToCenter = remember<() -> Unit>(index, count, scope, deckPosition) {
                                {
                                    hasUserInteractedWithDeck = true
                                    val delta = shortestCircularDelta(index, deckPosition.value, count)
                                    scope.launch {
                                        deckPosition.animateTo(
                                            targetValue = deckPosition.value + delta,
                                            animationSpec = ThemesDeckSnapSpring,
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                // Right-edge Vertical Morphing Pill Indicator (gives crystal-clear vertical swipe cue)
                VerticalMorphingIndicator(
                    pageCount = count,
                    currentPage = activeCenteredIndex,
                    onSelectIndex = selectIndicatorIndex,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 11.dp),
                )
            }
        }
    }

    // Display Preferences Modal Bottom Sheet (r: 30dp top corners, borderless Minimal-Light-Rounded)
    if (showPrefsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val liveAlarm = if (nextAlarmFlow != null) {
            nextAlarmFlow.collectAsStateWithLifecycle().value
        } else {
            fallbackNextAlarm
        }
        ModalBottomSheet(
            onDismissRequest = { showPrefsSheet = false },
            sheetState = sheetState,
            containerColor = MlrTokens.SurfaceCard,
            shape = ThemesSheetShape,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MlrTokens.PagePaddingX)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = stringResource(R.string.section_clock_prefs),
                    color = MlrTokens.InkDisplay,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.8).sp,
                )
                Spacer(modifier = Modifier.height(10.dp))

                MlrSwitchRow(
                    title = stringResource(R.string.setting_24h_title),
                    subtitle = stringResource(R.string.setting_24h_desc),
                    checked = previewSettings.use24HourFormat,
                    onCheckedChange = viewModel::setUse24Hour,
                )
                MlrSwitchRow(
                    title = stringResource(R.string.setting_seconds_title),
                    subtitle = stringResource(R.string.setting_seconds_desc),
                    checked = previewSettings.showSeconds,
                    onCheckedChange = viewModel::setShowSeconds,
                )
                MlrSwitchRow(
                    title = stringResource(R.string.setting_date_title),
                    subtitle = stringResource(R.string.setting_date_desc),
                    checked = previewSettings.showDate,
                    onCheckedChange = viewModel::setShowDate,
                )
                MlrSwitchRow(
                    title = stringResource(R.string.setting_battery_pill_title),
                    subtitle = stringResource(R.string.setting_battery_pill_desc),
                    checked = previewSettings.showBatteryPill,
                    onCheckedChange = viewModel::setShowBatteryPill,
                )
                val alarmSubtitle = liveAlarm?.let { alarm ->
                    val t = if (previewSettings.use24HourFormat) {
                        "${alarm.dayPrefix} ${alarm.formatted24h}"
                    } else {
                        "${alarm.dayPrefix} ${alarm.formatted12h}"
                    }
                    stringResource(R.string.setting_next_alarm_active, t)
                } ?: stringResource(R.string.setting_next_alarm_none)

                MlrSwitchRow(
                    title = stringResource(R.string.setting_next_alarm_title),
                    subtitle = alarmSubtitle,
                    checked = showNextAlarm,
                    onCheckedChange = viewModel::setShowNextAlarm,
                )
            }
        }
    }
}

@Composable
private fun ThemeDeckCard(
    index: Int,
    style: ClockStyle,
    count: Int,
    deckPosition: Animatable<Float, AnimationVector1D>,
    cardHeightDp: Dp,
    cardHeightPx: Float,
    localCardOffsetY: Float,
    startPadPx: Float,
    deckOriginState: State<Offset>,
    isSelected: Boolean,
    isPageActive: Boolean,
    isPageVisible: () -> Boolean,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    batteryFlow: StateFlow<BatteryStatus>?,
    fallbackBattery: BatteryStatus,
    previewSettings: DockSettings,
    onSelectClock: (ClockStyle) -> Unit,
    onLaunchWithStyle: (ClockStyle) -> Unit,
    onTapToCenter: () -> Unit,
) {
    val isFrontCard by remember(index, count) {
        derivedStateOf { abs(shortestCircularDelta(index, deckPosition.value, count)) < 0.45f }
    }
    // 3 coarse z-tiers (front / peeking neighbor / hidden) so hidden cards never recompose on swipes!
    val zBucket by remember(index, count) {
        derivedStateOf {
            val d = abs(shortestCircularDelta(index, deckPosition.value, count))
            when {
                d < 0.5f -> 0
                d < 1.5f -> 1
                else -> 2
            }
        }
    }

    val descRes = remember(style) {
        when (style) {
            ClockStyle.NEON_POP -> R.string.clock_desc_neon
            ClockStyle.RETRO_FLIP -> R.string.clock_desc_flip
            ClockStyle.NOTHING_DOT_MATRIX -> R.string.clock_desc_nothing
            ClockStyle.DALA_CONSTELLATION -> R.string.clock_desc_dala_constellation
            ClockStyle.DALA_ORBITAL -> R.string.clock_desc_dala_orbital
            ClockStyle.DALA_MONOLITH -> R.string.clock_desc_dala_monolith
            ClockStyle.SOLSTICE -> R.string.clock_desc_solstice
            ClockStyle.CORONA -> R.string.clock_desc_corona
            ClockStyle.OBELISK -> R.string.clock_desc_obelisk
            ClockStyle.MERIDIAN -> R.string.clock_desc_meridian
            ClockStyle.CHROMA -> R.string.clock_desc_chroma
            ClockStyle.PENDULUM -> R.string.clock_desc_pendulum
            ClockStyle.SOLARI -> R.string.clock_desc_solari
            ClockStyle.SILK -> R.string.clock_desc_silk
        }
    }

    val explicitOrigin = remember(index, count, cardHeightPx, localCardOffsetY, startPadPx, deckOriginState) {
        {
            val origin = deckOriginState.value
            val rel = shortestCircularDelta(index, deckPosition.value, count)
            val absRel = abs(rel)
            val clamped = absRel.coerceAtMost(1f)
            val overflow = (absRel - 1f).coerceAtLeast(0f)
            val offsetFraction = (0.48f * clamped) + (0.14f * overflow)
            val ty = sign(rel) * (cardHeightPx * offsetFraction)
            Offset(origin.x + startPadPx, origin.y + localCardOffsetY + ty)
        }
    }
    val visualScale = remember(index, count) {
        {
            val absRel = abs(shortestCircularDelta(index, deckPosition.value, count))
            val clamped = absRel.coerceAtMost(1f)
            val overflow = (absRel - 1f).coerceAtLeast(0f)
            (1f - 0.14f * clamped - 0.10f * overflow).coerceIn(0.74f, 1f)
        }
    }
    val shouldDrawCard = remember(index, count, isPageVisible) {
        {
            isPageVisible() &&
                abs(shortestCircularDelta(index, deckPosition.value, count)) <= 1.72f
        }
    }
    val onPreviewClick = remember(style, onSelectClock, onLaunchWithStyle) {
        {
            onSelectClock(style)
            onLaunchWithStyle(style)
        }
    }
    val onApplyClick = remember(style, onSelectClock) {
        { onSelectClock(style) }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = MlrTokens.PagePaddingX, end = 34.dp)
            .height(cardHeightDp)
            .zIndex(12f - zBucket.toFloat())
            .graphicsLayer {
                val rel = shortestCircularDelta(index, deckPosition.value, count)
                val absRel = abs(rel)
                if (absRel > 1.72f) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val clamped = absRel.coerceAtMost(1f)
                val overflow = (absRel - 1f).coerceAtLeast(0f)
                val offsetFraction = (0.48f * clamped) + (0.14f * overflow)
                translationY = sign(rel) * (cardHeightPx * offsetFraction)
                val s = (1f - 0.14f * clamped - 0.10f * overflow).coerceIn(0.74f, 1f)
                scaleX = s
                scaleY = s
                rotationX = (-rel * 6.5f).coerceIn(-9f, 9f)
                cameraDistance = 18f * this.density
                alpha = if (absRel <= 1.08f) {
                    1f
                } else {
                    (1f - (absRel - 1.08f) / 0.58f).coerceIn(0f, 1f)
                }
            },
    ) {
        // Authentic ultra-clear `liquid-glass` GlassCard refracting the exact
        // live Flowing Orion Nebula pixels behind each card's translated 3D position!
        LiquidGlassSkillCard(
            modifier = Modifier.fillMaxSize(),
            radius = 38.dp,
            blur = 0.dp,
            veilAlpha = 0f,
            refractScale = 2.0f,
            explicitOriginInRoot = explicitOrigin,
            visualScale = visualScale,
            shouldDraw = shouldDrawCard,
            onClick = if (!isFrontCard) onTapToCenter else null,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Live 16:9 Landscape Clock Preview (live tick ONLY on active centered front card!)
                MiniStandbyPhonePreview(
                    style = style,
                    timeFlow = timeFlow,
                    battery = fallbackBattery,
                    batteryFlow = batteryFlow,
                    settings = previewSettings,
                    isLive = isPageActive && isFrontCard,
                    modifier = Modifier.weight(1f),
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Compact Bottom Action Strip inside Crystal Glass Card (`40dp` row, `8dp` gap)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.displayName,
                            color = Color.White,
                            style = ThemesCardTitleStyle,
                            maxLines = 1,
                        )
                        Text(
                            text = stringResource(descRes),
                            color = Color(0xFFE6EBF8),
                            style = ThemesCardDescStyle,
                            maxLines = 1,
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Quick fullscreen preview crystal glass round button (`40dp`)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(
                                width = 1.dp,
                                brush = ThemesPlayBtnBorder,
                                shape = CircleShape,
                            )
                            .mlrPressable(
                                enabled = isFrontCard,
                                pressedScale = 0.93f,
                                onClick = onPreviewClick,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.themes_preview_fullscreen),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Liquid-Glass Apply (`#8052FF` Electric Iris) / Active (Translucent Emerald) Pill (`40dp`)
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E).copy(alpha = 0.28f))
                                .border(
                                    width = 1.dp,
                                    brush = ThemesActivePillBorder,
                                    shape = CircleShape,
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = stringResource(R.string.themes_active_short),
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    } else {
                        LiquidGlassButton(
                            onClick = {
                                if (isFrontCard) {
                                    onApplyClick()
                                }
                            },
                            height = 40.dp,
                            tintColor = Color(0xFF8052FF),
                            pullEnabled = isFrontCard,
                        ) {
                            Text(
                                text = stringResource(R.string.themes_apply_short),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 15.dp),
                            )
                        }
                    }
                }
            }

            // Subtle dark cosmic depth veil on peeking background cards ONLY (0% on active front card!)
            // Drawn via drawBehind (no extra alpha RenderLayer) and skipped completely when alpha == 0.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val absRel = abs(shortestCircularDelta(index, deckPosition.value, count))
                        if (absRel <= 0.01f) return@drawBehind
                        val clamped = absRel.coerceAtMost(1f)
                        val overflow = (absRel - 1f).coerceAtLeast(0f)
                        val veilAlpha = (clamped * 0.28f + overflow * 0.16f).coerceIn(0f, 0.42f)
                        if (veilAlpha > 0.002f) {
                            drawRect(ThemesDepthVeilColor.copy(alpha = veilAlpha))
                        }
                    },
            )
        }
    }
}

@Composable
private fun VerticalMorphingIndicator(
    pageCount: Int,
    currentPage: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (i in 0 until pageCount) {
            key(i) {
                val isSelected = i == currentPage
                val height by animateDpAsState(
                    targetValue = if (isSelected) 20.dp else 5.dp,
                    animationSpec = VerticalDotHeightSpring,
                    label = "vDotHeight$i",
                )
                val colorState = animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.White.copy(alpha = 0.36f),
                    label = "vDotColor$i",
                )
                val interaction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(height)
                        .clip(CircleShape)
                        .drawBehind { drawRect(colorState.value) }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                        ) { onSelectIndex(i) },
                )
            }
        }
    }
}

private fun positiveMod(value: Int, mod: Int): Int {
    val r = value % mod
    return if (r < 0) r + mod else r
}

private fun shortestCircularDelta(index: Int, position: Float, count: Int): Float {
    var rel = index - position
    val half = count / 2f
    while (rel > half) rel -= count
    while (rel < -half) rel += count
    return rel
}
