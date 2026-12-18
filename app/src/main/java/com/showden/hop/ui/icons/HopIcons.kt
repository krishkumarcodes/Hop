package com.showden.hop.ui.icons

import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.showden.hop.ui.theme.LocalHopPalette
import kotlin.math.roundToInt

/**
 * Minimal Lucide-style stroke icons (24x24 viewport, 1.75dp round stroke).
 * Zero external icon-pack bloat, with real stroke-weight scaling via HopIcon().
 */
object HopIcons {
    private fun lucideIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    fun withStrokeScale(source: ImageVector, strokeScale: Float): ImageVector {
        val clamped = ((strokeScale * 10f).roundToInt() / 10f).coerceIn(0.75f, 1.5f)
        if (clamped == 1.0f) return source
        val builder = ImageVector.Builder(
            name = "${source.name}_$clamped",
            defaultWidth = source.defaultWidth,
            defaultHeight = source.defaultHeight,
            viewportWidth = source.viewportWidth,
            viewportHeight = source.viewportHeight
        )
        fun appendGroup(group: VectorGroup) {
            for (i in 0 until group.size) {
                when (val node = group[i]) {
                    is VectorGroup -> appendGroup(node)
                    is VectorPath -> builder.addPath(
                        pathData = node.pathData,
                        pathFillType = node.pathFillType,
                        name = node.name,
                        fill = node.fill,
                        fillAlpha = node.fillAlpha,
                        stroke = node.stroke,
                        strokeAlpha = node.strokeAlpha,
                        strokeLineWidth = if (node.strokeLineWidth > 0f) node.strokeLineWidth * clamped else 0f,
                        strokeLineCap = node.strokeLineCap,
                        strokeLineJoin = node.strokeLineJoin,
                        strokeLineMiter = node.strokeLineMiter
                    )
                }
            }
        }
        appendGroup(source.root)
        return builder.build()
    }

