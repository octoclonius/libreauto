package io.github.octoclonius.libreauto.car.api;

import io.github.octoclonius.libreauto.car.api.ScreenInsets;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarGeometry {
    int width;
    int height;
    int densityDpi;
    boolean isDriverOnRight;
    ScreenInsets stableInsets;
    ScreenInsets safeInsets;
    boolean hasClock;
    boolean hasBatteryLevel;
    boolean hasPhoneSignal;
    boolean hasNativeUiAffordance;
}
