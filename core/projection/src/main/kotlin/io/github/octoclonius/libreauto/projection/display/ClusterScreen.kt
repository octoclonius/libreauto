package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoCompositor
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ClusterScreen(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val blankActivity: PendingIntent,
) : CarScreen {

    private var display: PrivilegedClusterDisplay? = null

    override val requestsVideoFocus = false

    override val forcesTabletLayout = false

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets = NO_INSETS

    override fun areas(layout: CarLayout): List<ScreenRect> = listOf(layout.apps)

    override fun onVideoFocus(isProjected: Boolean) {
        displays.clusterVideoFocus.onVideoFocus(isProjected)
    }

    override fun attach(compositor: VideoCompositor, layout: CarLayout) {
        val input = compositor.inputs.single()
        display =
            PrivilegedClusterDisplay(input, layout, displays.car, blankActivity) {
                tasks.state
                    .map { state -> state.tasks.any { it.isOnCluster } }
                    .distinctUntilChanged()
                    .collect { compositor.setShown(input, it) }
            }
    }

    override fun resize(layout: CarLayout) {
        display?.resize(layout)
    }

    override fun detach() {
        display?.close()
        display = null
    }
}
