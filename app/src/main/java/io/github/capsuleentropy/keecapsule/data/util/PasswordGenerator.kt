package io.github.capsuleentropy.keecapsule.data.util

import java.security.SecureRandom

data class PasswordGeneratorConfig(
    val length: Int = 16,
    val includeUppercase: Boolean = true,
    val includeLowercase: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true,
)

object PasswordGenerator {
    const val UPPERCASE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val LOWERCASE_CHARS = "abcdefghijklmnopqrstuvwxyz"
    const val DIGIT_CHARS = "0123456789"
    const val SYMBOL_CHARS = "!@#$%^&*()-_=+[]{}|;:,.<>?/"

    private val secureRandom = SecureRandom()

    fun generate(config: PasswordGeneratorConfig): String {
        val pools = mutableListOf<String>()
        if (config.includeUppercase) pools.add(UPPERCASE_CHARS)
        if (config.includeLowercase) pools.add(LOWERCASE_CHARS)
        if (config.includeDigits) pools.add(DIGIT_CHARS)
        if (config.includeSymbols) pools.add(SYMBOL_CHARS)

        if (pools.isEmpty()) {
            pools.add(LOWERCASE_CHARS)
            pools.add(UPPERCASE_CHARS)
            pools.add(DIGIT_CHARS)
        }

        val allAllowedChars = pools.joinToString("")
        val passwordLength = config.length.coerceIn(4, 128)
        val passwordChars = mutableListOf<Char>()

        // Ensure at least one character from each selected pool if length permits
        for (pool in pools) {
            if (passwordChars.size < passwordLength) {
                passwordChars.add(pool[secureRandom.nextInt(pool.length)])
            }
        }

        // Fill the remaining length with random choices from the combined pool
        while (passwordChars.size < passwordLength) {
            passwordChars.add(allAllowedChars[secureRandom.nextInt(allAllowedChars.length)])
        }

        // Shuffle with SecureRandom to avoid predictable positions
        for (i in passwordChars.indices.reversed()) {
            val j = secureRandom.nextInt(i + 1)
            val temp = passwordChars[i]
            passwordChars[i] = passwordChars[j]
            passwordChars[j] = temp
        }

        return passwordChars.joinToString("")
    }
}
