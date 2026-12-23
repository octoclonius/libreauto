package io.github.octoclonius.libreauto.privileged.api;

import android.app.PendingIntent;
import android.view.Surface;

interface ICarDisplaySession {
    int getDisplayId() = 1;

    void resize(int width, int height, int densityDpi) = 2;

    oneway void sendTouch(long eventTimeNanos, int action, int actionIndex, in int[] pointerIds, in int[] xs, in int[] ys) = 3;

    oneway void sendKey(int keyCode) = 4;

    oneway void showActivity(in PendingIntent activity) = 5;

    oneway void showTask(int taskId) = 6;

    oneway void closeTask(int taskId) = 7;

    void release() = 9;

    void moveTasksToPhone() = 10;

    void createClusterDisplay(in Surface surface, int width, int height, int densityDpi, in PendingIntent blankActivity) = 11;

    void resizeClusterDisplay(int width, int height, int densityDpi) = 12;

    void releaseClusterDisplay() = 13;

    oneway void showTaskOnCluster(int taskId) = 14;

    void focus() = 15;
}
