package io.github.octoclonius.libreauto.car.designsystem.component

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import io.github.octoclonius.libreauto.car.designsystem.R

@Composable
fun CloseIcon(tint: Color, modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ic_close), contentDescription = null, modifier, tint)
}
