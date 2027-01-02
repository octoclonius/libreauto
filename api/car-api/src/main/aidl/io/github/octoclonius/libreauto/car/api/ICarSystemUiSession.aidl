package io.github.octoclonius.libreauto.car.api;

import android.app.PendingIntent;
import android.os.UserHandle;
import io.github.octoclonius.libreauto.car.api.PhoneSetting;
import io.github.octoclonius.libreauto.car.api.ScreenInsets;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

interface ICarSystemUiSession {
    oneway void showHome() = 1;

    oneway void openAllApps() = 2;

    oneway void closeAllApps() = 3;

    oneway void sendBack() = 4;

    oneway void showActivity(in PendingIntent activity) = 5;

    oneway void showTask(int taskId) = 6;

    oneway void stackTask(int taskId) = 7;

    oneway void stackTaskOnCluster(int taskId) = 8;

    oneway void moveTaskToBack(int taskId) = 9;

    oneway void closeTask(int taskId) = 10;

    oneway void focusCarDisplay(int requestId) = 11;

    oneway void setTouchableRegions(in List<ScreenRect> regions) = 12;

    oneway void setPhoneSetting(PhoneSetting setting, boolean isOn) = 13;

    oneway void onNotificationClick(String key) = 14;

    oneway void onNotificationClear(String packageName, in UserHandle user, String key) = 15;

    oneway void setAppsLayout(int requestId, in ScreenInsets providedInsets, int densityDpi) = 16;

    oneway void showCarScreen() = 17;
}
