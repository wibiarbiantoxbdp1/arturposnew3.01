package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Navy900,
    onPrimary = Color.White,
    primaryContainer = Brand100,
    onPrimaryContainer = Brand700,
    secondary = Cyan500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Navy900,
    tertiary = Brand600,
    onTertiary = Color.White,
    background = Slate100,
    onBackground = Slate800,
    surface = Color.White,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate500,
    outline = Slate200,
    outlineVariant = Slate300,
    error = Rose600,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Cyan500,
    onPrimary = Navy950,
    primaryContainer = Navy800,
    onPrimaryContainer = Cyan400,
    secondary = Cyan400,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF0E334D),
    onSecondaryContainer = Cyan400,
    tertiary = Brand500,
    onTertiary = Navy950,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate400,
    outline = Slate800,
    outlineVariant = Slate700,
    error = Rose500,
    onError = Color.White
)

val ArturShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArturPosTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ArturTypography,
        shapes = ArturShapes,
        content = content
    )
}
