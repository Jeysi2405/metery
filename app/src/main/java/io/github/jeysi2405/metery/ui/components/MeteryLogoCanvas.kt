package io.github.jeysi2405.metery.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.jeysi2405.metery.ui.theme.BorderDark
import io.github.jeysi2405.metery.ui.theme.ElectricAmber
import io.github.jeysi2405.metery.ui.theme.PitchBlack
import io.github.jeysi2405.metery.ui.theme.WaterCyan

@Composable
fun MeteryLogoCanvas(size: Dp = 28.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val k = s / 128f

        // Pitch-black rounded background
        drawRoundRect(
            color = PitchBlack,
            cornerRadius = CornerRadius(28f * k, 28f * k),
            size = Size(s, s)
        )
        drawRoundRect(
            color = BorderDark,
            cornerRadius = CornerRadius(28f * k, 28f * k),
            size = Size(s, s),
            style = Stroke(width = 3f * k)
        )

        // Outer dual meter gauge arcs
        val arcTopLeft = Offset(18f * k, 18f * k)
        val arcSize = Size(92f * k, 92f * k)
        drawArc(
            color = ElectricAmber,
            startAngle = 138f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 8.8f * k, cap = StrokeCap.Round)
        )
        drawArc(
            color = WaterCyan,
            startAngle = 277f,
            sweepAngle = 125f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 8.8f * k, cap = StrokeCap.Round)
        )

        // Bottom dial ticks
        drawCircle(color = Color(0xFF27272A), radius = 3.2f * k, center = Offset(40f * k, 100f * k))
        drawCircle(color = Color(0xFF52525B), radius = 3.4f * k, center = Offset(64f * k, 106f * k))
        drawCircle(color = Color(0xFF27272A), radius = 3.2f * k, center = Offset(88f * k, 100f * k))

        // Electric bolt (left)
        val bolt = Path().apply {
            moveTo(56f * k, 42f * k)
            lineTo(38f * k, 67f * k)
            lineTo(50f * k, 67f * k)
            lineTo(45f * k, 87f * k)
            lineTo(63f * k, 60f * k)
            lineTo(51f * k, 60f * k)
            close()
        }
        drawPath(bolt, color = ElectricAmber)

        // Water droplet (right)
        val drop = Path().apply {
            moveTo(79.5f * k, 43f * k)
            cubicTo(79.5f * k, 43f * k, 92.3f * k, 61.5f * k, 92.3f * k, 71.5f * k)
            cubicTo(92.3f * k, 78.6f * k, 86.5f * k, 84.3f * k, 79.5f * k, 84.3f * k)
            cubicTo(72.5f * k, 84.3f * k, 66.7f * k, 78.6f * k, 66.7f * k, 71.5f * k)
            cubicTo(66.7f * k, 61.5f * k, 79.5f * k, 43f * k, 79.5f * k, 43f * k)
            close()
        }
        drawPath(drop, color = WaterCyan)
    }
}
