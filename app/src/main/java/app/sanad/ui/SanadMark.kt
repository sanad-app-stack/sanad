package app.sanad.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app mark: a speech bubble with three dots, drawn rather than shipped as
 * an image so it stays crisp at any size and follows the theme colours.
 */
@Composable
fun SanadMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tint: Color = MaterialTheme.colorScheme.primary,
    dotColor: Color = MaterialTheme.colorScheme.background,
    showBadge: Boolean = true,
) {
    if (showBadge) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Bubble(size = size * 0.56f, tint = tint, dotColor = dotColor)
        }
    } else {
        Bubble(modifier = modifier, size = size, tint = tint, dotColor = dotColor)
    }
}

@Composable
private fun Bubble(
    modifier: Modifier = Modifier,
    size: Dp,
    tint: Color,
    dotColor: Color,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val radius = CornerRadius(w * 0.26f, w * 0.26f)

        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.04f, h * 0.08f),
            size = Size(w * 0.92f, h * 0.64f),
            cornerRadius = radius,
        )

        val tail = Path().apply {
            moveTo(w * 0.26f, h * 0.66f)
            lineTo(w * 0.22f, h * 0.94f)
            lineTo(w * 0.50f, h * 0.68f)
            close()
        }
        drawPath(tail, tint)

        val dotY = h * 0.40f
        val dotR = w * 0.062f
        listOf(0.32f, 0.50f, 0.68f).forEach { x ->
            drawCircle(color = dotColor, radius = dotR, center = Offset(w * x, dotY))
        }
    }
}
