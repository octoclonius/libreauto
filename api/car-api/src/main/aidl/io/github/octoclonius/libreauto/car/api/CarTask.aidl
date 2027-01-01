package io.github.octoclonius.libreauto.car.api;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarTask {
    int taskId;
    String packageName;
    int uid;
    boolean isOnCluster;
    boolean isInFront;
}
