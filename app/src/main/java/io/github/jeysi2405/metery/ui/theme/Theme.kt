package io.github.jeysi2405.metery.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.jeysi2405.metery.R

val GoogleSans = FontFamily(
    Font(R.font.google_sans_regular, FontWeight.Normal),
    Font(R.font.google_sans_medium, FontWeight.Medium),
    Font(R.font.google_sans_semibold, FontWeight.SemiBold),
    Font(R.font.google_sans_bold, FontWeight.Bold)
)

private val BaseTypography = Typography()

val MeteryTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = GoogleSans),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = GoogleSans),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = GoogleSans),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = GoogleSans),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = GoogleSans),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = GoogleSans),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = GoogleSans),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = GoogleSans),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = GoogleSans),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = GoogleSans),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = GoogleSans),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = GoogleSans),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = GoogleSans),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = GoogleSans),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = GoogleSans)
)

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
        typography = MeteryTypography,
        content = content
    )
}
