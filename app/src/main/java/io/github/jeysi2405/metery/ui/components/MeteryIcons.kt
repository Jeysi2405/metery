package io.github.jeysi2405.metery.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object MeteryIcons {
    val ElectricBolt: ImageVector by lazy {
        icon("ElectricBolt") {
            path(fill = SolidColor(Color.White)) {
                moveTo(11f, 21f)
                lineToRelative(-1f, -0.5f)
                lineTo(11f, 14f)
                lineTo(7.5f, 14f)
                curveToRelative(-0.88f, 0f, -0.33f, -0.75f, -0.31f, -0.78f)
                curveTo(8.48f, 10.94f, 10.42f, 7.54f, 13.01f, 3f)
                lineToRelative(1f, 0.5f)
                lineTo(13f, 10f)
                lineToRelative(3.5f, 0f)
                curveToRelative(0.49f, 0f, 0.56f, 0.33f, 0.47f, 0.51f)
                lineTo(11f, 21f)
                close()
            }
        }
    }

    val WaterDrop: ImageVector by lazy {
        icon("WaterDrop") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                curveTo(12f, 2f, 6f, 8.2f, 6f, 13.5f)
                curveTo(6f, 16.81f, 8.69f, 19.5f, 12f, 19.5f)
                reflectiveCurveToRelative(6f, -2.69f, 6f, -6f)
                curveTo(18f, 8.2f, 12f, 2f, 12f, 2f)
                close()
            }
        }
    }

    val Speed: ImageVector by lazy {
        icon("Speed") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 16f)
                arcTo(8f, 8f, 0f, false, true, 20f, 16f)
                moveTo(12f, 16f)
                lineTo(16f, 11f)
            }
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 7f); lineTo(10f, 7f)
                moveTo(14f, 7f); lineTo(20f, 7f)
                moveTo(10f, 5f); lineTo(10f, 9f)
                moveTo(4f, 12f); lineTo(14f, 12f)
                moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(14f, 10f); lineTo(14f, 14f)
                moveTo(4f, 17f); lineTo(7f, 17f)
                moveTo(11f, 17f); lineTo(20f, 17f)
                moveTo(7f, 15f); lineTo(7f, 19f)
            }
        }
    }

    val CameraAlt: ImageVector by lazy {
        icon("CameraAlt") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f); lineTo(7f, 8f); lineTo(9f, 5.5f); lineTo(15f, 5.5f); lineTo(17f, 8f); lineTo(20f, 8f)
                lineTo(20f, 18.5f); lineTo(4f, 18.5f); close()
                moveTo(15f, 13f)
                arcTo(3f, 3f, 0f, true, true, 9f, 13f)
                arcTo(3f, 3f, 0f, true, true, 15f, 13f)
            }
        }
    }

    val PhotoLibrary: ImageVector by lazy {
        icon("PhotoLibrary") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
                moveTo(5f, 16f); lineTo(10f, 11f); lineTo(14f, 15f); lineTo(16.5f, 12.5f); lineTo(19f, 16f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        icon("TrendingUp") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 17f); lineTo(9f, 11f); lineTo(13f, 15f); lineTo(21f, 7f)
                moveTo(15f, 7f); lineTo(21f, 7f); lineTo(21f, 13f)
            }
        }
    }

    val TrendingDown: ImageVector by lazy {
        icon("TrendingDown") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f); lineTo(9f, 13f); lineTo(13f, 9f); lineTo(21f, 17f)
                moveTo(15f, 17f); lineTo(21f, 17f); lineTo(21f, 11f)
            }
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f); lineTo(12f, 15f)
                moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        icon("Upload") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f); lineTo(12f, 4f)
                moveTo(7f, 9f); lineTo(12f, 4f); lineTo(17f, 9f)
                moveTo(5f, 19f); lineTo(19f, 19f)
            }
        }
    }

    val RestartAlt: ImageVector by lazy {
        icon("RestartAlt") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                arcTo(7f, 7f, 0f, true, true, 5.5f, 14.5f)
                moveTo(12f, 5f); lineTo(9f, 2.5f)
                moveTo(12f, 5f); lineTo(9f, 7.5f)
            }
        }
    }

    val ErrorOutline: ImageVector by lazy {
        icon("ErrorOutline") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, true, true, 3f, 12f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                moveTo(12f, 8f); lineTo(12f, 13f)
                moveTo(12f, 16.5f); lineTo(12f, 16.6f)
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
}
