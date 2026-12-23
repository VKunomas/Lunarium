package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun Modifier.tarotWarmTextScrim(peakAlpha: Float): Modifier = drawBehind {
    val rx = size.width * 0.56f
    val ry = size.height * 0.72f
    if (rx <= 1f || ry <= 1f) return@drawBehind
    scale(scaleX = 1f, scaleY = ry / rx, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF140C07).copy(alpha = peakAlpha),
                    Color(0xFF1A0F08).copy(alpha = peakAlpha * 0.55f),
                    Color.Transparent,
                ),
                center = center,
                radius = rx,
            ),
            radius = rx,
            center = center,
        )
    }
}

/**
 * Spoiler-free closed Tarot card back with warm scrims, hold prompt feedback, and engraved back.
 */
@Composable
internal fun FoldedTarotFace(
    title: String,
    prompt: String,
    breathAlpha: Float,
    chargeProgress: Float,
    earlyReleaseProgress: Float,
    reducedMotion: Boolean,
) {
    val titleColor = Color(TAROT_TITLE_COLOR_HEX).copy(alpha = (0.97f + chargeProgress * 0.03f).coerceIn(0f, 1f))
    val promptFlash = evaluateTarotPromptFlash(earlyReleaseProgress)
    val promptScale = evaluateTarotPromptScale(earlyReleaseProgress, reducedMotion)
    val promptShakeDp = evaluateTarotPromptShakeOffsetDp(earlyReleaseProgress, reducedMotion)
    val promptColor = lerp(Color(TAROT_PROMPT_COLOR_HEX), Color(TAROT_PROMPT_FLASH_COLOR_HEX), promptFlash)
        .copy(alpha = (0.94f + promptFlash * 0.06f).coerceIn(0f, 1f))
    val textShadow = remember {
        Shadow(
            color = Color(0xFF0E0804).copy(alpha = TAROT_TEXT_SHADOW_ALPHA),
            offset = Offset(0f, TAROT_TEXT_SHADOW_OFFSET_Y_PX),
            blurRadius = TAROT_TEXT_SHADOW_BLUR_PX,
        )
    }
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 220.dp)) {
        LunarTarotCardBackCanvas(
            chargeProgress = chargeProgress,
            breathAlpha = breathAlpha,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier.align(Alignment.TopCenter).padding(start = 12.dp, end = 12.dp, top = 12.dp)
                .tarotWarmTextScrim(TAROT_TITLE_SCRIM_ALPHA)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Text(
                text = title.uppercase(),
                color = titleColor,
                fontSize = 10.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                style = TextStyle(shadow = textShadow),
            )
        }
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 10.dp)
                .graphicsLayer {
                    translationX = promptShakeDp * density
                    scaleX = promptScale
                    scaleY = promptScale
                }
                .tarotWarmTextScrim(TAROT_PROMPT_SCRIM_ALPHA)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Text(
                text = prompt,
                color = promptColor,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                style = TextStyle(shadow = textShadow),
            )
        }
    }
}

@Composable
internal fun TarotCardProgressBorder(chargeProgress: Float, modifier: Modifier = Modifier) {
    val borderPath = remember { Path() }
    val arcPath = remember { Path() }
    val measure = remember { PathMeasure() }
    Canvas(modifier = modifier) {
        val inset = 1.2.dp.toPx()
        val r = (18.dp.toPx() - inset).coerceAtLeast(0f)
        borderPath.reset()
        borderPath.addRoundRect(
            RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r, r)),
            Path.Direction.Clockwise,
        )
        measure.setPath(borderPath, forceClosed = true)
        val total = measure.length
        if (total <= 0f) return@Canvas
        val p = chargeProgress.coerceIn(0f, 1f)
        val stop = (total * p).coerceIn(0f, total)
        arcPath.reset()
        if (stop > 0f && measure.getSegment(0f, stop, arcPath, true)) {
            drawPath(arcPath, Color(0xFFFFD87A).copy(alpha = 0.24f + 0.24f * p), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            drawPath(arcPath, Color(0xFFFFE59E).copy(alpha = 0.55f + 0.35f * p), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            drawPath(arcPath, Color(0xFFFFF4CC).copy(alpha = 0.96f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }
        val tip = measure.getPosition(stop)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF4CC).copy(alpha = 0.85f), Color.Transparent), tip, 9.dp.toPx()), 9.dp.toPx(), tip)
        drawCircle(Color(0xFFFFFAEB), radius = 2.8.dp.toPx(), center = tip)
    }
}
