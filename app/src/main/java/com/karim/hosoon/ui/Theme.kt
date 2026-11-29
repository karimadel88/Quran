package com.karim.hosoon.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import com.karim.hosoon.R

val Green = Color(0xFF0F4C3A)
val GreenLight = Color(0xFF2E7D5B)
val Gold = Color(0xFFC9A227)
val Cream = Color(0xFFFBF8F1)
val Danger = Color(0xFFC0392B)

val QuranFont = FontFamily(Font(R.font.amiri_quran))

private val Light = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EADF),
    onPrimaryContainer = Green,
    secondary = Gold,
    onSecondary = Color(0xFF2B2100),
    secondaryContainer = Color(0xFFF5E7B8),
    onSecondaryContainer = Color(0xFF3D2F00),
    background = Cream,
    surface = Cream,
    surfaceVariant = Color(0xFFEDE7D9),
    surfaceContainer = Color(0xFFF3EEE2),
    surfaceContainerHigh = Color(0xFFEDE7D9),
    surfaceContainerLow = Color(0xFFF7F3EA),
    error = Danger,
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FD3B0),
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF1B5E46),
    onPrimaryContainer = Color(0xFFD6EADF),
    secondary = Color(0xFFE8C872),
    secondaryContainer = Color(0xFF5A4A12),
    onSecondaryContainer = Color(0xFFF5E7B8),
    background = Color(0xFF121412),
    surface = Color(0xFF121412),
)

@Composable
fun HosoonTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, content = content)
    }
}
