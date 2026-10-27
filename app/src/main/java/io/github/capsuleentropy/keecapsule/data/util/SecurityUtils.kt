package io.github.capsuleentropy.keecapsule.data.util

import java.nio.CharBuffer

/**
 * Utility extensions for sensitive data and secure memory handling.
 */
object SecurityUtils {
    /**
     * Converts a [CharSequence] directly to a UTF-8 [ByteArray] without creating an intermediate String.
     */
    fun CharSequence.toByteArray(): ByteArray {
        val charBuffer = CharBuffer.wrap(this)
        val byteBuffer = Charsets.UTF_8.encode(charBuffer)
        val bytes = ByteArray(byteBuffer.remaining())
        byteBuffer.get(bytes)
        // The encoder's own buffer holds a second copy of the bytes; don't leave it behind.
        if (byteBuffer.hasArray()) byteBuffer.array().fill(0)
        return bytes
    }
}
