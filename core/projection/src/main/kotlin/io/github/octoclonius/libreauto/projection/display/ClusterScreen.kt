package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoCompositor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class ClusterScreen(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val scope: CoroutineScope,
    private val blankActivity: PendingIntent,
) : CarScreen {

    private var display: PrivilegedClusterDisplay? = null
    private var showJob: Job? = null

    override val requestsVideoFocus = false

    override val forcesTabletLayout = false

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets = NO_INSETS

    override fun areas(layout: CarLayout): List<ScreenRect> = listOf(layout.apps)

    override fun onVideoFocus(isProjected: Boolean) {
        displays.clusterVideoFocus.onVideoFocus(isProjected)
    }

    override fun attach(compositor: VideoCompositor, layout: CarLayout) {
        val input = compositor.inputs.single()
        showJob = scope.launch {
            tasks.state
                .map { state -> state.tasks.any { it.isOnCluster } }
                .distinctUntilChanged()
                .collect { compositor.setShown(input, it) }
        }
        display =
            PrivilegedClusterDisplay(input, layout, displays.car, blankActivity).also { it.start() }
    }

    override fun resize(layout: CarLayout) {
        display?.resize(layout)
    }

    override fun detach() {
        showJob?.cancel()
        showJob = null
        display?.close()
        display = null
    }
}
