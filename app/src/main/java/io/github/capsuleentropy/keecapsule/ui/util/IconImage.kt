package io.github.capsuleentropy.keecapsule.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.IOException

/** [SIZE] stays sharp on a computer without growing the database much. */
object IconImage {
    const val SIZE = 128

    fun read(context: Context, uri: Uri): ByteArray? = try {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSizeFor(bounds.outWidth, bounds.outHeight)
            }
            val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            // Cameras often store a portrait photo sideways, with a tag saying how to turn it, which
            // decoding ignores.
            val exif = try {
                resolver.openInputStream(uri)?.use { ExifInterface(it) }
            } catch (e: IOException) {
                null
            }
            decoded?.let { toPng(orient(scale(it), exif?.rotationDegrees ?: 0, exif?.isFlipped == true)) }
        }
    } catch (e: Exception) {
        null
    } catch (e: OutOfMemoryError) {
        null
    }

    /** The largest power of two that still leaves the image at least twice [SIZE], for a sharp downscale. */
    internal fun sampleSizeFor(width: Int, height: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= SIZE * 2 && height / (sample * 2) >= SIZE * 2) sample *= 2
        return sample
    }

    private fun scale(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= SIZE) return source
        val ratio = SIZE.toFloat() / longest
        return source.scale(maxOf(1, (source.width * ratio).toInt()), maxOf(1, (source.height * ratio).toInt()))
    }

    // EXIF orientation is a mirror first, then a clockwise turn.
    private fun orient(source: Bitmap, rotationDegrees: Int, flipped: Boolean): Bitmap {
        if (rotationDegrees == 0 && !flipped) return source
        val matrix = Matrix().apply {
            if (flipped) postScale(-1f, 1f)
            postRotate(rotationDegrees.toFloat())
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun toPng(bitmap: Bitmap): ByteArray =
        ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
}
