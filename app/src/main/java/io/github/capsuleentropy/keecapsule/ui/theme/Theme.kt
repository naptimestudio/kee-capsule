package io.github.capsuleentropy.keecapsule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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

// Material's own components read Material's roles, so fill in the ones they reach for.
// Screens read KeeCapsuleTheme.colors instead.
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
    // AppCompat writes the Theme setting into the activity's configuration, so this follows it.
    darkTheme: Boolean = isSystemInDarkTheme(),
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
