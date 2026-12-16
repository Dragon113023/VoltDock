package io.github.dragon113023.voltdock.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockStyle
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import io.github.dragon113023.voltdock.core.ui.theme.LiquidGlassButtonSurface
import io.github.dragon113023.voltdock.core.ui.theme.MlrTokens
import io.github.dragon113023.voltdock.core.ui.theme.OledBlack
import io.github.dragon113023.voltdock.core.ui.theme.mlrPressable
import io.github.dragon113023.voltdock.feature.clocks.VoltDockClockFace
import kotlin.math.abs
import kotlin.math.floor

enum class VoltDockTab(
    val icon: ImageVector,
    val labelRes: Int,
) {
    HOME(Icons.Rounded.Home, R.string.tab_home),
    THEMES(Icons.Rounded.Palette, R.string.tab_themes),
    SETTINGS(Icons.Rounded.Tune, R.string.tab_settings),
}

private val DockShape = RoundedCornerShape(MlrTokens.RadiusDock)
private val DockActiveShape = RoundedCornerShape(MlrTokens.RadiusDockActive)
private val CtaShape = RoundedCornerShape(MlrTokens.RadiusCta)
private val MiniPhoneOuterShape = RoundedCornerShape(22.dp)
private val MiniPhoneInnerShape = RoundedCornerShape(17.dp)
private val MiniPhoneBezelBrush = Brush.verticalGradient(
    0.0f to Color(0xFF282A30),
    0.22f to Color(0xFF1A1B1F),
    1.0f to Color(0xFF111216),
)
private val DotWidthSpringSpec = spring<Dp>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMediumLow,
)
private val DefaultPreviewBattery = BatteryStatus()

/**
 * Normalizes [DockSettings] down to the 4 display fields read by [VoltDockClockFace] so
 * selecting a different clock theme or toggling unrelated preferences never recomposes clock previews.
 */
internal fun DockSettings.toClockPreviewSettings(): DockSettings = DockSettings(
    use24HourFormat = use24HourFormat,
    showSeconds = showSeconds,
    showDate = showDate,
    showBatteryPill = showBatteryPill,
)

private class MlrDockLensCache {
    var x: Float = Float.NaN
    var w: Float = Float.NaN
    var top: Float = Float.NaN
    var h: Float = Float.NaN
    var travel: Float = Float.NaN
    var strokeW: Float = Float.NaN
    var bodyBrush: Brush? = null
    var sheenBrush: Brush? = null
    var rimBrush: Brush? = null
    var rimStroke: Stroke? = null
}

/**
 * LiquidGlass floating tab dock (`GlassTabs` + traveling `GlassLens` from `liquidglass.onemorethink.dev`):
 * - Translucent recessed glass rail (`h: 56dp, r: 32dp`) matching the light-mode slider aesthetic
 * - Single continuous 3D crystal-glass selection lens gliding 1:1 with [pagerPosition], swelling
 *   slightly and illuminating its directional studio rim while traveling between tabs
 */
