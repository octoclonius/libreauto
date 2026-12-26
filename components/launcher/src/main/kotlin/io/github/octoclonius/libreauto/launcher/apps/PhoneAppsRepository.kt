package io.github.octoclonius.libreauto.launcher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.icu.text.AlphabeticIndex
import android.icu.text.AlphabeticIndex.Bucket.LabelType.NORMAL
import android.icu.text.AlphabeticIndex.Bucket.LabelType.UNDERFLOW
import android.os.LocaleList
import io.github.octoclonius.libreauto.car.api.LIBREAUTO_PACKAGE
import io.github.octoclonius.libreauto.car.designsystem.icon.loadCarIcon
import io.github.octoclonius.libreauto.triggers.configurationTriggers
import io.github.octoclonius.libreauto.triggers.packageTriggers
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private const val UNDERFLOW_LABEL = "#"

internal class PhoneApp(val component: ComponentName, val label: String, val icon: Drawable)

internal class AppSection(val label: String, val apps: List<PhoneApp>)

internal class PhoneAppsRepository(
    context: Context,
    carDensity: StateFlow<Int?>,
    externalScope: CoroutineScope,
) {
    val sections: StateFlow<List<AppSection>?> =
        combine(
                packageTriggers(context),
                configurationTriggers(context)
                    .map { context.resources.configuration.locales }
                    .distinctUntilChanged(),
                carDensity.filterNotNull().distinctUntilChanged(),
            ) { _, _, density ->
                density
            }
            .buffer(Channel.CONFLATED)
            .map { launcherApps(context, it) }
            .flowOn(Dispatchers.IO)
            .stateIn(externalScope, SharingStarted.Eagerly, null)
}

private fun launcherApps(context: Context, carDensity: Int): List<AppSection> {
    val packageManager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val index = appIndex()
    packageManager
        .queryIntentActivities(launcher, 0)
        .filter { it.activityInfo.packageName !in setOf(context.packageName, LIBREAUTO_PACKAGE) }
        .forEach {
            val app =
                PhoneApp(
                    component = ComponentName(it.activityInfo.packageName, it.activityInfo.name),
                    label = it.loadLabel(packageManager).toString(),
                    icon = it.loadCarIcon(packageManager, carDensity, HOME_TILE.icon),
                )
            index.addRecord(app.label, app)
        }
    return index.mapNotNull { bucket ->
        val apps = bucket.map { it.data }
        val type = bucket.labelType
        if (apps.isEmpty() && type != NORMAL && type != UNDERFLOW) null
        else AppSection(bucket.label, apps)
    }
}

private fun appIndex(): AlphabeticIndex<PhoneApp> {
    val locales = LocaleList.getDefault()
    val additions = (1 until locales.size()).map { locales[it] } + Locale.ENGLISH
    return AlphabeticIndex<PhoneApp>(locales[0])
        .addLabels(*additions.toTypedArray())
        .setUnderflowLabel(UNDERFLOW_LABEL)
}
