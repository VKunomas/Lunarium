package app.lunarium.ui.components

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val ORRERY_SOURCE_TEX_PX = 256
private const val ORRERY_MOON_RENDER_PX = 80
private const val ORRERY_MOON_RING_FRAMES = 72
private const val DEG_TO_RAD = (PI / 180.0).toFloat()

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun normalizeVec3(x: Float, y: Float, z: Float): Vec3 {
    val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
    return Vec3(x / len, y / len, z / len)
}

private fun dotVec3(a: Vec3, b: Vec3): Float = a.x * b.x + a.y * b.y + a.z * b.z

private fun crossVec3(a: Vec3, b: Vec3): Vec3 =
    Vec3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x)

private fun smoothStepF(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private val ORBIT_POLE: Vec3 by lazy {
    val tilt = LunariumOrreryMath.TILT_DEG.toFloat() * DEG_TO_RAD
    val roll = LunariumOrreryMath.ROLL_DEG.toFloat() * DEG_TO_RAD
    normalizeVec3(cos(tilt) * sin(roll), -cos(tilt) * cos(roll), sin(tilt))
}

private val LEFT_SUN_DIR: Vec3 = normalizeVec3(-1.0f, 0.03f, 0.14f)

private object OrreryMoonRingCache {
    private val lock = Any()
    private var ring: List<ImageBitmap>? = null

    fun peek(): List<ImageBitmap>? = synchronized(lock) { ring }

    fun getOrCreate(context: Context): List<ImageBitmap> {
        synchronized(lock) { ring?.let { return it } }
        val sourceSet = MoonTextureCache.getTexturePair(context, ORRERY_SOURCE_TEX_PX)
        val workPixels = IntArray(ORRERY_MOON_RENDER_PX * ORRERY_MOON_RENDER_PX)
        val built = List(ORRERY_MOON_RING_FRAMES) { idx ->
            val p = idx.toDouble() / ORRERY_MOON_RING_FRAMES
            val pt = LunariumOrreryMath.orbitPoint(p, perigeePhase = 0.0)
            renderTidallyLockedMiniMoon(sourceSet.albedoPixels, sourceSet.sizePx, pt, workPixels, ORRERY_MOON_RENDER_PX)
        }
        synchronized(lock) {
            ring?.let { return it }
            ring = built
            return built
        }
    }
}

/**
 * Returns a pre-rendered 3D tidally-locked mini-Moon bitmap from the off-UI-thread phase ring.
 */
@Composable
internal fun rememberOrreryMoonBitmap(
    context: Context,
    displayPhase: Double,
): ImageBitmap? {
    val ring by produceState<List<ImageBitmap>?>(initialValue = OrreryMoonRingCache.peek(), key1 = context) {
        if (value == null) value = withContext(Dispatchers.Default) { OrreryMoonRingCache.getOrCreate(context) }
    }
    val frames = ring ?: return null
    val idx = ((LunariumOrreryMath.positiveMod(displayPhase, 1.0) * frames.size).roundToInt()) % frames.size
    return frames[idx]
}

private fun renderTidallyLockedMiniMoon(
    albedoPixels: IntArray, srcSize: Int, moonPt: LunariumOrbitPoint, outPixels: IntArray, outSize: Int,
): ImageBitmap {
    val earthDir = normalizeVec3(-moonPt.x, -moonPt.y, -moonPt.z)
    val poleDot = dotVec3(ORBIT_POLE, earthDir)
    val up = normalizeVec3(ORBIT_POLE.x - earthDir.x * poleDot, ORBIT_POLE.y - earthDir.y * poleDot, ORBIT_POLE.z - earthDir.z * poleDot)
    val rightCross = crossVec3(earthDir, up)
    val right = normalizeVec3(rightCross.x, rightCross.y, rightCross.z)
    val earthFull = (-LEFT_SUN_DIR.x * earthDir.x - LEFT_SUN_DIR.y * earthDir.y - LEFT_SUN_DIR.z * earthDir.z).coerceIn(-1f, 1f)
    val earthshineScale = 0.04f + 0.05f * ((earthFull + 1f) * 0.5f)
    val dstCenter = (outSize - 1) * 0.5f
    val dstRadius = outSize * 0.485f
    val srcCenter = (srcSize - 1) * 0.5f
    val srcRadius = (srcSize * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()) * 0.99f

    for (py in 0 until outSize) {
        val ny = (py - dstCenter) / dstRadius
        val rowOffset = py * outSize
        for (px in 0 until outSize) {
            val nx = (px - dstCenter) / dstRadius
            val rr = nx * nx + ny * ny
            val idx = rowOffset + px
            if (rr >= 1.0f) { outPixels[idx] = 0; continue }
            val edgeAlpha = 1f - smoothStepF(0.945f, 1.0f, sqrt(rr))
            if (edgeAlpha <= 0f) { outPixels[idx] = 0; continue }
            val nz = sqrt(max(0f, 1f - rr))
            val dNear = nx * earthDir.x + ny * earthDir.y + nz * earthDir.z
            val tx = (nx * right.x + ny * right.y + nz * right.z).coerceIn(-0.98f, 0.98f)
            val ty = (-(nx * up.x + ny * up.y + nz * up.z)).coerceIn(-0.98f, 0.98f)
            val nearRgb = sampleDiskBilinear(albedoPixels, srcSize, srcCenter, srcRadius, tx, ty)
            val rgb = if (dNear >= 0.06f) nearRgb else {
                val farRgb = sampleDiskBilinear(albedoPixels, srcSize, srcCenter, srcRadius, (tx * 0.28f).coerceIn(-0.34f, 0.34f), (0.46f + ty * 0.34f).coerceIn(0.14f, 0.84f))
                blendRgb(farRgb, nearRgb, smoothStepF(-0.14f, 0.06f, dNear))
            }
            val sunDot = nx * LEFT_SUN_DIR.x + ny * LEFT_SUN_DIR.y + nz * LEFT_SUN_DIR.z
            val sunGate = smoothStepF(-0.045f, 0.075f, sunDot)
            val sunDiffuse = sunGate * sunDot.coerceAtLeast(0f).pow(0.66f)
            val rimShade = 0.84f + 0.16f * nz
            val directLit = (0.012f + 0.988f * sunDiffuse) * rimShade
            val earthshine = dNear.coerceAtLeast(0f).pow(0.85f) * (1f - sunGate * 0.86f) * earthshineScale * rimShade
            val baseR = (((rgb ushr 16) and 0xFF) / 255f).pow(1.42f).coerceIn(0f, 1f) * 255f * 1.12f
            val baseG = (((rgb ushr 8) and 0xFF) / 255f).pow(1.42f).coerceIn(0f, 1f) * 255f * 1.12f
            val baseB = ((rgb and 0xFF) / 255f).pow(1.42f).coerceIn(0f, 1f) * 255f * 1.12f
            val lumFactor = 0.14f + 0.86f * ((baseR + baseG + baseB) / (3f * 255f)).coerceIn(0f, 1f)
            val outR = (baseR * directLit + 118f * earthshine * lumFactor).roundToInt().coerceIn(0, 255)
            val outG = (baseG * directLit + 164f * earthshine * lumFactor).roundToInt().coerceIn(0, 255)
            val outB = (baseB * directLit + 238f * earthshine * lumFactor).roundToInt().coerceIn(0, 255)
            outPixels[idx] = ((edgeAlpha * 255f).roundToInt().coerceIn(0, 255) shl 24) or (outR shl 16) or (outG shl 8) or outB
        }
    }
    return Bitmap.createBitmap(outPixels, outSize, outSize, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun sampleDiskBilinear(albedoPixels: IntArray, srcSize: Int, srcCenter: Float, srcRadius: Float, tx: Float, ty: Float): Int {
    val fx = (srcCenter + tx * srcRadius).coerceIn(0f, (srcSize - 1).toFloat())
    val fy = (srcCenter + ty * srcRadius).coerceIn(0f, (srcSize - 1).toFloat())
    val x0 = fx.toInt().coerceIn(0, srcSize - 1); val x1 = (x0 + 1).coerceAtMost(srcSize - 1)
    val y0 = fy.toInt().coerceIn(0, srcSize - 1); val y1 = (y0 + 1).coerceAtMost(srcSize - 1)
    val ax = fx - x0; val ay = fy - y0
    val c00 = albedoPixels[y0 * srcSize + x0]; val c10 = albedoPixels[y0 * srcSize + x1]
    val c01 = albedoPixels[y1 * srcSize + x0]; val c11 = albedoPixels[y1 * srcSize + x1]
    fun ch(shift: Int): Int {
        val top = ((c00 ushr shift) and 0xFF) * (1f - ax) + ((c10 ushr shift) and 0xFF) * ax
        val bot = ((c01 ushr shift) and 0xFF) * (1f - ax) + ((c11 ushr shift) and 0xFF) * ax
        return (top * (1f - ay) + bot * ay).roundToInt().coerceIn(0, 255)
    }
    return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun blendRgb(a: Int, b: Int, t: Float): Int {
    val inv = 1f - t
    val r = (((a ushr 16) and 0xFF) * inv + ((b ushr 16) and 0xFF) * t).roundToInt().coerceIn(0, 255)
    val g = (((a ushr 8) and 0xFF) * inv + ((b ushr 8) and 0xFF) * t).roundToInt().coerceIn(0, 255)
    val bl = ((a and 0xFF) * inv + (b and 0xFF) * t).roundToInt().coerceIn(0, 255)
    return (r shl 16) or (g shl 8) or bl
}

internal fun DrawScope.drawOrreryMiniMoon(pos: Offset, r: Float, moonBitmap: ImageBitmap?) {
    if (moonBitmap == null) return
    val dia = (r * 2f).coerceAtLeast(1f)
    withTransform({
        translate(left = pos.x - r, top = pos.y - r)
        scale(scaleX = dia / moonBitmap.width.toFloat(), scaleY = dia / moonBitmap.height.toFloat(), pivot = Offset.Zero)
    }) {
        drawImage(moonBitmap, filterQuality = FilterQuality.High)
    }
}

internal fun DrawScope.drawTidalLockTether(focus: Offset, moonPos: Offset, moonR: Float, earthR: Float, hintAlpha: Float) {
    val dx = focus.x - moonPos.x; val dy = focus.y - moonPos.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    if (dist <= moonR + earthR + 4f) return
    val ux = dx / dist; val uy = dy / dist
    val nearFace = Offset(moonPos.x + ux * (moonR * 0.88f), moonPos.y + uy * (moonR * 0.88f))
    val earthRim = Offset(focus.x - ux * earthR, focus.y - uy * earthR)
    val tetherBrush = Brush.linearGradient(
        0.0f to LunariumColors.AccentGold.copy(alpha = 0.90f * hintAlpha),
        0.48f to LunariumColors.AccentSilver.copy(alpha = 0.58f * hintAlpha),
        1.0f to LunariumColors.AccentSilver.copy(alpha = 0.24f * hintAlpha),
        start = nearFace, end = earthRim,
    )
    drawLine(tetherBrush, nearFace, earthRim, 1.2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
    drawCircle(LunariumColors.AccentGold.copy(alpha = 0.30f * hintAlpha), 4.2.dp.toPx(), nearFace)
    drawCircle(LunariumColors.AccentGold.copy(alpha = 0.96f * hintAlpha), 2.3.dp.toPx(), nearFace)
    drawCircle(LunariumColors.AccentSilver.copy(alpha = 0.58f * hintAlpha), 1.6.dp.toPx(), earthRim)
}

@Composable
internal fun TidalLockCornerIcon(
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (active) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.88f)
    val bg = if (active) LunariumColors.AccentGold.copy(alpha = 0.16f) else Color(0x60111626)
    val border = if (active) LunariumColors.AccentGold.copy(alpha = 0.62f) else LunariumColors.AccentSilver.copy(alpha = 0.26f)
    val shape = RoundedCornerShape(999.dp)
    Surface(
        color = bg,
        shape = shape,
        border = BorderStroke(0.75.dp, border),
        modifier = modifier
            .size(28.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.size(16.dp)) {
                val cx = size.width * 0.42f; val cy = size.height * 0.52f
                val rx = size.width * 0.40f; val ry = size.height * 0.26f
                drawOval(
                    color = tint.copy(alpha = if (active) 0.58f else 0.36f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(0.95.dp.toPx()),
                )
                val earthC = Offset(cx - rx * 0.15f, cy)
                val moonC = Offset(cx + rx * 0.96f, cy - ry * 0.18f)
                val rayColor = if (active) LunariumColors.AccentGold else tint.copy(alpha = 0.72f)
                drawLine(rayColor, moonC, earthC, 1.05.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(2.5f, 2.2f)))
                drawCircle(tint.copy(alpha = 0.85f), 2.1.dp.toPx(), earthC)
                if (active) {
                    drawCircle(LunariumColors.AccentGold.copy(alpha = 0.28f), 3.1.dp.toPx(), moonC)
                }
                drawCircle(tint, 1.75.dp.toPx(), moonC)
                drawCircle(LunariumColors.AccentGold, 0.95.dp.toPx(), Offset(moonC.x - 1.3.dp.toPx(), moonC.y))
            }
        }
    }
}

@Composable
internal fun TidalLockHintPill(text: String, alpha: Float, modifier: Modifier = Modifier) {
    Surface(
        color = Color(0xC6090E1B),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.5.dp, LunariumColors.AccentGold.copy(alpha = 0.34f)),
        modifier = modifier.graphicsLayer { this.alpha = alpha },
    ) {
        Text(
            text = text,
            color = LunariumColors.Text.copy(alpha = 0.90f),
            fontSize = 10.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}
