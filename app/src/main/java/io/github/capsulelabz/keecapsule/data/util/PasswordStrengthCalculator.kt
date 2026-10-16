package io.github.capsulelabz.keecapsule.data.util

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import io.github.capsulelabz.keecapsule.R

enum class PasswordStrengthLevel(
    val score: Int,
    val progressPercent: Int,
    @get:StringRes val labelResId: Int,
    @get:ColorRes val colorResId: Int,
    @get:StringRes val descriptionResId: Int,
) {
    VERY_WEAK(0, 20, R.string.strength_very_weak, R.color.strength_very_weak, R.string.strength_desc_very_weak),
    WEAK(1, 40, R.string.strength_weak, R.color.strength_weak, R.string.strength_desc_weak),
    FAIR(2, 60, R.string.strength_fair, R.color.strength_fair, R.string.strength_desc_fair),
    STRONG(3, 80, R.string.strength_strong, R.color.strength_strong, R.string.strength_desc_strong),
    VERY_STRONG(
        4,
        100,
        R.string.strength_very_strong,
        R.color.strength_very_strong,
        R.string.strength_desc_very_strong,
    ),
}

object PasswordStrengthCalculator {
    fun calculate(password: CharSequence?): PasswordStrengthLevel {
        if (password.isNullOrEmpty()) {
            return PasswordStrengthLevel.VERY_WEAK
        }

        val length = password.length
        if (length < 6) {
            return PasswordStrengthLevel.VERY_WEAK
        }

        var hasLower = false
        var hasUpper = false
        var hasDigit = false
        var hasSymbol = false

        for (ch in password) {
            when {
                ch in 'a'..'z' -> hasLower = true
                ch in 'A'..'Z' -> hasUpper = true
                ch in '0'..'9' -> hasDigit = true
                else -> hasSymbol = true
            }
        }

        var varietyCount = 0
        if (hasLower) varietyCount++
        if (hasUpper) varietyCount++
        if (hasDigit) varietyCount++
        if (hasSymbol) varietyCount++

        val isVeryStrong = varietyCount >= 3 && (length >= 16 || (varietyCount == 4 && length >= 14))

        return when {
            length < 6 -> PasswordStrengthLevel.VERY_WEAK
            varietyCount == 1 || length < 8 -> PasswordStrengthLevel.WEAK
            varietyCount == 2 -> if (length >= 16) PasswordStrengthLevel.FAIR else PasswordStrengthLevel.WEAK
            isVeryStrong -> PasswordStrengthLevel.VERY_STRONG
            (varietyCount >= 3 && length >= 12) || (varietyCount == 4 && length >= 10) -> PasswordStrengthLevel.STRONG
            else -> PasswordStrengthLevel.FAIR
        }
    }
}
