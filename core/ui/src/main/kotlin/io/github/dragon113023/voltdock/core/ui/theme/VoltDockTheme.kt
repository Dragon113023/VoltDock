package io.github.dragon113023.voltdock.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val OledBlack = Color(0xFF000000)
val SurfaceElevated = Color(0xFF121316)
val SurfaceCard = Color(0xFF1A1C22)
val VoltCyan = Color(0xFF4CE8FF)
val VoltPink = Color(0xFFFF66B2)
val VoltPurple = Color(0xFF9F7BFF)
val VoltAmber = Color(0xFFFFB547)
val VoltGreen = Color(0xFF39E58C)
val NightRedPrimary = Color(0xFFFF3B30)
val NightRedMuted = Color(0xFF8E1B16)

private val VoltDockDarkColorScheme = darkColorScheme(
    primary = VoltCyan,
    onPrimary = OledBlack,
    primaryContainer = Color(0xFF003B47),
    onPrimaryContainer = Color(0xFFBDF5FF),
    secondary = VoltPurple,
    onSecondary = OledBlack,
    secondaryContainer = Color(0xFF2E2152),
    onSecondaryContainer = Color(0xFFE7DEFF),
    tertiary = VoltPink,
    background = OledBlack,
    onBackground = Color(0xFFF3F5F8),
    surface = SurfaceElevated,
    onSurface = Color(0xFFF3F5F8),
    surfaceVariant = SurfaceCard,
    onSurfaceVariant = Color(0xFFA7B0BE),
    outline = Color(0xFF343944),
)

@Composable
fun VoltDockTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VoltDockDarkColorScheme,
        content = content,
    )
}
