package io.github.capsuleentropy.keecapsule.data.model

import app.keemobile.kotpass.cryptography.EncryptedValue
import app.keemobile.kotpass.models.EntryValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedValueTest {

    @Test
    fun `no password is empty`() {
        assertTrue(ProtectedValue.EMPTY.isEmpty())
        assertTrue(ProtectedValue.of(null).isEmpty())
        assertTrue(ProtectedValue.fromText("").isEmpty())
    }

    @Test
    fun `a password is not empty`() {
        assertFalse(ProtectedValue.fromText("hunter2").isEmpty())
    }

    @Test
    fun `an unprotected password counts too`() {
        val password = ProtectedValue.of(EntryValue.Plain("hunter2"))
        assertFalse(password.isEmpty())
        assertEquals("hunter2", password.reveal())
    }

    @Test
    fun `reveal returns the original text`() {
        assertEquals("Cz&nW!HBqVw#", ProtectedValue.fromText("Cz&nW!HBqVw#").reveal())
        assertEquals("", ProtectedValue.EMPTY.reveal())
    }

    @Test
    fun `the same protected value is equal`() {
        val value = EntryValue.Encrypted(EncryptedValue.fromString("hunter2"))
        assertEquals(ProtectedValue.of(value), ProtectedValue.of(value))
    }

    @Test
    fun `toString does not include the text`() {
        assertFalse(ProtectedValue.fromText("hunter2").toString().contains("hunter2"))
    }

    @Test
    fun `an encrypted value is protected`() {
        assertTrue(ProtectedValue.of(EntryValue.Encrypted(EncryptedValue.fromString("x"))).isProtected)
    }

    @Test
    fun `a plain value is not protected`() {
        assertFalse(ProtectedValue.of(EntryValue.Plain("x")).isProtected)
    }

    @Test
    fun `fromText unprotected gives a plain value`() {
        val value = ProtectedValue.fromText("x", protected = false)

        assertFalse(value.isProtected)
        assertEquals("x", value.reveal())
    }
}
