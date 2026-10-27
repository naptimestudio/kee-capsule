package io.github.capsuleentropy.keecapsule.data.util

import androidx.biometric.BiometricManager.Authenticators
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickUnlockTest {
    private val enrolled = QuickUnlockRecord().enrolled(byteArrayOf(1, 2, 3), byteArrayOf(4, 5))

    @Test
    fun `a database not asked yet is offered quick unlock`() {
        assertTrue(shouldOfferQuickUnlock(QuickUnlockRecord(), available = true))
    }

    @Test
    fun `a database already asked is never offered again`() {
        assertFalse(shouldOfferQuickUnlock(QuickUnlockRecord().declined(), available = true))
    }

    @Test
    fun `nothing is offered when quick unlock is not available`() {
        assertFalse(shouldOfferQuickUnlock(QuickUnlockRecord(), available = false))
    }

    @Test
    fun `a database waiting to turn on is not offered`() {
        assertFalse(shouldOfferQuickUnlock(QuickUnlockRecord().switchedOn(), available = true))
    }

    @Test
    fun `answering not now leaves it off and marks it asked`() {
        val record = QuickUnlockRecord().declined()
        assertEquals(QuickUnlockStatus.OFF, record.status)
        assertTrue(record.asked)
    }

    @Test
    fun `a setup that does not finish leaves a waiting database waiting`() {
        val waiting = QuickUnlockRecord().switchedOn()
        assertEquals(waiting, waiting.declined())
    }

    @Test
    fun `the password is kept for a database waiting for it`() {
        assertTrue(keepPasswordForQuickUnlock(QuickUnlockRecord().switchedOn(), available = true))
    }

    @Test
    fun `the password is kept for a database about to be offered quick unlock`() {
        assertTrue(keepPasswordForQuickUnlock(QuickUnlockRecord(), available = true))
    }

    @Test
    fun `the password is not kept for a database already on or already asked`() {
        assertFalse(keepPasswordForQuickUnlock(enrolled, available = true))
        assertFalse(keepPasswordForQuickUnlock(QuickUnlockRecord().declined(), available = true))
    }

    @Test
    fun `the password is never kept when quick unlock is not available`() {
        assertFalse(keepPasswordForQuickUnlock(QuickUnlockRecord().switchedOn(), available = false))
        assertFalse(keepPasswordForQuickUnlock(QuickUnlockRecord(), available = false))
    }

    @Test
    fun `switching on a database not set up makes it pending`() {
        val record = QuickUnlockRecord().switchedOn()
        assertEquals(QuickUnlockStatus.PENDING, record.status)
        assertTrue(record.asked)
    }

    @Test
    fun `switching on a database already on changes nothing`() {
        assertEquals(enrolled, enrolled.switchedOn())
    }

    @Test
    fun `switching off clears the stored password`() {
        val record = enrolled.switchedOff()
        assertEquals(QuickUnlockStatus.OFF, record.status)
        assertNull(record.ciphertext)
        assertNull(record.iv)
    }

    @Test
    fun `enrolling stores the ciphertext and iv and turns it on`() {
        assertEquals(QuickUnlockStatus.ON, enrolled.status)
        assertArrayEquals(byteArrayOf(1, 2, 3), enrolled.ciphertextBytes())
        assertArrayEquals(byteArrayOf(4, 5), enrolled.ivBytes())
    }

    @Test
    fun `an invalidated key makes it pending and clears the stored password`() {
        val record = enrolled.invalidated()
        assertEquals(QuickUnlockStatus.PENDING, record.status)
        assertNull(record.ciphertext)
        assertNull(record.iv)
    }

    @Test
    fun `a record round-trips through json`() {
        assertEquals(enrolled, QuickUnlockRecord.fromJson(enrolled.toJson()))
    }

    @Test
    fun `unreadable json gives an off record`() {
        assertEquals(QuickUnlockRecord(), QuickUnlockRecord.fromJson("not json"))
        assertEquals(QuickUnlockRecord(), QuickUnlockRecord.fromJson(null))
    }

    @Test
    fun `screen lock is only supported from Android 11`() {
        assertFalse(screenLockSupported(29))
        assertTrue(screenLockSupported(30))
    }

    @Test
    fun `from Android 11 the phone's PIN or pattern works as well as biometrics`() {
        assertEquals(
            Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL,
            quickUnlockAuthenticators(sdkInt = 30),
        )
    }

    @Test
    fun `before Android 11 only strong biometrics work`() {
        assertEquals(Authenticators.BIOMETRIC_STRONG, quickUnlockAuthenticators(sdkInt = 29))
    }
}
