package app.lunarium.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import app.lunarium.R
import app.lunarium.domain.astronomy.MoonLighting

/**
 * Offline spherical Moon bitmap renderer for Glance homescreen widgets.
 * Reuses [MoonLighting] and `R.drawable.moon_full` so future K-08 styles share one path.
 */
object WidgetMoonRenderer {
    const val HERO_SIZE_PX = 160
    const val MINI_SIZE_PX = 84

    private class CachedBaseTexture(
        val sizePx: Int,
        val geometry: MoonLighting.SphereGeometry,
        val basePixels: IntArray,
    )

    private val lock = Any()
    private val cache = HashMap<Int, CachedBaseTexture>(2)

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
