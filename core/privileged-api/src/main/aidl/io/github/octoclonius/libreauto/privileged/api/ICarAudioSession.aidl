package io.github.octoclonius.libreauto.privileged.api;

import android.os.ParcelFileDescriptor;

interface ICarAudioSession {
    ParcelFileDescriptor[] takeOutputPipes();

    @nullable ParcelFileDescriptor takeInputPipe();

    void stop();
}
