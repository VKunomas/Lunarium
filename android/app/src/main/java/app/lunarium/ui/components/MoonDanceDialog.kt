package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.SuppressSkyAmbientHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.exploreCopyFor
import app.lunarium.ui.i18n.formatNaturalDay
import app.lunarium.ui.i18n.formatPercent
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private const val DANCE_FRAME_COUNT = 60
private const val DANCE_TEX_PX = 256
private const val LOOP_DURATION_MS = 5000L

private fun computeSeamAlpha(cycleFraction: Float): Float {
    val f = cycleFraction.coerceIn(0f, 1f)
    val t = when {
        f < 0.10f -> f / 0.10f
        f > 0.90f -> (1.0f - f) / 0.10f
        else -> return 1.0f
    }
    return 0.10f + 0.90f * (t * t * (3f - 2f * t))
}

@Composable
fun MoonDanceDialog(anchorEpochMillis: Long, strings: LunariumStrings, onDismiss: () -> Unit) =
    MoonDanceDialog(anchorEpochMillis, strings.lang, onDismiss)

@Composable
fun MoonDanceDialog(anchorEpochMillis: Long, lang: AppLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SuppressSkyAmbientHaptics()
    val view = LocalView.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val copy = remember(lang) { exploreCopyFor(lang) }

    val frames = remember(anchorEpochMillis) { LunarLibrationAndBinocularsMath.generateMoonDanceFrames(anchorEpochMillis, frameCount = DANCE_FRAME_COUNT) }
    val perigeeIndex = remember(frames) { frames.indices.maxByOrNull { frames[it].scaleFactor } ?: 0 }
    val anchorBitmap = remember(anchorEpochMillis) {
        val f0 = frames.first()
        MoonTextureCache.renderMoonImageBitmap(context, DANCE_TEX_PX, f0.phase, f0.illum, subsolarLatDeg = 0.0)
    }
    val renderedFrames by produceState<List<ImageBitmap>?>(initialValue = null, anchorEpochMillis) {
        value = withContext(Dispatchers.Default) {
            val work = IntArray(DANCE_TEX_PX * DANCE_TEX_PX)
            frames.map { f -> MoonTextureCache.renderMoonImageBitmap(context, DANCE_TEX_PX, f.phase, f.illum, subsolarLatDeg = 0.0, outPixels = work) }
        }
    }

    val bitmaps = renderedFrames.orEmpty()
    var isPlaying by remember(reducedMotion) { mutableStateOf(!reducedMotion) }
    var frameIndex by remember(anchorEpochMillis) { mutableIntStateOf(0) }
    var cycleFraction by remember(anchorEpochMillis) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, bitmaps.isNotEmpty(), perigeeIndex) {
        if (!isPlaying || bitmaps.isEmpty()) return@LaunchedEffect
        val frameCount = bitmaps.size
        val seedOffsetMs = ((frameIndex / frameCount.toFloat()) * LOOP_DURATION_MS).toLong()
        var startNanos = -1L
        var prevFrame = frameIndex
        while (true) {
            withFrameNanos { nowNanos ->
                if (startNanos < 0L) startNanos = nowNanos
                val elapsedMs = ((nowNanos - startNanos).coerceAtLeast(0L) / 1_000_000L) + seedOffsetMs
                val frac = (elapsedMs % LOOP_DURATION_MS) / LOOP_DURATION_MS.toFloat()
                val next = (frac * frameCount).toInt().coerceIn(0, frameCount - 1)
                cycleFraction = frac
                frameIndex = next
                val crossedPerigee = if (next != prevFrame) {
                    if (next > prevFrame) perigeeIndex in (prevFrame + 1)..next
                    else perigeeIndex > prevFrame || perigeeIndex <= next
                } else false
                if (crossedPerigee) LunariumHaptics.pulsePerigeeBreath(view)
                prevFrame = next
            }
        }
    }

    val frame = frames[frameIndex]
    val frameBmp = bitmaps.getOrNull(frameIndex) ?: anchorBitmap
    val seamAlpha = if (isPlaying && bitmaps.isNotEmpty()) computeSeamAlpha(cycleFraction) else 1.0f
    val sizeDeltaPct = (frame.scaleFactor - 1.0) * 100.0
    val shiftMaxPx = 6f * density

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ConfigureFullscreenDialogWindow()
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF05070D)).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(copy.danceTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(copy.danceSubtitle, color = LunariumColors.AccentBlue, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass)
                            .border(1.dp, LunariumColors.Border, CircleShape).clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = LunariumColors.Text, fontSize = 14.sp) }
                }
                Text(copy.danceExplainer, color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                val diskSize = min(maxWidth, maxHeight) * 0.74f
                Box(modifier = Modifier.size(diskSize * 1.14f), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val refRadius = (diskSize.toPx() * 0.5f) * MoonLighting.DISK_RADIUS_RATIO.toFloat()
                        drawCircle(Color(0x448EA6D8), refRadius, style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                    }
                    Canvas(
                        modifier = Modifier.size(diskSize).graphicsLayer {
                            val s = frame.scaleFactor.toFloat()
                            scaleX = s; scaleY = s
                            translationX = ((frame.librationLonDeg / 8.0) * shiftMaxPx).toFloat()
                            translationY = ((-frame.librationLatDeg / 8.0) * shiftMaxPx).toFloat()
                            alpha = seamAlpha
                        },
                    ) {
                        drawImage(frameBmp, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.High)
                    }
                    Canvas(Modifier.size(44.dp)) {
                        val r = size.minDimension * 0.42f
                        val cross = Color(0x529FB6E8)
                        drawCircle(cross, r, style = Stroke(0.9.dp.toPx()))
                        drawLine(cross, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 0.8.dp.toPx())
                        drawLine(cross, Offset(center.x, center.y - r), Offset(center.x, center.y + r), 0.8.dp.toPx())
                        val pip = Offset(
                            center.x + ((frame.librationLonDeg / 8.0) * r * 0.85).toFloat(),
                            center.y + ((-frame.librationLatDeg / 8.0) * r * 0.85).toFloat(),
                        )
                        drawCircle(Brush.radialGradient(listOf(Color(0xFF69C3FF).copy(alpha = 0.67f * seamAlpha), Color.Transparent), pip, 8.dp.toPx()), 8.dp.toPx(), pip)
                        drawCircle(Color(0xFFE0F4FF).copy(alpha = seamAlpha), 2.4.dp.toPx(), pip)
                    }
                }
            }

            Surface(
                color = LunariumColors.SurfaceGlass,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, LunariumColors.Border),
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            ) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DanceTelemetryCell(formatNaturalDay(frame.epochMillis, lang), formatPercent(frame.illum), Modifier.weight(1f))
                        DanceTelemetryCell(copy.librationLabel, String.format(Locale.US, "l %+.1f° · b %+.1f°", frame.librationLonDeg, frame.librationLatDeg), Modifier.weight(1.45f))
                        DanceTelemetryCell(copy.sizeLabel, String.format(Locale.US, "%+.1f%%", sizeDeltaPct), Modifier.weight(0.75f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isPlaying) copy.pauseLabel else copy.playLabel,
                            color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).background(LunariumColors.AccentGold.copy(alpha = 0.14f))
                                .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), CircleShape)
                                .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); isPlaying = !isPlaying }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        Slider(
                            value = frameIndex.toFloat(),
                            onValueChange = { v ->
                                isPlaying = false
                                val idx = v.roundToInt().coerceIn(0, DANCE_FRAME_COUNT - 1)
                                frameIndex = idx
                                cycleFraction = idx / DANCE_FRAME_COUNT.toFloat()
                            },
                            valueRange = 0f..(DANCE_FRAME_COUNT - 1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = LunariumColors.AccentGold,
                                activeTrackColor = LunariumColors.AccentBlue,
                                inactiveTrackColor = LunariumColors.Border,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DanceTelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
