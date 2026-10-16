package io.github.capsulelabz.keecapsule.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalAppColors = staticCompositionLocalOf { LightColors }

/** Where screens ask for a colour: `KeeCapsuleTheme.colors.cardBackground`. See [AppColors]. */
object KeeCapsuleTheme {
    val colors: AppColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppColors.current
}

// Material's own components (Button, Switch, DropdownMenu, ...) know nothing of AppColors and
// colour themselves from Material's roles, so each role they reach for is filled in from the
// app's colours here. Screens never read these roles; they read KeeCapsuleTheme.colors.
private fun AppColors.toMaterial(base: ColorScheme): ColorScheme = base.copy(
    primary = brand,
    onPrimary = onBrand,
    background = primaryBackground,
    onBackground = textPrimary,
    surface = cardBackground,
    onSurface = textPrimary,
    surfaceVariant = mutedBackground,
    onSurfaceVariant = textSecondary,
    outlineVariant = divider,
    error = error,
)

@Composable
fun KeeCapsuleTheme(
    // TODO: dark mode is disabled until the dark palette is tuned. Restore the default to
    //  isSystemInDarkTheme() (and the theme parent in res/values/themes.xml) to re-enable.
    //  DarkColors in Color.kt is kept as the starting point for that work.
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = colors.toMaterial(if (darkTheme) darkColorScheme() else lightColorScheme()),
            typography = Typography,
            content = content,
        )
    }
}
