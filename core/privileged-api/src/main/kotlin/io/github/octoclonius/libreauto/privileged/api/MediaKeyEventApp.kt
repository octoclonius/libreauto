package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import android.os.UserHandle
import kotlinx.parcelize.Parcelize

@Parcelize data class MediaKeyEventApp(val packageName: String, val user: UserHandle?) : Parcelable
