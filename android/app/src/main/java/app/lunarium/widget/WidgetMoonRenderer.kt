package app.lunarium.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import app.lunarium.R
import app.lunarium.domain.astronomy.MoonLighting
import kotlin.math.roundToInt

/**
 * Offline spherical Moon bitmap renderer for Glance homescreen widgets.
 * Reuses [MoonLighting] and `R.drawable.moon_full` so future K-08 styles share one path.
 */
object WidgetMoonRenderer {
    const val HERO_SIZE_PX = 160
    const val MINI_SIZE_PX = 84
    private const val GAUGE_WIDTH_PX = 220
    private const val GAUGE_HEIGHT_PX = 18
    private const val GAUGE_TICK_COUNT = 7
    private const val UNDERLINE_WIDTH_PX = 84
    private const val UNDERLINE_HEIGHT_PX = 12

    private class CachedBaseTexture(
        val sizePx: Int,
        val geometry: MoonLighting.SphereGeometry,
        val basePixels: IntArray,
    )

    private val lock = Any()
    private val cache = HashMap<Int, CachedBaseTexture>(4)

    fun renderHeroBitmap(
        context: Context,
        phase: Double,
        illum: Double,
        sizePx: Int = HERO_SIZE_PX,
    ): Bitmap = renderBitmap(context, phase, illum, sizePx)

    fun renderMiniBitmap(
        context: Context,
        phase: Double,
        illum: Double,
        sizePx: Int = MINI_SIZE_PX,
    ): Bitmap = renderBitmap(context, phase, illum, sizePx)

    fun computePersonalGaugeFill(alignmentFraction: Float): Float {
        val f = if (alignmentFraction.isNaN()) 0f else alignmentFraction.coerceIn(0f, 1f)
        return (0.18f + 0.82f * f).coerceIn(0.18f, 1f)
    }

    fun computeUnderlineWidthFraction(strength: Float): Float {
        val s = if (strength.isNaN()) 0f else strength.coerceIn(0f, 1f)
        return (0.32f + 0.62f * s).coerceIn(0.32f, 0.94f)
    }

    fun renderPersonalEnergyGauge(alignmentFraction: Float, isPeak: Boolean, isMystic: Boolean): Bitmap {
        val out = Bitmap.createBitmap(GAUGE_WIDTH_PX, GAUGE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val fill = computePersonalGaugeFill(alignmentFraction)
        val padX = 6f
        val trackW = GAUGE_WIDTH_PX - 2f * padX
        val cy = GAUGE_HEIGHT_PX * 0.5f
        val fillEndX = padX + trackW * fill

        // Refined translucent baseline track echoing Tab 1's golden time ruler.
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.2f
            color = argbWithAlpha(0xFFD9C89A.toInt(), if (isMystic) 0.28f else 0.22f)
        }
        canvas.drawLine(padX, cy, padX + trackW, cy, trackPaint)

        // 7 crisp vertical micro-ticks calibrated evenly across the baseline.
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 1.5f
        }
        for (i in 0 until GAUGE_TICK_COUNT) {
            val tickX = padX + trackW * (i.toFloat() / (GAUGE_TICK_COUNT - 1))
            val halfH = if (i == 0 || i == 3 || i == 6) 3.8f else 2.7f
            val reached = tickX <= fillEndX + 0.5f
            tickPaint.color = when {
                reached && (isPeak || isMystic) -> argbWithAlpha(0xFFF6D988.toInt(), 0.72f)
                reached -> argbWithAlpha(0xFFEBD08A.toInt(), 0.62f)
                else -> argbWithAlpha(0xFFD9C89A.toInt(), 0.36f)
            }
            canvas.drawLine(tickX, cy - halfH, tickX, cy + halfH, tickPaint)
        }

        // Soft warm golden glow along the active filled segment.
        val glowAlpha = when {
            isPeak -> 0.44f
            isMystic -> 0.34f
            else -> 0.26f
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = if (isPeak) 7.2f else if (isMystic) 6.4f else 5.4f
            color = argbWithAlpha(0xFFF2CF70.toInt(), glowAlpha)
        }
        canvas.drawLine(padX, cy, fillEndX, cy, glowPaint)

