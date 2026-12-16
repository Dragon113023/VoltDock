package io.github.dragon113023.voltdock.feature.clocks

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dragon113023.voltdock.core.model.ClockTimeSnapshot
import io.github.dragon113023.voltdock.core.model.DockSettings

private val NeonHourBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFF78BE),
        Color(0xFFFF4E9B),
    ),
)

private val NeonMinuteBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFA99BFF),
        Color(0xFFB338F5),
    ),
)

private val NeonColonDotColor = Color(0xFFC5C9D6)
private val NeonSecondColor = Color(0xFF9F7BFF).copy(alpha = 0.85f)
private val NeonSecondTextStyle = TextStyle(fontFeatureSettings = "tnum")

/**
 * Giant vibrant dual-tone digital clock face inspired by Apple StandBy's iconic colorful numerals.
 */
@Composable
fun NeonPopClock(
    time: ClockTimeSnapshot,
    settings: DockSettings,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val hourValue = if (settings.use24HourFormat) time.hour24 else time.hour12
    val hourText = if (settings.use24HourFormat) {
        hourValue.toString().padStart(2, '0')
    } else {
        hourValue.toString()
    }
    val minuteText = time.minute.toString().padStart(2, '0')
    val secondText = time.second.toString().padStart(2, '0')

    // Read inside graphicsLayer{} so the 320ms colon fade triggers ZERO recompositions
    val colonAlphaState = animateFloatAsState(
        targetValue = if (!animate || !settings.showSeconds || time.second % 2 == 0) 0.95f else 0.35f,
        animationSpec = tween(durationMillis = if (animate) 320 else 0),
        label = "neonColonPulse",
    )

    val dateHeader = remember(time.dayOfWeekLabel, time.dateLabel) {
        "${time.dayOfWeekLabel.uppercase()}  ·  ${time.dateLabel.uppercase()}"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val boxH = maxHeight.value
        val digitSizeSp = (minOf(boxH * 0.62f, maxWidth.value * 0.28f))
            .coerceIn(28f, 220f)
            .sp
        val dotSize = (digitSizeSp.value * 0.12f).dp.coerceIn(4.dp, 26.dp)
        val isCompact = maxHeight < 180.dp

        val hourStyle = remember(digitSizeSp) {
            TextStyle(
                brush = NeonHourBrush,
                fontSize = digitSizeSp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = (-digitSizeSp.value * 0.025f).coerceIn(-4f, -1f).sp,
                fontFeatureSettings = "tnum",
            )
        }
        val minuteStyle = remember(digitSizeSp) {
            TextStyle(
                brush = NeonMinuteBrush,
                fontSize = digitSizeSp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.SansSerif,
                letterSpacing = (-digitSizeSp.value * 0.025f).coerceIn(-4f, -1f).sp,
                fontFeatureSettings = "tnum",
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (settings.showDate) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = dateHeader,
                        color = Color(0xFFB3B8C4),
                        fontSize = if (isCompact) (boxH * 0.08f).coerceIn(9f, 15f).sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.2.sp,
                        maxLines = 1,
                    )
                    if (!settings.use24HourFormat) {
                        Text(
                            text = if (time.isAm) "AM" else "PM",
                            color = Color(0xFFFF78BE),
                            fontSize = if (isCompact) (boxH * 0.075f).coerceIn(9f, 14f).sp else 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 6.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = hourText,
                    style = hourStyle,
                    maxLines = 1,
                )

                Column(
                    modifier = Modifier
                        .padding(horizontal = if (isCompact) 6.dp else 12.dp)
                        .graphicsLayer { alpha = colonAlphaState.value },
                    verticalArrangement = Arrangement.spacedBy(dotSize * 1.15f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(NeonColonDotColor),
                    )
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(NeonColonDotColor),
                    )
                }

                Text(
                    text = minuteText,
                    style = minuteStyle,
                    maxLines = 1,
                )

                if (settings.showSeconds) {
                    Spacer(modifier = Modifier.width(if (isCompact) 6.dp else 14.dp))
                    Text(
                        text = secondText,
                        color = NeonSecondColor,
                        fontSize = (digitSizeSp.value * 0.26f).coerceIn(11f, 52f).sp,
                        fontWeight = FontWeight.Bold,
                        style = NeonSecondTextStyle,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.Bottom)
                            .padding(bottom = (digitSizeSp.value * 0.12f).coerceIn(4f, 20f).dp),
                    )
                }
            }
        }
    }
}
