package io.github.octoclonius.libreauto.projection.images

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.IOException

private const val TAG = "Images"
private const val IGNORED_PNG_QUALITY = 100

internal const val CAR_IMAGE_SIZE = 256

internal fun decodeImage(
    context: Context,
    uri: Uri,
    description: String,
    targetSize: (ImageSize) -> ImageSize,
): Bitmap? =
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) {
            decoder,
            info,
            _ ->
            val size = targetSize(ImageSize(info.size.width, info.size.height))
            decoder.setTargetSize(size.width, size.height)
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } catch (e: IOException) {
        Log.w(TAG, "Left out $description LibreAuto can't read", e)
        null
    } catch (e: RuntimeException) {
        Log.w(TAG, "Left out $description its provider refused", e)
        null
    }

internal fun encodePng(bitmap: Bitmap, description: String): ByteArray? {
    val png = ByteArrayOutputStream()
    if (bitmap.compress(Bitmap.CompressFormat.PNG, IGNORED_PNG_QUALITY, png))
        return png.toByteArray()
    Log.w(TAG, "Left out $description LibreAuto couldn't encode")
    return null
}
