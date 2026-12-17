package app.lunarium.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import app.lunarium.domain.astronomy.TarotDeckCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Memory-safe LRU bitmap cache and async asset loader for the 23 gilded Lunar Tarot WebP artworks.
 */
object LunarTarotArtworkCache {
    const val CARD_BACK_ASSET_PATH = "tarot/card_back.webp"
    private const val MAX_CACHE_ENTRIES = 32
    private val bitmapCache = object : LruCache<String, Bitmap>(MAX_CACHE_ENTRIES) {}

    fun majorAssetPath(arcanaIndex: Int): String {
        val idx = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
        return "tarot/major_${idx.toString().padStart(2, '0')}.webp"
    }

    private fun bucketWidth(targetWidthPx: Int): Int = when {
        targetWidthPx <= 160 -> 140
        targetWidthPx <= 280 -> 220
        else -> 440
    }

    fun loadTarotBitmapSync(
        context: Context,
        assetPath: String,
        targetWidthPx: Int = 440,
    ): Bitmap? {
        val bucket = bucketWidth(targetWidthPx)
        val cacheKey = "$assetPath@$bucket"
        bitmapCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }

        val appCtx = context.applicationContext
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            appCtx.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, bounds) }
        }.onFailure { return null }

        val rawW = bounds.outWidth
        if (rawW <= 0) return null
        var sample = 1
        while ((rawW / (sample * 2)) >= bucket) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = runCatching {
            appCtx.assets.open(assetPath).use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        }.getOrNull() ?: return null

        bitmapCache.put(cacheKey, decoded)
        return decoded
    }
}

@Composable
fun rememberTarotArtwork(
    assetPath: String,
    targetWidthPx: Int = 440,
): ImageBitmap? {
    val context = LocalContext.current
    val initial = remember(assetPath, targetWidthPx) {
        LunarTarotArtworkCache.loadTarotBitmapSync(context, assetPath, targetWidthPx)?.asImageBitmap()
    }
    val state by produceState(initialValue = initial, assetPath, targetWidthPx) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                LunarTarotArtworkCache.loadTarotBitmapSync(context, assetPath, targetWidthPx)?.asImageBitmap()
            }
        }
    }
    return state
}