@Composable
fun MlrFloatingDock(
    selectedTab: VoltDockTab,
    showSettingsAlertDot: Boolean,
    onSelectTab: (VoltDockTab) -> Unit,
    modifier: Modifier = Modifier,
    pagerPosition: () -> Float = { selectedTab.ordinal.toFloat() },
) {
    val tabs = VoltDockTab.entries
    val slotLefts = remember { FloatArray(tabs.size) }
    val slotWidths = remember { FloatArray(tabs.size) }
    var slotsVersion by remember { mutableIntStateOf(0) }
    val lensCache = remember { MlrDockLensCache() }

    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = DockShape,
                ambientColor = Color(0x220E1018),
                spotColor = Color(0x220E1018),
            )
            .clip(DockShape)
            .drawWithCache {
                val r = size.height * 0.5f
                val cr = CornerRadius(r, r)
                val railBg = Brush.verticalGradient(
                    0.0f to Color(0xD6ECEEF2),
                    1.0f to Color(0xE2E4E6EB),
                )
                val railRim = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.92f),
                    0.5f to Color(0x18000000),
                    1.0f to Color.White.copy(alpha = 0.78f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                )
                val stroke = Stroke(width = 1.1.dp.toPx())
                val inset = 0.55.dp.toPx()
                onDrawBehind {
                    drawRoundRect(brush = railBg, cornerRadius = cr)
                    drawRoundRect(
                        brush = railRim,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                        style = stroke,
                    )
                }
            }
            .padding(4.dp),
    ) {
        // Traveling LiquidGlass Selection Lens drawn strictly in draw phase (0 recompositions on swipe!)
        Canvas(modifier = Modifier.matchParentSize()) {
            @Suppress("UNUSED_VARIABLE")
            val version = slotsVersion
            val maxIdx = tabs.size - 1
            val pos = pagerPosition().coerceIn(0f, maxIdx.toFloat())
            val i0 = floor(pos).toInt().coerceIn(0, maxIdx)
            val i1 = (i0 + 1).coerceIn(0, maxIdx)
            val frac = (pos - i0).coerceIn(0f, 1f)

            val w0 = slotWidths[i0]
            val w1 = slotWidths[i1]
            if (w0 <= 1f) return@Canvas

            val x = slotLefts[i0] + (slotLefts[i1] - slotLefts[i0]) * frac
            val w = w0 + (w1 - w0) * frac
            val h = size.height
            // Traveling clarity & gentle swell (peaks mid-transition at frac = 0.5)
            val travel = (1f - abs(frac * 2f - 1f)).coerceIn(0f, 1f)
            val swellY = travel * 1.4.dp.toPx()
            val top = -swellY * 0.5f
            val lensH = h + swellY
            val r = lensH * 0.5f
            val cr = CornerRadius(r, r)

            val strokePx = 1.25.dp.toPx()
            if (lensCache.rimStroke == null || lensCache.strokeW != strokePx) {
                lensCache.strokeW = strokePx
                lensCache.rimStroke = Stroke(width = strokePx)
            }
            if (lensCache.x != x || lensCache.w != w || lensCache.top != top ||
                lensCache.h != lensH || lensCache.travel != travel || lensCache.bodyBrush == null
            ) {
                val bodyAlpha = 0.96f - 0.16f * travel
                lensCache.x = x
                lensCache.w = w
                lensCache.top = top
                lensCache.h = lensH
                lensCache.travel = travel
                lensCache.bodyBrush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = bodyAlpha),
                    0.65f to Color(0xFFFAFBFD).copy(alpha = bodyAlpha * 0.95f),
                    1.0f to Color(0xFFF0F3F8).copy(alpha = bodyAlpha * 0.92f),
                    startY = top,
                    endY = top + lensH,
                )
                lensCache.sheenBrush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.65f),
                    0.45f to Color.Transparent,
                    startY = top,
                    endY = top + lensH * 0.45f,
                )
                lensCache.rimBrush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.98f),
                    0.38f to Color.White.copy(alpha = 0.35f + 0.25f * travel),
                    0.68f to Color(0x14000000),
                    1.0f to Color.White.copy(alpha = 0.94f),
                    start = Offset(x, top),
                    end = Offset(x + w, top + lensH),
                )
            }

            // Soft crystal drop shadow under the glass lens
            drawRoundRect(
                color = Color(0xFF0E1018).copy(alpha = 0.10f + 0.05f * travel),
                topLeft = Offset(x, top + 2.5.dp.toPx()),
                size = Size(w, lensH),
                cornerRadius = cr,
            )

            // Frosted pure-white glass pill (turns slightly clearer while traveling!)
            drawRoundRect(
                brush = lensCache.bodyBrush!!,
                topLeft = Offset(x, top),
                size = Size(w, lensH),
                cornerRadius = cr,
            )

            // Top glass specular sheen
            drawRoundRect(
                brush = lensCache.sheenBrush!!,
                topLeft = Offset(x, top),
                size = Size(w, lensH * 0.45f),
                cornerRadius = cr,
            )

            // Directional studio rim highlight (brightens while traveling)
            val inset = 0.65.dp.toPx()
            drawRoundRect(
                brush = lensCache.rimBrush!!,
                topLeft = Offset(x + inset, top + inset),
                size = Size((w - inset * 2f).coerceAtLeast(1f), (lensH - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                style = lensCache.rimStroke!!,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEachIndexed { idx, tab ->
                val selected = tab == selectedTab
                val iconTint by animateColorAsState(
                    targetValue = if (selected) MlrTokens.InkPrimary else MlrTokens.InkTertiary,
                    label = "dockIconTint",
                )

                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .onGloballyPositioned { coords ->
                            val left = coords.positionInParent().x
                            val width = coords.size.width.toFloat()
                            if (abs(slotLefts[idx] - left) > 0.5f || abs(slotWidths[idx] - width) > 0.5f) {
                                slotLefts[idx] = left
                                slotWidths[idx] = width
                                slotsVersion++
                            }
                        }
                        .clip(DockActiveShape)
                        .mlrPressable(pressedScale = 0.96f) { onSelectTab(tab) }
                        .padding(horizontal = if (selected) 18.dp else 15.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = stringResource(tab.labelRes),
                                tint = iconTint,
                                modifier = Modifier.size(21.dp),
                            )
                            if (tab == VoltDockTab.SETTINGS && showSettingsAlertDot && !selected) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(MlrTokens.AlertDot),
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally(),
                        ) {
                            Row {
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = stringResource(tab.labelRes),
                                    color = MlrTokens.InkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.15).sp,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 57dp ink-black primary pill CTA button with spring press bounce and diffused shadow.
 */
@Composable
fun MlrPrimaryCtaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    completed: Boolean = false,
    height: Dp = MlrTokens.PrimaryBtnHeight,
) {
    val bgState = animateColorAsState(
        targetValue = when {
            !enabled -> MlrTokens.InkSecondary
            completed -> MlrTokens.ActionCompletedBg
            else -> MlrTokens.ActionPrimaryBg
        },
        label = "ctaBg",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .shadow(
                elevation = if (enabled) 12.dp else 4.dp,
                shape = CtaShape,
                ambientColor = Color(0x2E000000),
                spotColor = Color(0x2E000000),
            )
            .clip(CtaShape)
            .drawBehind { drawRect(bgState.value) }
            .mlrPressable(enabled = enabled, pressedScale = 0.968f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MlrTokens.InkOnDark,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = MlrTokens.InkOnDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * 44x44 LiquidGlass circular action button with studio specular rim, elastic press swell,
 * and optional 7dp coral notification dot.
 */
@Composable
fun MlrRoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showBadgeDot: Boolean = false,
) {
    LiquidGlassButtonSurface(
        onClick = onClick,
        isCircle = true,
        modifier = modifier.size(MlrTokens.RoundBtnSize),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MlrTokens.InkPrimary,
            modifier = Modifier.size(20.dp),
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 10.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MlrTokens.AlertDot),
            )
        }
    }
}

/**
 * Morphing pill page indicator (`5dp` dot -> `20x5dp` ink-black pill).
 */
@Composable
fun MlrMorphingPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until pageCount) {
            val isSelected = i == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 20.dp else 5.dp,
                animationSpec = DotWidthSpringSpec,
                label = "dotWidth$i",
            )
            val colorState = animateColorAsState(
                targetValue = if (isSelected) MlrTokens.InkPrimary else MlrTokens.InkGhost,
                label = "dotColor$i",
            )
            Box(
                modifier = Modifier
                    .width(width)
                    .height(5.dp)
                    .clip(CircleShape)
                    .drawBehind { drawRect(colorState.value) },
            )
        }
    }
}

