package io.github.capsulelabz.keecapsule.ui.theme

import androidx.compose.ui.graphics.Color

// The app's colours, each named after where it is used. Mirrors res/values/colors.xml, which
// the XML screens read, so a value changed here must be changed there too.
// Theme.kt hands these to the Material roles (primary, onSurface, ...) the screens ask for.

// Brand blue: filled buttons, the bottom bar's + and selected tab, blue icons.
val PrimaryBlue = Color(0xFF1E468D)

// Darker brand blue: the status bar.
val PrimaryBlueDark = Color(0xFF17366D)

// Cyan highlights: the text cursor, the Save label and the password generator's controls.
val AccentCyan = Color(0xFF00B4D8)
val AccentCyanLight = Color(0xFFE0F2FE)
val AccentAmber = Color(0xFFF59E0B)

// Writing: names, values and labels.
val TextBody = Color(0xFF1B2029)

// Quieter writing: headings such as "Databases", dialog and sheet titles, second lines such as
// "Tap to unlock", placeholders, and grey icons.
val TextSecondary = Color(0xFF5A6D91)

// Behind every screen.
val ScreenBackground = Color(0xFFF3F6F9)

// Behind bottom sheets and dialogs.
val SheetBackground = Color(0xFFF3F6F9)

// Grey cards and input fields.
val CardGrey = Color(0xFFD2D6D9)

// Hairlines between rows and above the bottom bar.
val DividerGrey = Color(0xFFE9EEF3)

// Dark mode, disabled for now (see Theme.kt).
val ScreenBackgroundDark = Color(0xFF0F172A)
val CardDark = Color(0xFF1E293B)

// The password generator's switches, deliberately identical in light and dark.
// Strength colours stay in colors.xml, reached through PasswordStrengthLevel.colorResId.
val SwitchOn = Color(0xFF22C55E)
val SwitchOffTrack = Color(0xFFE1E4E8)
