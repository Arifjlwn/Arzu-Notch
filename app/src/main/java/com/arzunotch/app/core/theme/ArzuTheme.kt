package com.arzunotch.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ArzuColors {
    val Background = Color(0xFF07080B)
    val Surface = Color(0xFF14161C)
    val SurfaceAlt = Color(0xFF262A35)
    val Border = Color(0xFF252A38)
    val BorderGlow = Color(0xFF3B4666)
    val Primary = Color(0xFF2F6FE0)
    val PrimaryLight = Color(0xFF6EA8FF)
    val Success = Color(0xFF4ADE80)
    val Warning = Color(0xFFFFB257)
    val Danger = Color(0xFFFF6B6B)
    val Purple = Color(0xFFA78BFA)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9AA3B5)
}

private val ArzuDarkColorScheme = darkColorScheme(
    primary = ArzuColors.Primary,
    background = ArzuColors.Background,
    surface = ArzuColors.Surface,
    onPrimary = Color.White,
    onBackground = ArzuColors.TextPrimary,
    onSurface = ArzuColors.TextPrimary
)

@Composable
fun ArzuNotchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ArzuDarkColorScheme,
        content = content
    )
}