package io.github.octoclonius.libreauto.car.designsystem.icon

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.DisplayMetrics
import java.nio.ByteBuffer
import java.util.UUID

internal class IconSource(
    private val id: String,
    private val badge: (Bitmap) -> Bitmap = { it },
    private val load: (density: Int) -> Drawable,
) {
    private val small = load(DisplayMetrics.DENSITY_DEFAULT)

    val changingConfigurations = small.changingConfigurations

    fun look(): String {
        val picture = badge(drawSmall(small))
        val bytes = ByteBuffer.allocate(id.length * Char.SIZE_BYTES + picture.byteCount)
        id.forEach(bytes::putChar)
        picture.copyPixelsToBuffer(bytes)
        return UUID.nameUUIDFromBytes(bytes.array()).toString()
    }

    fun large(): Bitmap = badge(drawLarge(load))
}
