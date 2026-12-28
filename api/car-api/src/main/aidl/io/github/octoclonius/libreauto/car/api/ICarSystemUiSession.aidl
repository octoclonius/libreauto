package io.github.octoclonius.libreauto.car.api;

import android.app.PendingIntent;
import android.os.UserHandle;
import io.github.octoclonius.libreauto.car.api.PhoneSetting;
import io.github.octoclonius.libreauto.car.api.ScreenInsets;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

interface ICarSystemUiSession {
    oneway void showHome() = 1;

    oneway void toggleAllApps() = 2;

    oneway void sendBack() = 3;

    oneway void showActivity(in PendingIntent activity) = 4;

    oneway void showTask(int taskId) = 5;

    oneway void showTaskOnCluster(int taskId) = 6;

    oneway void closeTask(int taskId) = 7;

    void focusCarDisplay() = 8;

    oneway void setTouchableRegions(in List<ScreenRect> regions) = 9;

    oneway void setPhoneSetting(PhoneSetting setting, boolean isOn) = 10;

    oneway void onNotificationClick(String key) = 11;

    oneway void onNotificationClear(String packageName, in UserHandle user, String key, boolean isHeadsUp) = 12;

    oneway void onNotificationDirectReplied(String key) = 13;

    oneway void setProvidedInsets(int requestId, in ScreenInsets insets) = 14;
}
