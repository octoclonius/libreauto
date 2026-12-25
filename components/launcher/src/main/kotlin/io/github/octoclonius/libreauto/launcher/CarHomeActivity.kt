package io.github.octoclonius.libreauto.launcher

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import io.github.octoclonius.libreauto.launcher.apps.PhoneApp
import io.github.octoclonius.libreauto.launcher.home.HomeIntentAction
import io.github.octoclonius.libreauto.launcher.home.HomeState
import io.github.octoclonius.libreauto.launcher.home.homeIntentAction

internal class CarHomeActivity : ComponentActivity() {

    companion object {
        private const val TAG = "CarHomeActivity"
    }

    private val home: HomeState
        get() = launcherContainer.homeState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) onHomeIntent(intent)
        onBackPressedDispatcher.addCallback(this) { home.closeAllApps() }
        setContent { CarHome(launcherContainer, onAppClick = ::launch) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        onHomeIntent(intent)
    }

    override fun onStop() {
        home.closeAllApps()
        super.onStop()
    }

    private fun onHomeIntent(intent: Intent) {
        when (homeIntentAction(intent.action)) {
            HomeIntentAction.ShowHome -> {
                home.closeAllApps()
                home.showFirstPage()
            }
            HomeIntentAction.ToggleAllApps -> home.toggleAllApps()
        }
    }

    private fun launch(app: PhoneApp) {
        val intent =
            Intent.makeMainActivity(app.component)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(display.displayId)
        try {
            startActivity(intent, options.toBundle())
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "${app.component} is no longer installed or enabled", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "Android refused to launch ${app.component}", e)
        }
    }
}
