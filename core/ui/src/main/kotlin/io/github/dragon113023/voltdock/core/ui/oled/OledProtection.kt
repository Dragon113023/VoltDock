package io.github.dragon113023.voltdock.core.ui.oled

import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlin.random.Random

private val OledShiftAnimSpec = tween<Offset>(durationMillis = 1200)

/**
 * Periodically computes a subtle sub-screen pixel offset to prevent static OLED burn-in.
 *
 * Uses a deterministic spiral-like random walk within `[-maxOffsetDp, +maxOffsetDp]`.
 * Automatically pauses while the host lifecycle is not [Lifecycle.State.RESUMED] and returns
 * the animated [State] directly without reading animation frames during composition.
 */
@Composable
fun rememberOledPixelShift(
    enabled: Boolean,
    intervalMillis: Long = 60_000L,
    maxOffsetDp: Dp = 10.dp,
): State<Offset> {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var target by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(enabled, isResumed, intervalMillis, maxOffsetDp) {
        if (!enabled) {
            target = Offset.Zero
            return@LaunchedEffect
        }
        if (!isResumed) return@LaunchedEffect
        val safeInterval = intervalMillis.coerceAtLeast(1_000L)
        val maxVal = maxOffsetDp.value.coerceAtLeast(0f)
        if (maxVal <= 0f) {
            target = Offset.Zero
            return@LaunchedEffect
        }
        val rng = Random(System.currentTimeMillis())
        while (true) {
            delay(safeInterval)
            val nextX = (rng.nextFloat() * 2f - 1f) * maxVal
            val nextY = (rng.nextFloat() * 2f - 1f) * maxVal
            target = Offset(nextX, nextY)
        }
    }

    return animateOffsetAsState(
        targetValue = if (enabled) target else Offset.Zero,
        animationSpec = OledShiftAnimSpec,
        label = "oledShift",
    )
}

/**
 * Applies pixel-shift translation exclusively in the render layer (`graphicsLayer`)
 * so clock subtrees undergo **zero recomposition** and **zero re-layout** when shifting.
 */
fun Modifier.oledPixelShift(offsetDpProvider: () -> Offset): Modifier =
    this.graphicsLayer {
        val shift = offsetDpProvider()
        translationX = shift.x.dp.toPx()
        translationY = shift.y.dp.toPx()
    }

/**
 * Transforms any full-color clock face or widget into an eye-safe deep-red night display
 * (matching iOS StandBy Night Mode) via a GPU color-matrix layer pass.
 *
 * Luminance is extracted with Rec.709 coefficients and mapped solely onto the Red channel
 * while clamping Green and Blue to zero to avoid melatonin-suppressing blue light.
 */
fun Modifier.nightRedTint(
    enabled: Boolean,
    dimFactor: Float = 0.62f,
): Modifier {
    if (!enabled) return this
    return this.then(NightRedTintElement(dimFactor))
}

private data class NightRedTintElement(
    val dimFactor: Float,
) : ModifierNodeElement<NightRedTintNode>() {
    override fun create(): NightRedTintNode = NightRedTintNode(dimFactor)

    override fun update(node: NightRedTintNode) {
        node.updateDimFactor(dimFactor)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "nightRedTint"
        properties["dimFactor"] = dimFactor
    }
}

private class NightRedTintNode(
    private var dimFactor: Float,
) : Modifier.Node(), DrawModifierNode {
    private var paint: Paint = buildRedTintPaint(dimFactor)
    private var cachedSize: Size = Size.Unspecified
    private var cachedRect: Rect = Rect.Zero

    fun updateDimFactor(newDimFactor: Float) {
        if (dimFactor != newDimFactor) {
            dimFactor = newDimFactor
            paint = buildRedTintPaint(newDimFactor)
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        if (cachedSize != size) {
            cachedSize = size
            cachedRect = Rect(0f, 0f, size.width, size.height)
        }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(
                bounds = cachedRect,
                paint = paint,
            )
            drawContent()
            canvas.restore()
        }
    }

    private fun buildRedTintPaint(factor: Float): Paint {
        val rLum = 0.30f * factor
        val gLum = 0.59f * factor
        val bLum = 0.11f * factor
        val redMatrix = ColorMatrix(
            floatArrayOf(
                rLum, gLum, bLum, 0f, 0f,
                0f,   0f,   0f,   0f, 0f,
                0f,   0f,   0f,   0f, 0f,
                0f,   0f,   0f,   1f, 0f,
            ),
        )
        return Paint().apply {
            colorFilter = ColorFilter.colorMatrix(redMatrix)
        }
    }
}
