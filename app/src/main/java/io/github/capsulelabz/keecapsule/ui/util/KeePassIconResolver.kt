package io.github.capsulelabz.keecapsule.ui.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import io.github.capsulelabz.keecapsule.R
import java.util.Arrays

/**
 * Maps KeePass standard icons to local Android resources and caches custom icons.
 */
object KeePassIconResolver {
    private val iconCache = LruCache<Int, Bitmap>(50)

    fun getIconResource(isGroup: Boolean): Int = if (isGroup) {
        R.drawable.ic_folder
    } else {
        R.drawable.ic_password
    }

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
