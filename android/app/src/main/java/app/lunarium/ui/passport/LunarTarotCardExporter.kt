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
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import androidx.core.content.FileProvider
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.ui.components.LunarTarotArtworkCache
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.moon.MoonTextureCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot

/** Offline 1080x1440 PNG renderer and FileProvider share dispatcher for Lunar Tarot cards and spreads. */
object LunarTarotCardExporter {
    private const val CARD_W = 1080; private const val CARD_H = 1440; private const val CX = 540f
    internal const val MAX_CONTENT_BOTTOM_Y = 1300f; internal const val FOOTER_Y = 1344f
    internal const val SYNTHESIS_MAX_WIDTH_PX = 860f
    internal const val SYNTHESIS_FONT_SIZE_PX = 30f
    internal const val SYNTHESIS_MAX_LINES = 8
    private const val SUBTITLE_MAX_WIDTH = 920; private const val SUBTITLE_MAX_LINES = 3
    private const val BG_OLED = 0xFF070912.toInt(); private const val BG_GLOW = 0xFF131932.toInt()
    internal const val GOLD = 0xFFD9C89A.toInt(); internal const val TEXT = 0xFFE6E9F2.toInt()
    private const val SILVER = 0xFFD2D8E4.toInt(); private const val MUTED = 0xFFA0A7B4.toInt()

