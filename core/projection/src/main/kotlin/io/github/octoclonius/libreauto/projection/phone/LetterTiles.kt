package io.github.octoclonius.libreauto.projection.phone

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import io.github.octoclonius.libreauto.projection.R

internal class LetterTiles(private val context: Context) {

    companion object {
        private const val FONT_FAMILY = "google-sans-medium"
        private const val LETTER_SCALE = 0.7f
        private const val LETTER_TO_TILE_RATIO = 0.67f
        private const val DEFAULT_COLOR = 0xFF0E1F67.toInt()
        private const val FONT_COLOR = Color.WHITE

        private val DAY_COLORS =
            intArrayOf(
                0xFFDB4437.toInt(),
                0xFFE91E63.toInt(),
                0xFF9C27B0.toInt(),
                0xFF673AB7.toInt(),
                0xFF3F51B5.toInt(),
                0xFF4285F4.toInt(),
                0xFF039BE5.toInt(),
                0xFF0097A7.toInt(),
                0xFF009688.toInt(),
                0xFF0F9D58.toInt(),
                0xFF689F38.toInt(),
                0xFFEF6C00.toInt(),
                0xFFFF5722.toInt(),
                0xFF757575.toInt(),
            )

        private val NIGHT_COLORS =
            intArrayOf(
                0xFFC53929.toInt(),
                0xFFC2185B.toInt(),
                0xFF7B1FA2.toInt(),
                0xFF512DA8.toInt(),
                0xFF303F9F.toInt(),
                0xFF3367D6.toInt(),
                0xFF0277BD.toInt(),
                0xFF006064.toInt(),
                0xFF00796B.toInt(),
                0xFF0B8043.toInt(),
                0xFF33691E.toInt(),
                0xFFE65100.toInt(),
                0xFFE64A19.toInt(),
                0xFF424242.toInt(),
            )
    }

    private val typeface = Typeface.create(FONT_FAMILY, Typeface.NORMAL)

    fun draw(tile: PhotoSource.LetterTile, size: Int): Bitmap {
        val colors =
            if (context.resources.configuration.isNightModeActive) NIGHT_COLORS else DAY_COLORS
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bounds = Rect(0, 0, size, size)
        val paint =
            Paint().apply {
                isDither = true
                isAntiAlias = true
                typeface = this@LetterTiles.typeface
                textAlign = Paint.Align.CENTER
                color = letterTileColor(tile.lookupKey, colors, DEFAULT_COLOR)
            }
        canvas.drawRect(bounds, paint)
        val letter = letterTileLetter(tile.name)
        if (letter != null) {
            val chars = charArrayOf(letter)
            val textBounds = Rect()
            paint.textSize = LETTER_SCALE * LETTER_TO_TILE_RATIO * size
            paint.getTextBounds(chars, 0, chars.size, textBounds)
            paint.color = FONT_COLOR
            canvas.drawText(
                chars,
                0,
                chars.size,
                bounds.centerX().toFloat(),
                (bounds.centerY() + textBounds.height() / 2).toFloat(),
                paint,
            )
        } else {
            val icon = checkNotNull(context.getDrawable(R.drawable.ic_person))
            val halfSize = (LETTER_SCALE * size / 2).toInt()
            icon.setBounds(
                bounds.centerX() - halfSize,
                bounds.centerY() - halfSize,
                bounds.centerX() + halfSize,
                bounds.centerY() + halfSize,
            )
            icon.draw(canvas)
        }
        return bitmap
    }
}
