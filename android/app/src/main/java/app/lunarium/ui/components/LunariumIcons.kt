package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LunariumColors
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

enum class LunariumArrowDirection { Left, Right, Up, Down, UpRight, DownRight }

@Composable
fun LunariumVectorArrow(
    direction: LunariumArrowDirection,
    color: Color,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 13.dp,
    strokeWidthDp: Dp = 1.55.dp,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val stroke = strokeWidthDp.toPx()
        val angleDeg = when (direction) {
            LunariumArrowDirection.Right -> 0f
            LunariumArrowDirection.DownRight -> 45f
            LunariumArrowDirection.Down -> 90f
            LunariumArrowDirection.Left -> 180f
            LunariumArrowDirection.Up -> -90f
            LunariumArrowDirection.UpRight -> -45f
        }
        rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
            val isDiag = direction == LunariumArrowDirection.UpRight || direction == LunariumArrowDirection.DownRight
            val xStart = if (isDiag) w * 0.22f else w * 0.16f
            val xTip = if (isDiag) w * 0.78f else w * 0.84f
            val xWing = if (isDiag) w * 0.46f else w * 0.52f
            val dy = if (isDiag) h * 0.28f else h * 0.29f
            drawLine(color, Offset(xStart, cy), Offset(xTip, cy), stroke, StrokeCap.Round)
            val head = Path().apply {
                moveTo(xWing, cy - dy)
                lineTo(xTip, cy)
                lineTo(xWing, cy + dy)
            }
            drawPath(head, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable
fun LunariumCardActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = LunariumColors.AccentGold.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.42f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leadingIcon != null) leadingIcon()
            Text(
                text = label,
                color = LunariumColors.AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            LunariumVectorArrow(
                direction = LunariumArrowDirection.Right,
                color = LunariumColors.AccentGold,
                sizeDp = 14.dp,
            )
        }
    }
}
