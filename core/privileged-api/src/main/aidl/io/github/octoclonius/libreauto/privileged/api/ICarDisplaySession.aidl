package io.github.octoclonius.libreauto.privileged.api;

import android.app.PendingIntent;
import android.view.Surface;
import io.github.octoclonius.libreauto.privileged.api.DisplaySize;
import io.github.octoclonius.libreauto.privileged.api.Touch;

interface ICarDisplaySession {
    void resize(in DisplaySize size);

    void createClusterDisplay(in Surface surface, in DisplaySize size, in PendingIntent blankActivity);

    void resizeClusterDisplay(in DisplaySize size);

    void releaseClusterDisplay();

    oneway void sendTouch(long eventTimeNanos, in Touch touch);

    oneway void sendKey(int keyCode);

    oneway void showActivity(in PendingIntent activity);

    void focus();

    oneway void showTask(int taskId);

    oneway void showTaskOnCluster(int taskId);

    oneway void closeTask(int taskId);

    void moveTasksToPhone();

    void release();
}
