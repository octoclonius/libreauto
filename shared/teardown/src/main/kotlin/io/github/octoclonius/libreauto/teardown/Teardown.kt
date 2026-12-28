package io.github.octoclonius.libreauto.teardown

import android.util.Log

class Teardown(val onFailure: (action: String, cause: Throwable) -> Unit) {

    inline fun step(action: String, close: () -> Unit) {
        try {
            close()
        } catch (e: Throwable) {
            onFailure(action, e.containedFailure())
        }
    }
}

inline fun closeAll(tag: String, steps: Teardown.() -> Unit) {
    Teardown { action, cause -> Log.e(tag, "$action failed", cause) }.steps()
}
