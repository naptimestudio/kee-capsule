package io.github.capsuleentropy.keecapsule.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache

/**
 * Decodes an entry's or group's custom icon and caches the result.
 */
object KeePassIconResolver {
    // Two icons whose hashes collide must not share a bitmap.
    private class IconKey(val data: ByteArray) {
        override fun equals(other: Any?): Boolean = other is IconKey && data.contentEquals(other.data)

        override fun hashCode(): Int = data.contentHashCode()
    }

    private val iconCache = LruCache<IconKey, Bitmap>(50)

    fun getCustomBitmap(data: ByteArray?): Bitmap? {
        if (data == null || data.isEmpty()) return null
        val key = IconKey(data)
        var bitmap = iconCache.get(key)
        if (bitmap == null) {
            bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
            if (bitmap != null) {
                iconCache.put(key, bitmap)
            }
        }
        return bitmap
    }
}
