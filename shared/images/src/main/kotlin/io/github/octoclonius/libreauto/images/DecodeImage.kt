package io.github.octoclonius.libreauto.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import java.io.IOException

private const val TAG = "DecodeImage"

fun decodeImage(context: Context, uri: Uri, description: String): Bitmap? =
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) {
            decoder,
            _,
            _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (e: IOException) {
        Log.w(TAG, "Left out $description LibreAuto can't read", e)
        null
    } catch (e: RuntimeException) {
        Log.w(TAG, "Left out $description its provider refused", e)
        null
    }
