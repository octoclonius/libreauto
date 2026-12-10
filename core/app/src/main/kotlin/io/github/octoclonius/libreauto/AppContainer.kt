package io.github.octoclonius.libreauto

import android.content.ComponentName
import android.content.Context
import io.github.octoclonius.libreauto.privileged.PrivilegedService
import io.github.octoclonius.libreauto.projection.ProjectionContainer
import io.github.octoclonius.libreauto.systemui.CarContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val carContainer = CarContainer(context, applicationScope)
    val projectionContainer =
        ProjectionContainer(
            context,
            applicationScope,
            privilegedService = ComponentName(context, PrivilegedService::class.java),
            notificationListener = carContainer.notificationRepository.notificationListener,
            systemUiService = carContainer.systemUiService,
        )
}
