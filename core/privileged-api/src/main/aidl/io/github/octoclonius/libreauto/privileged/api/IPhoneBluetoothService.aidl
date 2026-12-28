package io.github.octoclonius.libreauto.privileged.api;

import io.github.octoclonius.libreauto.privileged.api.IHandsFreeProfileListener;

interface IPhoneBluetoothService {
    boolean turnOn();

    @nullable String getAddress();

    boolean pair(String address);

    boolean cancelPairing(String address);

    boolean removePairing(String address);

    boolean setPin(String address, String pin);

    boolean confirmPairing(String address, boolean isConfirmed);

    boolean allowHandsFree(String address);

    boolean connectHandsFree(String address);

    void openHandsFreeProfile(IHandsFreeProfileListener listener);

    void closeHandsFreeProfile(IHandsFreeProfileListener listener);
}
