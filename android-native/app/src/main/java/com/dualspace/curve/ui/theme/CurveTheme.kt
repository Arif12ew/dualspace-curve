package com.dualspace.curve.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

@Immutable
data class CurvePalette(
    val dockBackground: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardBorder: Color,
    val subtleFill: Color,
    val chipActiveBg: Color,
    val chipActiveText: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val accentGlow: Color,
    val danger: Color
)

private val DarkCurvePalette = CurvePalette(
    dockBackground = Color(0xFF10131A),
    cardTop = Color(0xFF1A1E29),
    cardBottom = Color(0xFF11141B),
    cardBorder = Color(0x1CFFFFFF),
    subtleFill = Color(0x12FFFFFF),
    chipActiveBg = Color(0xFF2563EB),
    chipActiveText = Color.White,
    badgeBg = Color(0xFFF4F4F5),
    badgeText = Color(0xFF090B10),
    accentGlow = Color(0x283B82F6),
    danger = Color(0xFFF87171)
)

private val LightCurvePalette = CurvePalette(
    dockBackground = Color(0xFFFFFFFF),
    cardTop = Color(0xFFFFFFFF),
    cardBottom = Color(0xFFF4F7FC),
    cardBorder = Color(0x180F172A),
    subtleFill = Color(0x0A0F172A),
    chipActiveBg = Color(0xFF2563EB),
    chipActiveText = Color.White,
    badgeBg = Color(0xFF0F172A),
    badgeText = Color.White,
    accentGlow = Color(0x1A2563EB),
    danger = Color(0xFFDC2626)
)

val LocalCurvePalette = staticCompositionLocalOf { DarkCurvePalette }

private val ObsidianDarkScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    secondary = Color(0xFF60A5FA),
    background = Color(0xFF07080B),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF13161E),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF1B1F2A),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0x1AFFFFFF),
    error = Color(0xFFF87171)
)

private val CrispLightScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    secondary = Color(0xFF3B82F6),
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF3F6FB),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0x160F172A),
    error = Color(0xFFDC2626)
)

@Composable
fun DualSpaceCurveTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkCurvePalette else LightCurvePalette
    CompositionLocalProvider(LocalCurvePalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) ObsidianDarkScheme else CrispLightScheme,
            content = content
        )
    }
}