/**
 * Miniature landscape OLED smartphone mockup rendering a REAL [VoltDockClockFace] inside cards.
 *
 * Isolates [timeFlow] collection inside this leaf box and pauses live 1Hz ticks when [isLive]
 * is false (e.g. off-screen tabs or recessed background deck cards) to guarantee 120fps tab switching.
 */
@Composable
fun MiniStandbyPhonePreview(
    style: ClockStyle,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    battery: BatteryStatus,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    isLive: Boolean = true,
    batteryFlow: StateFlow<BatteryStatus>? = null,
) {
    val previewSettings = remember(
        settings.use24HourFormat,
        settings.showSeconds,
        settings.showDate,
        settings.showBatteryPill,
    ) {
        settings.toClockPreviewSettings()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
            .shadow(
                elevation = 14.dp,
                shape = MiniPhoneOuterShape,
                ambientColor = Color(0x28000000),
                spotColor = Color(0x28000000),
            )
            .clip(MiniPhoneOuterShape)
            .background(MiniPhoneBezelBrush)
            .drawWithCache {
                val r = 22.dp.toPx()
                val inset = 0.75.dp.toPx()
                val rim = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = 0.34f),
                    0.45f to Color.White.copy(alpha = 0.06f),
                    1.0f to Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                )
                val stroke = Stroke(width = 1.1.dp.toPx())
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(
                        brush = rim,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                        style = stroke,
                    )
                }
            }
            .padding(5.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(MiniPhoneInnerShape)
                .background(OledBlack),
        ) {
            val baseDensity = LocalDensity.current
            val scaleFactor = (maxWidth.value / 680f).coerceIn(0.36f, 0.72f)
            val scaledDensity = remember(baseDensity.density, scaleFactor) {
                Density(
                    density = baseDensity.density * scaleFactor,
                    fontScale = 1f,
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                MiniClockFaceLeaf(
                    style = style,
                    timeFlow = timeFlow,
                    fallbackBattery = battery,
                    batteryFlow = batteryFlow,
                    settings = previewSettings,
                    isLive = isLive,
                )
            }
        }
    }
}

