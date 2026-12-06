package io.github.octoclonius.libreauto.car

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.util.Log
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.core.graphics.drawable.toDrawable
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme

private const val TAG = "CarDisplayWindow"

internal class CarDisplayWindow(
    context: Context,
    display: Display,
    private val isTranslucent: Boolean,
    private val content: @Composable () -> Unit,
) :
    ComponentDialog(
        context
            .createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_PRIVATE_PRESENTATION, null),
        R.style.Theme_LibreAuto_Car_Window,
    ) {

    init {
        window?.setType(WindowManager.LayoutParams.TYPE_PRIVATE_PRESENTATION)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(ComposeView(context).apply { setContent { CarTheme(content) } })
        window?.run {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            if (isTranslucent) {
                setFormat(PixelFormat.TRANSLUCENT)
                setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            }
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
        }
    }
}

internal fun showCarDisplayWindow(
    context: Context,
    displayId: Int,
    name: String,
    isTranslucent: Boolean,
    content: @Composable () -> Unit,
): CarDisplayWindow? {
    val display = context.getSystemService(DisplayManager::class.java).getDisplay(displayId)
    if (display == null) {
        Log.w(TAG, "The $name display $displayId is already gone")
        return null
    }
    val window = CarDisplayWindow(context, display, isTranslucent, content)
    try {
        window.show()
    } catch (e: WindowManager.InvalidDisplayException) {
        Log.w(TAG, "The $name display $displayId went away before its window showed", e)
        return null
    }
    Log.i(TAG, "Showing the $name window on display $displayId")
    return window
}