    internal fun formatExportLunarDay(lunarDay: Int, lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "$lunarDay-й лунный день" else "Lunar day $lunarDay"

    internal fun formatExportFooter(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "ЛУНАРИУМ · ЗАЛ ТАРО" else "LUNARIUM · TAROT SANCTUARY"

    internal fun wrapAndClampLines(
        text: String, maxWidth: Float, maxLines: Int, measureWidth: (String) -> Float = { it.length.toFloat() },
    ): List<String> {
        if (maxLines <= 0 || text.isBlank() || maxWidth <= 0f) return emptyList()
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val lines = mutableListOf<String>()
        var current = ""
        var truncated = false
        for (raw in words) {
            val candidate = if (current.isEmpty()) raw else "$current $raw"
            if (measureWidth(candidate) <= maxWidth) { current = candidate; continue }
            if (current.isNotEmpty()) {
                lines.add(current); current = ""
                if (lines.size == maxLines) { truncated = true; break }
            }
            if (measureWidth(raw) <= maxWidth) current = raw
            else {
                lines.add(ellipsizeToFit(raw, maxWidth, measureWidth))
                if (lines.size == maxLines) { truncated = true; break }
            }
        }
        if (!truncated && current.isNotEmpty()) {
            if (lines.size < maxLines) lines.add(current) else truncated = true
        }
        if (truncated && lines.isNotEmpty() && !lines.last().endsWith("…")) {
            lines[lines.lastIndex] = ellipsizeToFit(lines.last(), maxWidth, measureWidth)
        }
        return lines
    }

    private fun ellipsizeToFit(text: String, maxWidth: Float, measureWidth: (String) -> Float): String {
        var base = text.trimEnd(' ', ',', ';', ':', '.', '-', '—', '·', '…')
        while (base.isNotEmpty() && measureWidth("$base…") > maxWidth) base = base.dropLast(1).trimEnd(' ', ',', ';', ':', '.', '-', '—', '·')
        return if (base.isEmpty()) "…" else "$base…"
    }

    /** Pure-JVM wrap check against the 860px / 30f / 8-line synthesis box budget. */
    internal fun fitsSynthesisBox(
        text: String,
        measureWidth: (String) -> Float,
        maxWidth: Float = SYNTHESIS_MAX_WIDTH_PX,
        maxLines: Int = SYNTHESIS_MAX_LINES,
    ): Boolean {
        if (text.isBlank()) return true
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.any { measureWidth(it) > maxWidth }) return false
        return wrapAndClampLines(text, maxWidth, maxLines + 1, measureWidth).size <= maxLines
    }

    fun renderDailyBitmap(
        context: Context,
        refraction: TarotRefractionResult,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        underMoonOverride: String? = null,
    ): Bitmap {
        val ui = LunarTarotCopy.ui(lang)
        val arcana = LunarTarotCopy.arcana(refraction.card.index, lang)
        val underMoon = underMoonOverride ?: LunarTarotCopy.underTodaysMoon(refraction, lang)
        val (out, contentTopY) = createStampedBackdrop(context, moonInfo, ui.sanctuaryTitle, underMoon, lang)
        val canvas = Canvas(out)
        val plateH = if (contentTopY <= 310f) 540f else 480f
        val plateW = plateH * 2f / 3f
        val cardRect = RectF(CX - plateW / 2f, contentTopY, CX + plateW / 2f, contentTopY + plateH)
        val bmp = LunarTarotArtworkCache.loadTarotBitmapSync(context, LunarTarotArtworkCache.majorAssetPath(refraction.card.index), 440)
        drawArcanaArtPlate(canvas, cardRect, bmp, refraction.isTurned, refraction.card.romanNumeral)
        var y = cardRect.bottom + 36f
        y += drawCenteredText(canvas, arcana.title, CX, y, 860, makePaint(TEXT, 38f, bold = true), MAX_CONTENT_BOTTOM_Y, 2) + 10f
        val badge = if (refraction.isTurned) ui.turnedBadge else ui.uprightBadge
        y += drawCenteredText(canvas, "$badge · ${arcana.archetypeKeywords}", CX, y, 860, makePaint(GOLD, 27f, italic = true), MAX_CONTENT_BOTTOM_Y, 2) + 16f
        val body = if (refraction.isTurned) arcana.turnedAspectHint else arcana.directResource
        y += drawCenteredText(canvas, body, CX, y, 860, makePaint(TEXT, 30f), (MAX_CONTENT_BOTTOM_Y - 84f).coerceAtLeast(y)) + 16f
        drawCenteredText(canvas, arcana.reflectionQuestion, CX, y, 820, makePaint(SILVER, 25f, italic = true), MAX_CONTENT_BOTTOM_Y, 2)
        drawFooter(canvas, lang)
        return out
    }

    fun renderSpreadBitmap(
        context: Context,
        reading: TarotSpreadReading,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        synthesisOverride: String? = null,
    ): Bitmap {
        val ui = LunarTarotCopy.ui(lang)
        val meta = LunarTarotCopy.spreadMeta(reading.spreadKind, lang)
        val subtitle = "${meta.title} · ${LunarTarotCopy.lunarWaveLabel(reading.lunarWave, lang)} · ${formatExportLunarDay(reading.lunarDay, lang)}"
        val (out, contentTopY) = createStampedBackdrop(context, moonInfo, ui.sanctuaryTitle, subtitle, lang)
        val canvas = Canvas(out)
        val synthY = if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS || reading.cards.size == 4) {
            drawSmallCrossPlates(context, canvas, reading.cards, lang, contentTopY)
        } else {
            val count = reading.cards.size.coerceAtLeast(1)
            val plateW = if (count == 1) 340f else 280f
            val plateH = if (count == 1) 510f else 420f
            val startX = CX - (count * plateW + (count - 1) * 36f) / 2f
            val topY = contentTopY + if (count == 1) 8f else 20f
            var maxLabelBottom = topY + plateH
            reading.cards.forEachIndexed { idx, drawn ->
                val left = startX + idx * (plateW + 36f)
                val cardCopy = LunarTarotCopy.arcana(drawn.arcanaIndex, lang)
                val bmp = LunarTarotArtworkCache.loadTarotBitmapSync(context, LunarTarotArtworkCache.majorAssetPath(drawn.arcanaIndex), if (count == 1) 440 else 280)
                val plateRect = RectF(left, topY, left + plateW, topY + plateH)
                drawArcanaArtPlate(canvas, plateRect, bmp, drawn.isTurned, TarotDeckCatalog.metaFor(drawn.arcanaIndex).romanNumeral)
                val labelY = topY + plateH + 22f
                val titleH = drawCenteredText(canvas, cardCopy.title, plateRect.centerX(), labelY, (plateW + 12f).toInt(), makePaint(TEXT, 22f, bold = true), MAX_CONTENT_BOTTOM_Y, 2)
                val slotH = drawCenteredText(canvas, LunarTarotCopy.slotLabel(drawn.slotKey, lang), plateRect.centerX(), labelY + titleH + 6f, (plateW + 12f).toInt(), makePaint(GOLD, 19f), MAX_CONTENT_BOTTOM_Y, 1)
                maxLabelBottom = maxOf(maxLabelBottom, labelY + titleH + 6f + slotH)
            }
            maxOf(topY + plateH + 114f, maxLabelBottom + 28f)
        }
        val headerH = drawCenteredText(canvas, ui.spreadSynthesisTitle.uppercase(localeFor(lang)), CX, synthY, 860, makePaint(GOLD, 26f, bold = true), MAX_CONTENT_BOTTOM_Y, 1)
        val synthesisText = synthesisOverride ?: LunarTarotCopy.spreadSynthesis(reading, lang)
        drawCenteredText(canvas, synthesisText, CX, synthY + headerH + 12f, SYNTHESIS_MAX_WIDTH_PX.toInt(), makePaint(TEXT, SYNTHESIS_FONT_SIZE_PX), MAX_CONTENT_BOTTOM_Y)
        drawFooter(canvas, lang)
        return out
    }

