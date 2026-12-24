package io.github.octoclonius.libreauto.projection.display

import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoCompositor

internal class MainScreen(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val privileged: PrivilegedServiceConnection,
    private val systemUiInsets: (CarGeometry) -> ScreenInsets?,
) : CarScreen {

    companion object {
        private const val TAG = "MainScreen"
    }

    private var systemUiSurface: Surface? = null
    private var display: PrivilegedCarDisplay? = null

    override val requestsVideoFocus = true

    override val forcesTabletLayout = true

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets? = systemUiInsets(geometry)

    override fun areas(layout: CarLayout): List<ScreenRect> = listOf(layout.apps, layout.systemUi)

    override fun onCarDensity(carDensity: Int?) {
        displays.car.onCarDensity(carDensity)
    }

    override fun attach(compositor: VideoCompositor, layout: CarLayout) {
        val (appsInput, systemUiInput) = compositor.inputs
        systemUiSurface = systemUiInput
        displays.systemUi.onCreated(systemUiInput, layout) {
            compositor.clearPicture(systemUiInput)
        }
        display =
            PrivilegedCarDisplay(appsInput, layout, privileged, displays.car, tasks).also {
                it.start()
            }
    }

    override fun resize(layout: CarLayout) {
        systemUiSurface?.let { displays.systemUi.onLayout(it, layout) }
        display?.resize(layout)
    }

    override fun detach() {
        closeAll(TAG) {
            step("Releasing the car display") { display?.close() }
            step("Detaching the system UI surface") {
                systemUiSurface?.let(displays.systemUi::onReleased)
            }
        }
        display = null
        systemUiSurface = null
    }
}
