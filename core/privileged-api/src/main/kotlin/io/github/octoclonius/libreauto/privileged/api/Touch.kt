package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

const val MAX_POINTERS = 16

@Parcelize
data class Touch(val action: Int, val actionIndex: Int, val pointers: List<TouchPointer>) :
    Parcelable
