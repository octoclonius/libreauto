package io.github.octoclonius.libreauto.projection

import android.content.ComponentName
import android.content.Context
import io.github.octoclonius.libreauto.projection.calls.CallAccess
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import io.github.octoclonius.libreauto.projection.tasks.SavedTasksRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class ProjectionContainer(
    private val context: Context,
    applicationScope: CoroutineScope,
    privilegedService: ComponentName,
) {

    val privilegedServiceConnection =
        PrivilegedServiceConnection(context, privilegedService, applicationScope)
    val permissionsRepository = PermissionsRepository(context, applicationScope)
    val certificateRepository = CertificateRepository(context, applicationScope)
    val carLauncherRepository = CarLauncherRepository(context, applicationScope)
    val carSystemUiRepository = CarSystemUiRepository(context, applicationScope)
    internal val phoneCalls = PhoneCalls(context, applicationScope)
    private val callAccess =
        CallAccess(context, privilegedServiceConnection, carSystemUiRepository, applicationScope)
    private val savedTasksRepository = SavedTasksRepository(context, applicationScope)
    private val mediaResumption = MediaResumption(context, applicationScope)

    val carConnection =
        CarConnection(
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
                savedTasksRepository,
                mediaResumption,
                Dispatchers.IO.limitedParallelism(1),
            )
        }

    fun start() {
        privilegedServiceConnection.start()
        callAccess.start()
    }

    interface Provider {
        val projectionContainer: ProjectionContainer
    }
}

val Context.projectionContainer: ProjectionContainer
    get() = (applicationContext as ProjectionContainer.Provider).projectionContainer
