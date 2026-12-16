package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal data class CometPass(
    val passId: Int,
    val elapsed: Float,
    val dur: Float,
    val yFrac: Float,
    val dir: Float,
    val slope: Float,
    val bendFrac: Float,
    val ionLenDp: Float,
    val dustLenDp: Float,
) {
    val progress: Float get() = if (dur > 0f) (elapsed / dur).coerceIn(0f, 1f) else 0f
}

internal fun cometPassFade(progress: Float): Float =
    min(1f, min(progress / 0.08f, (1f - progress) / 0.08f)).coerceAtLeast(0f) * 0.94f

internal fun cometPassAt(sessionSec: Float): CometPass? {
    if (sessionSec < STARTUP_SPUTNIK_MORATORIUM_SEC) return null
    val rel = sessionSec - STARTUP_SPUTNIK_MORATORIUM_SEC
    val idx = (rel / RARE_EVENT_SLOT_SEC).toInt()
    if (idx % 2 == 0) return null
    val inSlot = rel - idx * RARE_EVENT_SLOT_SEC
    val rng = Random(idx * 12997L + 31337L)
    val dur = 20f + rng.nextFloat() * 6f
    if (inSlot >= dur) return null
    return CometPass(
        passId = idx + 1,
        elapsed = inSlot,
        dur = dur,
        yFrac = 0.14f + rng.nextFloat() * 0.34f,
        dir = -1f,
        slope = (rng.nextFloat() - 0.5f) * 0.14f,
        bendFrac = (if (rng.nextFloat() < 0.5f) -1f else 1f) * (0.025f + rng.nextFloat() * 0.045f),
        ionLenDp = 115f + rng.nextFloat() * 35f,
        dustLenDp = 85f + rng.nextFloat() * 30f,
    )
}

internal fun DrawScope.drawCometPass(pass: CometPass) {
    val k = pass.progress
    val fade = cometPassFade(k)
    if (fade <= 0.005f) return

    fun posAt(t: Float): Offset {
        val margin = 165f * density
        val x = if (pass.dir > 0f) -margin + t * (size.width + 2f * margin) else size.width + margin - t * (size.width + 2f * margin)
        val y = size.height * pass.yFrac + pass.slope * (x - size.width * 0.5f) + size.height * pass.bendFrac * sin(PI.toFloat() * t)
        return Offset(x, y)
    }

    val t0 = max(0f, k - 0.002f)
    val t1 = min(1f, t0 + 0.004f)
    val p = posAt(k)
    val a = posAt(t0)
    val b = posAt(t1)
    val angDeg = atan2(b.y - a.y, b.x - a.x) * (180f / PI.toFloat())

    val ionLen = pass.ionLenDp * density
    val dustLen = pass.dustLenDp * density
    val dustAngleRad = 0.21f
    val dustEndX = -dustLen * cos(dustAngleRad)
    val dustEndY = dustLen * sin(dustAngleRad)

    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        val w0 = 2.6f * density
        val wMid = 9.5f * density
        val wTip = 1.4f * density
        val dustPath = Path().apply {
            moveTo(0f, -w0)
            quadraticTo(dustEndX * 0.46f, dustEndY * 0.34f - wMid, dustEndX, dustEndY - wTip)
            lineTo(dustEndX, dustEndY + wTip)
            quadraticTo(dustEndX * 0.46f, dustEndY * 0.34f + wMid, 0f, w0)
            close()
        }
        drawPath(
            path = dustPath,
            brush = Brush.linearGradient(
                0.00f to Color(0xFFFFFAF0).copy(alpha = 0.42f * fade),
                0.34f to Color(0xFFF3EBDC).copy(alpha = 0.22f * fade),
                0.72f to Color(0xFFE6DEC9).copy(alpha = 0.07f * fade),
                1.00f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(dustEndX, dustEndY),
            ),
        )

        drawLine(
            brush = Brush.linearGradient(
                0.00f to Color(0xFFCDE8FF).copy(alpha = 0.32f * fade),
                0.40f to Color(0xFF9ACFFF).copy(alpha = 0.13f * fade),
                1.00f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(-ionLen, 0f),
            ),
            start = Offset.Zero,
            end = Offset(-ionLen, 0f),
            strokeWidth = 5.0f * density,
            cap = StrokeCap.Round,
        )
        drawLine(
            brush = Brush.linearGradient(
                0.00f to Color(0xFFF5FAFF).copy(alpha = 0.78f * fade),
                0.32f to Color(0xFFBFE2FF).copy(alpha = 0.32f * fade),
                0.76f to Color(0xFF90C8FF).copy(alpha = 0.08f * fade),
                1.00f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(-ionLen, 0f),
            ),
            start = Offset.Zero,
            end = Offset(-ionLen, 0f),
            strokeWidth = 1.7f * density,
            cap = StrokeCap.Round,
        )

        val comaR = 13.5f * density
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color(0xFFFFFDF8).copy(alpha = 0.94f * fade),
                0.24f to Color(0xFFDCEEFF).copy(alpha = 0.48f * fade),
                0.58f to Color(0xFF9CD0FF).copy(alpha = 0.15f * fade),
                1.00f to Color.Transparent,
                center = Offset.Zero,
                radius = comaR,
            ),
            radius = comaR,
            center = Offset.Zero,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.98f * fade),
            radius = 2.1f * density,
            center = Offset.Zero,
        )
    }
}
