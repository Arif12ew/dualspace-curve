package com.dualspace.curve.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Matches the web preview's Dark Premium Obsidian Curved + Crisp Light Curved palette
private val ObsidianDarkScheme = darkColorScheme(
    primary = Color(0xFF3B82F6),
    onPrimary = Color.White,
    background = Color(0xFF07080B),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF15171E),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF1B1E27),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0x14FFFFFF)
)

private val CrispLightScheme = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF3F6FB),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0x140F172A)
)

@Composable
fun DualSpaceCurveTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ObsidianDarkScheme else CrispLightScheme,
        content = content
    )
}
