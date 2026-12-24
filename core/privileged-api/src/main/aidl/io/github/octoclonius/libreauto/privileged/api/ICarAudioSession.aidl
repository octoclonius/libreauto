package io.github.octoclonius.libreauto.privileged.api;

import android.os.ParcelFileDescriptor;

interface ICarAudioSession {
    ParcelFileDescriptor[] getOutputPipes();

    @nullable ParcelFileDescriptor getInputPipe();

    void stop();
}
