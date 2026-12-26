package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class AudioFocusHolder(
    val clientId: String,
    val uid: Int,
    val usage: Int,
    val gain: Int,
    val lossReceived: Int,
) : Parcelable
