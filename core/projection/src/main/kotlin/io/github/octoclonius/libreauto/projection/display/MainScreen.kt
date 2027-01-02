package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoCompositor
import io.github.octoclonius.libreauto.teardown.closeAll

internal class MainScreen(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val privileged: PrivilegedServiceConnection,
) : CarScreen {

    companion object {
        private const val TAG = "MainScreen"
    }

    private var display: PrivilegedCarDisplay? = null

    override val requestsVideoFocus = true

    override val forcesTabletLayout = true

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets? =
        displays.systemUi.getProvidedInsets(geometry)

    override fun areas(layout: CarLayout): List<ScreenRect> = listOf(layout.apps, layout.systemUi)

    override fun onCarDensity(carDensity: Int) {
        displays.car.onCarDensity(carDensity)
    }

    override fun onVideoFocus(isProjected: Boolean) {
        displays.videoFocus.onVideoFocus(isProjected)
    }

    override fun attach(compositor: VideoCompositor, layout: CarLayout) {
        val (appsInput, systemUiInput) = compositor.inputs
        displays.systemUi.onCreated(systemUiInput, layout) {
            compositor.clearPicture(systemUiInput)
        }
        display = PrivilegedCarDisplay(appsInput, layout, privileged, displays.car, tasks)
    }

    override fun resize(layout: CarLayout) {
        displays.systemUi.onLayout(layout)
        display?.resize(layout)
    }

    override fun detach() {
        closeAll(TAG) {
            step("Releasing the car display") { display?.close() }
            step("Detaching the system UI surface") { displays.systemUi.onReleased() }
        }
        display = null
    }
}
