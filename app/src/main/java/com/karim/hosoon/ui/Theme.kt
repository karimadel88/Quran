package com.karim.hosoon.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karim.hosoon.R

// Palette: a Mamluk citadel at night — lapis, limestone, turquoise glaze, saffron lamplight.
val Night = Color(0xFF13233A)
val NightSoft = Color(0xFF1C3150)
val Lapis = Color(0xFF1F3D63)
val Turquoise = Color(0xFF17847F)
val TurquoiseSoft = Color(0xFFD3ECE9)
val Saffron = Color(0xFFE2A534)
val SaffronSoft = Color(0xFFF8EACB)
val Stone = Color(0xFFF3F5F1)
val StoneDeep = Color(0xFFE3E7E0)
val Limestone = Color(0xFFD9D3C4)
val Ink = Color(0xFF17202B)
val Danger = Color(0xFFB3412E)

// Kept for older call sites.
val Gold = Saffron
val Green = Lapis

val QuranFont = FontFamily(Font(R.font.amiri_quran))

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
val DisplayFont = FontFamily(
    Font(R.font.el_messiri, FontWeight.Medium, variationSettings = FontVariation.Settings(FontVariation.weight(500))),
    Font(R.font.el_messiri, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.el_messiri, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

val PlexFont = FontFamily(
    Font(R.font.plex_arabic_regular, FontWeight.Normal),
    Font(R.font.plex_arabic_medium, FontWeight.Medium),
    Font(R.font.plex_arabic_semibold, FontWeight.SemiBold),
    Font(R.font.plex_arabic_bold, FontWeight.Bold),
)

private fun plex(size: Int, weight: FontWeight = FontWeight.Normal, line: Double = 1.55) =
    TextStyle(fontFamily = PlexFont, fontWeight = weight, fontSize = size.sp, lineHeight = (size * line).sp)

private fun kufi(size: Int, weight: FontWeight = FontWeight.Bold) =
    TextStyle(fontFamily = DisplayFont, fontWeight = weight, fontSize = size.sp, lineHeight = (size * 1.45).sp)

private val AppTypography = Typography(
    displayLarge = kufi(48), displayMedium = kufi(40), displaySmall = kufi(32),
    headlineLarge = kufi(28), headlineMedium = kufi(24), headlineSmall = kufi(21),
    titleLarge = kufi(20),
    titleMedium = plex(16, FontWeight.SemiBold, 1.45),
    titleSmall = plex(14, FontWeight.SemiBold, 1.45),
    bodyLarge = plex(16), bodyMedium = plex(14), bodySmall = plex(12, line = 1.5),
    labelLarge = plex(14, FontWeight.SemiBold, 1.3), labelMedium = plex(12, FontWeight.Medium, 1.3), labelSmall = plex(11, FontWeight.Medium, 1.3),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val Light = lightColorScheme(
    primary = Lapis,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5F0),
    onPrimaryContainer = Lapis,
    secondary = Turquoise,
    onSecondary = Color.White,
    secondaryContainer = TurquoiseSoft,
    onSecondaryContainer = Color(0xFF0B4542),
    tertiary = Saffron,
    onTertiary = Color(0xFF3A2700),
    tertiaryContainer = SaffronSoft,
    onTertiaryContainer = Color(0xFF4A3200),
    background = Stone,
    onBackground = Ink,
    surface = Stone,
    onSurface = Ink,
    surfaceVariant = StoneDeep,
    onSurfaceVariant = Color(0xFF55606C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBF8),
    surfaceContainer = Color(0xFFECEFEA),
    surfaceContainerHigh = StoneDeep,
    surfaceContainerHighest = Color(0xFFD8DDD5),
    outline = Color(0xFF9AA39E),
    outlineVariant = Color(0xFFD3D8D0),
    error = Danger,
    errorContainer = Color(0xFFF6DDD7),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA9C4E6),
    onPrimary = Night,
    primaryContainer = NightSoft,
    onPrimaryContainer = Color(0xFFDCE5F0),
    secondary = Color(0xFF6CC9C2),
    onSecondary = Color(0xFF003734),
    secondaryContainer = Color(0xFF0E4D49),
    onSecondaryContainer = TurquoiseSoft,
    tertiary = Saffron,
    onTertiary = Color(0xFF3A2700),
    tertiaryContainer = Color(0xFF5A4110),
    onTertiaryContainer = SaffronSoft,
    background = Color(0xFF0E1826),
    onBackground = Color(0xFFE6EAEE),
    surface = Color(0xFF0E1826),
    onSurface = Color(0xFFE6EAEE),
    surfaceVariant = Color(0xFF1E2B3C),
    onSurfaceVariant = Color(0xFFAEB8C2),
    surfaceContainerLowest = Color(0xFF0A121D),
    surfaceContainerLow = Color(0xFF142031),
    surfaceContainer = Color(0xFF182537),
    surfaceContainerHigh = Color(0xFF1E2B3C),
    surfaceContainerHighest = Color(0xFF283648),
    outline = Color(0xFF66737F),
    outlineVariant = Color(0xFF2D3A4A),
    error = Color(0xFFF0A898),
    errorContainer = Color(0xFF5C2419),
)

@Composable
fun HosoonTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = AppTypography, shapes = AppShapes) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    }
}
