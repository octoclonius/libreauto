package io.github.octoclonius.libreauto.launcher

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme
import io.github.octoclonius.libreauto.car.designsystem.theme.ProvideCarDensity
import io.github.octoclonius.libreauto.launcher.apps.AllApps
import io.github.octoclonius.libreauto.launcher.apps.PhoneApp
import io.github.octoclonius.libreauto.launcher.home.HomeAppsRepository
import io.github.octoclonius.libreauto.launcher.home.HomeDrag
import io.github.octoclonius.libreauto.launcher.home.HomeDragGhost
import io.github.octoclonius.libreauto.launcher.home.HomeIntentAction
import io.github.octoclonius.libreauto.launcher.home.HomeScreen
import io.github.octoclonius.libreauto.launcher.home.HomeState
import io.github.octoclonius.libreauto.launcher.home.HomeTile
import io.github.octoclonius.libreauto.launcher.home.dropIndex
import io.github.octoclonius.libreauto.launcher.home.homeDrag
import io.github.octoclonius.libreauto.launcher.home.homeIntentAction
import io.github.octoclonius.libreauto.launcher.home.homeTiles
import io.github.octoclonius.libreauto.launcher.touch.TouchIndicator
import io.github.octoclonius.libreauto.launcher.touch.TouchIndicatorState
import kotlinx.coroutines.Dispatchers

class CarHomeActivity : ComponentActivity() {

    companion object {
        private const val TAG = "CarHomeActivity"
    }

    private var touchIndicator: TouchIndicatorState? = null

    private val homeApps: HomeAppsRepository
        get() = launcherContainer.homeAppsRepository

    private val home: HomeState
        get() = launcherContainer.homeState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) onHomeIntent(intent)
        onBackPressedDispatcher.addCallback(this) { home.closeAllApps() }
        val indicator =
            if (resources.getBoolean(R.bool.is_touch_indicator_enabled)) TouchIndicatorState()
            else null
        touchIndicator = indicator
        setContent { CarHome(indicator) }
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
            HomeIntentAction.SHOW_HOME -> {
                home.closeAllApps()
                home.showFirstPage()
            }
            HomeIntentAction.TOGGLE_ALL_APPS -> home.toggleAllApps()
        }
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        touchIndicator?.onTouch(event)
        return super.dispatchTouchEvent(event)
    }

    @Composable
    private fun CarHome(indicator: TouchIndicatorState?) {
        val loadedApps by
            launcherContainer.phoneAppsRepository.sections.collectAsStateWithLifecycle()
        val apps = loadedApps.orEmpty()
        val isAllAppsOpen by home.isAllAppsOpen.collectAsState(Dispatchers.Main.immediate)
        val homeComponents by homeApps.components.collectAsState(Dispatchers.Main.immediate)
        val carDensity by
            launcherContainer.carDensityRepository.carDensity.collectAsStateWithLifecycle()
        ProvideCarDensity(carDensity) {
            CarTheme {
                val allAppsGrid = rememberLazyGridState()
                LaunchedEffect(isAllAppsOpen) {
                    if (!isAllAppsOpen) allAppsGrid.scrollToItem(0)
                }
                val drag = remember { HomeDrag() }
                val tiles = remember(apps, homeComponents) { homeTiles(apps, homeComponents) }
                val currentTiles by rememberUpdatedState(tiles)
                Box(
                    Modifier.fillMaxSize()
                        .homeDrag(
                            drag,
                            onDrop = { app, from, cell -> drop(app, from, cell, currentTiles) },
                        )
                ) {
                    HomeScreen(
                        tiles,
                        drag,
                        home.firstPageRequests,
                        onAppClick = ::launch,
                        modifier = Modifier.fillMaxSize(),
                    )
                    RetainedVisibility(isAllAppsOpen, Modifier.fillMaxSize()) {
                        AllApps(
                            apps,
                            onAppClick = ::launch,
                            onAppLongClick = { drag.lift(it, null) },
                            modifier =
                                Modifier.fillMaxSize().alpha(if (drag.isDragging) 0f else 1f),
                            state = allAppsGrid,
                        )
                    }
                    HomeDragGhost(drag)
                }
                indicator?.let { TouchIndicator(it) }
            }
        }
    }

    private fun drop(
        app: PhoneApp,
        from: Int?,
        cell: Int?,
        tiles: List<HomeTile>,
    ) {
        home.closeAllApps()
        homeApps.drop(
            app.component,
            from,
            cell?.let { dropIndex(tiles.map { it.index }, from, it) },
        )
    }

    private fun launch(app: PhoneApp) {
        val intent =
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(display.displayId)
        try {
            startActivity(intent, options.toBundle())
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "${app.component} is no longer installed", e)
        } catch (e: SecurityException) {
            Log.w(TAG, "${app.component} refused to launch", e)
        }
    }
}
