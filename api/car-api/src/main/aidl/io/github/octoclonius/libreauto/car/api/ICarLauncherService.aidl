package io.github.octoclonius.libreauto.car.api;

interface ICarLauncherService {
    oneway void onCarDensityChanged(int densityDpi) = 1;
}
