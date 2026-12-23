package io.github.octoclonius.libreauto.car.api;

import android.view.MotionEvent;
import android.view.Surface;
import io.github.octoclonius.libreauto.car.api.CarGeometry;
import io.github.octoclonius.libreauto.car.api.CarStatusBar;
import io.github.octoclonius.libreauto.car.api.CarTask;
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession;
import io.github.octoclonius.libreauto.car.api.ScreenInsets;
import io.github.octoclonius.libreauto.car.api.ScreenRect;

interface ICarSystemUiService {
    const String SYSTEM_DIALOG_REASON_HOME_KEY = "homekey";

    int getApiVersion() = 1;

    oneway void startSession(int coreApiVersion, ICarSystemUiSession session, in CarStatusBar statusBar) = 2;

    ScreenInsets getProvidedInsets(in CarGeometry geometry) = 3;

    oneway void onLayoutChanged(in CarGeometry geometry, in ScreenRect apps) = 4;

    oneway void attachSurface(in Surface surface, int width, int height, int densityDpi) = 5;

    oneway void detachSurface() = 6;

    oneway void onTasksChanged(in List<CarTask> tasks, int frontTaskId) = 7;

    oneway void onKey(int keyCode) = 8;

    oneway void onTouchEvent(in MotionEvent event) = 9;

    oneway void endSession() = 10;

    oneway void closeSystemDialogs(@nullable String reason) = 11;

    oneway void showInCallScreen() = 12;

    oneway void onClusterVideoFocusChanged(boolean isProjected) = 13;
}
