package io.github.jeysi2405.metery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val PitchBlack = Color(0xFF000000)
val BgDark = Color(0xFF09090B)
val CardDark = Color(0xFF111114)
val SurfaceDark = Color(0xFF18181B)
val BorderDark = Color(0xFF27272A)
val BorderSubtle = Color(0xFF3F3F46)

val TextPrimary = Color(0xFFF4F4F5)
val TextSecondary = Color(0xFFA1A1AA)
val TextMuted = Color(0xFF71717A)

val ElectricAmber = Color(0xFFFBBF24)
val WaterCyan = Color(0xFF22D3EE)
val OkEmerald = Color(0xFF10B981)
val SpikeRose = Color(0xFFFB7185)

private val MeteryDarkColors = darkColorScheme(
    primary = WaterCyan,
    onPrimary = BgDark,
    secondary = ElectricAmber,
    onSecondary = BgDark,
    background = BgDark,
    onBackground = TextPrimary,
    surface = CardDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = TextSecondary,
    outline = BorderDark,
    error = SpikeRose
)

@Composable
fun MeteryTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MeteryDarkColors,
        content = content
    )
}
