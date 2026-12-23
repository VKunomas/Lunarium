package app.lunarium.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun MoonTimeResonanceDial(
    nowMillis: Long, shownMillis: Long, info: MoonInfo, offsetDays: Double,
    isDragging: Boolean, isReturning: Boolean, strings: LunariumStrings,
    birthPhase: Double?, auraGain: Float, perceptionMode: PerceptionMode,
    resonanceSnapshot: PersonalResonanceSnapshot?, peakOffsets: List<Double>,
    onOpenMyMoon: () -> Unit, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit,
    onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
    glideOverlay: (@Composable () -> Unit)? = null,
) {
    var dialWidthPx by remember { mutableFloatStateOf(0f) }
    var activeDrag by remember { mutableStateOf(false) }
    val isActive = isDragging || isReturning || abs(offsetDays) >= 0.05
    val headerAlpha by animateFloatAsState(if (isActive) 0.96f else 0.72f, tween(200), label = "dialHeader")
    val hintAlpha by animateFloatAsState(if (isDragging || abs(offsetDays) > 0.05) 0f else 0.56f, tween(200), label = "dialHint")
    val showScrubReadout = isDragging && perceptionMode.showPersonalResonance && resonanceSnapshot != null
    val scrubAlpha by animateFloatAsState(if (showScrubReadout) 0.98f else 0f, tween(180), label = "dialScrubReadout")
    val hintText = if (strings.lang == AppLanguage.RU) "Листайте время" else "Scrub time"
    val scrubDir = resonanceSnapshot?.nearestPeakDirection ?: 0
    val scrubText = if (perceptionMode.showPersonalResonance && resonanceSnapshot != null) {
        val pct = resonanceSnapshot.alignmentPercent
        if (scrubDir == 0) "✦ $pct%" else "$pct%"
    } else null
    val shape = RoundedCornerShape(20.dp)
    val dialPxPerDay = (dialWidthPx / 3.5f).coerceAtLeast(48f)
    val textMeasurer = rememberTextMeasurer()
    val labelCal = remember { Calendar.getInstance() }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.fillMaxWidth()) {
        DockedDateHeader(shownMillis, info, offsetDays, isActive, headerAlpha, strings)
        when {
            glideOverlay != null -> glideOverlay()
            perceptionMode == PerceptionMode.SCIENCE || (resonanceSnapshot != null && perceptionMode.showPersonalResonance) -> {
                PersonalResonanceWhisperLink(resonanceSnapshot, perceptionMode, strings.lang, onOpenMyMoon, shownMillis = shownMillis, info = info)
                Spacer(Modifier.height(3.dp))
            }
            else -> Spacer(Modifier.height(5.dp))
        }
        Box(
            modifier = Modifier.fillMaxWidth(0.86f).height(46.dp).clip(shape).background(LunariumColors.SurfaceGlass)
                .border(0.85.dp, LunariumColors.Border, shape).onSizeChanged { dialWidthPx = it.width.toFloat() }
                .horizontalScrub(dialPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val dayPx = (size.width / 3.5f).coerceAtLeast(20f)
                val subStepPx = dayPx * 0.125f
                val center = size.width * 0.5f
                val shiftPx = (-offsetDays * dayPx).toFloat()
                val pad = 10.dp.toPx()
                val fadeW = 24.dp.toPx()
                val usableW = (size.width - 2f * pad).coerceAtLeast(1f)
                val isScience = perceptionMode == PerceptionMode.SCIENCE
                val isMystic = perceptionMode == PerceptionMode.MYSTIC
                val densities = if (!isScience && birthPhase != null && auraGain > 0f) {
                    sampleRulerDensities(nowMillis, birthPhase, dayPx, center, shiftPx, pad, usableW).also {
                        drawGoldenResonanceField(it, peakOffsets, isMystic, dayPx, center, shiftPx, pad, fadeW, usableW)
                    }
                } else {
                    if (isScience) drawScienceBeamAndSyzygies(shownMillis, dayPx, center, pad, fadeW)
                    null
                }
                val dMin = densities?.minOrNull() ?: 0f
                val dMax = densities?.maxOrNull() ?: 0f
                val minIdx = floor((pad - center - shiftPx) / subStepPx).toInt()
                val maxIdx = floor((size.width - pad - center - shiftPx) / subStepPx).toInt() + 1
                val promptFadeW = 22.dp.toPx()
                val promptFadeStrength = (hintAlpha / 0.56f).coerceIn(0f, 1f)
                val activeClearStrength = maxOf(promptFadeStrength, scrubAlpha)
                val activeClearR = if (promptFadeStrength >= scrubAlpha) 66.dp.toPx() else 36.dp.toPx()
                val baseY = size.height - 2.dp.toPx()
                for (i in minIdx..maxIdx) {
                    val x = center + shiftPx + i * subStepPx
                    if (x < pad || x > size.width - pad) continue
                    val edgeFade = ((x - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - x) / fadeW).coerceIn(0f, 1f)
                    val isDay = i % 8 == 0
                    val d = if (densities != null) interpolateDensity(densities, ((x - pad) / usableW).coerceIn(0f, 1f)) else 0f
                    val globalWarmth = warmthFromDensity(d)
                    val tickW = if (densities != null) tickWarmth(d, dMin, dMax) else 0f
                    val h = when {
                        isScience -> if (isDay) 10.dp.toPx() else 5.dp.toPx()
                        isMystic -> if (isDay) (4.0f + 14.0f * d).dp.toPx() else (3.2f + 11.8f * d).dp.toPx()
                        else -> if (isDay) (4.2f + 11.8f * d).dp.toPx() else (3.0f + 10.5f * d).dp.toPx()
                    }
                    val tickColor = if (isScience) lerp(LunariumColors.AccentSilver, Color(0xFFB8D4F8), 0.35f) else silverToGoldTickColor(tickW, isDay, isMystic)
                    val a = when {
                        isScience -> (if (isDay) 0.34f else 0.16f) * edgeFade
                        else -> {
                            val lowA = if (isDay) 0.50f else 0.36f
                            val highA = if (isDay) (if (isMystic) 0.94f else 0.90f) else (if (isMystic) 0.80f else 0.74f)
                            (lowA + (highA - lowA) * tickW) * edgeFade
                        }
                    }
                    val strokeW = (if (isScience) (if (isDay) 1.25.dp else 0.95.dp) else if (isDay) 1.8.dp else 1.35.dp).toPx()
                    if (isMystic && globalWarmth > 0.12f) {
                        drawLine(Color(0xFFFFDA7B).copy(alpha = 0.18f * globalWarmth * edgeFade), Offset(x, size.height - h), Offset(x, baseY), 3.2.dp.toPx(), StrokeCap.Round)
                    }
                    drawLine(tickColor.copy(alpha = a.coerceAtMost(0.96f)), Offset(x, size.height - h), Offset(x, baseY), strokeW, StrokeCap.Round)
                    if (isDay) {
                        val dayIdx = i / 8
                        labelCal.timeInMillis = nowMillis + (dayIdx * MoonEphemerisTables.MS_PER_DAY).roundToLong()
                        val dom = labelCal.get(Calendar.DAY_OF_MONTH)
                        val label = if (dom == 1) "$dom ${shortMonthLabel(labelCal.get(Calendar.MONTH), strings.lang)}" else "$dom"
                        val centerClear = 1f - activeClearStrength * (1f - ((abs(x - center) - activeClearR) / promptFadeW).coerceIn(0f, 1f))
                        val labelAlpha = (if (isActive) 0.58f else 0.34f) * edgeFade * centerClear
                        if (labelAlpha > 0.02f) {
                            val layout = textMeasurer.measure(label, TextStyle(fontSize = 10.sp, fontWeight = if (dayIdx == 0) FontWeight.SemiBold else FontWeight.Normal))
                            val todayCol = if (isScience) Color(0xFFB8D4F8) else lerp(Color(0xFFB4C2D6), LunariumColors.ScrubGold, tickW)
                            val col = if (dayIdx == 0) todayCol.copy(alpha = (labelAlpha * 1.25f).coerceAtMost(0.88f)) else LunariumColors.AccentSilver.copy(alpha = labelAlpha)
                            drawText(layout, color = col, topLeft = Offset(x - layout.size.width * 0.5f, 5.dp.toPx()))
                        }
                    }
                }
                val centerD = if (densities != null) interpolateDensity(densities, ((center - pad) / usableW).coerceIn(0f, 1f)) else 0f
                val centerGlobalW = warmthFromDensity(centerD)
                val centerW = if (densities != null) tickWarmth(centerD, dMin, dMax) else 0f
                if (isMystic && centerGlobalW > 0.04f) {
                    val glowC = Offset(center, size.height - 9.dp.toPx())
                    val glowCol = lerp(Color(0xFFDFCFA6), Color(0xFFE9C46A), centerGlobalW)
                    drawCircle(Brush.radialGradient(listOf(glowCol.copy(alpha = 0.26f * centerGlobalW), Color.Transparent), glowC, 18.dp.toPx()), 18.dp.toPx(), glowC)
                }
                val needleCol = when {
                    isScience -> Color(0xFFD2E4FF)
                    else -> silverToGoldTickColor(centerW, isDay = true, isMystic = isMystic).let { if (centerGlobalW > 0.5f && isMystic) lerp(it, Color(0xFFFFE79E), (centerGlobalW - 0.5f) * 2f) else it }
                }
                drawLine(needleCol.copy(alpha = if (isActive) 0.94f else 0.72f), Offset(center, size.height - 17.dp.toPx()), Offset(center, baseY), 1.6.dp.toPx(), StrokeCap.Round)
            }
            if (hintAlpha > 0.01f) {
                val hintCol = LunariumColors.AccentSilver.copy(alpha = hintAlpha)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    LunariumVectorArrow(direction = LunariumArrowDirection.Left, color = hintCol, sizeDp = 10.dp, strokeWidthDp = 1.4.dp)
                    Text(hintText, color = hintCol, fontSize = 11.5.sp, maxLines = 1)
                    LunariumVectorArrow(direction = LunariumArrowDirection.Right, color = hintCol, sizeDp = 10.dp, strokeWidthDp = 1.4.dp)
                }
            }
            if (scrubAlpha > 0.01f && scrubText != null) {
                val scrubCol = LunariumColors.AccentGold.copy(alpha = scrubAlpha)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(LunariumColors.BgMid.copy(alpha = 0.72f * scrubAlpha)).padding(horizontal = 8.dp, vertical = 1.dp),
                ) {
                    if (scrubDir < 0) WhisperVectorArrow(color = scrubCol, pointsLeft = true, sizeDp = 11.dp)
                    Text(scrubText, color = scrubCol, style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"), maxLines = 1)
                    if (scrubDir > 0) WhisperVectorArrow(color = scrubCol, pointsLeft = false, sizeDp = 11.dp)
                }
            }
        }
    }
}