private class FrozenPreviewSnapshots(
    var time: ClockTimeSnapshot?,
    var battery: BatteryStatus,
)

@Composable
private fun MiniClockFaceLeaf(
    style: ClockStyle,
    timeFlow: StateFlow<ClockTimeSnapshot?>,
    fallbackBattery: BatteryStatus,
    batteryFlow: StateFlow<BatteryStatus>?,
    settings: DockSettings,
    isLive: Boolean,
) {
    // Non-state snapshot cache: avoids writing MutableState during composition (which schedules
    // redundant double recompositions on every 1Hz tick) and immediately detaches inactive cards
    // from both timeFlow and batteryFlow once a first snapshot is captured.
    val frozen = remember(style) {
        FrozenPreviewSnapshots(
            time = timeFlow.value,
            battery = batteryFlow?.value ?: fallbackBattery,
        )
    }
    var hasTimeSnapshot by remember(style) { mutableStateOf(frozen.time != null) }

    val time = if (isLive || !hasTimeSnapshot) {
        val liveVal = timeFlow.collectAsStateWithLifecycle().value
        if (liveVal != null) {
            frozen.time = liveVal
            if (!hasTimeSnapshot) {
                LaunchedEffect(Unit) { hasTimeSnapshot = true }
            }
        }
        liveVal ?: frozen.time
    } else {
        frozen.time
    }

    val effectiveBattery = if (!style.hasBuiltInBatteryDisplay) {
        DefaultPreviewBattery
    } else if (batteryFlow != null) {
        var hasBatterySnapshot by remember(style) {
            mutableStateOf(frozen.battery.levelPercent > 0 || frozen.battery.isCharging)
        }
        if (isLive || !hasBatterySnapshot) {
            val liveBat = batteryFlow.collectAsStateWithLifecycle().value
            frozen.battery = liveBat
            if (!hasBatterySnapshot && (liveBat.levelPercent > 0 || liveBat.isCharging)) {
                LaunchedEffect(Unit) { hasBatterySnapshot = true }
            }
            liveBat
        } else {
            frozen.battery
        }
    } else {
        if (isLive) {
            frozen.battery = fallbackBattery
            fallbackBattery
        } else {
            frozen.battery
        }
    }

    if (time != null) {
        VoltDockClockFace(
            style = style,
            time = time,
            battery = effectiveBattery,
            settings = settings,
            modifier = Modifier.fillMaxSize(),
            animate = isLive,
        )
    }
}

/**
 * Soft Bento (Minimal-Light-Rounded) brand tile matching the app launcher icon seamlessly.
 */
