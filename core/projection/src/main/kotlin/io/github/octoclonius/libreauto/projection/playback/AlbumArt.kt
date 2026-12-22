package io.github.octoclonius.libreauto.projection.playback

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import io.github.octoclonius.libreauto.projection.images.CAR_IMAGE_SIZE
import io.github.octoclonius.libreauto.projection.images.ImageSize
import io.github.octoclonius.libreauto.projection.images.decodeImage
import io.github.octoclonius.libreauto.projection.images.encodePng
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
    return decodeImage(context, uri, ALBUM_ART) { ImageSize(CAR_IMAGE_SIZE, CAR_IMAGE_SIZE) }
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
    return if (software.width == CAR_IMAGE_SIZE && software.height == CAR_IMAGE_SIZE) {
        software
    } else {
        Bitmap.createScaledBitmap(software, CAR_IMAGE_SIZE, CAR_IMAGE_SIZE, true)
    }
}
