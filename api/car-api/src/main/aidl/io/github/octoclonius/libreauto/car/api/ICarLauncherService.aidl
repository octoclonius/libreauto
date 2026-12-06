package io.github.octoclonius.libreauto.car.api;

interface ICarLauncherService {
    int getApiVersion() = 1;

    oneway void startSession(int coreApiVersion) = 2;

    oneway void onCarDensityChanged(int densityDpi) = 3;

    oneway void endSession() = 4;
}
