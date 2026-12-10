package io.github.octoclonius.libreauto.projection

import android.content.ComponentName
import android.content.Context
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiCallAccess
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import io.github.octoclonius.libreauto.projection.tasks.OpenCarTasksRepository
import io.github.octoclonius.libreauto.projection.video.videoProfiler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class ProjectionContainer(
    private val context: Context,
    applicationScope: CoroutineScope,
    privilegedService: ComponentName,
) {

    val privilegedServiceConnection =
        PrivilegedServiceConnection(context, privilegedService, applicationScope)
    val carSessionHolder = CarSessionHolder()
    val permissionsRepository = PermissionsRepository(context, carSessionHolder, applicationScope)
    val phoneCalls = PhoneCalls(context.packageName, privilegedServiceConnection, applicationScope)
    val certificateRepository = CertificateRepository(context, applicationScope)
    val carLauncherRepository = CarLauncherRepository(context, applicationScope)
    val carSystemUiRepository = CarSystemUiRepository(context, applicationScope)
    val carSystemUiCallAccess =
        CarSystemUiCallAccess(
            context,
            privilegedServiceConnection,
            carSystemUiRepository,
            carSessionHolder,
            applicationScope,
        )
    private val openCarTasksRepository = OpenCarTasksRepository(context, applicationScope)
    private val mediaResumption = MediaResumption(context, applicationScope)
    private val videoProfiler = videoProfiler(context)

    internal fun carConnection(): CarConnection =
        CarConnection(
            carSessionHolder,
            certificateRepository,
            carLauncherRepository,
            carSystemUiRepository,
        ) { link, control, version, car, components ->
            CarSession(
                context,
                link,
                control,
                version,
                car,
                phoneCalls,
                privilegedServiceConnection,
                permissionsRepository,
                components,
                openCarTasksRepository,
                mediaResumption,
                videoProfiler,
                Dispatchers.IO.limitedParallelism(1),
            )
        }

    interface Provider {
        val projectionContainer: ProjectionContainer
    }
}

val Context.projectionContainer: ProjectionContainer
    get() = (applicationContext as ProjectionContainer.Provider).projectionContainer
