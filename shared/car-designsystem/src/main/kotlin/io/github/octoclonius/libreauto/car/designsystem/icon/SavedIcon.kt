package io.github.octoclonius.libreauto.car.designsystem.icon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal class SavedIcon(context: Context, look: String, size: Int) {

    companion object {
        private const val TAG = "SavedIcon"
        private const val IGNORED_PNG_QUALITY = 100
        private val writer = CoroutineScope(Dispatchers.IO.limitedParallelism(1))
    }

    private val file = File(context.codeCacheDir, "$look-$size.png")

    fun read(): Bitmap? = if (file.exists()) BitmapFactory.decodeFile(file.path) else null

    fun write(icon: Bitmap) {
        writer.launch {
            val saved = AtomicFile(file)
            try {
                val unfinished = saved.startWrite()
                if (icon.compress(Bitmap.CompressFormat.PNG, IGNORED_PNG_QUALITY, unfinished)) {
                    saved.finishWrite(unfinished)
                } else {
                    saved.failWrite(unfinished)
                }
            } catch (e: IOException) {
                Log.w(TAG, "Couldn't save an app icon", e)
            }
        }
    }
}
