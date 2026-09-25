package io.github.capsulelabz.keecapsule.ui.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.annotation.ColorInt

/**
 * The fallback icon for an entry without a custom icon: the title's first letter on a coloured
 * circle. The colour comes from the title, so an entry keeps the same colour every time, and
 * the list and the entry screen always agree.
 */
object LetterAvatar {
    private val palette = intArrayOf(
        0xFF0284C7.toInt(), // blue
        0xFF0891B2.toInt(), // cyan
        0xFF0D9488.toInt(), // teal
        0xFF16A34A.toInt(), // green
        0xFFD97706.toInt(), // amber
        0xFFEA580C.toInt(), // orange
        0xFFE11D48.toInt(), // rose
        0xFFDB2777.toInt(), // pink
        0xFF7C3AED.toInt(), // violet
        0xFF4F46E5.toInt() // indigo
    )

    /** The first letter or digit of [title], upper-cased, or "?" when it has none. */
    fun letterFor(title: String): String =
        title.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"

    @ColorInt
    fun colorFor(title: String): Int =
        palette[Math.floorMod(title.trim().lowercase().hashCode(), palette.size)]
}

/** [LetterAvatar] as a Drawable, for the XML list rows. */
class LetterAvatarDrawable(title: String) : Drawable() {
    private val letter = LetterAvatar.letterFor(title)

    private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = LetterAvatar.colorFor(title)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val radius = minOf(bounds.width(), bounds.height()) / 2f
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        canvas.drawCircle(cx, cy, radius, circlePaint)

        textPaint.textSize = radius * 0.9f
        // Centre the letter on its visual middle rather than its baseline.
        val baseline = cy - (textPaint.ascent() + textPaint.descent()) / 2f
        canvas.drawText(letter, cx, baseline, textPaint)
    }

    override fun setAlpha(alpha: Int) {
        circlePaint.alpha = alpha
        textPaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        circlePaint.colorFilter = colorFilter
        textPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
