package app.lunarium.ui.moon

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import app.lunarium.R
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.domain.astronomy.MoonReliefLighting

/**
 * Bounded cache of paired NASA LRO albedo + LOLA normal pixel buffers and sphere geometry.
 */
object MoonTextureCache {
    private const val MAX_CACHED_SIZES = 3
    private const val MAX_LRU_CACHE_PX = 1536
    private const val STRIP_ROWS = 128

    class MoonTextureSet(
        val sizePx: Int,
        val geometry: MoonLighting.SphereGeometry,
        val albedoPixels: IntArray,
        val normalPixels: IntArray,
        val normalSizePx: Int = sizePx,
    )

    private val lock = Any()
    private val cache = LinkedHashMap<Int, MoonTextureSet>(MAX_CACHED_SIZES + 1, 0.75f, true)

    fun getTexturePair(context: Context, sizePx: Int): MoonTextureSet {
        require(sizePx > 0) { "sizePx must be > 0, got $sizePx" }
        synchronized(lock) {
            cache[sizePx]?.let { return it }
        }

        val appCtx = context.applicationContext
        val (albedoPixels, _) = decodeSampledPixels(appCtx, R.drawable.moon_full, sizePx, preserveNativeSmaller = false)
        val (normalPixels, normalSizePx) = decodeSampledPixels(appCtx, R.drawable.moon_normal, sizePx, preserveNativeSmaller = true)
        val geometry = MoonLighting.createSphereGeometry(sizePx)
        val created = MoonTextureSet(
            sizePx = sizePx,
            geometry = geometry,
            albedoPixels = albedoPixels,
            normalPixels = normalPixels,
            normalSizePx = normalSizePx,
        )

        if (sizePx > MAX_LRU_CACHE_PX) return created

        synchronized(lock) {
            cache[sizePx]?.let { return it }
            cache[sizePx] = created
            while (cache.size > MAX_CACHED_SIZES) {
                val eldestKey = cache.entries.iterator().next().key
                cache.remove(eldestKey)
            }
            return created
        }
    }

    fun renderMoonBitmap(
        context: Context,
        sizePx: Int,
        phase: Double,
        illum: Double,
        subsolarLatDeg: Double = 0.0,
        reliefStrength: Float = 1.0f,
        outPixels: IntArray? = null,
    ): Bitmap {
        require(sizePx > 0) { "sizePx must be > 0, got $sizePx" }
        if (sizePx > MAX_LRU_CACHE_PX && outPixels == null) {
            return renderHighResStripBitmap(context.applicationContext, sizePx, phase, illum, subsolarLatDeg, reliefStrength)
        }
        val textures = getTexturePair(context, sizePx)
        val buffer = if (outPixels != null && outPixels.size >= sizePx * sizePx) {
            outPixels
        } else {
            IntArray(sizePx * sizePx)
        }
        MoonReliefLighting.renderReliefDisk(
            geometry = textures.geometry,
            albedoPixels = textures.albedoPixels,
            normalPixels = textures.normalPixels,
            outPixels = buffer,
            phase = phase,
            illum = illum,
            subsolarLatDeg = subsolarLatDeg,
            reliefStrength = reliefStrength,
            normalSizePx = textures.normalSizePx,
        )
        return Bitmap.createBitmap(buffer, sizePx, sizePx, Bitmap.Config.ARGB_8888)
    }

    fun renderMoonImageBitmap(
        context: Context,
        sizePx: Int,
        phase: Double,
        illum: Double,
        subsolarLatDeg: Double = 0.0,
        reliefStrength: Float = 1.0f,
        outPixels: IntArray? = null,
    ): ImageBitmap = renderMoonBitmap(
        context = context,
        sizePx = sizePx,
        phase = phase,
        illum = illum,
        subsolarLatDeg = subsolarLatDeg,
        reliefStrength = reliefStrength,
        outPixels = outPixels,
    ).asImageBitmap()

    private fun renderHighResStripBitmap(
        context: Context,
        sizePx: Int,
        phase: Double,
        illum: Double,
        subsolarLatDeg: Double,
        reliefStrength: Float,
    ): Bitmap {
        val albedoBmp = decodeSampledMutableBitmap(context, R.drawable.moon_full, sizePx)
        val (normalPixels, normalSizePx) = decodeSampledPixels(context, R.drawable.moon_normal, sizePx, preserveNativeSmaller = true)
        val strip = IntArray(STRIP_ROWS * sizePx)
        var y = 0
        while (y < sizePx) {
            val rows = minOf(STRIP_ROWS, sizePx - y)
            albedoBmp.getPixels(strip, 0, sizePx, 0, y, sizePx, rows)
            MoonReliefLighting.renderReliefBand(
                size = sizePx, yStart = y, yEnd = y + rows,
                bandPixels = strip, normalPixels = normalPixels, normalSizePx = normalSizePx,
                phase = phase, illum = illum, subsolarLatDeg = subsolarLatDeg, reliefStrength = reliefStrength,
            )
            albedoBmp.setPixels(strip, 0, sizePx, 0, y, sizePx, rows)
            y += rows
        }
        return albedoBmp
    }

    private fun computeInSampleSize(srcW: Int, srcH: Int, targetPx: Int): Int {
        var sample = 1
        while (srcW / (sample * 2) >= targetPx && srcH / (sample * 2) >= targetPx) {
            sample *= 2
        }
        return sample
    }

    private fun decodeSampledMutableBitmap(context: Context, resId: Int, sizePx: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inMutable = true
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: error("Failed to decode drawable resource $resId")
        if (decoded.width == sizePx && decoded.height == sizePx && decoded.isMutable) return decoded
        val scaled = Bitmap.createScaledBitmap(decoded, sizePx, sizePx, true)
        decoded.recycle()
        if (scaled.isMutable) return scaled
        val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)
        scaled.recycle()
        return mutable
    }

    private fun decodeSampledPixels(
        context: Context,
        resId: Int,
        targetSizePx: Int,
        preserveNativeSmaller: Boolean,
    ): Pair<IntArray, Int> {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true; inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val outSize = if (preserveNativeSmaller && bounds.outWidth > 0 && bounds.outWidth == bounds.outHeight && bounds.outWidth < targetSizePx) {
            bounds.outWidth
        } else {
            targetSizePx
        }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, outSize)
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: error("Failed to decode drawable resource $resId")
        val scaled = if (decoded.width == outSize && decoded.height == outSize) {
            decoded
        } else {
            Bitmap.createScaledBitmap(decoded, outSize, outSize, true)
        }
        val pixels = IntArray(outSize * outSize)
        scaled.getPixels(pixels, 0, outSize, 0, 0, outSize, outSize)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        return pixels to outSize
    }
}
