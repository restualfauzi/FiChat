package com.visentastudio.fichat.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object FiChatIcons {
    val MeshSignal: ImageVector by lazy {
        vectorIcon("MeshSignal") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 7f)
                lineTo(17f, 17f)
                lineTo(12f, 21f)
                verticalLineTo(3f)
                lineTo(17f, 7f)
                lineTo(7f, 17f)
            }
        }
    }

    val Transfers: ImageVector by lazy {
        vectorIcon("Transfers") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 3f)
                lineTo(20f, 7f)
                lineTo(16f, 11f)
                moveTo(20f, 7f)
                horizontalLineTo(5f)
                moveTo(8f, 13f)
                lineTo(4f, 17f)
                lineTo(8f, 21f)
                moveTo(4f, 17f)
                horizontalLineTo(19f)
            }
        }
    }

    val VoiceWave: ImageVector by lazy {
        vectorIcon("VoiceWave") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 10f); verticalLineTo(14f)
                moveTo(8f, 6f); verticalLineTo(18f)
                moveTo(12f, 3f); verticalLineTo(21f)
                moveTo(16f, 7f); verticalLineTo(17f)
                moveTo(20f, 10f); verticalLineTo(14f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        vectorIcon("Timer") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 3f); horizontalLineTo(15f)
                moveTo(12f, 13f); lineTo(15f, 10f)
                moveTo(12f, 6f)
                arcTo(7.5f, 7.5f, 0f, true, true, 11.99f, 6f)
                close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        vectorIcon("Mic") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(3f, 3f, 0f, false, true, 15f, 6f)
                verticalLineTo(11f)
                arcTo(3f, 3f, 0f, false, true, 9f, 11f)
                verticalLineTo(6f)
                arcTo(3f, 3f, 0f, false, true, 12f, 3f)
                close()
                moveTo(6f, 11f)
                arcTo(6f, 6f, 0f, false, false, 18f, 11f)
                moveTo(12f, 17f); verticalLineTo(21f)
                moveTo(8f, 21f); horizontalLineTo(16f)
            }
        }
    }

    val Radar: ImageVector by lazy {
        vectorIcon("Radar") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
                moveTo(12f, 7f)
                arcTo(5f, 5f, 0f, true, true, 11.99f, 7f)
                close()
                moveTo(12f, 12f)
                lineTo(18f, 6f)
            }
        }
    }

    val AttachFile: ImageVector by lazy {
        vectorIcon("AttachFile") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 6f)
                verticalLineTo(15.5f)
                arcTo(4f, 4f, 0f, false, true, 8f, 15.5f)
                verticalLineTo(6.5f)
                arcTo(2.5f, 2.5f, 0f, false, true, 13f, 6.5f)
                verticalLineTo(15f)
                arcTo(1f, 1f, 0f, false, true, 11f, 15f)
                verticalLineTo(7f)
            }
        }
    }

    val ChatBubble: ImageVector by lazy {
        vectorIcon("ChatBubble") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(16f)
                horizontalLineTo(9f)
                lineTo(4f, 20f)
                close()
            }
        }
    }

    val Compass: ImageVector by lazy {
        vectorIcon("Compass") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
                moveTo(15.5f, 8.5f)
                lineTo(13.5f, 13.5f)
                lineTo(8.5f, 15.5f)
                lineTo(10.5f, 10.5f)
                close()
            }
        }
    }

    val FileDoc: ImageVector by lazy {
        vectorIcon("FileDoc") {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 3f)
                horizontalLineTo(14f)
                lineTo(18f, 7f)
                verticalLineTo(21f)
                horizontalLineTo(7f)
                close()
                moveTo(14f, 3f)
                verticalLineTo(7f)
                horizontalLineTo(18f)
            }
        }
    }

    private inline fun vectorIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()
}
