package io.github.capsulelabz.keecapsule.ui.util

import androidx.annotation.ColorInt

/**
 * The fallback icon for an entry without a custom icon: the title's first letter on a coloured
 * circle. The colour comes from the title, so an entry keeps the same colour every time, and
 * the list and the entry screen always agree.
 */
object LetterAvatar {
    private val palette = intArrayOf(
        0xFF0284C7.toInt(), // blue
        0xFF0891B2.toInt(), // cyan
        0xFF0D9488.toInt(), // teal
        0xFF16A34A.toInt(), // green
        0xFFD97706.toInt(), // amber
        0xFFEA580C.toInt(), // orange
        0xFFE11D48.toInt(), // rose
        0xFFDB2777.toInt(), // pink
        0xFF7C3AED.toInt(), // violet
        0xFF4F46E5.toInt() // indigo
    )

    /** The first letter or digit of [title], upper-cased, or "?" when it has none. */
    fun letterFor(title: String): String =
        title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"

    @ColorInt
    fun colorFor(title: String): Int =
        palette[Math.floorMod(title.trim().lowercase().hashCode(), palette.size)]
}
