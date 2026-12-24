package io.github.octoclonius.libreauto.phone.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
fun CenteredProgressIndicator(modifier: Modifier) {
    Box(modifier, Alignment.Center) { CircularProgressIndicator() }
}
