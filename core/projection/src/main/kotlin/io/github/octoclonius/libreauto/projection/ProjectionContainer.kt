package io.github.octoclonius.libreauto.projection

import android.content.ComponentName
import android.content.Context
import io.github.octoclonius.libreauto.projection.calls.CallRepository
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.display.SystemUiLayoutProvider
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.notifications.NotificationRepository
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.settings.PhoneSettingsRepository
import io.github.octoclonius.libreauto.projection.tasks.OpenCarTasksRepository
import io.github.octoclonius.libreauto.projection.video.videoProfiler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class ProjectionContainer(
    private val context: Context,
    applicationScope: CoroutineScope,
    privilegedService: ComponentName,
    private val systemUiLayout: SystemUiLayoutProvider,
) {

    val privilegedServiceConnection =
        PrivilegedServiceConnection(context, privilegedService, applicationScope)
    val carSessionHolder = CarSessionHolder()
    val permissionsRepository = PermissionsRepository(context, carSessionHolder, applicationScope)
    val callRepository =
        CallRepository(
            context,
            privilegedServiceConnection,
            permissionsRepository,
            applicationScope,
        )
    val notificationRepository =
        NotificationRepository(
            context,
            privilegedServiceConnection,
            carSessionHolder,
            permissionsRepository,
            applicationScope,
        )
    val certificateRepository = CertificateRepository(context, applicationScope)
    val carLauncherRepository = CarLauncherRepository(context, applicationScope)
    val phoneSettingsRepository =
        PhoneSettingsRepository(context, privilegedServiceConnection, permissionsRepository)
    private val openCarTasksRepository = OpenCarTasksRepository(context, applicationScope)
    private val mediaResumption = MediaResumption(context, applicationScope)
    private val videoProfiler = videoProfiler(context)

    internal fun carConnection(): CarConnection =
        CarConnection(carSessionHolder, certificateRepository, carLauncherRepository) {
            link,
            control,
            version,
            car,
            launcher ->
            CarSession(
                context,
                link,
                control,
                version,
                car,
                callRepository,
                privilegedServiceConnection,
                permissionsRepository,
                launcher,
                openCarTasksRepository,
                mediaResumption,
                videoProfiler,
                systemUiLayout,
                Dispatchers.IO.limitedParallelism(1),
            )
        }

    interface Provider {
        val projectionContainer: ProjectionContainer
    }
}

val Context.projectionContainer: ProjectionContainer
    get() = (applicationContext as ProjectionContainer.Provider).projectionContainer
