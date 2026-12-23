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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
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
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

@Composable
fun SettingsPerceptionModeCard(
    mode: PerceptionMode,
    lang: AppLanguage,
    onModeChange: (PerceptionMode) -> Unit,
    onReplayWelcome: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalSettingsTheme.current.accent,
    border: Color = LocalSettingsTheme.current.border,
) {
    val theme = LocalSettingsTheme.current
    val view = LocalView.current
    val copy = remember(lang) { welcomeAndModeCopyFor(lang) }

    Surface(
        color = theme.cardGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(copy.perceptionSectionTitle, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(copy.perceptionSectionSubtitle, color = LunariumColors.Muted.copy(alpha = 0.88f), fontSize = 11.5.sp, lineHeight = 15.5.sp)
            Spacer(Modifier.height(9.dp))

            Surface(color = theme.trackBg, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, border), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PerceptionMode.entries.forEach { entry ->
                        val selected = entry == mode
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                                .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
                                .then(if (selected) Modifier.border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp)) else Modifier)
                                .clickable(role = Role.Tab) { if (!selected) { LunariumHaptics.tickSoftTap(view); onModeChange(entry) } }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = perceptionModeLabel(entry, lang),
                                color = if (selected) accent else LunariumColors.Muted,
                                fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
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
            HorizontalDivider(color = border)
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
                Icon(LunariumIcons.ChevronRight, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PerceptionOpticalPreviewStrip(mode: PerceptionMode) {
    val theme = LocalSettingsTheme.current
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val animSpec = tween<Float>(durationMillis = if (reducedMotion) 0 else SETTINGS_THEME_TWEEN_MS, easing = FastOutSlowInEasing)
    val sciW by animateFloatAsState(if (mode == PerceptionMode.SCIENCE) 1f else 0f, animSpec, label = "sciW")
    val rhyW by animateFloatAsState(if (mode == PerceptionMode.RHYTHM) 1f else 0f, animSpec, label = "rhyW")
    val mysW by animateFloatAsState(if (mode == PerceptionMode.MYSTIC) 1f else 0f, animSpec, label = "mysW")
    val sciB = settingsThemeFor(PerceptionMode.SCIENCE).border
    val rhyB = settingsThemeFor(PerceptionMode.RHYTHM).border
    val mysB = settingsThemeFor(PerceptionMode.MYSTIC).border
    val viewportShape = RoundedCornerShape(14.dp)
    val pillBorder = Color(
        red = (sciB.red * sciW + rhyB.red * rhyW + mysB.red * mysW).coerceIn(0f, 1f),
        green = (sciB.green * sciW + rhyB.green * rhyW + mysB.green * mysW).coerceIn(0f, 1f),
        blue = (sciB.blue * sciW + rhyB.blue * rhyW + mysB.blue * mysW).coerceIn(0f, 1f),
        alpha = (0.34f * sciW + 0.38f * rhyW + 0.44f * mysW).coerceIn(0f, 1f),
    )
    Box(
        modifier = Modifier.fillMaxWidth().height(46.dp).clip(viewportShape)
            .background(Brush.verticalGradient(listOf(theme.previewTop, theme.previewBottom))),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val cx = w * 0.5f
            if (sciW > 0.01f) drawScienceOptics(w, h, cx, sciW)
            if (rhyW > 0.01f) drawRhythmWave(w, h, cx, rhyW)
            if (mysW > 0.01f) drawMysticStream(w, h, cx, mysW)
            // Subtle top specular rim shimmer unifying the optical viewport
            drawLine(
                brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent)),
                start = Offset(w * 0.14f, 0.75.dp.toPx()),
                end = Offset(w * 0.86f, 0.75.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
        }
        Surface(color = Color.Transparent, shape = viewportShape, border = BorderStroke(1.dp, pillBorder), modifier = Modifier.fillMaxSize()) {}
    }
}

private fun DrawScope.drawScienceOptics(w: Float, h: Float, cx: Float, alpha: Float) {
    val silverBlue = Color(0xFF9CBCE8); val iceCore = Color(0xFFEAF1FF)
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, silverBlue.copy(alpha = 0.14f * alpha), Color.Transparent)))
    val axisY = h * 0.78f
    drawLine(silverBlue.copy(alpha = 0.34f * alpha), Offset(w * 0.05f, axisY), Offset(w * 0.95f, axisY), strokeWidth = 0.9.dp.toPx())
    for (i in 0..32) {
        val x = w * (0.06f + 0.88f * i / 32f)
        val major = i % 8 == 0; val mid = i % 4 == 0
        val tickH = if (i == 16) 9.dp.toPx() else if (major) 6.5.dp.toPx() else if (mid) 4.2.dp.toPx() else 2.5.dp.toPx()
        val tickA = if (major) 0.72f else if (mid) 0.44f else 0.26f
        drawLine(silverBlue.copy(alpha = tickA * alpha), Offset(x, axisY), Offset(x, axisY - tickH), strokeWidth = 0.85.dp.toPx())
    }
    // Delicate astronomical orbital arc
    val p0 = Offset(w * 0.08f, h * 0.74f); val p1 = Offset(cx, h * 0.02f); val p2 = Offset(w * 0.92f, h * 0.74f)
    val orbit = Path().apply { moveTo(p0.x, p0.y); quadraticTo(p1.x, p1.y, p2.x, p2.y) }
    drawPath(orbit, silverBlue.copy(alpha = 0.56f * alpha), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
    fun orbitAt(u: Float): Offset {
        val m = 1f - u
        return Offset(m * m * p0.x + 2f * m * u * p1.x + u * u * p2.x, m * m * p0.y + 2f * m * u * p1.y + u * u * p2.y)
    }
    // Optical bloom + center zenith meridian hairline
    val apex = orbitAt(0.5f)
    drawCircle(Brush.radialGradient(listOf(iceCore.copy(alpha = 0.30f * alpha), silverBlue.copy(alpha = 0.12f * alpha), Color.Transparent), apex, 18.dp.toPx()), 18.dp.toPx(), apex)
    drawLine(Brush.verticalGradient(listOf(Color.Transparent, iceCore.copy(alpha = 0.52f * alpha), Color.Transparent)), Offset(cx, h * 0.10f), Offset(cx, h * 0.88f), strokeWidth = 0.9.dp.toPx())
    // Tangent vector at u = 0.64 along the orbital arc
    val tU = 0.64f; val tp = orbitAt(tU)
    val dx = 2f * (1f - tU) * (p1.x - p0.x) + 2f * tU * (p2.x - p1.x)
    val dy = 2f * (1f - tU) * (p1.y - p0.y) + 2f * tU * (p2.y - p1.y)
    val len = hypot(dx, dy).coerceAtLeast(1f); val half = 22.dp.toPx()
    val tStart = Offset(tp.x - dx / len * half, tp.y - dy / len * half)
    val tEnd = Offset(tp.x + dx / len * half, tp.y + dy / len * half)
    drawLine(iceCore.copy(alpha = 0.78f * alpha), tStart, tEnd, strokeWidth = 1.dp.toPx(), cap = StrokeCap.Round)
    drawCircle(iceCore.copy(alpha = 0.85f * alpha), radius = 1.4.dp.toPx(), center = tEnd)
    // Calibrated orbital node markers
    drawDiamond(orbitAt(0.24f).x, orbitAt(0.24f).y, 2.3.dp.toPx(), silverBlue.copy(alpha = 0.82f * alpha))
    drawCircle(silverBlue.copy(alpha = 0.62f * alpha), radius = 4.6.dp.toPx(), center = apex, style = Stroke(width = 0.9.dp.toPx()))
    drawCircle(iceCore.copy(alpha = 0.96f * alpha), radius = 2.1.dp.toPx(), center = apex)
    drawCircle(iceCore.copy(alpha = 0.92f * alpha), radius = 1.9.dp.toPx(), center = tp)
    drawCircle(silverBlue.copy(alpha = 0.55f * alpha), radius = 3.8.dp.toPx(), center = tp, style = Stroke(width = 0.8.dp.toPx()))
}

