package io.github.capsulelabz.keecapsule.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Each Material role, with what it colours in this app. Screens ask for a role
// (MaterialTheme.colorScheme.primary), never for a colour from Color.kt directly.
private val LightColors = lightColorScheme(
    // Filled buttons, the bottom bar's + and selected tab, blue icons.
    primary = PrimaryBlue,
    // Text and icons on top of the blue.
    onPrimary = Color.White,
    primaryContainer = AccentCyanLight,
    onPrimaryContainer = PrimaryBlueDark,
    secondary = AccentCyan,
    onSecondary = Color.White,
    tertiary = AccentAmber,
    // Behind every screen.
    background = ScreenBackground,
    onBackground = TextBody,
    // White cards, white input fields and the bottom bar.
    surface = Color.White,
    // Names, values and labels.
    onSurface = TextBody,
    // Grey cards and input fields, and the segmented toggle's track.
    surfaceVariant = CardGrey,
    // Headings, titles, second lines, placeholders and grey icons.
    onSurfaceVariant = TextSecondary,
    // Hairlines between rows and above the bottom bar.
    outlineVariant = DividerGrey
)

private val DarkColors = darkColorScheme(
    primary = AccentCyan,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueDark,
    onPrimaryContainer = AccentCyanLight,
    secondary = AccentCyan,
    onSecondary = Color.White,
    tertiary = AccentAmber,
    background = ScreenBackgroundDark,
    surface = CardDark,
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
