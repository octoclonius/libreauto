///////////////////////////////////////////////////////////////////////////////
// THIS FILE IS IMMUTABLE. DO NOT EDIT IN ANY CASE.                          //
///////////////////////////////////////////////////////////////////////////////

// This file is a snapshot of an AIDL file. Do not edit it manually. There are
// two cases:
// 1). this is a frozen version file - do not edit this in any case.
// 2). this is a 'current' file. If you make a backwards compatible change to
//     the interface (from the latest frozen version), the build system will
//     prompt you to update this file with `m <name>-update-api`.
//
// You must not make a backward incompatible change to any AIDL file built
// with the aidl_interface module type with versions property set. The module
// type is used to build AIDL files in a way that they can be used across
// independently updatable components of the system. If a device is shipped
// with such a backward incompatible change, it has a high risk of breaking
// later when a module using the interface is updated, e.g., Mainline modules.

package io.github.octoclonius.libreauto.car.api;
interface ICarSystemUiService {
  oneway void startSession(io.github.octoclonius.libreauto.car.api.ICarSystemUiSession session, in io.github.octoclonius.libreauto.car.api.CarInfo car) = 1;
  oneway void endSession() = 2;
  oneway void requestAppsLayout(int requestId, in io.github.octoclonius.libreauto.car.api.CarGeometry geometry) = 3;
  oneway void onLayoutChanged(in io.github.octoclonius.libreauto.car.api.CarGeometry geometry, in io.github.octoclonius.libreauto.car.api.ScreenRect apps) = 4;
  oneway void attachSurface(in android.view.Surface surface, int width, int height, in io.github.octoclonius.libreauto.car.api.CarGeometry geometry, in io.github.octoclonius.libreauto.car.api.ScreenRect apps) = 5;
  oneway void detachSurface() = 6;
  oneway void onTouchEvent(in android.view.MotionEvent event) = 7;
  oneway void onBack() = 8;
  oneway void onTasksChanged(in List<io.github.octoclonius.libreauto.car.api.CarTask> tasks, boolean isAppInFront) = 9;
  oneway void onAllAppsOpenChanged(boolean isOpen) = 10;
  oneway void onProjectionChanged(boolean isProjected) = 11;
  oneway void onClusterProjectionChanged(boolean isProjected) = 12;
  oneway void onCarDisplayFocused(int requestId) = 13;
  oneway void closeSystemDialogs() = 14;
  oneway void showInCallScreen() = 15;
}
