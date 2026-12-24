package io.github.octoclonius.libreauto.privileged.api;

import android.content.ComponentName;
import android.os.UserHandle;
import android.view.Surface;
import io.github.octoclonius.libreauto.privileged.api.AudioInput;
import io.github.octoclonius.libreauto.privileged.api.AudioOutput;
import io.github.octoclonius.libreauto.privileged.api.DisplaySize;
import io.github.octoclonius.libreauto.privileged.api.DisplayTask;
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener;
import io.github.octoclonius.libreauto.privileged.api.ICarAudioSession;
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession;
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener;
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener;
import io.github.octoclonius.libreauto.privileged.api.IPhoneBluetoothService;

interface IPrivilegedService {
    void destroy() = 16777114;

    int getUid() = 1;

    ICarDisplaySession createDisplay(in Surface surface, in DisplaySize size, in ComponentName home, String systemUiPackage, in DisplayTask[] savedTasks, int frontTaskId, IDisplayTaskListener listener) = 2;

    oneway void exitAccessoryMode() = 3;

    ICarAudioSession startAudio(in AudioOutput[] outputs, in @nullable AudioInput input, IAudioActivityListener listener) = 4;

    oneway void setPhoneSetting(String requester, int setting, boolean isOn) = 5;

    boolean allowCallAccess(String packageName) = 6;

    void resetCallAccess(String packageName) = 7;

    oneway void onNotificationClick(String requester, String key, int rank, int count) = 8;

    oneway void onNotificationClear(String requester, String packageName, in UserHandle user, String key, boolean isHeadsUp, int rank, int count) = 9;

    oneway void onNotificationDirectReplied(String requester, String key) = 10;

    IPhoneBluetoothService getBluetoothService() = 11;

    void addOnMediaKeyEventSessionChangedListener(IOnMediaKeyEventSessionChangedListener listener) = 12;

    void removeOnMediaKeyEventSessionChangedListener(IOnMediaKeyEventSessionChangedListener listener) = 13;

    String getMediaKeyEventSessionPackageName() = 14;
}
