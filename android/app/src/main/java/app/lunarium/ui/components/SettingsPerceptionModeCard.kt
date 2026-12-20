package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

@Composable
fun SettingsPerceptionModeCard(
    mode: PerceptionMode,
    lang: AppLanguage,
    onModeChange: (PerceptionMode) -> Unit,
    onReplayWelcome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val copy = remember(lang) { welcomeAndModeCopyFor(lang) }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(copy.perceptionSectionTitle, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(copy.perceptionSectionSubtitle, color = LunariumColors.Muted.copy(alpha = 0.88f), fontSize = 11.5.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(9.dp))

            Surface(color = LunariumColors.Bg.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PerceptionMode.entries.forEach { entry ->
                        val selected = entry == mode
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable(role = Role.Tab) { if (!selected) { LunariumHaptics.tickSoftTap(view); onModeChange(entry) } }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = perceptionModeLabel(entry, lang),
                                color = if (selected) LunariumColors.AccentGold else LunariumColors.Muted,
                                fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            PerceptionOpticalPreviewStrip(mode = mode)
            Spacer(Modifier.height(8.dp))
            Text(perceptionModeDescription(mode, lang), color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = LunariumColors.Border)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onReplayWelcome() }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(copy.replayTitle, color = LunariumColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    Text(copy.replaySubtitle, color = LunariumColors.Muted, fontSize = 11.5.sp, lineHeight = 15.sp)
                }
                Icon(LunariumIcons.ChevronRight, contentDescription = null, tint = LunariumColors.AccentGold, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PerceptionOpticalPreviewStrip(mode: PerceptionMode) {
    val animSpec = tween<Float>(durationMillis = 380, easing = FastOutSlowInEasing)
    val sciW by animateFloatAsState(if (mode == PerceptionMode.SCIENCE) 1f else 0f, animSpec, label = "sciW")
    val rhyW by animateFloatAsState(if (mode == PerceptionMode.RHYTHM) 1f else 0f, animSpec, label = "rhyW")
    val mysW by animateFloatAsState(if (mode == PerceptionMode.MYSTIC) 1f else 0f, animSpec, label = "mysW")
    val pillBorder = Color(
        red = 0.54f * sciW + 0.85f * rhyW + 0.95f * mysW,
        green = 0.66f * sciW + 0.78f * rhyW + 0.70f * mysW,
        blue = 0.85f * sciW + 0.60f * rhyW + 0.30f * mysW,
        alpha = 0.36f * sciW + 0.40f * rhyW + 0.50f * mysW,
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(999.dp))
            .background(LunariumColors.Bg.copy(alpha = 0.72f)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val cx = w * 0.5f
            if (sciW > 0.01f) drawScienceOptics(w, h, cx, sciW)
            if (rhyW > 0.01f) drawRhythmWave(w, h, cx, rhyW)
            if (mysW > 0.01f) drawMysticStream(w, h, cx, mysW)
        }
        Surface(color = Color.Transparent, shape = RoundedCornerShape(999.dp), border = BorderStroke(1.dp, pillBorder), modifier = Modifier.fillMaxSize()) {}
    }
}

private fun DrawScope.drawScienceOptics(w: Float, h: Float, cx: Float, alpha: Float) {
    val silverBlue = Color(0xFF9CBCE8)
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, silverBlue.copy(alpha = 0.14f * alpha), Color.Transparent)))
    val axisY = h * 0.78f
    drawLine(silverBlue.copy(alpha = 0.32f * alpha), Offset(w * 0.05f, axisY), Offset(w * 0.95f, axisY), strokeWidth = 1.dp.toPx())
    for (i in 0..24) {
        val x = w * (0.06f + 0.88f * i / 24f)
        val major = i % 4 == 0
        val tickH = if (i == 12) 11.dp.toPx() else if (major) 7.dp.toPx() else 4.dp.toPx()
        drawLine(silverBlue.copy(alpha = (if (major) 0.78f else 0.40f) * alpha), Offset(x, axisY), Offset(x, axisY - tickH), strokeWidth = 1.dp.toPx())
    }
    listOf(0.28f * w, 0.72f * w).forEach { dx -> drawDiamond(dx, h * 0.34f, 2.7.dp.toPx(), LunariumColors.AccentSilver.copy(alpha = 0.88f * alpha)) }
    drawLine(Color(0xFFEAF1FF).copy(alpha = 0.95f * alpha), Offset(cx, h * 0.16f), Offset(cx, h * 0.86f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(Color(0xFFEAF1FF).copy(alpha = 0.95f * alpha), radius = 2.dp.toPx(), center = Offset(cx, h * 0.36f))
}

private fun DrawScope.drawRhythmWave(w: Float, h: Float, cx: Float, alpha: Float) {
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, LunariumColors.AccentGold.copy(alpha = 0.12f * alpha), Color.Transparent)))
    drawWaveBand(w, h, LunariumColors.AccentGold.copy(alpha = 0.26f * alpha), LunariumColors.AccentGold.copy(alpha = 0.88f * alpha)) { u ->
        h * (0.68f - 0.34f * exp(-((u - 0.5f) * 3.2f) * ((u - 0.5f) * 3.2f)) - 0.06f * sin(u * 2f * PI.toFloat()))
    }
    for (i in 0..18) {
        val u = 0.07f + 0.86f * i / 18f
        val env = exp(-((u - 0.5f) * 3.0f) * ((u - 0.5f) * 3.0f))
        val tickH = 4.dp.toPx() + 8.dp.toPx() * env
        drawLine(LunariumColors.AccentGold.copy(alpha = (0.35f + 0.5f * env) * alpha), Offset(w * u, h * 0.90f), Offset(w * u, h * 0.90f - tickH), strokeWidth = 1.1.dp.toPx())
    }
    drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.28f * alpha), radius = 7.dp.toPx(), center = Offset(cx, h * 0.34f))
    drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.96f * alpha), radius = 2.6.dp.toPx(), center = Offset(cx, h * 0.34f))
}

