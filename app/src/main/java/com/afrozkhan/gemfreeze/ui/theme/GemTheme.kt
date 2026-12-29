package com.afrozkhan.gemfreeze.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GemColors {
    val Background = Color(0xFF070B14)
    val Surface = Color(0xFF0F172A)
    val SurfaceAlt = Color(0xFF162036)
    val Border = Color(0xFF24324D)
    val Primary = Color(0xFF60A5FA)
    val Secondary = Color(0xFFA78BFA)
    val Emerald = Color(0xFF34D399)
    val Amber = Color(0xFFFBBF24)
    val Rose = Color(0xFFFB7185)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
}

private val GemDarkScheme = darkColorScheme(
    primary = GemColors.Primary,
    onPrimary = Color(0xFF041124),
    secondary = GemColors.Secondary,
    onSecondary = Color(0xFF160B2E),
    tertiary = GemColors.Emerald,
    background = GemColors.Background,
    onBackground = GemColors.TextPrimary,
    surface = GemColors.Surface,
    onSurface = GemColors.TextPrimary,
    surfaceVariant = GemColors.SurfaceAlt,
    onSurfaceVariant = GemColors.TextSecondary,
    outline = GemColors.Border,
    error = GemColors.Rose
)

@Composable
fun GemFreezeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GemDarkScheme,
        content = content
    )
}
