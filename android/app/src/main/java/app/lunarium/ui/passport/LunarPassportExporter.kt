package app.lunarium.ui.passport

import android.app.Activity
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.moon.MoonTextureCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

data class LunarPassportData(
    val profileName: String,
    val birthYmd: String,
    val formattedBirthDate: String,
    val evaluation: BirthDateEvaluation,
    val includeBirthDate: Boolean = false,
)

/**
 * Pure-JVM caption builder enforcing privacy-by-default for Lunar Passport exports.
 */
object LunarPassportPrivacy {
    fun buildCaptionLines(
        data: LunarPassportData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
    ): List<String> {
        val info = data.evaluation.moonInfo
        val safeIdx = info.nameIndex.coerceIn(0, strings.phases.lastIndex)
        val illumPct = (info.illum * 100.0).roundToInt().coerceIn(0, 100)
        val lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1
        val lunarDayLine = String.format(localeFor(strings.lang), copy.passportLunarDayTemplate, lunarDay)
        val poeticLine = strings.birthdayLines[info.nameIndex.coerceIn(0, strings.birthdayLines.lastIndex)]

        val lines = ArrayList<String>(6)
        data.profileName.trim().takeIf { it.isNotEmpty() }?.let { lines.add(it) }
        lines.add(strings.phases[safeIdx])
        lines.add("${strings.illum}: $illumPct%")
        lines.add(lunarDayLine)
        lines.add(poeticLine)
        if (data.includeBirthDate && data.formattedBirthDate.isNotBlank()) {
            lines.add("${copy.passportBornLabel}: ${data.formattedBirthDate}")
        }
        return lines
    }
}

/**
 * Offline 1080x1440 PNG renderer and FileProvider share dispatcher for Lunar Passport cards.
 */
object LunarPassportExporter {
    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1440
    private const val MOON_CENTER_X = 540f
    private const val MOON_CENTER_Y = 470f
    private const val MOON_SIZE_PX = 520

    private const val BG_OLED = 0xFF070A14.toInt()
    private const val BG_HALO_MID = 0xFF131A33.toInt()
    private const val GOLD_HEX = 0xFFD9C89A.toInt()
    private const val TEXT_HEX = 0xFFE6E9F2.toInt()
    private const val MUTED_HEX = 0xFFA0A7B4.toInt()
    private const val SILVER_HEX = 0xFFD2D8E4.toInt()

