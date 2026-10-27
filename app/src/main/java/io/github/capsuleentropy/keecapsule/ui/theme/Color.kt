package io.github.capsuleentropy.keecapsule.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The app's colours, each named after what it paints. Screens read them through
 * `KeeCapsuleTheme.colors` (for example `KeeCapsuleTheme.colors.cardBackground`), never as a hex
 * value and never through Material's own names (`surface`, `onSurfaceVariant`, ...).
 *
 * To try a new combination, change a value in [LightColors]. To add a colour, add it here and
 * give it a value in both [LightColors] and [DarkColors].
 *
 * The XML theme (window background, status bar, bottom sheets, password field) reads the names it needs,
 * in snake_case, from res/values/colors.xml, so a value changed here must be changed there too.
 */
@Immutable
data class AppColors(
    // Backgrounds, from the back of the screen to the front.

    /** Behind every screen. */
    val primaryBackground: Color,
    /** Behind bottom sheets, dialogs and the create drawer. */
    val sheetBackground: Color,
    /** Cards that stand out from the background, and the selected half of a segmented toggle. */
    val cardBackground: Color,
    /** Input fields that stand out from the background. */
    val fieldBackground: Color,
    /** The bottom bar. */
    val bottomBarBackground: Color,
    /**
     * The quieter fill: cards and fields that should not stand out, a segmented toggle's track,
     * a switch that is off, and the disc behind a custom icon.
     */
    val mutedBackground: Color,

    // Writing.

    /** Names, values and labels. */
    val textPrimary: Color,
    /** Headings such as "Databases", dialog and sheet titles, and second lines such as "Tap to unlock". */
    val textSecondary: Color,
    /** The hint inside an empty input field. */
    val textPlaceholder: Color,

    // Icons and lines.

    /** Icons that are not a call to action: back, edit, chevrons, the unselected tab. */
    val icon: Color,
    /** Hairlines between rows and above the bottom bar, and the empty part of a slider. */
    val divider: Color,

    // The brand colour and what sits on it.

    /**
     * Filled buttons, the bottom bar's + and selected tab, the Save label,
     * icons that are a call to action, and anything switched on or filled in (switch, slider,
     * loading bar).
     */
    val brand: Color,
    /** Text, icons and knobs on top of [brand]. */
    val onBrand: Color,

    // Single-purpose colours.

    /** The text cursor. */
    val cursor: Color,
    /** Destructive actions such as Delete, and validation messages. */
    val error: Color,
    /** Dims the screen behind the create drawer. */
    val scrim: Color,

    // Password strength, from weakest to strongest: the generator's bar and summary.
    val strengthVeryWeak: Color,
    val strengthWeak: Color,
    val strengthFair: Color,
    val strengthStrong: Color,
    val strengthVeryStrong: Color,
)

val LightColors = AppColors(
    primaryBackground = Color(0xFFF3F6F9),
    sheetBackground = Color(0xFFF3F6F9),
    cardBackground = Color(0xFFFFFFFF),
    fieldBackground = Color(0xFFFFFFFF),
    bottomBarBackground = Color(0xFFFFFFFF),
    mutedBackground = Color(0xFFD2D6D9),
    textPrimary = Color(0xFF1B2029),
    textSecondary = Color(0xFF5A6D91),
    textPlaceholder = Color(0xFF5A6D91),
    icon = Color(0xFF5A6D91),
    divider = Color(0xFFE9EEF3),
    brand = Color(0xFF1E468D),
    onBrand = Color(0xFFFFFFFF),
    cursor = Color(0xFF1E468D),
    error = Color(0xFFB3261E),
    scrim = Color(0x52000000),
    strengthVeryWeak = Color(0xFFEF4444),
    strengthWeak = Color(0xFFF97316),
    strengthFair = Color(0xFFF59E0B),
    strengthStrong = Color(0xFF10B981),
    strengthVeryStrong = Color(0xFF059669),
)

val DarkColors = AppColors(
    primaryBackground = Color(0xFF121A27),
    sheetBackground = Color(0xFF121A27),
    cardBackground = Color(0xFF202733),
    fieldBackground = Color(0xFF202733),
    bottomBarBackground = Color(0xFF202733),
    mutedBackground = Color(0xFF243044),
    textPrimary = Color(0xFFE6E0E9),
    textSecondary = Color(0xFF94A3B8),
    textPlaceholder = Color(0xFF94A3B8),
    icon = Color(0xFF94A3B8),
    divider = Color(0xFF334155),
    brand = Color(0xFF65ABFF),
    // Dark, because white on this cyan is only about 2.3:1.
    onBrand = Color(0xFF0F172A),
    cursor = Color(0xFF65ABFF),
    error = Color(0xFFF2B8B5),
    scrim = Color(0x52000000),
    strengthVeryWeak = Color(0xFFEF4444),
    strengthWeak = Color(0xFFF97316),
    strengthFair = Color(0xFFF59E0B),
    strengthStrong = Color(0xFF10B981),
    strengthVeryStrong = Color(0xFF059669),
)
