package io.github.octoclonius.libreauto.car.api;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarStatusBar {
    boolean isPhoneSignalShown;
    boolean isBatteryShown;
}
