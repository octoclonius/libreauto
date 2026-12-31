package io.github.octoclonius.libreauto.car.designsystem.component

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppIcon(icon: CarIcon, iconSize: Dp, modifier: Modifier = Modifier) {
    val pixels = with(LocalDensity.current) { iconSize.roundToPx() }
    LaunchedEffect(icon, pixels) {
        withContext(Dispatchers.Default) { icon.load(listOf(pixels)) }
    }
    Spacer(
        modifier.size(iconSize).drawBehind {
            icon.picture(pixels)?.let { drawImage(it, dstSize = IntSize(pixels, pixels)) }
        }
    )
}
