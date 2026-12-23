package io.github.octoclonius.libreauto.car.api;

@JavaDerive(equals=true, toString=true)
@JavaOnlyImmutable
parcelable CarTask {
    const int NO_TASK = -1;

    int taskId;
    String packageName;
    boolean isOnCluster;
}
