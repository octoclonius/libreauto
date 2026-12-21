package io.github.octoclonius.libreauto.projection.playback

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val TAG = "AlbumArt"
private const val ART_SIZE = 256
private const val IGNORED_PNG_QUALITY = 100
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
    withContext(Dispatchers.Default) {
        val png = ByteArrayOutputStream()
        if (art.compress(Bitmap.CompressFormat.PNG, IGNORED_PNG_QUALITY, png)) {
            png.toByteArray()
        } else {
            Log.w(TAG, "Left out album art LibreAuto couldn't encode")
            null
        }
    }

private fun decode(context: Context, uri: Uri): Bitmap? {
    if (uri.scheme !in LOCAL_SCHEMES) {
        Log.i(TAG, "Left out album art at a ${uri.scheme} URI: LibreAuto only reads local art")
        return null
    }
    return try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) {
            decoder,
            _,
            _ ->
            decoder.setTargetSize(ART_SIZE, ART_SIZE)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (e: IOException) {
        Log.w(TAG, "Left out album art LibreAuto can't read", e)
        null
    } catch (e: RuntimeException) {
        Log.w(TAG, "Left out album art its app's provider refused", e)
        null
    }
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
    return if (software.width == ART_SIZE && software.height == ART_SIZE) {
        software
    } else {
        Bitmap.createScaledBitmap(software, ART_SIZE, ART_SIZE, true)
    }
}