    fun shareDaily(
        context: Context,
        refraction: TarotRefractionResult,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        underMoonOverride: String? = null,
    ): Boolean = shareBitmap(context, renderDailyBitmap(context, refraction, moonInfo, lang, underMoonOverride), LunarTarotCopy.ui(lang).shareCardCta)

    fun shareSpread(
        context: Context,
        reading: TarotSpreadReading,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        synthesisOverride: String? = null,
    ): Boolean = shareBitmap(context, renderSpreadBitmap(context, reading, moonInfo, lang, synthesisOverride), LunarTarotCopy.ui(lang).shareCardCta)

    fun saveDailyToGallery(
        context: Context,
        refraction: TarotRefractionResult,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        underMoonOverride: String? = null,
    ): Boolean = saveBitmapToGallery(context, renderDailyBitmap(context, refraction, moonInfo, lang, underMoonOverride), "lunarium_tarot_daily_${System.currentTimeMillis()}.png")

    fun saveSpreadToGallery(
        context: Context,
        reading: TarotSpreadReading,
        moonInfo: MoonInfo,
        lang: AppLanguage,
        synthesisOverride: String? = null,
    ): Boolean = saveBitmapToGallery(context, renderSpreadBitmap(context, reading, moonInfo, lang, synthesisOverride), "lunarium_tarot_spread_${System.currentTimeMillis()}.png")

