package io.github.octoclonius.libreauto

import android.content.ComponentName
import android.content.Context
import io.github.octoclonius.libreauto.car.CarContainer
import io.github.octoclonius.libreauto.privileged.PrivilegedService
import io.github.octoclonius.libreauto.projection.ProjectionContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val projectionContainer: ProjectionContainer =
        ProjectionContainer(
            context,
            applicationScope,
            privilegedService = ComponentName(context, PrivilegedService::class.java),
            systemUiService = { carContainer.systemUiService },
        )
    val carContainer: CarContainer =
        CarContainer(
            context,
            applicationScope,
            projectionContainer.phoneSettingsRepository,
            projectionContainer.notificationRepository,
            projectionContainer.callRepository,
        )
}
