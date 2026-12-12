package com.tinkercobble.ham.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val Charcoal = Color(0xFF1B1817)
private val WarmAsh = Color(0xFFFAF5EF)
private val Amber = Color(0xFFF3BF79)
private val Ember = Color(0xFFFFAE81)

private val Light = lightColorScheme(
    primary = Color(0xFF83480F),
    onPrimary = Color.White,
    secondary = Color(0xFF9B421F),
    onSecondary = Color.White,
    background = WarmAsh,
    onBackground = Charcoal,
    surface = Color(0xFFFFFBF7),
    onSurface = Charcoal,
    surfaceContainerLowest = Color(0xFFFFFBF7),
    surfaceContainerLow = WarmAsh,
    surfaceContainer = Color(0xFFF4EBE3),
    surfaceContainerHigh = Color(0xFFECE1D7),
    surfaceContainerHighest = Color(0xFFE4D7CC),
    surfaceVariant = Color(0xFFECE1D7),
    onSurfaceVariant = Color(0xFF51443C),
    outline = Color(0xFF786A60),
    outlineVariant = Color(0xFFD4C4B8)
)

private val Dark = darkColorScheme(
    primary = Amber,
    onPrimary = Color(0xFF3A230E),
    secondary = Ember,
    onSecondary = Color(0xFF462110),
    background = Charcoal,
    onBackground = Color(0xFFF4EBE4),
    surface = Color(0xFF26211E),
    onSurface = Color(0xFFF4EBE4),
    surfaceContainerLowest = Color(0xFF151312),
    surfaceContainerLow = Color(0xFF211D1B),
    surfaceContainer = Color(0xFF26211E),
    surfaceContainerHigh = Color(0xFF302925),
    surfaceContainerHighest = Color(0xFF3B322C),
    surfaceVariant = Color(0xFF3B322C),
    onSurfaceVariant = Color(0xFFDBCCC0),
    outline = Color(0xFFAD9D91),
    outlineVariant = Color(0xFF64574E)
)

@Composable
fun HamTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = Typography(),
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
