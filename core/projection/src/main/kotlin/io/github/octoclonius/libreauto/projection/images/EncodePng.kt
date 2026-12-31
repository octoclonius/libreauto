package io.github.octoclonius.libreauto.projection.images

import android.graphics.Bitmap
import android.util.Log
import java.io.ByteArrayOutputStream

private const val TAG = "EncodePng"
private const val IGNORED_PNG_QUALITY = 100

internal fun encodePng(bitmap: Bitmap, description: String): ByteArray? {
    val png = ByteArrayOutputStream()
    if (bitmap.compress(Bitmap.CompressFormat.PNG, IGNORED_PNG_QUALITY, png))
        return png.toByteArray()
    Log.w(TAG, "Left out $description LibreAuto couldn't encode")
    return null
}
