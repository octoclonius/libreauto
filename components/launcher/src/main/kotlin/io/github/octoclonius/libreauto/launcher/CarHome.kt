package io.github.octoclonius.libreauto.launcher

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.stopScroll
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
import io.github.octoclonius.libreauto.launcher.apps.AllApps
import io.github.octoclonius.libreauto.launcher.apps.PhoneApp
import io.github.octoclonius.libreauto.launcher.apps.withoutExit
import io.github.octoclonius.libreauto.launcher.home.HomeDrag
import io.github.octoclonius.libreauto.launcher.home.HomeDragGhost
import io.github.octoclonius.libreauto.launcher.home.HomeScreen
import io.github.octoclonius.libreauto.launcher.home.dropIndex
import io.github.octoclonius.libreauto.launcher.home.homeDrag
import io.github.octoclonius.libreauto.launcher.home.homeTiles
import kotlinx.coroutines.Dispatchers

@Composable
internal fun CarHome(
    container: LauncherContainer,
    onAppClick: (PhoneApp) -> Unit,
) {
    val home = container.homeState
    val homeApps = container.homeAppsRepository
    val loadedApps by container.phoneAppsRepository.sections.collectAsStateWithLifecycle()
    val apps = loadedApps.orEmpty()
    val isAllAppsOpen by home.isAllAppsOpen.collectAsState(Dispatchers.Main.immediate)
    val homeComponents by homeApps.components.collectAsState(Dispatchers.Main.immediate)
    val carDensity by container.carRepository.density.collectAsStateWithLifecycle()
    val hasNativeUiAffordance by
        container.carRepository.hasNativeUiAffordance.collectAsStateWithLifecycle()
    ProvideCarDensity(carDensity) {
        CarTheme {
            val allAppsGrid = rememberLazyGridState()
            LaunchedEffect(isAllAppsOpen) {
                if (!isAllAppsOpen) {
                    allAppsGrid.stopScroll(MutatePriority.PreventUserInput)
                    allAppsGrid.scrollToItem(0)
                }
            }
            val drag = remember { HomeDrag() }
            val tiles = remember(apps, homeComponents) { homeTiles(apps, homeComponents) }
            val currentTiles by rememberUpdatedState(tiles)
            val listed =
                remember(apps, hasNativeUiAffordance) {
                    if (hasNativeUiAffordance) withoutExit(apps) else apps
                }
            Box(
                Modifier.fillMaxSize()
                    .homeDrag(
                        drag,
                        onDrop = { app, from, cell ->
                            home.closeAllApps()
                            homeApps.drop(
                                app.component,
                                from,
                                cell?.let { dropIndex(currentTiles.map { it.index }, from, it) },
                            )
                        },
                    )
            ) {
                HomeScreen(
                    tiles,
                    drag,
                    home.firstPageRequests,
                    onAppClick = onAppClick,
                    modifier = Modifier.fillMaxSize(),
                )
                RetainedVisibility(isAllAppsOpen, Modifier.fillMaxSize()) {
                    AllApps(
                        listed,
                        onAppClick = onAppClick,
                        onAppLongClick = { drag.lift(it, null) },
                        modifier = Modifier.fillMaxSize().alpha(if (drag.isDragging) 0f else 1f),
                        state = allAppsGrid,
                    )
                }
                HomeDragGhost(drag)
            }
        }
    }
}
