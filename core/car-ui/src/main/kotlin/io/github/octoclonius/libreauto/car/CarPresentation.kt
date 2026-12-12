package io.github.octoclonius.libreauto.car

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.MotionEvent
import android.view.Surface
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.core.graphics.drawable.toDrawable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme
import java.io.Closeable

internal class CarPresentation(
    context: Context,
    private val name: String,
    private val isTranslucent: Boolean,
    private val content: @Composable () -> Unit,
) : Closeable {

    private companion object {
        const val TAG = "CarPresentation"
    }

    private val context = context.applicationContext
    private var surface: Surface? = null
    private var display: VirtualDisplay? = null
    private var presentation: ContentPresentation? = null

    fun show(surface: Surface, width: Int, height: Int, densityDpi: Int) {
        val current = display
        if (current != null && surface === this.surface) {
            current.resize(width, height, densityDpi)
            Log.i(TAG, "Resized the $name display ${current.display.displayId} to ${width}x$height")
            return
        }
        close()
        val created =
            context
                .getSystemService(DisplayManager::class.java)
                .createVirtualDisplay("LibreAuto $name", width, height, densityDpi, surface, 0)
        if (created == null) {
            Log.w(TAG, "No $name display")
            return
        }
        this.surface = surface
        display = created
        val id = created.display.displayId
        Log.i(TAG, "Created the $name display $id: ${width}x$height at $densityDpi dpi")
        val shown = ContentPresentation(context, created.display, isTranslucent, content)
        shown.show()
        presentation = shown
    }

    fun dispatchTouchEvent(event: MotionEvent) {
        presentation?.dispatchTouchEvent(event)
    }

    override fun close() {
        presentation?.dismiss()
        presentation = null
        display?.let {
            val id = it.display.displayId
            it.release()
            Log.i(TAG, "Released the $name display $id")
        }
        display = null
        surface = null
    }
}

private class ContentPresentation(
    context: Context,
    display: Display,
    private val isTranslucent: Boolean,
    private val content: @Composable () -> Unit,
) :
    Presentation(context, display, android.R.style.Theme_DeviceDefault_NoActionBar),
    LifecycleOwner,
    SavedStateRegistryOwner {

    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = registry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedState.savedStateRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        setContentView(ComposeView(context).apply { setContent { CarTheme(content) } })
        window?.run {
            decorView.setViewTreeLifecycleOwner(this@ContentPresentation)
            decorView.setViewTreeSavedStateRegistryOwner(this@ContentPresentation)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            if (isTranslucent) {
                setFormat(PixelFormat.TRANSLUCENT)
                setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            }
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
    }

    override fun onStart() {
        super.onStart()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStop() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onStop()
    }
}