    val ArrowLeft: ImageVector by lazy {
        lucideIcon("ArrowLeft") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f); lineTo(5f, 12f)
                moveTo(12f, 19f); lineTo(5f, 12f); lineTo(12f, 5f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucideIcon("ArrowRight") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f); lineTo(19f, 12f)
                moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
            }
        }
    }

    val ArrowUpRight: ImageVector by lazy {
        lucideIcon("ArrowUpRight") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 17f); lineTo(17f, 7f)
                moveTo(7f, 7f); lineTo(17f, 7f); lineTo(17f, 17f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        lucideIcon("Refresh") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, false, true, 6.7f, 19.3f)
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, false, true, 17.3f, 4.7f)
                moveTo(17f, 2f); lineTo(17.5f, 5f); lineTo(14.5f, 5.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        lucideIcon("Close") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lucideIcon("Plus") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        lucideIcon("Menu") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
            }
        }
    }

    val Terminal: ImageVector by lazy {
        lucideIcon("Terminal") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 17f); lineTo(10f, 11f); lineTo(4f, 5f)
                moveTo(12f, 19f); lineTo(20f, 19f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        lucideIcon("Lock") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 21f); lineTo(5f, 21f); close()
                moveTo(7f, 11f); lineTo(7f, 7f)
                arcTo(5f, 5f, 0f, false, true, 17f, 7f)
                lineTo(17f, 11f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        lucideIcon("Unlock") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); lineTo(19f, 11f); lineTo(19f, 21f); lineTo(5f, 21f); close()
                moveTo(7f, 11f); lineTo(7f, 7f)
                arcTo(5f, 5f, 0f, false, true, 16.5f, 4.8f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        lucideIcon("Shield") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 22f)
                curveTo(12f, 22f, 20f, 18f, 20f, 12f)
                lineTo(20f, 5f); lineTo(12f, 2f); lineTo(4f, 5f); lineTo(4f, 12f)
                curveTo(4f, 18f, 12f, 22f, 12f, 22f)
                close()
            }
        }
    }

    val ShieldOff: ImageVector by lazy {
        lucideIcon("ShieldOff") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.7f, 14f)
                curveTo(19.9f, 13.3f, 20f, 12.7f, 20f, 12f)
                lineTo(20f, 5f); lineTo(12f, 2f); lineTo(8.8f, 3.2f)
                moveTo(4.7f, 4.7f); lineTo(4f, 5f); lineTo(4f, 12f)
                curveTo(4f, 18f, 12f, 22f, 12f, 22f)
                curveTo(14.1f, 20.9f, 16f, 19.6f, 17.4f, 18f)
                moveTo(2f, 2f); lineTo(22f, 22f)
            }
        }
    }

    val Bookmark: ImageVector by lazy {
        lucideIcon("Bookmark") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); lineTo(5f, 5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f)
                lineTo(17f, 3f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f)
                close()
            }
        }
    }

    val BookmarkFilled: ImageVector by lazy {
        lucideIcon("BookmarkFilled") {
            path(fill = SolidColor(Color.Black), stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 21f); lineTo(12f, 16f); lineTo(5f, 21f); lineTo(5f, 5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f)
                lineTo(17f, 3f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f)
                close()
            }
        }
    }

    val Clock: ImageVector by lazy {
        lucideIcon("Clock") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                moveTo(12f, 6f); lineTo(12f, 12f); lineTo(16f, 14f)
            }
        }
    }

    val Download: ImageVector by lazy {
        lucideIcon("Download") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 15f); lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 15f)
                moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
                moveTo(12f, 15f); lineTo(12f, 3f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        lucideIcon("Pause") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f); lineTo(10f, 4f); lineTo(10f, 20f); lineTo(6f, 20f); close()
                moveTo(14f, 4f); lineTo(18f, 4f); lineTo(18f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val Play: ImageVector by lazy {
        lucideIcon("Play") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f); lineTo(20f, 12f); lineTo(6f, 20f); close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        lucideIcon("Trash") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6f); lineTo(21f, 6f)
                moveTo(19f, 6f); lineTo(19f, 20f)
                arcTo(2f, 2f, 0f, false, true, 17f, 22f)
                lineTo(7f, 22f)
                arcTo(2f, 2f, 0f, false, true, 5f, 20f)
                lineTo(5f, 6f)
                moveTo(8f, 6f); lineTo(8f, 4f)
                arcTo(2f, 2f, 0f, false, true, 10f, 2f)
                lineTo(14f, 2f)
                arcTo(2f, 2f, 0f, false, true, 16f, 4f)
                lineTo(16f, 6f)
            }
        }
    }

    val Share: ImageVector by lazy {
        lucideIcon("Share") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 12f); lineTo(4f, 20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                lineTo(18f, 22f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                lineTo(20f, 12f)
                moveTo(16f, 6f); lineTo(12f, 2f); lineTo(8f, 6f)
                moveTo(12f, 2f); lineTo(12f, 15f)
            }
        }
    }

    val QrCode: ImageVector by lazy {
        lucideIcon("QrCode") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); lineTo(9f, 3f); lineTo(9f, 9f); lineTo(3f, 9f); close()
                moveTo(15f, 3f); lineTo(21f, 3f); lineTo(21f, 9f); lineTo(15f, 9f); close()
                moveTo(3f, 15f); lineTo(9f, 15f); lineTo(9f, 21f); lineTo(3f, 21f); close()
                moveTo(15f, 15f); lineTo(18f, 15f)
                moveTo(21f, 15f); lineTo(21f, 18f)
                moveTo(15f, 21f); lineTo(21f, 21f)
                moveTo(12f, 3f); lineTo(12f, 12f); lineTo(3f, 12f)
            }
        }
    }

    val Camera: ImageVector by lazy {
        lucideIcon("Camera") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(23f, 19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 21f)
                lineTo(3f, 21f)
                arcTo(2f, 2f, 0f, false, true, 1f, 19f)
                lineTo(1f, 8f)
                arcTo(2f, 2f, 0f, false, true, 3f, 6f)
                lineTo(7f, 6f); lineTo(9f, 3f); lineTo(15f, 3f); lineTo(17f, 6f); lineTo(21f, 6f)
                arcTo(2f, 2f, 0f, false, true, 23f, 8f)
                close()
                moveTo(16f, 13f)
                arcTo(4f, 4f, 0f, true, true, 8f, 13f)
                arcTo(4f, 4f, 0f, true, true, 16f, 13f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        lucideIcon("BookOpen") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 3f); lineTo(8f, 3f)
                arcTo(4f, 4f, 0f, false, true, 12f, 7f)
                lineTo(12f, 21f)
                arcTo(3f, 3f, 0f, false, false, 9f, 18f)
                lineTo(2f, 18f); close()
                moveTo(22f, 3f); lineTo(16f, 3f)
                arcTo(4f, 4f, 0f, false, false, 12f, 7f)
                lineTo(12f, 21f)
                arcTo(3f, 3f, 0f, false, true, 15f, 18f)
                lineTo(22f, 18f); close()
            }
        }
    }

    val Monitor: ImageVector by lazy {
        lucideIcon("Monitor") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 3f); lineTo(22f, 3f); lineTo(22f, 17f); lineTo(2f, 17f); close()
                moveTo(8f, 21f); lineTo(16f, 21f)
                moveTo(12f, 17f); lineTo(12f, 21f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lucideIcon("Moon") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 12.79f)
                arcTo(9f, 9f, 0f, true, true, 11.21f, 3f)
                arcTo(7f, 7f, 0f, false, false, 21f, 12.79f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        lucideIcon("Search") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 11f)
                arcTo(8f, 8f, 0f, true, true, 3f, 11f)
                arcTo(8f, 8f, 0f, true, true, 19f, 11f)
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucideIcon("ChevronDown") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucideIcon("ChevronUp") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 15f); lineTo(12f, 9f); lineTo(6f, 15f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("ChevronRight") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        lucideIcon("Copy") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 9f); lineTo(20f, 9f); lineTo(20f, 20f); lineTo(9f, 20f); close()
                moveTo(5f, 15f); lineTo(4f, 15f)
                arcTo(2f, 2f, 0f, false, true, 2f, 13f)
                lineTo(2f, 4f)
                arcTo(2f, 2f, 0f, false, true, 4f, 2f)
                lineTo(13f, 2f)
                arcTo(2f, 2f, 0f, false, true, 15f, 4f)
                lineTo(15f, 5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("Check") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        lucideIcon("ExternalLink") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 13f); lineTo(18f, 19f)
                arcTo(2f, 2f, 0f, false, true, 16f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 8f)
                arcTo(2f, 2f, 0f, false, true, 5f, 6f)
                lineTo(11f, 6f)
                moveTo(15f, 3f); lineTo(21f, 3f); lineTo(21f, 9f)
                moveTo(10f, 14f); lineTo(21f, 3f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        lucideIcon("Sliders") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 21f); lineTo(4f, 14f)
                moveTo(4f, 10f); lineTo(4f, 3f)
                moveTo(12f, 21f); lineTo(12f, 12f)
                moveTo(12f, 8f); lineTo(12f, 3f)
                moveTo(20f, 21f); lineTo(20f, 16f)
                moveTo(20f, 12f); lineTo(20f, 3f)
                moveTo(1f, 14f); lineTo(7f, 14f)
                moveTo(9f, 8f); lineTo(15f, 8f)
                moveTo(17f, 16f); lineTo(23f, 16f)
            }
        }
    }

    val Code: ImageVector by lazy {
        lucideIcon("Code") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 18f); lineTo(22f, 12f); lineTo(16f, 6f)
                moveTo(8f, 6f); lineTo(2f, 12f); lineTo(8f, 18f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("FileText") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14f, 2f); lineTo(6f, 2f)
                arcTo(2f, 2f, 0f, false, false, 4f, 4f)
                lineTo(4f, 20f)
                arcTo(2f, 2f, 0f, false, false, 6f, 22f)
                lineTo(18f, 22f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f)
                lineTo(20f, 8f); close()
                moveTo(14f, 2f); lineTo(14f, 8f); lineTo(20f, 8f)
                moveTo(16f, 13f); lineTo(8f, 13f)
                moveTo(16f, 17f); lineTo(8f, 17f)
            }
        }
    }

    val Folder: ImageVector by lazy {
        lucideIcon("Folder") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 19f)
                arcTo(2f, 2f, 0f, false, true, 20f, 21f)
                lineTo(4f, 21f)
                arcTo(2f, 2f, 0f, false, true, 2f, 19f)
                lineTo(2f, 5f)
                arcTo(2f, 2f, 0f, false, true, 4f, 3f)
                lineTo(9f, 3f); lineTo(11f, 6f); lineTo(20f, 6f)
                arcTo(2f, 2f, 0f, false, true, 22f, 8f)
                close()
            }
        }
    }

    val Pin: ImageVector by lazy {
        lucideIcon("Pin") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 17f); lineTo(12f, 22f)
                moveTo(5f, 17f); lineTo(19f, 17f)
                lineTo(17f, 12f); lineTo(17f, 5f); lineTo(19f, 3f); lineTo(5f, 3f); lineTo(7f, 5f); lineTo(7f, 12f); close()
            }
        }
    }

    val Grid: ImageVector by lazy {
        lucideIcon("Grid") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); lineTo(10f, 3f); lineTo(10f, 10f); lineTo(3f, 10f); close()
                moveTo(14f, 3f); lineTo(21f, 3f); lineTo(21f, 10f); lineTo(14f, 10f); close()
                moveTo(14f, 14f); lineTo(21f, 14f); lineTo(21f, 21f); lineTo(14f, 21f); close()
                moveTo(3f, 14f); lineTo(10f, 14f); lineTo(10f, 21f); lineTo(3f, 21f); close()
            }
        }
    }

    val ListIcon: ImageVector by lazy {
        lucideIcon("List") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 6f); lineTo(21f, 6f)
                moveTo(8f, 12f); lineTo(21f, 12f)
                moveTo(8f, 18f); lineTo(21f, 18f)
                moveTo(3f, 6f); lineTo(3.01f, 6f)
                moveTo(3f, 12f); lineTo(3.01f, 12f)
                moveTo(3f, 18f); lineTo(3.01f, 18f)
            }
        }
    }

    val Volume: ImageVector by lazy {
        lucideIcon("Volume") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(2f, 9f); lineTo(2f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
                moveTo(15.54f, 8.46f)
                arcTo(5f, 5f, 0f, false, true, 15.54f, 15.54f)
                moveTo(19.07f, 4.93f)
                arcTo(10f, 10f, 0f, false, true, 19.07f, 19.07f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        lucideIcon("Eye") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(1f, 12f)
                curveTo(4f, 6f, 8f, 4f, 12f, 4f)
                curveTo(16f, 4f, 20f, 6f, 23f, 12f)
                curveTo(20f, 18f, 16f, 20f, 12f, 20f)
                curveTo(8f, 20f, 4f, 18f, 1f, 12f)
                close()
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        lucideIcon("EyeOff") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(17.94f, 17.94f)
                arcTo(10.07f, 10.07f, 0f, false, true, 12f, 20f)
                curveTo(5f, 20f, 1f, 12f, 1f, 12f)
                arcTo(18.45f, 18.45f, 0f, false, true, 6.06f, 6.06f)
                moveTo(9.9f, 4.24f)
                arcTo(9.12f, 9.12f, 0f, false, true, 12f, 4f)
                curveTo(19f, 4f, 23f, 12f, 23f, 12f)
                arcTo(18.5f, 18.5f, 0f, false, true, 19.8f, 16.2f)
                moveTo(1f, 1f); lineTo(23f, 23f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        lucideIcon("Globe") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                moveTo(2f, 12f); lineTo(22f, 12f)
                moveTo(12f, 2f)
                arcTo(15.3f, 15.3f, 0f, false, true, 16f, 12f)
                arcTo(15.3f, 15.3f, 0f, false, true, 12f, 22f)
                arcTo(15.3f, 15.3f, 0f, false, true, 8f, 12f)
                arcTo(15.3f, 15.3f, 0f, false, true, 12f, 2f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lucideIcon("AlertTriangle") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.29f, 3.86f); lineTo(1.82f, 18f)
                arcTo(2f, 2f, 0f, false, false, 3.53f, 21f)
                lineTo(20.47f, 21f)
                arcTo(2f, 2f, 0f, false, false, 22.18f, 18f)
                lineTo(13.71f, 3.86f)
                arcTo(2f, 2f, 0f, false, false, 10.29f, 3.86f)
                close()
                moveTo(12f, 9f); lineTo(12f, 13f)
                moveTo(12f, 17f); lineTo(12.01f, 17f)
            }
        }
    }

    val WifiOff: ImageVector by lazy {
        lucideIcon("WifiOff") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(1f, 1f); lineTo(23f, 23f)
                moveTo(16.72f, 11.06f); arcTo(10.94f, 10.94f, 0f, false, true, 19f, 12.55f)
                moveTo(5f, 12.55f); arcTo(10.94f, 10.94f, 0f, false, true, 10.17f, 10.06f)
                moveTo(8.53f, 16.11f); arcTo(6f, 6f, 0f, false, true, 15.48f, 16.11f)
                moveTo(12f, 20f); lineTo(12.01f, 20f)
            }
        }
    }

    val Printer: ImageVector by lazy {
        lucideIcon("Printer") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(6f, 2f); lineTo(18f, 2f); lineTo(18f, 9f)
                moveTo(6f, 18f); lineTo(4f, 18f)
                arcTo(2f, 2f, 0f, false, true, 2f, 16f)
                lineTo(2f, 11f)
                arcTo(2f, 2f, 0f, false, true, 4f, 9f)
                lineTo(20f, 9f)
                arcTo(2f, 2f, 0f, false, true, 22f, 11f)
                lineTo(22f, 16f)
                arcTo(2f, 2f, 0f, false, true, 20f, 18f)
                lineTo(18f, 18f)
                moveTo(6f, 14f); lineTo(18f, 14f); lineTo(18f, 22f); lineTo(6f, 22f); close()
            }
        }
    }

    val Languages: ImageVector by lazy {
        lucideIcon("Languages") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 8f); lineTo(11f, 14f)
                moveTo(4f, 14f); lineTo(10f, 8f); lineTo(12f, 5f)
                moveTo(2f, 5f); lineTo(14f, 5f)
                moveTo(7f, 2f); lineTo(8f, 2f)
                moveTo(22f, 22f); lineTo(17f, 12f); lineTo(12f, 22f)
                moveTo(14f, 18f); lineTo(20f, 18f)
            }
        }
    }

    val Maximize: ImageVector by lazy {
        lucideIcon("Maximize") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 3f); lineTo(21f, 3f); lineTo(21f, 9f)
                moveTo(9f, 21f); lineTo(3f, 21f); lineTo(3f, 15f)
                moveTo(21f, 3f); lineTo(14f, 10f)
                moveTo(3f, 21f); lineTo(10f, 14f)
            }
        }
    }

    val Split: ImageVector by lazy {
        lucideIcon("Split") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 4f); lineTo(21f, 4f); lineTo(21f, 20f); lineTo(3f, 20f); close()
                moveTo(3f, 12f); lineTo(21f, 12f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        lucideIcon("Layers") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); close()
                moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f)
                moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f)
            }
        }
    }

    val GitBranch: ImageVector by lazy {
        lucideIcon("GitBranch") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f); lineTo(6f, 15f)
                moveTo(21f, 6f); arcTo(3f, 3f, 0f, true, true, 15f, 6f); arcTo(3f, 3f, 0f, true, true, 21f, 6f)
                moveTo(9f, 18f); arcTo(3f, 3f, 0f, true, true, 3f, 18f); arcTo(3f, 3f, 0f, true, true, 9f, 18f)
                moveTo(18f, 9f); arcTo(9f, 9f, 0f, false, true, 9f, 18f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        lucideIcon("Edit") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 4f); lineTo(4f, 4f); arcTo(2f, 2f, 0f, false, false, 2f, 6f)
                lineTo(2f, 20f); arcTo(2f, 2f, 0f, false, false, 4f, 22f); lineTo(18f, 22f)
                arcTo(2f, 2f, 0f, false, false, 20f, 20f); lineTo(20f, 13f)
                moveTo(18.5f, 2.5f); lineTo(21.5f, 5.5f); lineTo(12f, 15f); lineTo(8f, 16f); lineTo(9f, 12f); close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        lucideIcon("Palette") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f)
                arcTo(10f, 10f, 0f, true, false, 22f, 12f)
                arcTo(2.5f, 2.5f, 0f, false, true, 19.5f, 14.5f)
                lineTo(17f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, false, false, 14.5f, 17f)
                arcTo(2.5f, 2.5f, 0f, false, true, 12f, 22f)
                moveTo(7.5f, 10.5f); lineTo(7.51f, 10.5f)
                moveTo(10.5f, 7.5f); lineTo(10.51f, 7.5f)
                moveTo(14.5f, 7.5f); lineTo(14.51f, 7.5f)
            }
        }
    }

    val FocusTarget: ImageVector by lazy {
        lucideIcon("FocusTarget") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 7f); lineTo(3f, 3f); lineTo(7f, 3f)
                moveTo(17f, 3f); lineTo(21f, 3f); lineTo(21f, 7f)
                moveTo(21f, 17f); lineTo(21f, 21f); lineTo(17f, 21f)
                moveTo(7f, 21f); lineTo(3f, 21f); lineTo(3f, 17f)
                moveTo(12f, 12f); lineTo(12.01f, 12f)
            }
        }
    }

    val Info: ImageVector by lazy {
        lucideIcon("Info") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                moveTo(12f, 16f); lineTo(12f, 12f)
                moveTo(12f, 8f); lineTo(12.01f, 8f)
            }
        }
    }

    val ImageOff: ImageVector by lazy {
        lucideIcon("ImageOff") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 2f); lineTo(22f, 22f)
                moveTo(10.4f, 10.4f); lineTo(15f, 15f)
                moveTo(21f, 15f); lineTo(21f, 5f)
                arcTo(2f, 2f, 0f, false, false, 19f, 3f)
                lineTo(9f, 3f)
                moveTo(3f, 9f); lineTo(3f, 19f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                lineTo(15f, 21f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        lucideIcon("VolumeOff") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 5f); lineTo(6f, 9f); lineTo(2f, 9f); lineTo(2f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close()
                moveTo(22f, 9f); lineTo(16f, 15f)
                moveTo(16f, 9f); lineTo(22f, 15f)
            }
        }
    }

    val Key: ImageVector by lazy {
        lucideIcon("Key") {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 2f); lineTo(19f, 4f); lineTo(21f, 6f)
                moveTo(15.5f, 7.5f); lineTo(19f, 4f)
                moveTo(11.39f, 11.61f); lineTo(15.5f, 7.5f)
                moveTo(11f, 17f)
                arcTo(5f, 5f, 0f, true, true, 5.14f, 9.86f)
                arcTo(5f, 5f, 0f, true, true, 11f, 17f)
            }
        }
    }
}

@Composable
fun HopIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current
) {
    val strokeScale = LocalHopPalette.current.iconStrokeScale
    val vector = remember(imageVector, strokeScale) {
        HopIcons.withStrokeScale(imageVector, strokeScale)
    }
    Icon(
        imageVector = vector,
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}
