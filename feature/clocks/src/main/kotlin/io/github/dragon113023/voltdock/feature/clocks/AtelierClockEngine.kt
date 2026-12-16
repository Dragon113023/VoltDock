package io.github.dragon113023.voltdock.feature.clocks

import android.content.Context
import android.graphics.RuntimeShader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.view.KeyEvent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.dragon113023.voltdock.core.model.BatteryStatus
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal const val ATELIER_STATIC_POSE_TIME = 14.2f

/**
 * Zero-recomposition frame clock that runs at native refresh rate only when
 * [animate] is true and the host lifecycle is RESUMED.
 */
@Composable
internal fun rememberAtelierAnimClock(animate: Boolean): State<Float> {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val state = remember { mutableFloatStateOf(ATELIER_STATIC_POSE_TIME) }
    LaunchedEffect(animate, isResumed) {
        if (!animate || !isResumed) return@LaunchedEffect
        var startNanos = 0L
        val baseOffset = state.floatValue
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                state.floatValue = baseOffset + ((frameNanos - startNanos) * 1e-9f)
            }
        }
    }
    return state
}

/**
 * Smooth 60/120fps wall-clock seconds (`0f..60f`) without requiring 60Hz recompositions.
 * Anchors to real `System.currentTimeMillis()` when animating and falls back to [time] when frozen.
 */
internal fun computeSmoothSeconds(time: ClockTimeSnapshot, animate: Boolean): Float {
    if (!animate) {
        return (time.second + time.millisInSecond / 1000f).coerceIn(0f, 59.999f)
    }
    val now = System.currentTimeMillis()
    val secInMin = ((now % 60_000L) / 1000f)
    return secInMin.coerceIn(0f, 59.999f)
}

/**
 * Continuous 24-hour day fraction (`0f..1f`) for solar azimuth and Kelvin atmospheric lighting.
 */
internal fun computeDayFraction(time: ClockTimeSnapshot): Float =
    ((time.hour24 * 3600f + time.minute * 60f + time.second) / 86_400f).coerceIn(0f, 1f)

/**
 * Formatted two-digit hour/minute strings honoring user 24h/12h preference.
 */
internal fun formatClockHourMinute(
    time: ClockTimeSnapshot,
    settings: DockSettings,
): Pair<String, String> {
    val h = if (settings.use24HourFormat) time.hour24 else time.hour12
    return h.toString().padStart(2, '0') to time.minute.toString().padStart(2, '0')
}

/**
 * Zero-recomposition gravity tilt holder (`x`, `y` normalized `-1f..1f`).
 * Read inside `Canvas` / `graphicsLayer` draw lambdas only.
 */
@Stable
internal class AtelierTiltState {
    @Volatile var rawX: Float = 0f
    @Volatile var rawY: Float = 0f
    var smoothX: Float = 0f
    var smoothY: Float = 0f

    fun step(lerpAlpha: Float = 0.12f) {
        smoothX += (rawX - smoothX) * lerpAlpha
        smoothY += (rawY - smoothY) * lerpAlpha
    }
}

