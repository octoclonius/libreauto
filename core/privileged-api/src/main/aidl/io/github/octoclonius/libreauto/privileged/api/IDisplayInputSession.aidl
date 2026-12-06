package io.github.octoclonius.libreauto.privileged.api;

interface IDisplayInputSession {
    oneway void sendTouch(long eventTimeNanos, int action, int actionIndex, in int[] pointerIds, in int[] xs, in int[] ys) = 1;

    void release() = 2;
}
