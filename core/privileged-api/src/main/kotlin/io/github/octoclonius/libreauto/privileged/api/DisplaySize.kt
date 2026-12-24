package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class DisplaySize(val width: Int, val height: Int, val densityDpi: Int) : Parcelable {
    override fun toString() = "${width}x$height at $densityDpi dpi"
}
