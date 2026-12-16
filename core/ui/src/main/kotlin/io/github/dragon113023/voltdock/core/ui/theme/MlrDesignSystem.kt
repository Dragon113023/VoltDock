package io.github.dragon113023.voltdock.core.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 「简约-浅色-大圆角」Design System Tokens (Primitive -> Semantic -> Component).
 */
object MlrTokens {
    // 1. Neutral Surfaces
    val SurfaceCanvas = Color(0xFFF5F5F5)
    val SurfaceCanvasWarmTop = Color(0xFFF7F4EA)
    val SurfaceCard = Color(0xFFFFFFFF)
    val SurfaceCardSoft = Color(0xFFFCFCFC)
    val SurfacePillMuted = Color(0xFFEBEBEF)
    val SurfaceControlMuted = Color(0xFFEFEFF0)
    val DividerHairline = Color(0xFFDDDEE2)

    // 2. Ink Hierarchy (4-tier gray + ink black focal point)
    val InkDisplay = Color(0xFF080808)
    val InkPrimary = Color(0xFF0A0A0A)
    val InkSecondary = Color(0xFF56565B)
    val InkTertiary = Color(0xFF77777A)
    val InkMuted = Color(0xFF949499)
    val InkGhost = Color(0xFFB7B7BC)
    val InkOnDark = Color(0xFFFFFFFF)

    // 3. Actions & Accents
    val ActionPrimaryBg = Color(0xFF090909)
    val ActionCompletedBg = Color(0xFF1C1C1E)
    val AlertDot = Color(0xFFFF4D4F)
    val StatusPositive = Color(0xFF16A34A)
    val StatusWarning = Color(0xFFD97706)

    // 4. Pastel Atmosphere Glows (strictly for top ambient & card bottom 47%->100% wash)
    val PastelRose = Color(0x7AF3D9ED)     // rgba(243, 217, 237, 0.48)
    val PastelMint = Color(0x7ACDF4E8)     // rgba(205, 244, 232, 0.48)
    val PastelApricot = Color(0x7AFFE1D0)  // rgba(255, 225, 208, 0.48)
    val PastelSky = Color(0x7AC8EEFC)      // rgba(200, 238, 252, 0.48)

    // 5. Large Radius System (Concentric geometry)
    val RadiusPillSm = 18.dp
    val RadiusBtnRound = 24.dp
    val RadiusCardSm = 25.dp
    val RadiusCardMd = 28.dp
    val RadiusCardLg = 30.dp
    val RadiusDock = 32.dp
    val RadiusDockActive = 28.dp
    val RadiusCta = 40.dp

    // 6. Spacing Grid (393x852 base)
    val PagePaddingX = 22.dp
    val CardPadding = 20.dp
    val StackGapSm = 12.dp
    val StackGapMd = 16.dp
    val SectionGap = 24.dp
    val PrimaryBtnHeight = 57.dp
    val RoundBtnSize = 44.dp

    // 7. Shadow Color
    val ShadowTint = Color(0x1E1A1A26)
}

private val VoltDockLightColorScheme = lightColorScheme(
    primary = MlrTokens.ActionPrimaryBg,
    onPrimary = MlrTokens.InkOnDark,
    primaryContainer = MlrTokens.SurfacePillMuted,
    onPrimaryContainer = MlrTokens.InkPrimary,
    secondary = MlrTokens.ActionCompletedBg,
    onSecondary = MlrTokens.InkOnDark,
    background = MlrTokens.SurfaceCanvas,
    onBackground = MlrTokens.InkPrimary,
    surface = MlrTokens.SurfaceCard,
    onSurface = MlrTokens.InkPrimary,
    surfaceVariant = MlrTokens.SurfaceControlMuted,
    onSurfaceVariant = MlrTokens.InkSecondary,
    outline = MlrTokens.DividerHairline,
)

@Composable
fun VoltDockLightTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VoltDockLightColorScheme,
        content = content,
    )
}

private val MlrPressDownSpec = tween<Float>(durationMillis = 110, easing = FastOutSlowInEasing)
private val MlrPressReleaseSpec = spring<Float>(
    dampingRatio = Spring.DampingRatioMediumBouncy,
    stiffness = Spring.StiffnessMedium,
)

/**
 * Spring press feedback modifier (`scale 0.968` on press, snappy spring release).
 * Reads the animated scale strictly inside `graphicsLayer` for zero per-frame recompositions.
 */
fun Modifier.mlrPressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.968f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = if (isPressed) MlrPressDownSpec else MlrPressReleaseSpec,
        label = "mlrPressScale",
    )
    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

/**
 * Borderless floating white card with soft diffused cold-gray shadow and optional bottom pastel glow.
 */
@Composable
fun MlrCard(
    modifier: Modifier = Modifier,
    radius: Dp = MlrTokens.RadiusCardMd,
    backgroundColor: Color = MlrTokens.SurfaceCard,
    bottomPastelGlow: Color? = null,
    elevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape: Shape = remember(radius) { RoundedCornerShape(radius) }
    val glowBrush = remember(bottomPastelGlow) {
        bottomPastelGlow?.let {
            Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.47f to Color.Transparent,
                1.0f to it,
            )
        }
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = MlrTokens.ShadowTint,
                spotColor = MlrTokens.ShadowTint,
            )
            .clip(shape)
            .background(backgroundColor)
            .then(
                if (glowBrush != null) {
                    Modifier.background(glowBrush)
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

/**
 * Low-saturation pastel atmospheric light band in the top 340dp of the canvas.
 *
 * Pre-caches all radial & linear [Brush] instances via [Modifier.drawWithCache] so
 * high-refresh-rate (120/144Hz) swiping incurs zero per-frame Brush allocations or GPU stalls.
 */
@Composable
fun MlrAmbientHeaderGlow(
    modifier: Modifier = Modifier,
    warmVariant: Boolean = false,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp)
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }

                val baseWash = Brush.verticalGradient(
                    0f to if (warmVariant) MlrTokens.SurfaceCanvasWarmTop else Color(0xFFF6F5F2),
                    0.55f to MlrTokens.SurfaceCanvas,
                    1f to MlrTokens.SurfaceCanvas,
                )
                val orb1Color = if (warmVariant) MlrTokens.PastelApricot else MlrTokens.PastelRose
                val orb2Color = if (warmVariant) MlrTokens.PastelRose else MlrTokens.PastelSky

                val orb1Center = Offset(w * 0.22f, h * 0.20f)
                val orb2Center = Offset(w * 0.82f, h * 0.24f)
                val orb3Center = Offset(w * 0.50f, h * 0.45f)

                val orb1Brush = Brush.radialGradient(
                    colors = listOf(orb1Color.copy(alpha = 0.55f), Color.Transparent),
                    center = orb1Center,
                    radius = w * 0.65f,
                )
                val orb2Brush = Brush.radialGradient(
                    colors = listOf(orb2Color.copy(alpha = 0.50f), Color.Transparent),
                    center = orb2Center,
                    radius = w * 0.58f,
                )
                val orb3Brush = Brush.radialGradient(
                    colors = listOf(MlrTokens.PastelMint.copy(alpha = 0.30f), Color.Transparent),
                    center = orb3Center,
                    radius = w * 0.52f,
                )

                onDrawBehind {
                    drawRect(brush = baseWash)
                    drawCircle(brush = orb1Brush, radius = w * 0.65f, center = orb1Center)
                    drawCircle(brush = orb2Brush, radius = w * 0.58f, center = orb2Center)
                    drawCircle(brush = orb3Brush, radius = w * 0.52f, center = orb3Center)
                }
            },
    )
}
