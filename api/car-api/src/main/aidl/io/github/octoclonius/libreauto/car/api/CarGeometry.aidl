package io.github.octoclonius.libreauto.car.api;

import io.github.octoclonius.libreauto.car.api.ScreenInsets;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarGeometry {
    int width;
    int height;
    int densityDpi;
    boolean isDriverOnRight;
    ScreenInsets stableInsets;
    ScreenInsets contentInsets;
    List<ScreenRect> cutouts;
}
