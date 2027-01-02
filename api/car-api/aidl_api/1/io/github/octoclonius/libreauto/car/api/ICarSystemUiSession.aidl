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
interface ICarSystemUiSession {
  oneway void showHome() = 1;
  oneway void openAllApps() = 2;
  oneway void closeAllApps() = 3;
  oneway void sendBack() = 4;
  oneway void showActivity(in android.app.PendingIntent activity) = 5;
  oneway void showTask(int taskId) = 6;
  oneway void stackTask(int taskId) = 7;
  oneway void stackTaskOnCluster(int taskId) = 8;
  oneway void moveTaskToBack(int taskId) = 9;
  oneway void closeTask(int taskId) = 10;
  oneway void focusCarDisplay(int requestId) = 11;
  oneway void setTouchableRegions(in List<io.github.octoclonius.libreauto.car.api.ScreenRect> regions) = 12;
  oneway void setPhoneSetting(io.github.octoclonius.libreauto.car.api.PhoneSetting setting, boolean isOn) = 13;
  oneway void onNotificationClick(String key) = 14;
  oneway void onNotificationClear(String packageName, in android.os.UserHandle user, String key) = 15;
  oneway void setAppsLayout(int requestId, in io.github.octoclonius.libreauto.car.api.ScreenInsets providedInsets, int densityDpi) = 16;
  oneway void showCarScreen() = 17;
}
