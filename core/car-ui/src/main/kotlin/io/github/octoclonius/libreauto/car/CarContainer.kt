package io.github.octoclonius.libreauto.car

import android.content.Context
import io.github.octoclonius.libreauto.car.rail.RailOrderRepository
import io.github.octoclonius.libreauto.projection.calls.CallRepository
import io.github.octoclonius.libreauto.projection.notifications.NotificationRepository
import io.github.octoclonius.libreauto.projection.settings.PhoneSettingsRepository
import kotlinx.coroutines.CoroutineScope

class CarContainer(
    context: Context,
    applicationScope: CoroutineScope,
    phoneSettingsRepository: PhoneSettingsRepository,
    notificationRepository: NotificationRepository,
    callRepository: CallRepository,
) {

    val railOrderRepository = RailOrderRepository(context, applicationScope)
    val systemUiService =
        CarSystemUiService(
            context,
            phoneSettingsRepository,
            railOrderRepository,
            notificationRepository,
            callRepository,
        )

    interface Provider {
        val carContainer: CarContainer
    }
}

val Context.carContainer: CarContainer
    get() = (applicationContext as CarContainer.Provider).carContainer
