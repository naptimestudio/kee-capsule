package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

class PinHasherTest {
    // A software key stands in for the phone's Keystore key, which unit tests cannot reach.
    private fun mac(keyByte: Int = 1): Mac =
        Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(ByteArray(32) { keyByte.toByte() }, "HmacSHA256")) }

    private val salt = ByteArray(16) { it.toByte() }

    @Test
    fun `the same PIN, salt and key give the same hash`() {
        val first = PinHasher.hash("123456".toCharArray(), salt, mac())
        val second = PinHasher.hash("123456".toCharArray(), salt, mac())
        assertArrayEquals(first, second)
    }

    @Test
    fun `the right PIN verifies`() {
        val hash = PinHasher.hash("123456".toCharArray(), salt, mac())
        assertTrue(PinHasher.verify("123456".toCharArray(), salt, mac(), hash))
    }

    @Test
    fun `a different PIN does not verify`() {
        val hash = PinHasher.hash("123456".toCharArray(), salt, mac())
        assertFalse(PinHasher.verify("123457".toCharArray(), salt, mac(), hash))
    }

    @Test
    fun `a different salt gives a different hash`() {
        val other = ByteArray(16) { (it + 1).toByte() }
        val first = PinHasher.hash("123456".toCharArray(), salt, mac())
        val second = PinHasher.hash("123456".toCharArray(), other, mac())
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun `a different key gives a different hash`() {
        val first = PinHasher.hash("123456".toCharArray(), salt, mac(keyByte = 1))
        val second = PinHasher.hash("123456".toCharArray(), salt, mac(keyByte = 2))
        assertFalse(first.contentEquals(second))
    }

    @Test
    fun `two new salts differ`() {
        assertFalse(PinHasher.newSalt().contentEquals(PinHasher.newSalt()))
    }

    @Test
    fun `hashing wipes the PIN characters`() {
        val pin = "123456".toCharArray()
        PinHasher.hash(pin, salt, mac())
        assertTrue(pin.all { it == '\u0000' })
    }

    @Test
    fun `verifying wipes the PIN characters`() {
        val pin = "123456".toCharArray()
        PinHasher.verify(pin, salt, mac(), ByteArray(32))
        assertTrue(pin.all { it == '\u0000' })
    }

    @Test
    fun `the hash is not the PIN`() {
        val hash = PinHasher.hash("123456".toCharArray(), salt, mac())
        assertNotEquals("123456", String(hash))
    }
}
