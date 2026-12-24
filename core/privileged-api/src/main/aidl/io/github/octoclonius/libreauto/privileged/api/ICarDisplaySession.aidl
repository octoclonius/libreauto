package io.github.octoclonius.libreauto.privileged.api;

import android.app.PendingIntent;
import android.view.Surface;
import io.github.octoclonius.libreauto.privileged.api.TouchPointer;

interface ICarDisplaySession {
    int getDisplayId();

    void resize(int width, int height, int densityDpi);

    oneway void sendTouch(long eventTimeNanos, int action, int actionIndex, in TouchPointer[] pointers);

    oneway void sendKey(int keyCode);

    oneway void showActivity(in PendingIntent activity);

    oneway void showTask(int taskId);

    oneway void closeTask(int taskId);

    void release();

    void moveTasksToPhone();

    void createClusterDisplay(in Surface surface, int width, int height, int densityDpi, in PendingIntent blankActivity);

    void resizeClusterDisplay(int width, int height, int densityDpi);

    void releaseClusterDisplay();

    oneway void showTaskOnCluster(int taskId);

    void focus();
}