private fun sampleRulerDensities(nowMillis: Long, birthPhase: Double, dayPx: Float, center: Float, shiftPx: Float, pad: Float, usableW: Float): FloatArray =
    FloatArray(25) { idx -> PersonalResonanceMath.rulerDensityAt(birthPhase, nowMillis + (((pad + usableW * (idx / 24f) - center - shiftPx) / dayPx) * MoonEphemerisTables.MS_PER_DAY).roundToLong()) }

private fun interpolateDensity(densities: FloatArray, normX: Float): Float {
    val scaled = normX.coerceIn(0f, 1f) * densities.lastIndex
    val i0 = floor(scaled).toInt().coerceIn(0, densities.lastIndex)
    val t = scaled - i0
    return densities[i0] * (1f - t) + densities[(i0 + 1).coerceAtMost(densities.lastIndex)] * t
}

private fun DrawScope.drawScienceBeamAndSyzygies(shownMillis: Long, dayPx: Float, center: Float, pad: Float, fadeW: Float) {
    drawRect(
        brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF9AC0F5).copy(alpha = 0.08f))),
        topLeft = Offset(0f, size.height * 0.42f),
        size = Size(size.width, size.height * 0.58f),
    )
    val beamC = Offset(center, size.height * 0.65f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF9AC0F5).copy(alpha = 0.22f), Color(0xFFB8D4F8).copy(alpha = 0.06f), Color.Transparent), beamC, 26.dp.toPx()), 26.dp.toPx(), beamC)
    val baseY = size.height - 2.dp.toPx()
    for (q in 0..3) {
        val px = center + (((MoonCalculator.phaseNear(shownMillis, q) - shownMillis).toDouble() / MoonEphemerisTables.MS_PER_DAY) * dayPx).toFloat()
        if (px < pad || px > size.width - pad) continue
        val edgeFade = ((px - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - px) / fadeW).coerceIn(0f, 1f)
        drawLine(Color(0xFFDCE8FA).copy(alpha = 0.82f * edgeFade), Offset(px, size.height - 13.5.dp.toPx()), Offset(px, baseY), 1.35.dp.toPx(), StrokeCap.Round)
    }
}

