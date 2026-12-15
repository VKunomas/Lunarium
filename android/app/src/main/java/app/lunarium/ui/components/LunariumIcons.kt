package app.lunarium.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object LunariumIcons {
    val MoonTab: ImageVector by lazy {
        vectorIcon("MoonTab") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(20.5f, 14.5f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.5f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 20.5f, 14.5f)
                close()
            }
        }
    }

    val CalendarTab: ImageVector by lazy {
        vectorIcon("CalendarTab") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 4f)
                horizontalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(6f)
                arcTo(2f, 2f, 0f, false, true, 5f, 4f)
                close()
                moveTo(16f, 2f)
                verticalLineTo(6f)
                moveTo(8f, 2f)
                verticalLineTo(6f)
                moveTo(3f, 10f)
                horizontalLineTo(21f)
            }
        }
    }

    val MyMoonTab: ImageVector by lazy {
        vectorIcon("MyMoonTab") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3f)
                lineTo(13.9f, 8.1f)
                lineTo(19.2f, 8.4f)
                lineTo(15.1f, 11.8f)
                lineTo(16.4f, 17f)
                lineTo(12f, 14f)
                lineTo(7.6f, 17f)
                lineTo(8.9f, 11.8f)
                lineTo(4.8f, 8.4f)
                lineTo(10.1f, 8.1f)
                close()
                moveTo(6f, 20.5f)
                curveTo(7.8f, 19.2f, 9.8f, 18.6f, 12f, 18.6f)
                curveTo(14.2f, 18.6f, 16.2f, 19.2f, 18f, 20.5f)
            }
        }
    }

    val MoonWorldTab: ImageVector by lazy {
        vectorIcon("MoonWorldTab") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                close()
                moveTo(3.5f, 12f)
                horizontalLineTo(20.5f)
                moveTo(12f, 3f)
                curveTo(14.6f, 5.8f, 14.6f, 18.2f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9.4f, 5.8f, 9.4f, 18.2f, 12f, 21f)
            }
        }
    }

    val SettingsGear: ImageVector by lazy {
        vectorIcon("SettingsGear") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                val cx = 12f
                val cy = 12f
                val rootR = 7.2f
                val tipR = 9.6f
                val degToRad = (PI / 180.0).toFloat()
                for (i in 0 until 8) {
                    val base = i * 45f
                    val a0 = (base - 13f) * degToRad
                    val a1 = (base - 7f) * degToRad
                    val a2 = (base + 7f) * degToRad
                    val a3 = (base + 13f) * degToRad
                    val x0 = cx + rootR * cos(a0)
                    val y0 = cy + rootR * sin(a0)
                    if (i == 0) moveTo(x0, y0) else lineTo(x0, y0)
                    lineTo(cx + tipR * cos(a1), cy + tipR * sin(a1))
                    lineTo(cx + tipR * cos(a2), cy + tipR * sin(a2))
                    lineTo(cx + rootR * cos(a3), cy + rootR * sin(a3))
                }
                close()
                moveTo(15.2f, 12f)
                arcTo(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 8.8f, 12f)
                arcTo(3.2f, 3.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 15.2f, 12f)
                close()
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vectorIcon("ChevronLeft") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(15f, 18f)
                lineTo(9f, 12f)
                lineTo(15f, 6f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        vectorIcon("ChevronRight") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }
    }

    private inline fun vectorIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
}
