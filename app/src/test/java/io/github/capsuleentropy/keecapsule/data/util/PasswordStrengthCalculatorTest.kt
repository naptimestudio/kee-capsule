package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Test

class PasswordStrengthCalculatorTest {

    @Test
    fun calculate_emptyOrNull() {
        assertEquals(PasswordStrengthLevel.VERY_WEAK, PasswordStrengthCalculator.calculate(null))
        assertEquals(PasswordStrengthLevel.VERY_WEAK, PasswordStrengthCalculator.calculate(""))
    }

    @Test
    fun calculate_shortPassword() {
        assertEquals(PasswordStrengthLevel.VERY_WEAK, PasswordStrengthCalculator.calculate("123"))
        assertEquals(PasswordStrengthLevel.VERY_WEAK, PasswordStrengthCalculator.calculate("aB1!"))
    }

    @Test
    fun calculate_weakPassword() {
        assertEquals(PasswordStrengthLevel.WEAK, PasswordStrengthCalculator.calculate("password"))
        assertEquals(PasswordStrengthLevel.WEAK, PasswordStrengthCalculator.calculate("12345678"))
    }

    @Test
    fun calculate_fairPassword() {
        assertEquals(PasswordStrengthLevel.FAIR, PasswordStrengthCalculator.calculate("Password12"))
    }

    @Test
    fun calculate_strongPassword() {
        assertEquals(PasswordStrengthLevel.STRONG, PasswordStrengthCalculator.calculate("P@ssw0rd123#"))
    }

    @Test
    fun calculate_veryStrongPassword() {
        assertEquals(
            PasswordStrengthLevel.VERY_STRONG,
            PasswordStrengthCalculator.calculate("KeeCapsule#2026!SecureVault&Master"),
        )
    }
}