private fun DrawScope.drawRhythmWave(w: Float, h: Float, cx: Float, alpha: Float) {
    val champagne = Color(0xFFEAD4A2); val sapphireWave = Color(0xFF8AA8D4); val creamCore = Color(0xFFFFF4DC)
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, champagne.copy(alpha = 0.13f * alpha), Color.Transparent)))
    drawLine(sapphireWave.copy(alpha = 0.16f * alpha), Offset(w * 0.05f, h * 0.64f), Offset(w * 0.95f, h * 0.64f), strokeWidth = 0.8.dp.toPx())
    val primaryY: (Float) -> Float = { u ->
        val bell = exp(-((u - 0.5f) * 2.9f).pow(2))
        h * (0.64f - 0.28f * bell - 0.08f * sin(u * 2.6f * PI.toFloat()))
    }
    val secondaryY: (Float) -> Float = { u ->
        val bell = exp(-((u - 0.52f) * 2.4f).pow(2))
        h * (0.68f - 0.18f * bell + 0.09f * sin(u * 2.2f * PI.toFloat() + 0.8f))
    }
    // Subtle sapphire-gold counter-wave behind the primary tide
    drawWaveBand(w, h, sapphireWave.copy(alpha = 0.16f * alpha), sapphireWave.copy(alpha = 0.52f * alpha), 1.1.dp.toPx(), secondaryY)
    // Primary living champagne lunar tide wave
    drawWaveBand(w, h, champagne.copy(alpha = 0.28f * alpha), champagne.copy(alpha = 0.92f * alpha), 1.6.dp.toPx(), primaryY)
    // Restrained rhythmic pulse ticks along lower horizon
    for (i in 0..20) {
        val u = 0.08f + 0.84f * i / 20f
        val env = exp(-((u - 0.5f) * 3.0f).pow(2))
        val tickH = 2.5.dp.toPx() + 5.dp.toPx() * env
        drawLine(champagne.copy(alpha = (0.20f + 0.36f * env) * alpha), Offset(w * u, h * 0.92f), Offset(w * u, h * 0.92f - tickH), strokeWidth = 0.9.dp.toPx(), cap = StrokeCap.Round)
    }
    // Slender luminous "today" vertical marker
    drawLine(Brush.verticalGradient(listOf(Color.Transparent, champagne.copy(alpha = 0.72f * alpha), Color.Transparent)), Offset(cx, h * 0.08f), Offset(cx, h * 0.92f), strokeWidth = 1.dp.toPx())
    // Soft glowing inflection pearls on flanks + main crest pearl at center
    listOf(0.24f, 0.76f).forEach { u ->
        val p = Offset(w * u, primaryY(u))
        drawCircle(champagne.copy(alpha = 0.28f * alpha), radius = 4.6.dp.toPx(), center = p)
        drawCircle(creamCore.copy(alpha = 0.90f * alpha), radius = 1.7.dp.toPx(), center = p)
    }
    val crest = Offset(cx, primaryY(0.5f))
    drawCircle(Brush.radialGradient(listOf(creamCore.copy(alpha = 0.48f * alpha), champagne.copy(alpha = 0.16f * alpha), Color.Transparent), crest, 11.dp.toPx()), 11.dp.toPx(), crest)
    drawCircle(creamCore.copy(alpha = 0.98f * alpha), radius = 2.6.dp.toPx(), center = crest)
}

