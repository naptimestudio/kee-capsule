package io.github.capsuleentropy.keecapsule.data.model

import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.EntryValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedPasswordTest {

    @Test
    fun `no password is empty`() {
        assertTrue(ProtectedPassword.EMPTY.isEmpty())
        assertTrue(ProtectedPassword.of(null).isEmpty())
        assertTrue(ProtectedPassword.fromText("").isEmpty())
    }

    @Test
    fun `a password is not empty`() {
        assertFalse(ProtectedPassword.fromText("hunter2").isEmpty())
    }

    @Test
    fun `an unprotected password counts too`() {
        val password = ProtectedPassword.of(EntryValue.Plain("hunter2"))
        assertFalse(password.isEmpty())
        assertEquals("hunter2", password.reveal())
    }

    @Test
    fun `reveal returns the original text`() {
        assertEquals("Cz&nW!HBqVw#", ProtectedPassword.fromText("Cz&nW!HBqVw#").reveal())
        assertEquals("", ProtectedPassword.EMPTY.reveal())
    }

    @Test
    fun `the same protected value is equal`() {
        val value = EntryValue.Encrypted(EncryptedValue.fromString("hunter2"))
        assertEquals(ProtectedPassword.of(value), ProtectedPassword.of(value))
    }

    @Test
    fun `toString does not include the text`() {
        assertFalse(ProtectedPassword.fromText("hunter2").toString().contains("hunter2"))
    }
}
