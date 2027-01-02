package io.github.octoclonius.libreauto.car.api;

import io.github.octoclonius.libreauto.car.api.CarInfo;
import io.github.octoclonius.libreauto.car.api.ICarLauncherSession;

interface ICarLauncherService {
    oneway void startSession(ICarLauncherSession session, in CarInfo car) = 1;

    oneway void onCarDensityChanged(int densityDpi) = 2;

    oneway void closeAllApps() = 3;

    oneway void onNativeUiAffordanceChanged(boolean hasNativeUiAffordance) = 4;
}
