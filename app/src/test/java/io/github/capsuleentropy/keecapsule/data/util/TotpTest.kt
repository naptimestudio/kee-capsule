package io.github.capsuleentropy.keecapsule.data.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TotpTest {

    private companion object {
        const val BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

        /** The seeds of RFC 6238 Appendix B: the ASCII digits, repeated to each hash's key length. */
        const val SEED_SHA1 = "12345678901234567890"
        const val SEED_SHA256 = "12345678901234567890123456789012"
        const val SEED_SHA512 = "1234567890123456789012345678901234567890123456789012345678901234"
    }

    private fun base32(text: String): String {
        val out = StringBuilder()
        var buffer = 0
        var bits = 0
        for (byte in text.toByteArray()) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                out.append(BASE32[(buffer ushr bits) and 31])
            }
            buffer = buffer and ((1 shl bits) - 1)
        }
        if (bits > 0) out.append(BASE32[(buffer shl (5 - bits)) and 31])
        return out.toString()
    }

    private fun appendixB(algorithm: TotpAlgorithm, seed: String, expected: List<String>) {
        val times = listOf(59L, 1111111109L, 1111111111L, 1234567890L, 2000000000L, 20000000000L)
        val settings = TotpSettings(base32(seed), period = 30, digits = 8, algorithm = algorithm)

        assertEquals(expected, times.map { Totp.generate(settings, it * 1000) })
    }

    // RFC 6238 Appendix B

    @Test
    fun `RFC 6238 test values for SHA-1`() = appendixB(
        TotpAlgorithm.SHA1,
        SEED_SHA1,
        listOf("94287082", "07081804", "14050471", "89005924", "69279037", "65353130"),
    )

    @Test
    fun `RFC 6238 test values for SHA-256`() = appendixB(
        TotpAlgorithm.SHA256,
        SEED_SHA256,
        listOf("46119246", "68084774", "67062674", "91819424", "90698825", "77737706"),
    )

    @Test
    fun `RFC 6238 test values for SHA-512`() = appendixB(
        TotpAlgorithm.SHA512,
        SEED_SHA512,
        listOf("90693936", "25091201", "99943326", "93441116", "38618901", "47863826"),
    )

    @Test
    fun `six digits are the last six of the eight`() {
        val settings = TotpSettings(base32(SEED_SHA1))

        assertEquals("287082", Totp.generate(settings, 59_000))
    }

    @Test
    fun `seconds left counts down to the end of the period`() {
        val settings = TotpSettings(base32(SEED_SHA1), period = 30)

        assertEquals(30, Totp.secondsLeft(settings, 60_000))
        assertEquals(1, Totp.secondsLeft(settings, 89_000))
        assertEquals(1, Totp.secondsLeft(settings, 89_999))
    }

    // Parsing

    @Test
    fun `a link without options takes the defaults`() {
        val settings = Totp.parse("otpauth://totp/Bank:steve?secret=JBSWY3DPEHPK3PXP")

        assertEquals(TotpSettings("JBSWY3DPEHPK3PXP", 30, 6, TotpAlgorithm.SHA1), settings)
    }

    @Test
    fun `period and digits are read`() {
        val settings = Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&period=60&digits=8")

        assertEquals(60, settings?.period)
        assertEquals(8, settings?.digits)
    }

    @Test
    fun `out of range period and digits are clamped`() {
        val low = Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&period=0&digits=0")
        val high = Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&period=100000&digits=12")

        assertEquals(1, low?.period)
        assertEquals(1, low?.digits)
        assertEquals(86400, high?.period)
        assertEquals(10, high?.digits)
    }

    @Test
    fun `each spelling of the algorithm is read, ignoring case`() {
        fun algorithm(name: String) =
            Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&algorithm=$name")?.algorithm

        assertEquals(TotpAlgorithm.SHA256, algorithm("SHA256"))
        assertEquals(TotpAlgorithm.SHA256, algorithm("sha256"))
        assertEquals(TotpAlgorithm.SHA256, algorithm("HMAC-SHA-256"))
        assertEquals(TotpAlgorithm.SHA512, algorithm("SHA512"))
        assertEquals(TotpAlgorithm.SHA512, algorithm("hmac-sha-512"))
        assertEquals(TotpAlgorithm.SHA1, algorithm("SHA1"))
    }

    @Test
    fun `an unknown algorithm counts as SHA-1`() {
        val settings = Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&algorithm=MD5")

        assertEquals(TotpAlgorithm.SHA1, settings?.algorithm)
    }

    @Test
    fun `a key in lower case with spaces is read`() {
        val settings = Totp.parse("otpauth://totp/a:b?secret=jbsw%20y3dp%20ehpk%203pxp")

        assertEquals("JBSWY3DPEHPK3PXP", settings?.secret)
    }

    @Test
    fun `the older key form cannot be read`() {
        assertNull(Totp.parse("key=JBSWY3DPEHPK3PXP&step=30&size=6"))
    }

    @Test
    fun `steam codes cannot be read`() {
        assertNull(Totp.parse("otpauth://totp/a:b?secret=JBSWY3DPEHPK3PXP&encoder=steam"))
    }

    @Test
    fun `an invalid or missing key cannot be read`() {
        assertNull(Totp.parse("otpauth://totp/a:b?secret=not%20base32!"))
        assertNull(Totp.parse("otpauth://totp/a:b?secret="))
        assertNull(Totp.parse("otpauth://totp/a:b?period=30"))
    }

    @Test
    fun `a link that is not totp cannot be read`() {
        assertNull(Totp.parse("otpauth://hotp/a:b?secret=JBSWY3DPEHPK3PXP&counter=1"))
        assertNull(Totp.parse("https://example.com/?secret=JBSWY3DPEHPK3PXP"))
    }

    // Building

    @Test
    fun `the link is exactly KeePassXC's form`() {
        val link = Totp.buildLink(TotpSettings("JBSWY3DPEHPK3PXP"), "Bank", "steve")

        assertEquals("otpauth://totp/Bank:steve?secret=JBSWY3DPEHPK3PXP&period=30&digits=6&issuer=Bank", link)
    }

    @Test
    fun `an empty title and username are KeePassXC and none`() {
        val link = Totp.buildLink(TotpSettings("JBSWY3DPEHPK3PXP"), "", "")

        assertEquals(
            "otpauth://totp/KeePassXC:none?secret=JBSWY3DPEHPK3PXP&period=30&digits=6&issuer=KeePassXC",
            link,
        )
    }

    @Test
    fun `title and username are percent-encoded`() {
        val link = Totp.buildLink(TotpSettings("JBSWY3DPEHPK3PXP"), "My Bank: UK", "steve@mail.com")

        assertTrue(link.startsWith("otpauth://totp/My%20Bank%3A%20UK:steve%40mail.com?"))
        assertTrue(link.endsWith("&issuer=My%20Bank%3A%20UK"))
    }

    @Test
    fun `non-ASCII text is encoded as UTF-8`() {
        val link = Totp.buildLink(TotpSettings("JBSWY3DPEHPK3PXP"), "Café", "x")

        assertTrue(link.startsWith("otpauth://totp/Caf%C3%A9:x?"))
    }

    @Test
    fun `the algorithm is added only when it is not SHA-1`() {
        fun link(algorithm: TotpAlgorithm) =
            Totp.buildLink(TotpSettings("JBSWY3DPEHPK3PXP", algorithm = algorithm), "a", "b")

        assertFalse(link(TotpAlgorithm.SHA1).contains("algorithm"))
        assertTrue(link(TotpAlgorithm.SHA256).endsWith("&issuer=a&algorithm=SHA256"))
        assertTrue(link(TotpAlgorithm.SHA512).endsWith("&issuer=a&algorithm=SHA512"))
    }

    @Test
    fun `a built link is read back as the same settings`() {
        val settings = TotpSettings("JBSWY3DPEHPK3PXP", 45, 8, TotpAlgorithm.SHA512)

        assertEquals(settings, Totp.parse(Totp.buildLink(settings, "My Bank", "steve@mail.com")))
    }

    // Keys and display

    @Test
    fun `a key is upper-cased and loses its spaces and padding`() {
        assertEquals("JBSWY3DPEHPK3PXP", Totp.normaliseKey(" jbsw y3dp\nehpk 3pxp== "))
    }

    @Test
    fun `a code is grouped for reading`() {
        assertEquals("482 913", Totp.group("482913"))
        assertEquals("4829 1307", Totp.group("48291307"))
        assertEquals("1234 567", Totp.group("1234567"))
    }

    @Test
    fun `settings toString leaves out the key`() {
        assertFalse(TotpSettings("JBSWY3DPEHPK3PXP").toString().contains("JBSWY3DPEHPK3PXP"))
    }

    @Test
    fun `an edit toString leaves out the key`() {
        assertFalse(OtpEdit.Set(TotpSettings("JBSWY3DPEHPK3PXP")).toString().contains("JBSWY3DPEHPK3PXP"))
    }
}
