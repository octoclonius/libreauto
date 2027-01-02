package io.github.octoclonius.libreauto.launcher

import android.app.Activity
import android.os.Bundle

internal class ExitActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        launcherContainer.homeState.exit()
        finish()
    }
}
