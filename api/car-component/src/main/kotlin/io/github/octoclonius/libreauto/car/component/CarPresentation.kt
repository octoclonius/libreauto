package io.github.octoclonius.libreauto.car.component

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.octoclonius.libreauto.car.api.CarGeometry
import java.io.Closeable

internal class CarPresentation
private constructor(
    private val display: VirtualDisplay,
    private val presentation: ContentPresentation,
) : Closeable {

    companion object {
        private const val TAG = "CarPresentation"
        private const val NAME = "Car system UI"

        fun show(
            context: Context,
            surface: Surface,
            width: Int,
            height: Int,
            geometry: CarGeometry,
            onCreateView: (Context) -> View,
        ): CarPresentation? {
            val densityDpi = geometry.densityDpi
            val display =
                context
                    .getSystemService(DisplayManager::class.java)
                    .createVirtualDisplay(NAME, width, height, densityDpi, surface, 0)
            if (display == null) {
                Log.w(TAG, "No car system UI display")
                return null
            }
            val id = display.display.displayId
            Log.i(TAG, "Created the car system UI display $id: ${width}x$height at $densityDpi dpi")
            val presentation = ContentPresentation(context, display.display, geometry, onCreateView)
            presentation.show()
            return CarPresentation(display, presentation)
        }
    }

    fun setGeometry(geometry: CarGeometry) {
        presentation.setGeometry(geometry)
    }

    fun dispatchTouchEvent(event: MotionEvent) {
        presentation.dispatchTouchEvent(event)
    }

    override fun close() {
        val id = display.display.displayId
        presentation.dismiss()
        display.release()
        Log.i(TAG, "Released the car system UI display $id")
    }
}

private class ContentPresentation(
    context: Context,
    display: Display,
    private val firstGeometry: CarGeometry,
    private val onCreateView: (Context) -> View,
) :
    Presentation(context, display, android.R.style.Theme_DeviceDefault_NoActionBar),
    LifecycleOwner,
    SavedStateRegistryOwner {

    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    private lateinit var content: View

    override val lifecycle: Lifecycle
        get() = registry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedState.savedStateRegistry

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        content = onCreateView(context)
        setContentView(FrameLayout(context).apply { addView(content) })
        setGeometry(firstGeometry)
        window?.run {
            decorView.setViewTreeLifecycleOwner(this@ContentPresentation)
            decorView.setViewTreeSavedStateRegistryOwner(this@ContentPresentation)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setFormat(PixelFormat.TRANSLUCENT)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
    }

    fun setGeometry(geometry: CarGeometry) {
        content.layoutParams =
            FrameLayout.LayoutParams(geometry.width, geometry.height, Gravity.TOP or Gravity.LEFT)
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
