package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockTest {
    @Test
    fun `PINs of 6 to 10 digits are valid`() {
        assertTrue(isValidPin("123456".toCharArray()))
        assertTrue(isValidPin("1234567890".toCharArray()))
    }

    @Test
    fun `a PIN that is too short or too long is not valid`() {
        assertFalse(isValidPin("12345".toCharArray()))
        assertFalse(isValidPin("12345678901".toCharArray()))
    }

    @Test
    fun `a PIN with a letter is not valid`() {
        assertFalse(isValidPin("12a456".toCharArray()))
    }
}
