package io.github.capsulelabz.keecapsule.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = CapsuleBluePrimary,
    onPrimary = Color.White,
    primaryContainer = CapsuleCyanLight,
    onPrimaryContainer = CapsuleBlueDark,
    secondary = CapsuleCyanAccent,
    onSecondary = Color.White,
    tertiary = CapsuleAmber,
    background = CapsuleBgLight,
    surface = Color.White,
    // Backs the input card and the segmented toggle track.
    surfaceVariant = CapsuleInputSurface,
    onSurfaceVariant = Color(0xFF64748B),
    outlineVariant = Color(0xFFE9EEF3)
)

private val DarkColors = darkColorScheme(
    primary = CapsuleCyanAccent,
    onPrimary = Color.White,
    primaryContainer = CapsuleBlueDark,
    onPrimaryContainer = CapsuleCyanLight,
    secondary = CapsuleCyanAccent,
    onSecondary = Color.White,
    tertiary = CapsuleAmber,
    background = CapsuleBgDark,
    surface = CapsuleCardDark,
    surfaceVariant = Color(0xFF243044),
    onSurfaceVariant = Color(0xFF94A3B8),
    outlineVariant = Color(0xFF334155)
)

@Composable
fun KeeCapsuleTheme(
    // TODO: dark mode is disabled until the dark palette is tuned. Restore the default to
    //  isSystemInDarkTheme() (and the theme parent in res/values/themes.xml) to re-enable.
    //  DarkColors below is kept as the starting point for that work.
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
