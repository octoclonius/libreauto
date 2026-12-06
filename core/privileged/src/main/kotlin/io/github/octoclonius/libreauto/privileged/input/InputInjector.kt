package io.github.octoclonius.libreauto.privileged.input

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputEvent

internal class InputInjector(context: Context) {

    private val inputManager = context.getSystemService(InputManager::class.java)
    private val setDisplayId by lazy {
        InputEvent::class.java.getMethod("setDisplayId", Int::class.javaPrimitiveType)
    }
    private val injectInputEvent by lazy {
        InputManager::class
            .java
            .getMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType)
    }
    private val injectInputEventToTarget by lazy {
        InputManager::class
            .java
            .getMethod(
                "injectInputEvent",
                InputEvent::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
            )
    }
    private val asyncMode by lazy {
        InputManager::class.java.getField("INJECT_INPUT_EVENT_MODE_ASYNC").getInt(null)
    }

    fun inject(displayId: Int, event: InputEvent) {
        setDisplayId.invoke(event, displayId)
        injectInputEvent.invoke(inputManager, event, asyncMode)
    }

    fun injectToTarget(displayId: Int, event: InputEvent, targetUid: Int) {
        setDisplayId.invoke(event, displayId)
        injectInputEventToTarget.invoke(inputManager, event, asyncMode, targetUid)
    }
}