    private fun shareBitmap(context: Context, bitmap: Bitmap, chooserTitle: String): Boolean = try {
        val outFile = File(File(context.cacheDir, "passports").apply { mkdirs() }, "lunarium_tarot.png")
        val ok = FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        if (!ok) false else {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri); clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, chooserTitle).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }
    } catch (_: Exception) { false }

    private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveWithMediaStore(context, bitmap, fileName)
        else saveLegacyPictures(context, bitmap, fileName)
    } catch (_: Exception) { false } finally { bitmap.recycle() }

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
        if (!wrote) { resolver.delete(uri, null, null); return false }
        values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPictures(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        val dirs = listOfNotNull(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lunarium"),
            context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)?.let { File(it, "Lunarium") },
            File(context.filesDir, "passports"),
        )
        for (dir in dirs) runCatching {
            if (!dir.exists() && !dir.mkdirs()) return@runCatching
            val outFile = File(dir, fileName)
            if (FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }) {
                MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                return true
            }
        }
        return false
    }

    private fun createStampedBackdrop(context: Context, moonInfo: MoonInfo, title: String, subtitle: String, lang: AppLanguage): Pair<Bitmap, Float> {
        val out = Bitmap.createBitmap(CARD_W, CARD_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(BG_OLED)
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(CX, 460f, 520f, intArrayOf(BG_GLOW, 0x550E1428, Color.TRANSPARENT), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(CX, 460f, 520f, halo)
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var seed = 0x5441524F5431L
        repeat(64) { i ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val x = 80f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_W - 160f)
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val y = 80f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_H - 160f)
            if (hypot((x - CX).toDouble(), (y - 540.0)) >= 260.0) {
                starPaint.color = if (i % 4 == 0) GOLD else SILVER; starPaint.alpha = 50 + (i * 19) % 130
                canvas.drawCircle(x, y, if (i % 6 == 0) 2.2f else 1.3f, starPaint)
            }
        }
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = GOLD; alpha = 150 }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = GOLD; alpha = 75 }
        canvas.drawRoundRect(RectF(42f, 42f, CARD_W - 42f, CARD_H - 42f), 28f, 28f, outer)
        canvas.drawRoundRect(RectF(58f, 58f, CARD_W - 58f, CARD_H - 58f), 22f, 22f, inner)
        val moonBmp = MoonTextureCache.renderMoonBitmap(context, sizePx = 88, phase = moonInfo.phase, illum = moonInfo.illum)
        canvas.drawBitmap(moonBmp, CX - 44f, 94f, null); moonBmp.recycle()
        canvas.drawText(title.uppercase(localeFor(lang)), CX, 224f, makePaint(GOLD, 32f, bold = true).apply { letterSpacing = 0.08f })
        val subtitleTop = 242f
        val subtitleH = drawCenteredText(canvas, subtitle, CX, subtitleTop, SUBTITLE_MAX_WIDTH, makePaint(MUTED, 23f), maxLines = SUBTITLE_MAX_LINES)
        return out to maxOf(294f, subtitleTop + subtitleH + 22f)
    }

    internal fun drawArcanaArtPlate(canvas: Canvas, rect: RectF, bmp: Bitmap?, isTurned: Boolean, numeral: String) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0C1020.toInt() }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.4f; color = GOLD; alpha = 195 }
        canvas.drawRoundRect(rect, 20f, 20f, fill)
        if (bmp != null && !bmp.isRecycled) {
            val clipPath = android.graphics.Path().apply { addRoundRect(rect, 20f, 20f, android.graphics.Path.Direction.CW) }
            canvas.save(); canvas.clipPath(clipPath)
            if (isTurned) canvas.rotate(180f, rect.centerX(), rect.centerY())
            canvas.drawBitmap(bmp, centerCropSrcRect(bmp.width, bmp.height, rect.width() / rect.height()), rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (isTurned) canvas.drawColor(0x280B1022)
            canvas.restore()
        } else {
            canvas.drawText(numeral, rect.centerX(), rect.centerY(), makePaint(GOLD, 42f, bold = true))
        }
        canvas.drawRoundRect(rect, 20f, 20f, stroke)
    }

    private fun centerCropSrcRect(bmpW: Int, bmpH: Int, targetAspect: Float): Rect =
        if (bmpW.toFloat() / bmpH.toFloat() > targetAspect) {
            val cropW = (bmpH * targetAspect).toInt().coerceIn(1, bmpW)
            Rect((bmpW - cropW) / 2, 0, (bmpW + cropW) / 2, bmpH)
        } else {
            val cropH = (bmpW / targetAspect).toInt().coerceIn(1, bmpH)
            Rect(0, (bmpH - cropH) / 2, bmpW, (bmpH + cropH) / 2)
        }

    private fun drawFooter(canvas: Canvas, lang: AppLanguage) {
        canvas.drawText(formatExportFooter(lang), CX, FOOTER_Y, makePaint(MUTED, 22f).apply { letterSpacing = 0.08f })
    }

    internal fun drawCenteredText(
        canvas: Canvas, text: String, cx: Float, topY: Float, maxWidth: Int, paint: TextPaint,
        maxBottomY: Float = Float.POSITIVE_INFINITY, maxLines: Int = Int.MAX_VALUE, lineSpacingPx: Float = 5f,
    ): Float {
        val fm = paint.fontMetrics
        val lineH = (fm.descent - fm.ascent) + lineSpacingPx
        val allowed = minOf(maxLines, if (maxBottomY.isFinite()) ((maxBottomY - topY) / lineH).toInt() else Int.MAX_VALUE)
        if (allowed <= 0 || text.isBlank()) return 0f
        val lines = wrapAndClampLines(text, maxWidth.coerceAtLeast(100).toFloat(), allowed) { paint.measureText(it) }
        var y = topY - fm.ascent
        for (line in lines) { canvas.drawText(line, cx, y, paint); y += lineH }
        return lines.size * lineH
    }

    internal fun makePaint(colorInt: Int, sizePx: Float, bold: Boolean = false, italic: Boolean = false): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt; textSize = sizePx; textAlign = Paint.Align.CENTER
            val style = if (bold && italic) Typeface.BOLD_ITALIC else if (bold) Typeface.BOLD else if (italic) Typeface.ITALIC else Typeface.NORMAL
            typeface = Typeface.create(Typeface.SANS_SERIF, style)
        }
}
