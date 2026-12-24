package io.github.octoclonius.libreauto.systemui

import android.content.Context
import io.github.octoclonius.libreauto.systemui.calls.CallRepository
import io.github.octoclonius.libreauto.systemui.notifications.NotificationRepository
import io.github.octoclonius.libreauto.systemui.quicksettings.PhoneSettingsRepository
import io.github.octoclonius.libreauto.systemui.rail.RailOrderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal class SystemUiContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val callRepository = CallRepository(context, applicationScope)
    val notificationRepository = NotificationRepository(context, applicationScope)
    val phoneSettingsRepository = PhoneSettingsRepository(context)
    val railOrderRepository = RailOrderRepository(context, applicationScope)

    interface Provider {
        val systemUiContainer: SystemUiContainer
    }
}

internal val Context.systemUiContainer: SystemUiContainer
    get() = (applicationContext as SystemUiContainer.Provider).systemUiContainer
