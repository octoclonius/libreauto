package io.github.octoclonius.libreauto.car.api;

interface ICarLauncherSession {
    oneway void notifyAllAppsOpenChanged(boolean isOpen) = 1;

    oneway void showCarScreen() = 2;
}