@Composable
internal fun rememberAtelierTilt(animate: Boolean): AtelierTiltState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val holder = remember { AtelierTiltState() }
    DisposableEffect(context, animate, isResumed) {
        if (!animate || !isResumed) {
            holder.rawX = 0f
            holder.rawY = 0f
            return@DisposableEffect onDispose {}
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Landscape desk stand: y axis tilts left/right, z tilts forward/back
                val gx = (event.values[1] / 9.81f).coerceIn(-1f, 1f)
                val gy = ((event.values[2] - 4.5f) / 9.81f).coerceIn(-1f, 1f)
                holder.rawX = gx
                holder.rawY = gy
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return holder
}

/**
 * Zero-permission real Android system media transport backed by [AudioManager].
 * Dispatches authentic media key events to whichever music app is active on the device,
 * and polls [AudioManager.isMusicActive] cleanly when visible to drive acoustic reactivity.
 */
@Stable
internal class AtelierMediaController(
    private val audioManager: AudioManager?,
    initialPlaying: Boolean,
) {
    var isPlaying by mutableStateOf(initialPlaying)
        private set

    private var optimisticUntilMs: Long = 0L

    fun syncFromSystem() {
        val am = audioManager ?: return
        if (SystemClock.uptimeMillis() < optimisticUntilMs) return
        val active = runCatching { am.isMusicActive }.getOrDefault(false)
        if (active != isPlaying) {
            isPlaying = active
        }
    }

    fun playPause() {
        dispatchKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        isPlaying = !isPlaying
        optimisticUntilMs = SystemClock.uptimeMillis() + 1_600L
    }

    fun previous() {
        dispatchKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        isPlaying = true
        optimisticUntilMs = SystemClock.uptimeMillis() + 1_600L
    }

    fun next() {
        dispatchKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        isPlaying = true
        optimisticUntilMs = SystemClock.uptimeMillis() + 1_600L
    }

    private fun dispatchKey(keyCode: Int) {
        val am = audioManager ?: return
        val now = SystemClock.uptimeMillis()
        runCatching {
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    fun bass(t: Float): Float {
        if (!isPlaying) return 0f
        val beatPhase = (t * 1.65f) % 1f
        val kick = (1f - beatPhase * 2.3f).coerceAtLeast(0f).pow(2.4f)
        val swell = 0.5f + 0.5f * sin(t * 2.8f)
        return (kick * 0.78f + swell * 0.28f).coerceIn(0f, 1f)
    }

    fun energy(t: Float): Float {
        if (!isPlaying) return 0f
        return (0.42f + 0.28f * sin(t * 2.3f) + 0.18f * cos(t * 4.1f)).coerceIn(0.12f, 1f)
    }

    fun band(index: Int, t: Float): Float {
        if (!isPlaying) return 0.14f
        val w1 = sin(t * (2.6f + index * 0.85f) + index * 1.15f)
        val w2 = cos(t * (4.1f + index * 0.52f) - index * 0.7f)
        return (0.48f + 0.30f * w1 + 0.20f * w2).coerceIn(0.14f, 1f)
    }
}

@Composable
internal fun rememberAtelierMedia(animate: Boolean): AtelierMediaController {
    val context = LocalContext.current
    val controller = remember(context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val active = runCatching { am?.isMusicActive == true }.getOrDefault(false)
        AtelierMediaController(am, active)
    }
    LaunchedEffect(animate, controller) {
        if (!animate) return@LaunchedEffect
        while (true) {
            controller.syncFromSystem()
            delay(700L)
        }
    }
    return controller
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun createSafeRuntimeShader(agsl: String): RuntimeShader? =
    runCatching { RuntimeShader(agsl) }.getOrNull()

/**
 * Minimal, zero-filler date & battery metadata strip (`SUN 13 · ⚡ 84%`).
 * Strictly respects [DockSettings.showDate] and [DockSettings.showBatteryPill].
 */
@Composable
internal fun AtelierMetaStrip(
    time: ClockTimeSnapshot,
    battery: BatteryStatus,
    settings: DockSettings,
    inkColor: Color,
    boltColor: Color,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    shadowColor: Color? = null,
) {
    val showDate = settings.showDate
    val showBat = settings.showBatteryPill
    if (!showDate && !showBat) return

    val textShadow = remember(shadowColor) {
        shadowColor?.let { Shadow(color = it, offset = Offset(0f, 1f), blurRadius = 10f) }
    }
    val dateLabel = "${time.shortWeekdayEn} ${time.dayOfMonth.toString().padStart(2, '0')}"

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showDate) {
            Text(
                text = dateLabel,
                style = TextStyle(
                    color = inkColor.copy(alpha = 0.62f),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Medium,
                    fontSize = fontSize,
                    letterSpacing = fontSize * 0.15f,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                ),
                maxLines = 1,
            )
        }
        if (showDate && showBat) {
            Text(
                text = "·",
                style = TextStyle(
                    color = inkColor.copy(alpha = 0.35f),
                    fontSize = fontSize,
                    shadow = textShadow,
                ),
            )
        }
        if (showBat) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (battery.isCharging) {
                    AtelierBoltGlyph(
                        color = boltColor,
                        size = (fontSize.value * 0.92f).dp,
                    )
                }
                Text(
                    text = "${battery.levelPercent}%",
                    style = TextStyle(
                        color = inkColor.copy(alpha = 0.88f),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Medium,
                        fontSize = fontSize,
                        letterSpacing = fontSize * 0.08f,
                        fontFeatureSettings = "tnum",
                        shadow = textShadow,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun AtelierBoltGlyph(
    color: Color,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.08f)
            lineTo(w * 0.20f, h * 0.56f)
            lineTo(w * 0.46f, h * 0.56f)
            lineTo(w * 0.41f, h * 0.92f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.54f, h * 0.44f)
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * Frameless tactile music transport cluster (`‹`, `▶/❚❚`, `›`) plus optional live 5-bar acoustic prism
 * and optional minimal material/variant toggle dot. Zero decorative words or labels.
 */
@Composable
internal fun AtelierMusicControls(
    media: AtelierMediaController,
    inkColor: Color,
    playBgColor: Color,
    playBorderColor: Color,
    buttonSize: Dp,
    animate: Boolean,
    modifier: Modifier = Modifier,
    showEq: Boolean = false,
    eqAccentA: Color = Color(0xFFFFD69E),
    eqAccentB: Color = Color(0xFFA4AEFF),
    animTime: State<Float>? = null,
    onToggleVariant: (() -> Unit)? = null,
    variantDotColor: Color? = null,
) {
    val haptic = LocalHapticFeedback.current
    val sideBtnSize = buttonSize * 0.80f

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(buttonSize * 0.22f),
    ) {
        if (showEq && animTime != null) {
            Canvas(
                modifier = Modifier
                    .padding(end = buttonSize * 0.18f)
                    .size(width = buttonSize * 0.92f, height = buttonSize * 0.62f),
            ) {
                val t = animTime.value
                val bars = 5
                val gap = size.width * 0.11f
                val bw = (size.width - gap * (bars - 1)) / bars
                for (i in 0 until bars) {
                    val v = if (media.isPlaying) media.band(i, t) else 0.18f
                    val bh = (size.height * v).coerceAtLeast(size.height * 0.16f)
                    val bx = i * (bw + gap)
                    val col = when (i) {
                        0, 4 -> eqAccentA
                        2 -> eqAccentB
                        else -> inkColor
                    }.copy(alpha = if (media.isPlaying) 0.90f else 0.28f)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(bx, size.height - bh),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(bw * 0.5f, bw * 0.5f),
                    )
                }
            }
        }

        if (onToggleVariant != null) {
            Box(
                modifier = Modifier
                    .size(sideBtnSize)
                    .clip(CircleShape)
                    .clickable(
                        enabled = animate,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleVariant()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(sideBtnSize * 0.42f)) {
                    drawCircle(
                        color = (variantDotColor ?: inkColor).copy(alpha = 0.72f),
                        radius = size.minDimension * 0.42f,
                    )
                    drawCircle(
                        color = inkColor.copy(alpha = 0.28f),
                        radius = size.minDimension * 0.48f,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f),
                    )
                }
            }
        }

        // Previous
        Box(
            modifier = Modifier
                .size(sideBtnSize)
                .clip(CircleShape)
                .clickable(
                    enabled = animate,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    media.previous()
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(sideBtnSize * 0.48f)) {
                val w = size.width
                val h = size.height
                val col = inkColor.copy(alpha = 0.58f)
                drawRect(col, topLeft = Offset(w * 0.14f, h * 0.18f), size = Size(w * 0.12f, h * 0.64f))
                val tri = Path().apply {
                    moveTo(w * 0.32f, h * 0.50f)
                    lineTo(w * 0.86f, h * 0.18f)
                    lineTo(w * 0.86f, h * 0.82f)
                    close()
                }
                drawPath(tri, col)
            }
        }

        // Play / Pause
        Box(
            modifier = Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(playBgColor)
                .border(1.dp, playBorderColor, CircleShape)
                .clickable(
                    enabled = animate,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    media.playPause()
                },
            contentAlignment = Alignment.Center,
        ) {
            val playing = media.isPlaying
            Canvas(modifier = Modifier.size(buttonSize * 0.42f)) {
                val w = size.width
                val h = size.height
                if (playing) {
                    val barW = w * 0.24f
                    drawRoundRect(
                        color = inkColor,
                        topLeft = Offset(w * 0.20f, h * 0.14f),
                        size = Size(barW, h * 0.72f),
                        cornerRadius = CornerRadius(barW * 0.35f),
                    )
                    drawRoundRect(
                        color = inkColor,
                        topLeft = Offset(w * 0.56f, h * 0.14f),
                        size = Size(barW, h * 0.72f),
                        cornerRadius = CornerRadius(barW * 0.35f),
                    )
                } else {
                    val tri = Path().apply {
                        moveTo(w * 0.26f, h * 0.14f)
                        lineTo(w * 0.86f, h * 0.50f)
                        lineTo(w * 0.26f, h * 0.86f)
                        close()
                    }
                    drawPath(tri, inkColor)
                }
            }
        }

        // Next
        Box(
            modifier = Modifier
                .size(sideBtnSize)
                .clip(CircleShape)
                .clickable(
                    enabled = animate,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    media.next()
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(sideBtnSize * 0.48f)) {
                val w = size.width
                val h = size.height
                val col = inkColor.copy(alpha = 0.58f)
                drawRect(col, topLeft = Offset(w * 0.74f, h * 0.18f), size = Size(w * 0.12f, h * 0.64f))
                val tri = Path().apply {
                    moveTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.14f, h * 0.18f)
                    lineTo(w * 0.14f, h * 0.82f)
                    close()
                }
                drawPath(tri, col)
            }
        }
    }
}

internal fun lerpColorRgb(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k,
    )
}

internal const val ATELIER_TWO_PI = (PI * 2.0).toFloat()
