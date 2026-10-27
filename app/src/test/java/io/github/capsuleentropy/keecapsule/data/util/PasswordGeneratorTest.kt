package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordGeneratorTest {

    @Test
    fun generate_withExactLength() {
        val config = PasswordGeneratorConfig(length = 20)
        val password = PasswordGenerator.generate(config)
        assertEquals(20, password.length)
    }

    @Test
    fun generate_withAllCharacterTypes() {
        val config = PasswordGeneratorConfig(
            length = 32,
            includeUppercase = true,
            includeLowercase = true,
            includeDigits = true,
            includeSymbols = true,
        )
        val password = PasswordGenerator.generate(config)
        assertEquals(32, password.length)
        assertTrue(password.any { it in PasswordGenerator.UPPERCASE_CHARS })
        assertTrue(password.any { it in PasswordGenerator.LOWERCASE_CHARS })
        assertTrue(password.any { it in PasswordGenerator.DIGIT_CHARS })
        assertTrue(password.any { it in PasswordGenerator.SYMBOL_CHARS })
    }

    @Test
    fun generate_onlyDigits() {
        val config = PasswordGeneratorConfig(
            length = 10,
            includeUppercase = false,
            includeLowercase = false,
            includeDigits = true,
            includeSymbols = false,
        )
        val password = PasswordGenerator.generate(config)
        assertEquals(10, password.length)
        assertTrue(password.all { it.isDigit() })
    }

    @Test
    fun generate_fallbackWhenAllFalse() {
        val config = PasswordGeneratorConfig(
            length = 12,
            includeUppercase = false,
            includeLowercase = false,
            includeDigits = false,
            includeSymbols = false,
        )
        val password = PasswordGenerator.generate(config)
        assertEquals(12, password.length)
    }
}
