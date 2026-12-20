package io.github.octoclonius.libreauto.projection.input

import android.content.Context
import android.media.AudioManager
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import io.github.octoclonius.libreauto.projection.media.pressMediaKey
import io.github.octoclonius.libreauto.projection.systemui.CarSystemUiConnection
import io.github.octoclonius.libreauto.protocol.input.CarButton

internal class CarButtons(
    context: Context,
    private val calls: PhoneCalls,
    private val carDisplay: CarDisplay,
    private val systemUi: CarSystemUiConnection,
) {

    private companion object {
        const val TAG = "CarButtons"

        val MEDIA_KEYS =
            mapOf(
                CarButton.PLAY_PAUSE to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                CarButton.NEXT to KeyEvent.KEYCODE_MEDIA_NEXT,
                CarButton.PREVIOUS to KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                CarButton.PLAY to KeyEvent.KEYCODE_MEDIA_PLAY,
                CarButton.PAUSE to KeyEvent.KEYCODE_MEDIA_PAUSE,
            )
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)

    fun onRelease(code: Int) {
        val mediaKey = MEDIA_KEYS[code]
        if (mediaKey != null) {
            audioManager.pressMediaKey(mediaKey)
        } else if (code == CarButton.HOME) {
            systemUi.closeSystemDialogs(ICarSystemUiService.SYSTEM_DIALOG_REASON_HOME_KEY)
            carDisplay.showHome()
        } else if (code == CarButton.BACK) {
            systemUi.onKey(KeyEvent.KEYCODE_BACK)
        } else if (code == CarButton.CALL) {
            Log.i(TAG, "The car's call button answers the ringing call, if any")
            calls.acceptRingingCall()
        } else if (code == CarButton.END_CALL) {
            Log.i(TAG, "The car's end call button rejects or ends a call, if any")
            calls.endCall()
        }
    }
}
