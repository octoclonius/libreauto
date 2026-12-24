package io.github.octoclonius.libreauto.phone.designsystem.component

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun StatusRow(
    title: String,
    status: String,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    trailingContent: @Composable (() -> Unit)? = null,
) {
    ListItem(
        modifier =
            if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick)
            else Modifier,
        trailingContent = trailingContent,
        supportingContent = { Text(status) },
    ) {
        Text(title)
    }
}
