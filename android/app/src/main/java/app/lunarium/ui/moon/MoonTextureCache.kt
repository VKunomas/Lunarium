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

    class MoonTextureSet(
        val sizePx: Int,
        val geometry: MoonLighting.SphereGeometry,
        val albedoPixels: IntArray,
        val normalPixels: IntArray,
    )

    private val lock = Any()
    private val cache = LinkedHashMap<Int, MoonTextureSet>(MAX_CACHED_SIZES + 1, 0.75f, true)

    fun getTexturePair(context: Context, sizePx: Int): MoonTextureSet {
        require(sizePx > 0) { "sizePx must be > 0, got $sizePx" }
        synchronized(lock) {
            cache[sizePx]?.let { return it }
        }

        val appCtx = context.applicationContext
        val albedoPixels = decodeScaledPixels(appCtx, R.drawable.moon_full, sizePx)
        val normalPixels = decodeScaledPixels(appCtx, R.drawable.moon_normal, sizePx)
        val geometry = MoonLighting.createSphereGeometry(sizePx)
        val created = MoonTextureSet(
            sizePx = sizePx,
            geometry = geometry,
            albedoPixels = albedoPixels,
            normalPixels = normalPixels,
        )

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

    private fun decodeScaledPixels(context: Context, resId: Int, sizePx: Int): IntArray {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts)
            ?: error("Failed to decode drawable resource $resId")
        val scaled = if (decoded.width == sizePx && decoded.height == sizePx) {
            decoded
        } else {
            Bitmap.createScaledBitmap(decoded, sizePx, sizePx, true)
        }
        val pixels = IntArray(sizePx * sizePx)
        scaled.getPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        return pixels
    }
}
