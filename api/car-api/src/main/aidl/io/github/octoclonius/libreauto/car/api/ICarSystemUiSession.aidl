package io.github.octoclonius.libreauto.car.api;

import android.app.PendingIntent;
import android.os.UserHandle;
import io.github.octoclonius.libreauto.car.api.PhoneSetting;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

interface ICarSystemUiSession {
    oneway void setTouchableRegions(in List<ScreenRect> regions) = 1;

    oneway void showHome() = 2;

    oneway void showAllApps() = 3;

    oneway void sendBack() = 4;

    oneway void showTask(int taskId) = 5;

    oneway void closeTask(int taskId) = 6;

    oneway void showActivity(in PendingIntent activity) = 7;

    oneway void setPhoneSetting(PhoneSetting setting, boolean isOn) = 8;

    oneway void onNotificationClick(String key, int rank, int count) = 9;

    oneway void onNotificationClear(String packageName, in UserHandle user, String key, boolean isHeadsUp, int rank, int count) = 10;

    oneway void onNotificationDirectReplied(String key) = 11;

    oneway void showTaskOnCluster(int taskId) = 12;

    void focusCarDisplay() = 13;
}
