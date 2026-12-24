package io.github.octoclonius.libreauto.car.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration

@Composable
fun RetainedVisibility(
    isVisible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var touchCancels by remember { mutableIntStateOf(0) }
    if (isVisible) {
        DisposableEffect(Unit) { onDispose { touchCancels++ } }
    }
    val viewConfiguration = LocalViewConfiguration.current
    val contentViewConfiguration =
        remember(viewConfiguration, touchCancels) { ContentViewConfiguration(viewConfiguration) }
    CompositionLocalProvider(LocalViewConfiguration provides contentViewConfiguration) {
        Layout(content, modifier) { measurables, constraints ->
            val placeables = measurables.map { it.measure(constraints) }
            layout(
                placeables.maxOfOrNull { it.width } ?: 0,
                placeables.maxOfOrNull { it.height } ?: 0,
            ) {
                if (isVisible) placeables.forEach { it.place(0, 0) }
            }
        }
    }
}

private class ContentViewConfiguration(base: ViewConfiguration) : ViewConfiguration by base
