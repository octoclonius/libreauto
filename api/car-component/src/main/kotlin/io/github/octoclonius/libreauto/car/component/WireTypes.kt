package io.github.octoclonius.libreauto.car.component

import android.graphics.Insets
import android.graphics.Rect
import android.os.UserHandle
import io.github.octoclonius.libreauto.car.api.CarGeometry as WireCarGeometry
import io.github.octoclonius.libreauto.car.api.CarInfo as WireCarInfo
import io.github.octoclonius.libreauto.car.api.CarTask as WireCarTask
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal fun WireCarInfo.toCarInfo(): CarInfo =
    CarInfo(
        name = name,
        make = make,
        model = model,
        year = year,
        isDriverOnRight = isDriverOnRight,
    )

internal fun WireCarGeometry.toCarGeometry(): CarGeometry =
    CarGeometry(
        width,
        height,
        densityDpi,
        stableInsets = stableInsets.toInsets(),
        safeInsets = safeInsets.toInsets(),
        hasClock = hasClock,
        hasBatteryLevel = hasBatteryLevel,
        hasPhoneSignal = hasPhoneSignal,
        hasNativeUiAffordance = hasNativeUiAffordance,
    )

internal fun WireCarTask.toCarTask(): CarTask =
    CarTask(
        taskId,
        packageName,
        UserHandle.getUserHandleForUid(uid),
        isOnCluster,
        isInFront,
    )

internal fun ScreenRect.toRect(): Rect = Rect(left, top, right, bottom)

internal fun Rect.toScreenRect(): ScreenRect = ScreenRect(left, top, right, bottom)

internal fun Insets.toScreenInsets(): ScreenInsets = ScreenInsets(left, top, right, bottom)

private fun ScreenInsets.toInsets(): Insets = Insets.of(left, top, right, bottom)
