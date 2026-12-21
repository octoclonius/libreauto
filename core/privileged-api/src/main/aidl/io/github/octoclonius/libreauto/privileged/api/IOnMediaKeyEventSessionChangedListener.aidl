package io.github.octoclonius.libreauto.privileged.api;

oneway interface IOnMediaKeyEventSessionChangedListener {
    void onMediaKeyEventSessionChanged(String packageName, in @nullable android.media.session.MediaSession.Token sessionToken);
}
