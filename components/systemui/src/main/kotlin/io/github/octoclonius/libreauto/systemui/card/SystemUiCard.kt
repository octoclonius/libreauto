package io.github.octoclonius.libreauto.systemui.card

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.octoclonius.libreauto.car.designsystem.theme.CarShapes
import io.github.octoclonius.libreauto.car.designsystem.theme.CarSpacing

internal val CARD_IMAGE_SIZE = 48.dp
private val MIN_HEIGHT = 76.dp
private val TITLE_SIZE = 20.sp
private val TEXT_SIZE = 18.sp
private val TEXT_LINE_HEIGHT = 24.sp

@Composable
internal fun SystemUiCard(
    title: String,
    text: String?,
    color: Color,
    onClick: () -> Unit,
    border: BorderStroke?,
    image: @Composable () -> Unit,
    buttons: @Composable () -> Unit = {},
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = CarShapes.largeIncreased,
        color = color,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = border,
    ) {
        Row(
            Modifier.heightIn(min = MIN_HEIGHT)
                .padding(horizontal = CarSpacing.large, vertical = CarSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(CarSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            image()
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style =
                        MaterialTheme.typography.titleLarge.copy(
                            fontSize = TITLE_SIZE,
                            fontWeight = FontWeight.Medium,
                            textDirection = TextDirection.Content,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (text != null) {
                    Text(
                        text,
                        style =
                            MaterialTheme.typography.bodyLarge.copy(
                                fontSize = TEXT_SIZE,
                                lineHeight = TEXT_LINE_HEIGHT,
                                textDirection = TextDirection.Content,
                            ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            buttons()
        }
    }
}

@Composable
internal fun IconCircle(size: Dp = CARD_IMAGE_SIZE, content: @Composable () -> Unit) {
    Box(
        Modifier.size(size).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
