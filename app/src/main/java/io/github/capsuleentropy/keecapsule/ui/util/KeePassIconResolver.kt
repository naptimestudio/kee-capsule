package io.github.capsuleentropy.keecapsule.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.util.Arrays

/**
 * Decodes an entry's or group's custom icon and caches the result.
 */
object KeePassIconResolver {
    private val iconCache = LruCache<Int, Bitmap>(50)

    fun getCustomBitmap(data: ByteArray?): Bitmap? {
        if (data == null || data.isEmpty()) return null
        val hash = Arrays.hashCode(data)
        var bitmap = iconCache.get(hash)
        if (bitmap == null) {
            bitmap = BitmapFactory.decodeByteArray(data, 0, data.size)
            if (bitmap != null) {
                iconCache.put(hash, bitmap)
            }
        }
        return bitmap
    }
}