private fun DrawScope.drawMysticStream(w: Float, h: Float, cx: Float, alpha: Float) {
    val amberDeep = Color(0xFFD98E24); val amberBright = Color(0xFFFFDA7B)
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, amberDeep.copy(alpha = 0.22f * alpha), Color.Transparent)))
    drawWaveBand(w, h, amberDeep.copy(alpha = 0.28f * alpha), amberDeep.copy(alpha = 0.72f * alpha)) { u ->
        h * (0.72f - 0.28f * exp(-((u - 0.45f) * 2.8f) * ((u - 0.45f) * 2.8f)) - 0.10f * sin(u * 3f * PI.toFloat()))
    }
    drawWaveBand(w, h, amberBright.copy(alpha = 0.24f * alpha), amberBright.copy(alpha = 0.92f * alpha)) { u ->
        h * (0.64f - 0.36f * exp(-((u - 0.5f) * 3.4f) * ((u - 0.5f) * 3.4f)) + 0.06f * sin(u * 2.5f * PI.toFloat()))
    }
    for (i in 0..20) {
        val u = 0.06f + 0.88f * i / 20f
        val env = exp(-((u - 0.5f) * 2.8f) * ((u - 0.5f) * 2.8f))
        val tickH = 4.5.dp.toPx() + 9.5.dp.toPx() * env
        drawLine(amberBright.copy(alpha = 0.24f * alpha), Offset(w * u, h * 0.90f), Offset(w * u, h * 0.90f - tickH), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        drawLine(amberBright.copy(alpha = (0.45f + 0.5f * env) * alpha), Offset(w * u, h * 0.90f), Offset(w * u, h * 0.90f - tickH), strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
    }
    val flareY = h * 0.32f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0C8).copy(alpha = 0.72f * alpha), amberDeep.copy(alpha = 0.26f * alpha), Color.Transparent), Offset(cx, flareY), 14.dp.toPx()), 14.dp.toPx(), Offset(cx, flareY))
    drawDiamond(cx, flareY, 4.2.dp.toPx(), Color(0xFFFFF4D6).copy(alpha = 0.98f * alpha))
}

private fun DrawScope.drawWaveBand(w: Float, h: Float, fillColor: Color, strokeColor: Color, yAt: (Float) -> Float) {
    val linePath = Path(); val fillPath = Path()
    for (step in 0..36) {
        val u = step / 36f; val x = w * u; val y = yAt(u)
        if (step == 0) { linePath.moveTo(x, y); fillPath.moveTo(x, h); fillPath.lineTo(x, y) }
        else { linePath.lineTo(x, y); fillPath.lineTo(x, y) }
    }
    fillPath.lineTo(w, h); fillPath.close()
    drawPath(fillPath, Brush.verticalGradient(listOf(fillColor, Color.Transparent)))
    drawPath(linePath, strokeColor, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawDiamond(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply { moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close() }
    drawPath(p, color)
}
