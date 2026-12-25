package io.github.octoclonius.libreauto.privileged.api

import android.content.ComponentName
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class CarDisplayConfig(
    val size: DisplaySize,
    val home: ComponentName,
    val systemUiPackage: String,
    val savedTasks: List<DisplayTask>,
    val frontTaskId: Int?,
) : Parcelable
