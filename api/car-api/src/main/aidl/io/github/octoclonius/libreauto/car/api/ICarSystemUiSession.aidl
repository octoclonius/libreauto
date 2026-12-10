package io.github.octoclonius.libreauto.car.api;

import android.app.PendingIntent;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

interface ICarSystemUiSession {
    oneway void setTouchableRegions(in List<ScreenRect> regions) = 1;

    oneway void showHome() = 2;

    oneway void showAllApps() = 3;

    oneway void sendBack() = 4;

    oneway void showTask(int taskId) = 5;

    oneway void closeTask(int taskId) = 6;

    oneway void showActivity(in PendingIntent activity) = 7;
}
