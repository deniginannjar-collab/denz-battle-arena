package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val DenzDarkColorScheme =
  darkColorScheme(
    primary = DenzNeonCyan,
    onPrimary = DenzDeepSpace,
    primaryContainer = DenzNavyElevated,
    onPrimaryContainer = DenzNeonCyan,
    secondary = DenzElectricPurple,
    onSecondary = DenzTextPrimary,
    secondaryContainer = DenzDeepPurple,
    onSecondaryContainer = DenzTextPrimary,
    tertiary = DenzGold,
    onTertiary = DenzDeepSpace,
    background = DenzDeepSpace,
    onBackground = DenzTextPrimary,
    surface = DenzNavyDark,
    onSurface = DenzTextPrimary,
    surfaceVariant = DenzNavySurface,
    onSurfaceVariant = DenzTextSecondary,
    outline = DenzGlassBorder,
    error = DenzCrimson,
    onError = DenzTextPrimary,
  )

private val DenzShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
  )

@Composable
fun DenzLiveStudioTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = DenzDarkColorScheme,
    typography = Typography,
    shapes = DenzShapes,
    content = content,
  )
}

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  DenzLiveStudioTheme(content = content)
}
