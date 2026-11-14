package io.github.capsuleentropy.keecapsule.data.util

import java.net.URLDecoder
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** The hash a one-time code is built on. [macName] is the `javax.crypto` name. */
enum class TotpAlgorithm(val macName: String, val linkName: String) {
    SHA1("HmacSHA1", "SHA1"),
    SHA256("HmacSHA256", "SHA256"),
    SHA512("HmacSHA512", "SHA512"),
}

/**
 * How to make an entry's one-time codes. [secret] is the Base32 key, already normalised.
 * [toString] leaves the key out.
 */
data class TotpSettings(
    val secret: String,
    val period: Int = Totp.DEFAULT_PERIOD,
    val digits: Int = Totp.DEFAULT_DIGITS,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
) {
    override fun toString(): String = "TotpSettings(period=$period, digits=$digits, algorithm=$algorithm)"
}

/**
 * One-time codes as KeePassXC stores and reads them (RFC 6238, built on RFC 4226). Pure logic, so
 * it can be unit tested. Nothing here logs or prints a key or a code.
 */
object Totp {
    const val DEFAULT_PERIOD = 30
    const val DEFAULT_DIGITS = 6
    const val MAX_PERIOD = 86400
    const val MAX_DIGITS = 10

    private const val SCHEME = "otpauth://totp/"
    private const val BASE32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** What KeePassXC writes for an empty title and an empty username. */
    private const val EMPTY_TITLE = "KeePassXC"
    private const val EMPTY_USERNAME = "none"

    /** A typed key with its spaces and padding removed and its letters upper-cased. */
    fun normaliseKey(text: String): String = text.filterNot { it.isWhitespace() || it == '=' }.uppercase()

    /** Whether [text] is a usable Base32 key, once normalised. */
    fun isValidKey(text: String): Boolean = decodeBase32(normaliseKey(text)) != null

    /**
     * Reads a KeePassXC link. Null when it cannot be read: not an `otpauth://totp/` link (this
     * includes the older `key=` form), `encoder=steam`, or a missing or invalid key. Missing
     * parameters take the defaults; digits and period are clamped to 1-10 and 1-86400.
     */
    fun parse(link: String): TotpSettings? {
        val trimmed = link.trim()
        if (!trimmed.startsWith(SCHEME, ignoreCase = true)) return null
        val query = trimmed.substringAfter('?', "").substringBefore('#')
        val params = try {
            query.split('&').filter { it.isNotEmpty() }.associate {
                val name = URLDecoder.decode(it.substringBefore('='), "UTF-8").lowercase()
                name to URLDecoder.decode(it.substringAfter('=', ""), "UTF-8")
            }
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (params["encoder"]?.equals("steam", ignoreCase = true) == true) return null

        val secret = normaliseKey(params["secret"] ?: return null)
        if (decodeBase32(secret) == null) return null

        return TotpSettings(
            secret = secret,
            period = (params["period"]?.trim()?.toIntOrNull() ?: DEFAULT_PERIOD).coerceIn(1, MAX_PERIOD),
            digits = (params["digits"]?.trim()?.toIntOrNull() ?: DEFAULT_DIGITS).coerceIn(1, MAX_DIGITS),
            algorithm = parseAlgorithm(params["algorithm"]),
        )
    }

    private fun parseAlgorithm(name: String?): TotpAlgorithm = when (name?.trim()?.uppercase()) {
        "SHA256", "HMAC-SHA-256" -> TotpAlgorithm.SHA256
        "SHA512", "HMAC-SHA-512" -> TotpAlgorithm.SHA512
        else -> TotpAlgorithm.SHA1
    }

    /**
     * The link KeePassXC writes:
     * `otpauth://totp/<title>:<username>?secret=..&period=..&digits=..&issuer=<title>`, with
     * `&algorithm=` added only when it is not SHA-1.
     */
    fun buildLink(settings: TotpSettings, title: String, username: String): String {
        val encodedTitle = percentEncode(title.ifEmpty { EMPTY_TITLE })
        val encodedUsername = percentEncode(username.ifEmpty { EMPTY_USERNAME })
        return buildString {
            append(SCHEME).append(encodedTitle).append(':').append(encodedUsername)
            append("?secret=").append(settings.secret)
            append("&period=").append(settings.period)
            append("&digits=").append(settings.digits)
            append("&issuer=").append(encodedTitle)
            if (settings.algorithm != TotpAlgorithm.SHA1) {
                append("&algorithm=").append(settings.algorithm.linkName)
            }
        }
    }

    /** Like Qt's `toPercentEncoding`: only letters, digits and `-._~` stay as they are. */
    private fun percentEncode(text: String): String = buildString {
        for (byte in text.toByteArray(Charsets.UTF_8)) {
            val value = byte.toInt() and 0xFF
            val c = value.toChar()
            if (c in 'A'..'Z' || c in 'a'..'z' || c in '0'..'9' || c in "-._~") {
                append(c)
            } else {
                append('%').append("%02X".format(value))
            }
        }
    }

    /** The code for the moment [epochMillis], as digits with leading zeros. */
    fun generate(settings: TotpSettings, epochMillis: Long): String {
        val key = requireNotNull(decodeBase32(settings.secret)) { "Invalid key" }
        val counter = Math.floorDiv(epochMillis, 1000L * settings.period)
        val message = ByteArray(8) { (counter ushr (56 - 8 * it)).toByte() }
        val mac = Mac.getInstance(settings.algorithm.macName)
        mac.init(SecretKeySpec(key, settings.algorithm.macName))
        val hash = mac.doFinal(message)

        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        var modulus = 1L
        repeat(settings.digits) { modulus *= 10 }
        return (binary.toLong() % modulus).toString().padStart(settings.digits, '0')
    }

    /** Whole seconds until the code changes, from 1 to the period. */
    fun secondsLeft(settings: TotpSettings, epochMillis: Long): Int {
        val periodMillis = 1000L * settings.period
        val leftMillis = periodMillis - Math.floorMod(epochMillis, periodMillis)
        return ((leftMillis + 999) / 1000).toInt()
    }

    /** The code in two groups for reading: `482 913`, `4829 1307`. An odd length puts the longer half first. */
    fun group(code: String): String {
        if (code.length < 2) return code
        val first = (code.length + 1) / 2
        return code.substring(0, first) + " " + code.substring(first)
    }

    /** Decodes Base32 (RFC 4648, upper case, no padding). Null when empty or invalid. */
    private fun decodeBase32(text: String): ByteArray? {
        if (text.isEmpty()) return null
        val out = ByteArray(text.length * 5 / 8)
        var buffer = 0
        var bits = 0
        var index = 0
        for (c in text) {
            val value = BASE32.indexOf(c)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out[index++] = (buffer ushr bits).toByte()
                buffer = buffer and ((1 shl bits) - 1)
            }
        }
        return if (out.isEmpty()) null else out
    }
}