@Composable
fun PlayBlocksBrandLogo(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = MlrTokens.ShadowTint,
                spotColor = MlrTokens.ShadowTint,
            )
            .clip(shape)
            .drawWithCache {
                val sx = size.width / 320f
                val sy = size.height / 320f
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFF5F6FA)),
                )
                val hands = Path().apply {
                    moveTo(107f * sx, 108f * sy)
                    lineTo(107f * sx, 152f * sy)
                    lineTo(130f * sx, 152f * sy)
                }
                val handsStroke = Stroke(width = 13f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val chargeBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFDCF6EE), Color(0xFFCBEFFC)),
                    start = Offset(164f * sx, 72f * sy),
                    end = Offset(258f * sx, 172f * sy),
                )
                val bolt = Path().apply {
                    moveTo(214f * sx, 96f * sy)
                    lineTo(229f * sx, 96f * sy)
                    lineTo(216f * sx, 116f * sy)
                    lineTo(229f * sx, 116f * sy)
                    lineTo(204f * sx, 148f * sy)
                    lineTo(192f * sx, 148f * sy)
                    lineTo(204f * sx, 126f * sy)
                    lineTo(192f * sx, 126f * sy)
                    close()
                }
                val eqBrush = Brush.linearGradient(
                    colors = listOf(Color(0xFFF8E2F2), Color(0xFFFFE6D8)),
                    start = Offset(164f * sx, 184f * sy),
                    end = Offset(258f * sx, 248f * sy),
                )
                val blockCorner = CornerRadius(26f * sx, 26f * sy)
                val eqCorner = CornerRadius(22f * sx, 22f * sy)
                val barCorner = CornerRadius(5.5f * sx, 5.5f * sy)

                onDrawBehind {
                    drawRect(brush = bgBrush)

                    // Left tall ink-black clock block
                    drawRoundRect(
                        color = Color(0xFF090909),
                        topLeft = Offset(62f * sx, 72f * sy),
                        size = Size(90f * sx, 176f * sy),
                        cornerRadius = blockCorner,
                    )
                    drawPath(path = hands, color = Color.White, style = handsStroke)
                    drawCircle(
                        color = Color(0xFFFF4D4F),
                        radius = 6f * sx,
                        center = Offset(107f * sx, 152f * sy),
                    )

                    // Top-right soft mint-sky charging block
                    drawRoundRect(
                        brush = chargeBrush,
                        topLeft = Offset(164f * sx, 72f * sy),
                        size = Size(94f * sx, 100f * sy),
                        cornerRadius = blockCorner,
                    )
                    drawPath(path = bolt, color = Color(0xFF090909))

                    // Bottom-right soft rose-apricot equalizer block
                    drawRoundRect(
                        brush = eqBrush,
                        topLeft = Offset(164f * sx, 184f * sy),
                        size = Size(94f * sx, 64f * sy),
                        cornerRadius = eqCorner,
                    )
                    drawRoundRect(
                        color = Color(0xFF1C1C1E),
                        topLeft = Offset(184f * sx, 201f * sy),
                        size = Size(54f * sx, 11f * sy),
                        cornerRadius = barCorner,
                    )
                    drawRoundRect(
                        color = Color(0xFF77777A),
                        topLeft = Offset(184f * sx, 220f * sy),
                        size = Size(38f * sx, 11f * sy),
                        cornerRadius = barCorner,
                    )
                }
            },
    )
}

@Composable
fun MlrSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .mlrPressable(pressedScale = 0.985f) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MlrTokens.InkPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MlrTokens.InkTertiary,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MlrTokens.SurfaceCard,
                checkedTrackColor = MlrTokens.ActionPrimaryBg,
                uncheckedThumbColor = MlrTokens.SurfaceCard,
                uncheckedTrackColor = MlrTokens.SurfacePillMuted,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun MlrPermissionRow(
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
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (granted) MlrTokens.StatusPositive else MlrTokens.StatusWarning,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = MlrTokens.InkPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = MlrTokens.InkTertiary,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
            )
        }
    }
}
