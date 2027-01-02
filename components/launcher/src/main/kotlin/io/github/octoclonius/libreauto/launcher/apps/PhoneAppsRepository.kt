package io.github.octoclonius.libreauto.launcher.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.icu.text.AlphabeticIndex
import android.icu.text.AlphabeticIndex.Bucket.LabelType.NORMAL
import android.icu.text.AlphabeticIndex.Bucket.LabelType.UNDERFLOW
import android.os.LocaleList
import android.os.Process
import io.github.octoclonius.libreauto.car.component.LibreAuto
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.carIcon
import io.github.octoclonius.libreauto.launcher.ExitActivity
import io.github.octoclonius.libreauto.triggers.configurationTriggers
import io.github.octoclonius.libreauto.triggers.packageTriggers
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore

private const val UNDERFLOW_LABEL = "#"

@OptIn(ExperimentalCoroutinesApi::class)
internal class PhoneAppsRepository(
    context: Context,
    carDensity: StateFlow<Int?>,
    externalScope: CoroutineScope,
) {
    val sections: StateFlow<List<AppSection>?> =
        carDensity
            .filterNotNull()
            .flatMapLatest { appSections(context, it) }
            .flowOn(Dispatchers.IO)
            .stateIn(externalScope, SharingStarted.Eagerly, null)
}

private data class AppKey(val component: ComponentName, val sourceDir: String)

@OptIn(ExperimentalCoroutinesApi::class)
private fun appSections(context: Context, carDensity: Int): Flow<List<AppSection>> {
    fun load(icon: CarIcon) = icon.load(carDensity, listOf(ALL_APPS_TILE.icon))

    var apps = emptyMap<AppKey, PhoneApp>()
    return combine(packageTriggers(context), configurationTriggers(context)) { _, _ -> }
        .buffer(Channel.CONFLATED)
        .transformLatest {
            val known = apps
            apps = launcherApps(context, known)
            if (known.isNotEmpty()) (apps - known.keys).values.forEach { load(it.icon) }
            emit(sections(context, apps.values))
            val cores = Semaphore(Runtime.getRuntime().availableProcessors())
            coroutineScope {
                for (app in apps.values) {
                    cores.acquire()
                    launch(Dispatchers.Default) {
                        atBackgroundPriority { load(app.icon) }
                        cores.release()
                    }
                }
            }
        }
}

private fun atBackgroundPriority(work: () -> Unit) {
    val priority = Process.getThreadPriority(Process.myTid())
    Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
    try {
        work()
    } finally {
        Process.setThreadPriority(priority)
    }
}

private fun launcherApps(
    context: Context,
    known: Map<AppKey, PhoneApp>,
): Map<AppKey, PhoneApp> {
    val packageManager = context.packageManager
    val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val exit = packageManager.resolveActivity(Intent(context, ExitActivity::class.java), 0)
    return packageManager
        .queryIntentActivities(launcher, 0)
        .filter {
            it.activityInfo.packageName !in setOf(context.packageName, LibreAuto.PACKAGE_NAME)
        }
        .plus(listOfNotNull(exit))
        .associate {
            val activity = it.activityInfo
            val component = ComponentName(activity.packageName, activity.name)
            val key = AppKey(component, activity.applicationInfo.sourceDir)
            key to
                PhoneApp(
                    component,
                    it.loadLabel(packageManager).toString(),
                    known[key]?.icon ?: it.carIcon(context),
                )
        }
}

private fun sections(context: Context, apps: Collection<PhoneApp>): List<AppSection> {
    val exit = ComponentName(context, ExitActivity::class.java)
    val (top, others) = apps.partition { it.component == exit }
    val index = appIndex()
    others.forEach { index.addRecord(it.label, it) }
    val lettered = index.mapNotNull { bucket ->
        val apps = bucket.map { it.data }
        val type = bucket.labelType
        if (apps.isEmpty() && type != NORMAL && type != UNDERFLOW) null
        else AppSection(bucket.label, apps)
    }
    return listOf(AppSection(NO_LETTER, top)) + lettered
}

private fun appIndex(): AlphabeticIndex<PhoneApp> {
    val locales = LocaleList.getDefault()
    val additions = (1 until locales.size()).map { locales[it] } + Locale.ENGLISH
    return AlphabeticIndex<PhoneApp>(locales[0])
        .addLabels(*additions.toTypedArray())
        .setUnderflowLabel(UNDERFLOW_LABEL)
}
