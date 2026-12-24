package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize data class TouchPointer(val id: Int, val x: Int, val y: Int) : Parcelable
