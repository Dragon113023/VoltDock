package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings
import kotlinx.coroutines.CancellationException

private val FlipCardShape = RoundedCornerShape(22.dp)
private val FlipHingeShape = RoundedCornerShape(3.dp)
private val FlipCardTopBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF1F2229), Color(0xFF15171C)),
)
private val FlipCardBottomBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF14161B), Color(0xFF1C1F26)),
)
private val FlipAnimSpec = tween<Float>(durationMillis = 420, easing = FastOutSlowInEasing)

/**
 * Classic split-flap mechanical desk clock with realistic 3D flip transitions.
 */
@Composable
fun RetroFlipClock(
    time: ClockTimeSnapshot,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val hourValue = if (settings.use24HourFormat) time.hour24 else time.hour12
    val hourText = hourValue.toString().padStart(2, '0')
    val minuteText = time.minute.toString().padStart(2, '0')
    val secondText = time.second.toString().padStart(2, '0')
    val dateHeader = remember(time.dayOfWeekLabel, time.dateLabel) {
        "${time.dayOfWeekLabel}  ·  ${time.dateLabel}"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        val boxH = maxHeight.value
        val isCompact = maxHeight < 180.dp
        val cardHeight = (maxHeight * 0.72f).coerceIn(56.dp, 260.dp)
        val mainCardWidth = (cardHeight * 0.96f).coerceAtMost(maxWidth * 0.36f)
        val secCardWidth = (mainCardWidth * 0.44f).coerceIn(28.dp, 112.dp)
        val mainFontSp = (cardHeight.value * 0.62f).coerceIn(24f, 152f).sp
        val secFontSp = (cardHeight.value * 0.26f).coerceIn(12f, 64f).sp

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (settings.showDate) {
                Text(
                    text = dateHeader,
                    color = Color(0xFF8C93A1),
                    fontSize = if (isCompact) (boxH * 0.08f).coerceIn(9f, 14f).sp else 14.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(if (isCompact) 6.dp else 12.dp))
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 16.dp),
            ) {
                FlipCard(
                    value = hourText,
                    width = mainCardWidth,
                    height = cardHeight,
                    fontSize = mainFontSp,
                    animate = animate,
                    cornerBadge = if (!settings.use24HourFormat) {
                        if (time.isAm) "AM" else "PM"
                    } else null,
                )

                FlipCard(
                    value = minuteText,
                    width = mainCardWidth,
                    height = cardHeight,
                    fontSize = mainFontSp,
                    animate = animate,
                )

                if (settings.showSeconds) {
                    FlipCard(
                        value = secondText,
                        width = secCardWidth,
                        height = cardHeight * 0.48f,
                        fontSize = secFontSp,
                        animate = animate,
                        accentTextColor = Color(0xFFFFB547),
                    )
                }
            }
        }
    }
}

@Composable
private fun FlipCard(
    value: String,
    width: Dp,
    height: Dp,
    fontSize: TextUnit,
    animate: Boolean,
    cornerBadge: String? = null,
    accentTextColor: Color = Color(0xFFECEFF4),
) {
    var displayedValue by remember { mutableStateOf(value) }
    val flipProgress = remember { Animatable(0f) }

    LaunchedEffect(value, animate) {
        if (!animate) {
            displayedValue = value
            flipProgress.snapTo(0f)
            return@LaunchedEffect
        }
        if (value != displayedValue) {
            try {
                flipProgress.snapTo(0f)
                flipProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = FlipAnimSpec,
                )
                displayedValue = value
                flipProgress.snapTo(0f)
            } catch (e: CancellationException) {
                displayedValue = value
                throw e
            }
        }
    }

    // Derived midpoint swap: Text recomposes at most ONCE per flip instead of 50x/sec
    val showIncomingValue by remember {
        derivedStateOf { flipProgress.value > 0.5f }
    }
    val shownText = if (showIncomingValue) value else displayedValue
    val digitStyle = remember(fontSize) {
        TextStyle(
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.SansSerif,
            fontFeatureSettings = "tnum",
            letterSpacing = (-2).sp,
        )
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(FlipCardShape)
            .background(Color(0xFF14161B))
            .border(1.dp, Color(0xFF2B2F3A), FlipCardShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(FlipCardTopBrush),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(FlipCardBottomBrush),
            )
        }

        // Animated 3D digit plane — rotation computed strictly in draw/layer phase (0 recompositions/frame)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = flipProgress.value
                    val flipAngle = if (p <= 0.5f) -p * 180f else (1f - p) * 180f
                    rotationX = flipAngle * 0.45f
                    cameraDistance = 14f * density
                    transformOrigin = TransformOrigin.Center
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = shownText,
                color = accentTextColor,
                style = digitStyle,
                maxLines = 1,
            )
        }

        // Split-flap horizontal hinge bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(Color(0xFF000000)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(14.dp)
                    .clip(FlipHingeShape)
                    .background(Color(0xFF2C303B)),
            )
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(14.dp)
                    .clip(FlipHingeShape)
                    .background(Color(0xFF2C303B)),
            )
        }

        if (cornerBadge != null) {
            Text(
                text = cornerBadge,
                color = Color(0xFF9EA5B5),
                fontSize = (height.value * 0.065f).coerceIn(8f, 13f).sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding((height.value * 0.055f).coerceIn(5f, 12f).dp),
            )
        }
    }
}