    fun renderPassportBitmap(
        context: Context,
        data: LunarPassportData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
    ): Bitmap {
        val out = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(BG_OLED)

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                MOON_CENTER_X,
                MOON_CENTER_Y,
                520f,
                intArrayOf(BG_HALO_MID, 0x660F152B, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(MOON_CENTER_X, MOON_CENTER_Y, 520f, haloPaint)

        drawProceduralStars(canvas)
        drawPostcardFrame(canvas)

        val titlePaint = makeTextPaint(GOLD_HEX, 34f, bold = true).apply { letterSpacing = 0.08f }
        canvas.drawText(copy.passportTitle.uppercase(localeFor(strings.lang)), MOON_CENTER_X, 136f, titlePaint)

        val info = data.evaluation.moonInfo
        val moonBitmap = MoonTextureCache.renderMoonBitmap(
            context = context,
            sizePx = MOON_SIZE_PX,
            phase = info.phase,
            illum = info.illum,
        )
        canvas.drawBitmap(moonBitmap, MOON_CENTER_X - MOON_SIZE_PX / 2f, MOON_CENTER_Y - MOON_SIZE_PX / 2f, null)
        moonBitmap.recycle()

        drawCaptionBlock(canvas, data, strings, copy)

        val footerPaint = makeTextPaint(MUTED_HEX, 24f)
        canvas.drawText(copy.passportFooter, MOON_CENTER_X, 1332f, footerPaint)
        return out
    }

    fun exportAndShare(
        context: Context,
        data: LunarPassportData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
    ): Boolean {
        return try {
            val bitmap = renderPassportBitmap(context, data, strings, copy)
            val dir = File(context.cacheDir, "passports").apply { mkdirs() }
            val outFile = File(dir, "lunarium_passport.png")
            FileOutputStream(outFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    bitmap.recycle()
                    return false
                }
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, copy.passportShareChooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun saveToGallery(context: Context, data: LunarPassportData, strings: LunariumStrings, copy: MyMoonK10Copy): Boolean {
        val bitmap = runCatching { renderPassportBitmap(context, data, strings, copy) }.getOrNull() ?: return false
        return try {
            val fileName = "lunarium_passport_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveWithMediaStore(context, bitmap, fileName)
            else saveLegacyPictures(context, bitmap, fileName)
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun saveWithMediaStore(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Lunarium")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        val wrote = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: false
        if (!wrote) {
            resolver.delete(uri, null, null)
            return false
        }
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPictures(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val candidates = listOfNotNull(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lunarium"),
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)?.let { File(it, "Lunarium") },
            File(context.filesDir, "passports"),
        )
        for (dir in candidates) {
            try {
                if (!dir.exists() && !dir.mkdirs()) continue
                val outFile = File(dir, fileName)
                if (FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }) {
                    MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                    return true
                }
            } catch (_: Exception) {
                // Fall back to permission-free storage when public Pictures is restricted on API 24-28.
            }
        }
        return false
    }

    private fun drawProceduralStars(canvas: Canvas) {
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var seed = 0x4C554E415249554DL
        repeat(72) { idx ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val x = 84f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_WIDTH - 168f)
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val y = 84f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_HEIGHT - 168f)
            if (hypot((x - MOON_CENTER_X).toDouble(), (y - MOON_CENTER_Y).toDouble()) < 290.0) return@repeat
            val alpha = 55 + (idx * 23) % 140
            starPaint.color = if (idx % 5 == 0) GOLD_HEX else SILVER_HEX
            starPaint.alpha = alpha
            val radius = if (idx % 7 == 0) 2.6f else 1.5f
            canvas.drawCircle(x, y, radius, starPaint)
        }
    }

    private fun drawPostcardFrame(canvas: Canvas) {
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2f; color = GOLD_HEX; alpha = 145
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1f; color = GOLD_HEX; alpha = 72
        }
        canvas.drawRoundRect(RectF(44f, 44f, CARD_WIDTH - 44f, CARD_HEIGHT - 44f), 28f, 28f, outerPaint)
        canvas.drawRoundRect(RectF(60f, 60f, CARD_WIDTH - 60f, CARD_HEIGHT - 60f), 22f, 22f, innerPaint)
    }

    private fun drawCaptionBlock(
        canvas: Canvas,
        data: LunarPassportData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
    ) {
        val lines = LunarPassportPrivacy.buildCaptionLines(data, strings, copy)
        val hasName = data.profileName.isNotBlank()
        val phaseIdx = if (hasName) 1 else 0
        val poeticIdx = if (hasName) 4 else 3
        val bornIdx = if (hasName) 5 else 4

        var cursorY = 784f
        val maxWidth = 840
        lines.forEachIndexed { idx, line ->
            val paint = when (idx) {
                0 -> if (hasName) makeTextPaint(GOLD_HEX, 34f, bold = true) else makeTextPaint(TEXT_HEX, 52f, bold = true)
                phaseIdx -> makeTextPaint(TEXT_HEX, 52f, bold = true)
                poeticIdx -> makeTextPaint(GOLD_HEX, 32f, italic = true)
                bornIdx -> makeTextPaint(SILVER_HEX, 28f)
                else -> makeTextPaint(MUTED_HEX, 32f)
            }
            val layout = StaticLayout.Builder.obtain(line, 0, line.length, paint, maxWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(6f, 1.05f)
                .build()
            canvas.save()
            canvas.translate(MOON_CENTER_X - maxWidth / 2f, cursorY)
            layout.draw(canvas)
            canvas.restore()
            cursorY += layout.height + if (idx == phaseIdx) 20f else 14f
        }
    }

    private fun makeTextPaint(colorInt: Int, sizePx: Float, bold: Boolean = false, italic: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt
            textSize = sizePx
            textAlign = Paint.Align.CENTER
            val style = when {
                bold && italic -> Typeface.BOLD_ITALIC
                bold -> Typeface.BOLD
                italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            typeface = Typeface.create(Typeface.SANS_SERIF, style)
        }
}