internal fun warmthFromDensity(d: Float): Float {
    val t = ((d - 0.504f) / 0.346f).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun localTickDirectionalProgress(d: Float, dMin: Float, dMax: Float): Float {
    val span = (dMax - dMin).coerceAtLeast(0.06f)
    val t = ((d - dMin) / span).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun tickWarmth(d: Float, dMin: Float, dMax: Float): Float {
    val globalWarmth = warmthFromDensity(d)
    val localRise = localTickDirectionalProgress(d, dMin, dMax)
    return (globalWarmth + localRise * 0.52f * (1f - globalWarmth)).coerceIn(0f, 1f)
}

internal fun silverToGoldTickColor(warmth: Float, isDay: Boolean, isMystic: Boolean): Color {
    val baseSilver = if (isDay) Color(0xFFB4C2D6) else Color(0xFF8F9EB8)
    val champagne = Color(0xFFDFCFA6)
    val warmGold = if (isMystic) Color(0xFFFFDA7B) else Color(0xFFF3D47E)
    return if (warmth < 0.5f) lerp(baseSilver, champagne, warmth * 2f) else lerp(champagne, warmGold, (warmth - 0.5f) * 2f)
}

private fun DrawScope.drawGoldenResonanceField(
    densities: FloatArray, peakOffsets: List<Double>, isMystic: Boolean,
    dayPx: Float, center: Float, shiftPx: Float, pad: Float, fadeW: Float, usableW: Float,
) {
    val auraScale = if (isMystic) 1.24f else 0.92f
    val warmWash = if (isMystic) Color(0xFFD9953B) else Color(0xFFE9C46A)
    val warmRibbon = if (isMystic) Color(0xFFF6D580) else Color(0xFFF3D47E)
    val dMin = densities.minOrNull() ?: 0f
    val span = ((densities.maxOrNull() ?: 0f) - dMin).coerceAtLeast(0.02f)
    val edgeStops = Array(densities.size) { 0f to Color.Transparent }
    val warmStops = Array(densities.size) { 0f to Color.Transparent }
    for (idx in densities.indices) {
        val x = pad + usableW * (idx / 24f)
        val d = densities[idx]
        val w = warmthFromDensity(d)
        val rise = ((d - dMin) / span).coerceIn(0f, 1f)
        val edgeFade = ((x - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - x) / fadeW).coerceIn(0f, 1f)
        val stop = (x / size.width).coerceIn(0f, 1f)
        val dirColor = lerp(Color(0xFF8F9EB8), Color(0xFFDFCFA6), rise * 0.72f)
        val dirAlpha = ((0.06f + 0.06f * rise) * (if (isMystic) 1.12f else 1f) * edgeFade).coerceIn(0f, 0.16f)
        edgeStops[idx] = stop to dirColor.copy(alpha = dirAlpha)
        val goldAlpha = (0.28f * w * auraScale * edgeFade).coerceIn(0f, 0.36f)
        warmStops[idx] = stop to lerp(warmWash, warmRibbon, w).copy(alpha = goldAlpha)
    }
    // Restrained directional bottom-edge tint (cool silver on falling side -> faint champagne on rising side).
    drawRect(brush = Brush.horizontalGradient(*edgeStops), topLeft = Offset(0f, size.height * 0.76f), size = Size(size.width, size.height * 0.24f))
    // Lower warm glow blooms only above ~55% alignment toward personal peak.
    drawRect(brush = Brush.horizontalGradient(*warmStops), topLeft = Offset(0f, size.height * 0.56f), size = Size(size.width, size.height * 0.44f))
    val baseY = size.height - 2.dp.toPx()
    val peakTickH = (if (isMystic) 18.dp else 16.dp).toPx()
    val auraR = (if (isMystic) 32.dp else 28.dp).toPx()
    val flareColor = if (isMystic) Color(0xFFFFE79E) else Color(0xFFF3D47E)
    for (peakOffset in peakOffsets) {
        val px = center + shiftPx + (peakOffset * dayPx).toFloat()
        if (px < pad || px > size.width - pad) continue
        val edgeFade = ((px - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - px) / fadeW).coerceIn(0f, 1f)
        val peakAlpha = (0.90f * auraScale.coerceAtMost(1.12f) * edgeFade).coerceIn(0f, 0.96f)
        val glowC = Offset(px, baseY - 6.dp.toPx())
        drawCircle(Brush.radialGradient(listOf(warmRibbon.copy(alpha = 0.28f * peakAlpha), warmWash.copy(alpha = 0.11f * peakAlpha), Color.Transparent), glowC, auraR), auraR, glowC)
        drawLine(flareColor.copy(alpha = peakAlpha), Offset(px, size.height - peakTickH), Offset(px, baseY), 1.8.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
internal fun WhisperVectorArrow(color: Color, pointsLeft: Boolean = false, sizeDp: Dp = 13.dp, modifier: Modifier = Modifier) {
    LunariumVectorArrow(
        direction = if (pointsLeft) LunariumArrowDirection.Left else LunariumArrowDirection.Right,
        color = color,
        modifier = modifier,
        sizeDp = sizeDp,
    )
}

@Composable
fun PersonalResonanceWhisperLink(
    snapshot: PersonalResonanceSnapshot?, perceptionMode: PerceptionMode, lang: AppLanguage, onClick: () -> Unit,
    modifier: Modifier = Modifier, shownMillis: Long? = null, info: MoonInfo? = null,
) {
    val isRu = lang == AppLanguage.RU
    if (perceptionMode == PerceptionMode.SCIENCE) {
        if (shownMillis == null || info == null) return
        val distKm = remember(shownMillis / 60_000L) { LunarDistanceAndEvents.distanceKm(shownMillis).roundToInt() }
        val distStr = "${distKm / 1000}${if (isRu) ' ' else ','}${"%03d".format(Locale.US, distKm % 1000)}"
        val phaseDeg = ((info.phase * 360.0).roundToInt() % 360 + 360) % 360
        val illumPct = (info.illum * 100.0).roundToInt().coerceIn(0, 100)
        val telemetry = if (isRu) "$distStr км · фаза ${phaseDeg}° · $illumPct%" else "$distStr km · phase ${phaseDeg}° · $illumPct%"
        Text(telemetry, color = Color(0xFFB8D4F8).copy(alpha = 0.80f), style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, fontFeatureSettings = "tnum"), maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = modifier.padding(horizontal = 10.dp, vertical = 2.dp))
        return
    }
    if (snapshot == null || !perceptionMode.showPersonalResonance) return
    val pct = snapshot.alignmentPercent
    val text = if (snapshot.isPeakWindow) {
        if (isRu) "Пик созвучия · $pct%" else "Alignment peak · $pct%"
    } else {
        if (isRu) "Лунное созвучие · $pct%" else "Lunar alignment · $pct%"
    }
    val tint = LunariumColors.AccentGold.copy(alpha = if (snapshot.isPeakWindow) 1.0f else 0.96f)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
        Text(text, color = tint, style = TextStyle(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"), maxLines = 2, overflow = TextOverflow.Ellipsis)
        WhisperVectorArrow(color = tint, pointsLeft = false, sizeDp = 13.dp)
    }
}

@Composable
private fun DockedDateHeader(shownMillis: Long, info: MoonInfo, offsetDays: Double, isActive: Boolean, alpha: Float, strings: LunariumStrings) {
    val phaseName = strings.phases[info.nameIndex]
    val text = if (!isActive) {
        buildAnnotatedString { append("${formatNaturalEyebrowDate(shownMillis, strings.lang)} · $phaseName") }
    } else {
        val rounded = offsetDays.roundToInt()
        val offsetTag = when {
            abs(offsetDays) < 0.35 -> strings.todayPill
            rounded > 0 -> "+$rounded ${if (strings.lang == AppLanguage.RU) strings.daysUnit else if (rounded == 1) "day" else "days"}"
            else -> "−${-rounded} ${if (strings.lang == AppLanguage.RU) strings.daysUnit else if (rounded == -1) "day" else "days"}"
        }
        buildAnnotatedString {
            append("${formatNaturalDayMonth(shownMillis, strings.lang)} · ")
            withStyle(SpanStyle(color = LunariumColors.ScrubGold.copy(alpha = alpha), fontWeight = FontWeight.SemiBold)) { append(offsetTag) }
            append(" · $phaseName")
        }
    }
    Text(text, color = LunariumColors.AccentSilver.copy(alpha = alpha), fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp))
}

private fun shortMonthLabel(month0Based: Int, lang: AppLanguage): String = (if (lang == AppLanguage.RU) {
    arrayOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
} else {
    arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
})[month0Based.coerceIn(0, 11)]

internal fun Modifier.horizontalScrub(
    pxPerDay: Float, isActive: () -> Boolean, setActive: (Boolean) -> Unit,
    onScrubActiveChange: (Boolean) -> Unit, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit,
): Modifier = pointerInput(pxPerDay) {
    detectHorizontalDragGestures(
        onDragStart = { setActive(true); onScrubActiveChange(true); onDragStart() },
        onDragEnd = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onDragCancel = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onHorizontalDrag = { change, dragAmount -> change.consume(); onDragDeltaDays(MoonLighting.dragDeltaToDays(dragAmount, pxPerDay)) },
    )
}
