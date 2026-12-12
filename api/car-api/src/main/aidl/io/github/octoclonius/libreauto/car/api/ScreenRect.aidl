package io.github.octoclonius.libreauto.car.api;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable ScreenRect {
    int left;
    int top;
    int right;
    int bottom;
}
