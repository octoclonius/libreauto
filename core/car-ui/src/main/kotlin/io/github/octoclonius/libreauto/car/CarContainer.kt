package io.github.octoclonius.libreauto.car

import android.content.Context
import io.github.octoclonius.libreauto.car.calls.CallRepository
import io.github.octoclonius.libreauto.car.notifications.NotificationRepository
import io.github.octoclonius.libreauto.car.rail.RailOrderRepository
import io.github.octoclonius.libreauto.car.settings.PhoneSettingsRepository
import kotlinx.coroutines.CoroutineScope

class CarContainer(context: Context, applicationScope: CoroutineScope) {

    val callRepository = CallRepository(context, applicationScope)
    val notificationRepository = NotificationRepository(context, applicationScope)
    private val phoneSettingsRepository = PhoneSettingsRepository(context)
    private val railOrderRepository = RailOrderRepository(context, applicationScope)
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
