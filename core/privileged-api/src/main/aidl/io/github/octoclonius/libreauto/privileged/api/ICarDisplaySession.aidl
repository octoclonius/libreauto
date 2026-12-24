package io.github.octoclonius.libreauto.privileged.api;

import android.app.PendingIntent;
import android.view.Surface;
import io.github.octoclonius.libreauto.privileged.api.DisplaySize;
import io.github.octoclonius.libreauto.privileged.api.TouchPointer;

interface ICarDisplaySession {
    void resize(in DisplaySize size);

    oneway void sendTouch(long eventTimeNanos, int action, int actionIndex, in TouchPointer[] pointers);

    oneway void sendKey(int keyCode);

    oneway void showActivity(in PendingIntent activity);

    oneway void showTask(int taskId);

    oneway void closeTask(int taskId);

    void release();

    void moveTasksToPhone();

    void createClusterDisplay(in Surface surface, in DisplaySize size, in PendingIntent blankActivity);

    void resizeClusterDisplay(in DisplaySize size);

    void releaseClusterDisplay();

    oneway void showTaskOnCluster(int taskId);

    void focus();
}
