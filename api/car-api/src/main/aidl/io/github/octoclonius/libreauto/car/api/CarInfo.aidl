package io.github.octoclonius.libreauto.car.api;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarInfo {
    @nullable String name;
    @nullable String make;
    @nullable String model;
    @nullable String year;
    boolean isDriverOnRight;
}
