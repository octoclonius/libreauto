package io.github.octoclonius.libreauto.projection.usb

import android.app.Activity
import android.os.Bundle
import android.util.Log

internal class UsbAccessoryActivity : Activity() {

    companion object {
        private const val TAG = "UsbAccessoryActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val accessory = intent?.accessory()
        if (accessory == null) {
            Log.w(TAG, "Launched without an accessory")
        } else {
            SessionService.start(this, accessory)
        }
        finish()
    }
}
