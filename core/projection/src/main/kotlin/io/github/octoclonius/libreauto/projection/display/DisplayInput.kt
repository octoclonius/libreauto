package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.privileged.api.IDisplayInputSession
import io.github.octoclonius.libreauto.projection.privileged.call

class DisplayInput internal constructor() {
    val outsideTouches = TouchCapture()

    @Volatile private var session: IDisplayInputSession? = null

    internal fun <T> call(action: String, block: (IDisplayInputSession) -> T): T? =
        session?.call(action, block)

    internal fun onSessionCreated(session: IDisplayInputSession) {
        this.session = session
    }

    internal fun onSessionReleased(): IDisplayInputSession? {
        val released = session
        session = null
        return released
    }
}
