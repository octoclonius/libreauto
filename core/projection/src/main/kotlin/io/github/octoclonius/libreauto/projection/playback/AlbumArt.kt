package io.github.octoclonius.libreauto.projection.playback

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import io.github.octoclonius.libreauto.projection.images.CAR_IMAGE_SIZE
import io.github.octoclonius.libreauto.projection.images.ImageSize
import io.github.octoclonius.libreauto.projection.images.decodeImage
import io.github.octoclonius.libreauto.projection.images.encodePng
import io.github.octoclonius.libreauto.projection.images.fitWithin
import io.github.octoclonius.libreauto.projection.images.shrinkWithin
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "AlbumArt"
private const val ALBUM_ART = "album art"
private val LOCAL_SCHEMES =
    setOf(
        ContentResolver.SCHEME_CONTENT,
        ContentResolver.SCHEME_ANDROID_RESOURCE,
        ContentResolver.SCHEME_FILE,
    )

internal suspend fun albumArt(context: Context, bitmap: Bitmap?, uri: Uri?): Bitmap? =
    when {
        bitmap != null -> withContext(Dispatchers.Default) { scaled(bitmap) }
        uri != null -> withContext(Dispatchers.IO) { decode(context, uri) }
        else -> null
    }

internal suspend fun albumArtPng(art: Bitmap): ByteArray? =
    withContext(Dispatchers.Default) { encodePng(art, ALBUM_ART) }

private fun decode(context: Context, uri: Uri): Bitmap? {
    if (uri.scheme !in LOCAL_SCHEMES) {
        Log.i(TAG, "Left out album art at a ${uri.scheme} URI: LibreAuto only reads local art")
        return null
    }
    return decodeImage(context, uri, ALBUM_ART) { shrinkWithin(it, CAR_IMAGE_SIZE) }
        ?.let(::paddedToSquare)
}

private fun scaled(bitmap: Bitmap): Bitmap? {
    val software =
        if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
                ?: run {
                    Log.w(TAG, "Left out album art LibreAuto couldn't copy")
                    return null
                }
        } else {
            bitmap
        }
    val size = fitWithin(ImageSize(software.width, software.height), CAR_IMAGE_SIZE)
    return paddedToSquare(Bitmap.createScaledBitmap(software, size.width, size.height, true))
}

private fun paddedToSquare(bitmap: Bitmap): Bitmap {
    if (bitmap.width == bitmap.height) return bitmap
    val side = max(bitmap.width, bitmap.height)
    val left = (side - bitmap.width) / 2
    val top = (side - bitmap.height) / 2
    val square = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    Canvas(square)
        .drawBitmap(
            bitmap,
            null,
            Rect(left, top, left + bitmap.width, top + bitmap.height),
            null,
        )
    return square
}
