package io.github.octoclonius.libreauto.systemui.notifications

import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import io.github.octoclonius.libreauto.car.designsystem.component.AppIcon
import io.github.octoclonius.libreauto.systemui.card.CARD_IMAGE_SIZE
import io.github.octoclonius.libreauto.systemui.card.IconCircle
import io.github.octoclonius.libreauto.systemui.card.SystemUiCard

private val ICON_CIRCLE_SIZE = 40.dp
private val ICON_CIRCLE_PADDING = 8.dp
private val SMALL_ICON_PADDING = CARD_IMAGE_SIZE * (ICON_CIRCLE_PADDING / ICON_CIRCLE_SIZE)

@Composable
internal fun NotificationCard(
    item: NotificationUiState,
    color: Color,
    onClick: () -> Unit,
    border: BorderStroke? = null,
) {
    SystemUiCard(
        item.notification.title.ifBlank { item.appName },
        item.notification.text.ifBlank { null },
        color,
        onClick,
        border,
        image = { NotificationImage(item) },
    )
}

@Composable
private fun NotificationImage(item: NotificationUiState) {
    when (val icon = item.icon) {
        is NotificationIcon.App -> AppIcon(icon.drawable, CARD_IMAGE_SIZE)
        is NotificationIcon.Small -> IconCircle { SmallIcon(icon.drawable) }
        null ->
            IconCircle {
                Text(
                    item.appName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
    }
}

@Composable
private fun SmallIcon(icon: Drawable) {
    val tint = MaterialTheme.colorScheme.onSecondaryContainer.toArgb()
    Spacer(
        Modifier.fillMaxSize().padding(SMALL_ICON_PADDING).drawBehind {
            drawIntoCanvas { canvas ->
                icon.setBounds(0, 0, size.width.toInt(), size.height.toInt())
                icon.colorFilter = BlendModeColorFilter(tint, BlendMode.SRC_IN)
                icon.draw(canvas.nativeCanvas)
            }
        }
    )
}
