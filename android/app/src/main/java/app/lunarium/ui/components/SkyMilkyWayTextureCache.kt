package app.lunarium.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import app.lunarium.R

internal class MilkyWayTexture(
    val image: ImageBitmap,
    val shader: Shader,
    val widthPx: Float,
    val heightPx: Float,
)

internal object SkyMilkyWayTextureCache {
    private val lock = Any()

    @Volatile
    private var cached: MilkyWayTexture? = null

    fun peekCached(): MilkyWayTexture? = cached

    fun load(context: Context): MilkyWayTexture? {
        cached?.let { return it }
        synchronized(lock) {
            cached?.let { return it }
            val appCtx = context.applicationContext
            val opts = BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bitmap = BitmapFactory.decodeResource(appCtx.resources, R.drawable.milky_way_band, opts)
                ?: return null
            val image = bitmap.asImageBitmap()
            val shader = ImageShader(image, TileMode.Clamp, TileMode.Clamp)
            val created = MilkyWayTexture(
                image = image,
                shader = shader,
                widthPx = image.width.toFloat(),
                heightPx = image.height.toFloat(),
            )
            cached = created
            return created
        }
    }
}
