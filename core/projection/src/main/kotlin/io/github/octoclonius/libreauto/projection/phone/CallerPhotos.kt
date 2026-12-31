package io.github.octoclonius.libreauto.projection.phone

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import io.github.octoclonius.libreauto.images.decodeImage
import io.github.octoclonius.libreauto.projection.images.CAR_IMAGE_SIZE
import io.github.octoclonius.libreauto.projection.images.encodePng
import io.github.octoclonius.libreauto.projection.images.fitWithin
import io.github.octoclonius.libreauto.projection.images.resizedTo
import io.github.octoclonius.libreauto.projection.images.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class CallerPhotos(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onPhotoChanged: () -> Unit,
) {

    companion object {
        private const val CALLER_PHOTO = "a caller's photo"
    }

    private val letterTiles = LetterTiles(context)
    private val photos = HashMap<PhotoSource, ByteArray>()
    private val upToDate = HashSet<PhotoSource>()

    fun photo(source: PhotoSource): ByteArray? {
        if (upToDate.add(source)) {
            scope.launch {
                val photo = withContext(Dispatchers.IO) { load(source) }
                if (photo == null) {
                    upToDate -= source
                } else if (!photo.contentEquals(photos.put(source, photo))) {
                    onPhotoChanged()
                }
            }
        }
        return photos[source]
    }

    fun reload() {
        upToDate.clear()
    }

    private fun load(source: PhotoSource): ByteArray? {
        val bitmap =
            when (source) {
                is PhotoSource.Contact -> contactPhoto(Uri.parse(source.photoUri))
                is PhotoSource.LetterTile -> letterTiles.draw(source, CAR_IMAGE_SIZE)
            } ?: return null
        return encodePng(bitmap, CALLER_PHOTO)
    }

    private fun contactPhoto(uri: Uri): Bitmap? =
        decodeImage(context, uri, CALLER_PHOTO)?.let {
            it.resizedTo(fitWithin(it.size, CAR_IMAGE_SIZE))
        }
}
