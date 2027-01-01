package io.github.octoclonius.libreauto.privileged.api

import android.os.Parcelable
import android.os.Process
import kotlinx.parcelize.Parcelize

const val NO_TASK = -1

@Parcelize
data class DisplayTask(
    val taskId: Int,
    val packageName: String,
    val isOnCluster: Boolean = false,
    val isExcludedFromRecents: Boolean = false,
    val uid: Int = Process.INVALID_UID,
) : Parcelable

fun List<DisplayTask>.frontOnCar(homePackage: String, systemUiPackage: String): DisplayTask? =
    firstOrNull {
        !it.isOnCluster && (it.packageName == homePackage || it.packageName != systemUiPackage)
    }

fun List<DisplayTask>.apps(homePackage: String, systemUiPackage: String): List<DisplayTask> =
    filter {
        it.packageName != homePackage &&
            it.packageName != systemUiPackage &&
            !it.isExcludedFromRecents
    }
