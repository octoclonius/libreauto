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
    oneway void startSession(ICarSystemUiSession session, in CarStatusBar statusBar) = 1;

    oneway void endSession() = 2;

    ScreenInsets getProvidedInsets(in CarGeometry geometry) = 3;

    oneway void onLayoutChanged(in CarGeometry geometry, in ScreenRect apps) = 4;

    oneway void attachSurface(in Surface surface, int width, int height, in CarGeometry geometry, in ScreenRect apps) = 5;

    oneway void detachSurface() = 6;

    oneway void onTouchEvent(in MotionEvent event) = 7;

    oneway void onBack() = 8;

    oneway void onTasksChanged(in List<CarTask> tasks, boolean isAppInFront) = 9;

    oneway void onClusterProjectionChanged(boolean isProjected) = 10;

    oneway void closeSystemDialogs() = 11;

    oneway void showInCallScreen() = 12;
}