        // Luminous warm honey -> amber-gold -> champagne filled core bar.
        val fillColors = if (isPeak) {
            intArrayOf(0xFFD99A38.toInt(), 0xFFFFD878.toInt(), 0xFFFFF8D6.toInt())
        } else {
            intArrayOf(0xFFC98A2E.toInt(), 0xFFF2C968.toInt(), 0xFFFFF2C2.toInt())
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = if (isPeak) 3.8f else 3.2f
            shader = LinearGradient(
                padX,
                cy,
                fillEndX,
                cy,
                fillColors,
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawLine(padX, cy, fillEndX, cy, fillPaint)

        // Subtle bloom + bright leading tip dot.
        val haloRadius = if (isPeak) 6.5f else 5.0f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                fillEndX,
                cy,
                haloRadius,
                intArrayOf(
                    argbWithAlpha(0xFFFFF7D8.toInt(), if (isPeak) 0.90f else 0.72f),
                    argbWithAlpha(0xFFFFE496.toInt(), if (isPeak) 0.42f else 0.26f),
                    0x00F2CF70,
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(fillEndX, cy, haloRadius, haloPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isPeak) 0xFFFFFBE6.toInt() else 0xFFFFF3CC.toInt()
        }
        canvas.drawCircle(fillEndX, cy, if (isPeak) 2.5f else 2.0f, dotPaint)

        return out
    }

    fun renderResonanceUnderlineBar(strength: Float, isMystic: Boolean): Bitmap {
        val out = Bitmap.createBitmap(UNDERLINE_WIDTH_PX, UNDERLINE_HEIGHT_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val s = if (strength.isNaN()) 0f else strength.coerceIn(0f, 1f)
        val barW = (UNDERLINE_WIDTH_PX * computeUnderlineWidthFraction(s))
            .coerceIn(4f, UNDERLINE_WIDTH_PX.toFloat())
        val startX = (UNDERLINE_WIDTH_PX - barW) * 0.5f

        val startRgb = if (isMystic) 0xFFD9953B.toInt() else 0xFFD4A34A.toInt()
        val endRgb = if (isMystic) 0xFFF7DA88.toInt() else 0xFFF3D47E.toInt()
        val coreRgb = lerpColorRgb(startRgb, endRgb, s)

        // Soft outer golden bloom on stronger resonance days.
        val glowAlpha = (((if (isMystic) 0.16f else 0.10f) + 0.28f * s) * 1.12f).coerceIn(0f, 0.52f)
        val glowH = if (isMystic) 9.8f else 8.8f
        val glowTop = (UNDERLINE_HEIGHT_PX - glowH) * 0.5f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX,
                0f,
                startX + barW,
                0f,
                intArrayOf(0x00F2CF70, argbWithAlpha(0xFFF2CF70.toInt(), glowAlpha), 0x00F2CF70),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(
            RectF(startX, glowTop, startX + barW, glowTop + glowH),
            glowH * 0.5f,
            glowH * 0.5f,
            glowPaint,
        )

        // Smooth centered core underline bar (no micro-ticks at mini scale).
        val barH = if (isMystic) 6.4f else 5.5f
        val topY = (UNDERLINE_HEIGHT_PX - barH) * 0.5f
        val centerAlpha = (((if (isMystic) 0.36f else 0.30f) + 0.66f * s) * 1.12f).coerceIn(0.34f, 1f)
        val edgeColor = argbWithAlpha(coreRgb, (centerAlpha * 0.38f).coerceIn(0f, 1f))
        val centerColor = argbWithAlpha(coreRgb, centerAlpha)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                startX,
                0f,
                startX + barW,
                0f,
                intArrayOf(edgeColor, centerColor, edgeColor),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(
            RectF(startX, topY, startX + barW, topY + barH),
            barH * 0.5f,
            barH * 0.5f,
            paint,
        )
        return out
    }

    private fun lerpColorRgb(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * k).roundToInt().coerceIn(0, 255)
        val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * k).roundToInt().coerceIn(0, 255)
        val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, bl)
    }

    private fun argbWithAlpha(rgb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (rgb and 0x00FFFFFF)
    }

    fun renderBitmap(
        context: Context,
        phase: Double,
        illum: Double,
        sizePx: Int,
    ): Bitmap {
        require(sizePx > 0) { "sizePx must be > 0, got $sizePx" }
        val base = getOrCreateBase(context.applicationContext, sizePx)
        val outPixels = IntArray(sizePx * sizePx)
        MoonLighting.renderCompositeDisk(
            geometry = base.geometry,
            basePixels = base.basePixels,
            outPixels = outPixels,
            phase = phase,
            illum = illum,
        )
        return Bitmap.createBitmap(outPixels, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    private fun computeInSampleSize(srcW: Int, srcH: Int, targetPx: Int): Int {
        var sample = 1
        while (srcW / (sample * 2) >= targetPx && srcH / (sample * 2) >= targetPx) {
            sample *= 2
        }
        return sample
    }

    private fun getOrCreateBase(context: Context, sizePx: Int): CachedBaseTexture {
        synchronized(lock) {
            cache[sizePx]?.let { return it }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
            BitmapFactory.decodeResource(context.resources, R.drawable.moon_full, bounds)
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
            }
            val decoded = BitmapFactory.decodeResource(context.resources, R.drawable.moon_full, opts)
                ?: error("Failed to decode R.drawable.moon_full")
            val scaled = if (decoded.width == sizePx && decoded.height == sizePx) {
                decoded
            } else {
                Bitmap.createScaledBitmap(decoded, sizePx, sizePx, true)
            }
            val basePixels = IntArray(sizePx * sizePx)
            scaled.getPixels(basePixels, 0, sizePx, 0, 0, sizePx, sizePx)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            val entry = CachedBaseTexture(
                sizePx = sizePx,
                geometry = MoonLighting.createSphereGeometry(sizePx),
                basePixels = basePixels,
            )
            cache[sizePx] = entry
            return entry
        }
    }
}
