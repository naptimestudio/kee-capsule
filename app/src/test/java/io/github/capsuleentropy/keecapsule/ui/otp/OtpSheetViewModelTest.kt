package io.github.capsuleentropy.keecapsule.ui.otp

import io.github.capsuleentropy.keecapsule.data.util.TotpAlgorithm
import io.github.capsuleentropy.keecapsule.data.util.TotpSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpSheetViewModelTest {

    private fun opened(existing: TotpSettings? = null) = OtpSheetViewModel().apply { open(existing) }

    @Test
    fun `a new sheet starts empty with the defaults`() {
        val sheet = opened()

        assertEquals("", sheet.keyText)
        assertEquals(TotpSettings("", 30, 6, TotpAlgorithm.SHA1).period, sheet.period)
        assertEquals(6, sheet.digits)
        assertEquals(TotpAlgorithm.SHA1, sheet.algorithm)
        assertNull(sheet.result)
        assertFalse(sheet.keyInvalid)
    }

    @Test
    fun `editing starts from the existing settings`() {
        val sheet = opened(TotpSettings("JBSWY3DPEHPK3PXP", 60, 8, TotpAlgorithm.SHA256))

        assertEquals("JBSWY3DPEHPK3PXP", sheet.keyText)
        assertEquals(TotpSettings("JBSWY3DPEHPK3PXP", 60, 8, TotpAlgorithm.SHA256), sheet.result)
    }

    @Test
    fun `lower case and spaces in a key are accepted`() {
        val sheet = opened()

        sheet.onKeyChange("jbsw y3dp ehpk 3pxp")

        assertEquals("JBSWY3DPEHPK3PXP", sheet.result?.secret)
    }

    @Test
    fun `an invalid key gives no result and an error`() {
        val sheet = opened()

        sheet.onKeyChange("not a key!")

        assertNull(sheet.result)
        assertTrue(sheet.keyInvalid)
    }

    @Test
    fun `a pasted link fills in the options and is replaced by its key`() {
        val sheet = opened()

        sheet.onKeyChange("otpauth://totp/Bank:steve?secret=JBSWY3DPEHPK3PXP&period=60&digits=8&algorithm=SHA512")

        assertEquals("JBSWY3DPEHPK3PXP", sheet.keyText)
        assertEquals(TotpSettings("JBSWY3DPEHPK3PXP", 60, 8, TotpAlgorithm.SHA512), sheet.result)
    }

    @Test
    fun `a pasted link that cannot be read is an error`() {
        val sheet = opened()

        sheet.onKeyChange("otpauth://totp/Bank:steve?secret=!!!")

        assertNull(sheet.result)
        assertTrue(sheet.keyInvalid)
    }

    @Test
    fun `a period out of range gives no result`() {
        val sheet = opened()
        sheet.onKeyChange("JBSWY3DPEHPK3PXP")

        sheet.onPeriodChange("0")
        assertNull(sheet.result)
        sheet.onPeriodChange("86401")
        assertNull(sheet.result)
        sheet.onPeriodChange("")
        assertNull(sheet.result)
        sheet.onPeriodChange("86400")
        assertEquals(86400, sheet.result?.period)
    }

    @Test
    fun `done chooses the result`() {
        val sheet = opened()
        sheet.onKeyChange("JBSWY3DPEHPK3PXP")

        sheet.choose()

        assertEquals("JBSWY3DPEHPK3PXP", sheet.chosen.value?.secret)
        sheet.consumeChosen()
        assertNull(sheet.chosen.value)
    }

    @Test
    fun `closing drops the key`() {
        val sheet = opened()
        sheet.onKeyChange("JBSWY3DPEHPK3PXP")

        sheet.close()

        assertEquals("", sheet.keyText)
        assertFalse(sheet.isOpen)
    }
}