private fun DrawScope.drawMysticStream(w: Float, h: Float, cx: Float, alpha: Float) {
    val amberDeep = Color(0xFFD99543); val amberWarm = Color(0xFFF0C982); val ivoryCore = Color(0xFFFFF2D1)
    val moonCenter = Offset(cx, h * 0.42f)
    // Warm sanctuary radial halo behind the crescent
    drawCircle(Brush.radialGradient(listOf(amberWarm.copy(alpha = 0.28f * alpha), amberDeep.copy(alpha = 0.12f * alpha), Color.Transparent), moonCenter, h * 1.15f), h * 1.15f, moonCenter)
    // Tranquil sanctuary dome arch + whisper interior gradient
    val domeLine = Path().apply { moveTo(w * 0.04f, h * 0.88f); quadraticTo(cx, -h * 0.14f, w * 0.96f, h * 0.88f) }
    val domeFill = Path().apply { addPath(domeLine); lineTo(w * 0.96f, h); lineTo(w * 0.04f, h); close() }
    drawPath(domeFill, Brush.verticalGradient(listOf(amberWarm.copy(alpha = 0.10f * alpha), Color.Transparent)))
    drawPath(domeLine, amberWarm.copy(alpha = 0.36f * alpha), style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round))
    // Subtle sacred-geometry inner arc
    val innerArc = Path().apply { moveTo(w * 0.22f, h * 0.92f); quadraticTo(cx, h * 0.42f, w * 0.78f, h * 0.92f) }
    drawPath(innerArc, amberDeep.copy(alpha = 0.28f * alpha), style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round))
    drawLine(Brush.verticalGradient(listOf(Color.Transparent, amberWarm.copy(alpha = 0.26f * alpha), Color.Transparent)), Offset(cx, h * 0.06f), Offset(cx, h * 0.94f), strokeWidth = 0.7.dp.toPx())
    // Drifting golden constellation sparks linked by whisper-thin warm filaments
    val leftStars = listOf(Offset(w * 0.14f, h * 0.64f), Offset(w * 0.25f, h * 0.36f), Offset(w * 0.36f, h * 0.56f))
    val rightStars = listOf(Offset(w * 0.64f, h * 0.54f), Offset(w * 0.75f, h * 0.32f), Offset(w * 0.86f, h * 0.62f))
    for (i in 0 until leftStars.lastIndex) {
        drawLine(amberWarm.copy(alpha = 0.28f * alpha), leftStars[i], leftStars[i + 1], strokeWidth = 0.7.dp.toPx())
        drawLine(amberWarm.copy(alpha = 0.28f * alpha), rightStars[i], rightStars[i + 1], strokeWidth = 0.7.dp.toPx())
    }
    (leftStars + rightStars).forEachIndexed { idx, p ->
        drawCircle(amberWarm.copy(alpha = 0.22f * alpha), radius = 3.8.dp.toPx(), center = p)
        if (idx == 1 || idx == 4) drawDiamond(p.x, p.y, 2.3.dp.toPx(), ivoryCore.copy(alpha = 0.92f * alpha))
        else drawCircle(ivoryCore.copy(alpha = 0.84f * alpha), radius = 1.35.dp.toPx(), center = p)
    }
    // Delicate crescent-moon silhouette with soft amber corona
    val r = 8.4.dp.toPx(); val innerRx = r * 0.44f
    val mx = moonCenter.x; val my = moonCenter.y
    val crescent = Path().apply {
        arcTo(Rect(mx - r, my - r, mx + r, my + r), -90f, 180f, false)
        arcTo(Rect(mx - innerRx, my - r, mx + innerRx, my + r), 90f, -180f, false)
        close()
    }
    rotate(-18f, moonCenter) {
        drawPath(crescent, amberWarm.copy(alpha = 0.28f * alpha), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        drawPath(crescent, Brush.verticalGradient(listOf(ivoryCore.copy(alpha = 0.98f * alpha), amberWarm.copy(alpha = 0.88f * alpha)), my - r, my + r))
    }
}

private fun DrawScope.drawWaveBand(w: Float, h: Float, fillColor: Color, strokeColor: Color, strokeWidth: Float, yAt: (Float) -> Float) {
    val linePath = Path(); val fillPath = Path()
    for (step in 0..40) {
        val u = step / 40f; val x = w * u; val y = yAt(u)
        if (step == 0) { linePath.moveTo(x, y); fillPath.moveTo(x, h); fillPath.lineTo(x, y) }
        else { linePath.lineTo(x, y); fillPath.lineTo(x, y) }
    }
    fillPath.lineTo(w, h); fillPath.close()
    drawPath(fillPath, Brush.verticalGradient(listOf(fillColor, Color.Transparent)))
    drawPath(linePath, strokeColor, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
}

private fun DrawScope.drawDiamond(cx: Float, cy: Float, r: Float, color: Color) {
    val p = Path().apply { moveTo(cx, cy - r); lineTo(cx + r, cy); lineTo(cx, cy + r); lineTo(cx - r, cy); close() }
    drawPath(p, color)
}
