package io.github.octoclonius.libreauto.privileged

import android.content.AttributionSource
import android.content.Context
import android.content.ContextParams
import android.content.ContextWrapper
import android.os.Process

internal class ShellContext(context: Context) :
    ContextWrapper(context.createContext(ContextParams.Builder().build())) {

    private val shellPackage: String =
        context.packageManager.getPackagesForUid(Process.myUid())?.firstOrNull()
            ?: error("No package has the uid ${Process.myUid()}")

    private val attribution: AttributionSource =
        AttributionSource.Builder(Process.myUid()).setPackageName(shellPackage).build()

    init {
        baseContext.javaClass
            .getDeclaredMethod("setOuterContext", Context::class.java)
            .apply { isAccessible = true }
            .invoke(baseContext, this)
    }

    override fun getPackageName(): String = shellPackage

    override fun getOpPackageName(): String = shellPackage

    override fun getAttributionSource(): AttributionSource = attribution

    override fun getApplicationContext(): Context = this

    override fun createDeviceContext(deviceId: Int): Context =
        ShellContext(super.createDeviceContext(deviceId))
}
