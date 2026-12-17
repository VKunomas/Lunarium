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
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonTextureCache
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

data class DailyVerdictCardData(
    val recipientName: String,
    val todayMillis: Long,
    val evaluation: BirthDateEvaluation,
    val synthesis: PersonalDailySynthesis,
    val pureAstronomy: Boolean,
    val lang: AppLanguage = AppLanguage.RU,
    val lens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    val gender: ProfileGender = ProfileGender.UNSPECIFIED,
    val dialogueChoice: VerdictDialogueChoice? = null,
)

/**
 * Offline 1080x1440 Daily Forecast Card PNG renderer, FileProvider share, and MediaStore saver.
 * Privacy guarantee: never renders or embeds [BirthDateEvaluation] birth date fields.
 */
object DailyVerdictCardExporter {
    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1440
    private const val MOON_CENTER_X = 540f
    private const val MOON_CENTER_Y = 306f
    private const val MOON_SIZE_PX = 252

    private const val BG_OLED = 0xFF070A14.toInt()
    private const val BG_HALO_MID = 0xFF131A33.toInt()
    private const val GOLD_HEX = 0xFFD9C89A.toInt()
    private const val TEXT_HEX = 0xFFE6E9F2.toInt()
    private const val MUTED_HEX = 0xFFA0A7B4.toInt()
    private const val SILVER_HEX = 0xFFD2D8E4.toInt()
    private const val BAR_TRACK_HEX = 0xFF1A223A.toInt()
    private const val BAR_EMOTIONAL_HEX = 0xFF8FB8DE.toInt()
    private const val BAR_INTEL_HEX = 0xFFB8A9E8.toInt()

    fun renderCardBitmap(
        context: Context,
        data: DailyVerdictCardData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
        k10bCopy: MyMoonK10bCopy,
    ): Bitmap {
        val out = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val locale = localeFor(data.lang)
        val k10cCopy = myMoonK10cCopyFor(data.lang)
        val lensComp = MyMoonLensVerdictMath.computeLensVerdict(data.synthesis, data.lens, data.dialogueChoice)
        val threePart = MyMoonK10cVerdictCopy.buildVerdictThreePart(data.lang, data.gender, lensComp, data.pureAstronomy)
        canvas.drawColor(BG_OLED)

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                MOON_CENTER_X, MOON_CENTER_Y, 310f,
                intArrayOf(BG_HALO_MID, 0x660F152B, Color.TRANSPARENT),
                floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(MOON_CENTER_X, MOON_CENTER_Y, 310f, haloPaint)
        drawProceduralStars(canvas)
        drawFrame(canvas)

        val titleText = if (data.pureAstronomy) k10bCopy.verdictPureAstroTitle else k10bCopy.verdictCardTitle
        canvas.drawText(titleText.uppercase(locale), MOON_CENTER_X, 106f, makeTextPaint(GOLD_HEX, 28f, bold = true).apply { letterSpacing = 0.08f })
        data.recipientName.trim().takeIf { it.isNotEmpty() }?.let { name ->
            canvas.drawText("${k10bCopy.lovedOneForPrefix} $name", MOON_CENTER_X, 146f, makeTextPaint(SILVER_HEX, 25f, bold = true))
        }

        val todayInfo = MoonCalculator.info(data.todayMillis)
        val moonBitmap = MoonTextureCache.renderMoonBitmap(context, MOON_SIZE_PX, todayInfo.phase, todayInfo.illum)
        canvas.drawBitmap(moonBitmap, MOON_CENTER_X - MOON_SIZE_PX / 2f, MOON_CENTER_Y - MOON_SIZE_PX / 2f, null)
        moonBitmap.recycle()

        val phaseName = strings.phases[todayInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
        val todayDate = formatShortDate(data.todayMillis, strings.lang)
        val lunarDay = floor(todayInfo.age).toInt().coerceIn(0, 29) + 1
        val illumPct = (todayInfo.illum * 100.0).roundToInt().coerceIn(0, 100)
        val lunarDayLine = String.format(locale, copy.passportLunarDayTemplate, lunarDay)

        canvas.drawText("$todayDate · $phaseName", MOON_CENTER_X, 476f, makeTextPaint(TEXT_HEX, 27f, bold = true))
        canvas.drawText("$lunarDayLine · ${strings.illum}: $illumPct%", MOON_CENTER_X, 514f, makeTextPaint(MUTED_HEX, 22f))

        val lensLabel = k10cCopy.lensLabels[data.lens].orEmpty()
        val badgeText = "$lensLabel · ${lensComp.scorePercent}%".uppercase(locale)
        val badgePaint = makeTextPaint(GOLD_HEX, 22f, bold = true).apply { letterSpacing = 0.06f }
        val badgeHalfW = (badgePaint.measureText(badgeText) + 56f) / 2f
        val badgeRect = RectF(MOON_CENTER_X - badgeHalfW, 536f, MOON_CENTER_X + badgeHalfW, 582f)
        canvas.drawRoundRect(badgeRect, 23f, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_HEX; alpha = 36 })
        canvas.drawRoundRect(badgeRect, 23f, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.6f; color = GOLD_HEX; alpha = 155 })
        canvas.drawText(badgeText, MOON_CENTER_X, 567f, badgePaint)

        var cursorY = 618f
        canvas.drawText(threePart.waveTitle.uppercase(locale), MOON_CENTER_X, cursorY, makeTextPaint(GOLD_HEX, 20f, bold = true).apply { letterSpacing = 0.06f })
        cursorY = drawCenteredBlock(canvas, threePart.waveBody, makeTextPaint(TEXT_HEX, 24f), 860, cursorY + 12f) + 18f
        cursorY = drawBlindSpotCard(canvas, locale, threePart.blindSpotTitle, threePart.blindSpotBody, cursorY) + 16f
        cursorY = drawDoDontPair(canvas, locale, threePart.doTitle, threePart.doBody, threePart.dontTitle, threePart.dontBody, cursorY) + 22f

        canvas.drawText(k10bCopy.biorhythmSectionTitle.uppercase(locale), MOON_CENTER_X, cursorY, makeTextPaint(MUTED_HEX, 20f, bold = true).apply { letterSpacing = 0.06f })
        cursorY += 20f
        val bio = data.synthesis.biorhythm
        cursorY = drawBioBarRow(canvas, copy.physicalLabel, bio.physicalPercent, GOLD_HEX, cursorY)
        cursorY = drawBioBarRow(canvas, copy.emotionalLabel, bio.emotionalPercent, BAR_EMOTIONAL_HEX, cursorY)
        cursorY = drawBioBarRow(canvas, copy.intellectualLabel, bio.intellectualPercent, BAR_INTEL_HEX, cursorY)

        if (!data.pureAstronomy && copy.majorArcana.isNotEmpty() && cursorY < 1235f) {
            val arcana = copy.majorArcana[data.synthesis.arcanaIndex % copy.majorArcana.size]
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GOLD_HEX; alpha = 64; strokeWidth = 1.5f }
            canvas.drawLine(160f, cursorY + 8f, CARD_WIDTH - 160f, cursorY + 8f, linePaint)
            cursorY += 42f
            canvas.drawText("${copy.tarotLabel}: ${arcana.numeral} · ${arcana.name}", MOON_CENTER_X, cursorY, makeTextPaint(GOLD_HEX, 24f, bold = true))
            if (cursorY < 1272f) drawCenteredBlock(canvas, arcana.insight, makeTextPaint(SILVER_HEX, 21f, italic = true), 840, cursorY + 12f)
        }

        canvas.drawText(k10bCopy.cardBrandFooter, MOON_CENTER_X, 1362f, makeTextPaint(MUTED_HEX, 22f))
        return out
    }

    fun shareCard(
        context: Context,
        data: DailyVerdictCardData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
        k10bCopy: MyMoonK10bCopy,
    ): Boolean = try {
        val bitmap = renderCardBitmap(context, data, strings, copy, k10bCopy)
        val outFile = File(File(context.cacheDir, "passports").apply { mkdirs() }, "lunarium_daily_forecast.png")
        FileOutputStream(outFile).use { stream ->
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { bitmap.recycle(); return false }
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, k10bCopy.shareForecastButton).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: Exception) { false }

    fun saveToGallery(
        context: Context,
        data: DailyVerdictCardData,
        strings: LunariumStrings,
        copy: MyMoonK10Copy,
        k10bCopy: MyMoonK10bCopy,
    ): Boolean {
        val bitmap = renderCardBitmap(context, data, strings, copy, k10bCopy)
        val fileName = "lunarium_forecast_${data.todayMillis / 1000L}.png"
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Lunarium")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
                val written = resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } == true
                values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                written
            } else {
                @Suppress("DEPRECATION")
                val publicDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Lunarium")
                val targetDir = if ((publicDir.exists() || publicDir.mkdirs()) && publicDir.canWrite()) {
                    publicDir
                } else {
                    File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Lunarium")
                }
                targetDir.mkdirs()
                val outFile = File(targetDir, fileName)
                val ok = FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                if (ok) MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), arrayOf("image/png"), null)
                ok
            }
        } catch (_: Exception) { false } finally { bitmap.recycle() }
    }

    private fun drawBioBarRow(canvas: Canvas, label: String, percent: Int, fillColor: Int, topY: Float): Float {
        val safePct = percent.coerceIn(-100, 100)
        val pctLabel = if (safePct > 0) "+$safePct%" else "$safePct%"
        canvas.drawText(label, 160f, topY + 21f, makeTextPaint(SILVER_HEX, 24f).apply { textAlign = Paint.Align.LEFT })
        canvas.drawText(pctLabel, 920f, topY + 21f, makeTextPaint(TEXT_HEX, 24f, bold = true).apply { textAlign = Paint.Align.RIGHT })
        val barLeft = 290f; val barRight = 820f; val midX = (barLeft + barRight) / 2f; val barTop = topY + 6f; val barBottom = barTop + 14f
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BAR_TRACK_HEX })
        canvas.drawLine(midX, barTop - 1f, midX, barBottom + 1f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = MUTED_HEX; alpha = 120; strokeWidth = 1.5f })
        if (safePct != 0) {
            val span = ((barRight - barLeft) / 2f) * (kotlin.math.abs(safePct) / 100f)
            val left = if (safePct > 0) midX else midX - span
            val right = if (safePct > 0) midX + span else midX
            canvas.drawRoundRect(RectF(left, barTop, right, barBottom), 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor; alpha = if (safePct > 0) 255 else 155 })
        }
        return topY + 42f
    }

    private fun drawBlindSpotCard(canvas: Canvas, locale: Locale, title: String, body: String, topY: Float): Float {
        val bodyLayout = buildLeftLayout(body, makeTextPaint(TEXT_HEX, 21f, align = Paint.Align.LEFT), 800)
        val boxBottom = topY + 46f + bodyLayout.height + 14f
        val rect = RectF(104f, topY, CARD_WIDTH - 104f, boxBottom)
        canvas.drawRoundRect(rect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x7011172C })
        canvas.drawRoundRect(rect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = 0x4DE0B466 })
        canvas.drawRoundRect(RectF(122f, topY + 14f, 128f, boxBottom - 14f), 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE0B466.toInt() })
        canvas.drawText(title.uppercase(locale), 148f, topY + 33f, makeTextPaint(0xFFE6C37E.toInt(), 18f, bold = true, align = Paint.Align.LEFT).apply { letterSpacing = 0.05f })
        canvas.save(); canvas.translate(148f, topY + 44f); bodyLayout.draw(canvas); canvas.restore()
        return boxBottom
    }

    private fun drawDoDontPair(
        canvas: Canvas, locale: Locale,
        doTitle: String, doBody: String, dontTitle: String, dontBody: String, topY: Float,
    ): Float {
        val doLayout = buildLeftLayout(doBody, makeTextPaint(TEXT_HEX, 20f, align = Paint.Align.LEFT), 386)
        val dontLayout = buildLeftLayout(dontBody, makeTextPaint(SILVER_HEX, 20f, align = Paint.Align.LEFT), 386)
        val boxBottom = topY + 48f + maxOf(doLayout.height, dontLayout.height) + 14f
        drawPairCard(canvas, RectF(104f, topY, 530f, boxBottom), 0x5510182B, 0x55D9C89A, doTitle.uppercase(locale), GOLD_HEX, doLayout, 124f, topY)
        drawPairCard(canvas, RectF(550f, topY, 976f, boxBottom), 0x5510162B, 0x3DD2D8E4, dontTitle.uppercase(locale), SILVER_HEX, dontLayout, 570f, topY)
        return boxBottom
    }

    private fun drawPairCard(canvas: Canvas, rect: RectF, fillHex: Int, strokeHex: Int, title: String, titleColor: Int, layout: StaticLayout, textX: Float, topY: Float) {
        canvas.drawRoundRect(rect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillHex })
        canvas.drawRoundRect(rect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f; color = strokeHex })
        canvas.drawText(title, textX, topY + 32f, makeTextPaint(titleColor, 17f, bold = true, align = Paint.Align.LEFT).apply { letterSpacing = 0.04f })
        canvas.save(); canvas.translate(textX, topY + 44f); layout.draw(canvas); canvas.restore()
    }

    private fun buildLeftLayout(text: String, paint: TextPaint, maxWidth: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(4f, 1.06f).build()

    private fun drawCenteredBlock(canvas: Canvas, text: String, paint: TextPaint, maxWidth: Int, topY: Float): Float {
        val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setLineSpacing(5f, 1.08f).build()
        canvas.save(); canvas.translate(MOON_CENTER_X - maxWidth / 2f, topY); layout.draw(canvas); canvas.restore()
        return topY + layout.height
    }

    private fun drawProceduralStars(canvas: Canvas) {
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var seed = 0x4C554E415249554DL
        repeat(68) { idx ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val x = 84f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_WIDTH - 168f)
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val y = 84f + (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * (CARD_HEIGHT - 168f)
            if (hypot((x - MOON_CENTER_X).toDouble(), (y - MOON_CENTER_Y).toDouble()) < 185.0) return@repeat
            starPaint.color = if (idx % 5 == 0) GOLD_HEX else SILVER_HEX
            starPaint.alpha = 55 + (idx * 23) % 135
            canvas.drawCircle(x, y, if (idx % 7 == 0) 2.5f else 1.4f, starPaint)
        }
    }

    private fun drawFrame(canvas: Canvas) {
        val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = GOLD_HEX; alpha = 145 }
        val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = GOLD_HEX; alpha = 72 }
        canvas.drawRoundRect(RectF(44f, 44f, CARD_WIDTH - 44f, CARD_HEIGHT - 44f), 28f, 28f, outer)
        canvas.drawRoundRect(RectF(60f, 60f, CARD_WIDTH - 60f, CARD_HEIGHT - 60f), 22f, 22f, inner)
    }

    private fun makeTextPaint(colorInt: Int, sizePx: Float, bold: Boolean = false, italic: Boolean = false, align: Paint.Align = Paint.Align.CENTER): TextPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colorInt; textSize = sizePx; textAlign = align
            typeface = Typeface.create(Typeface.SANS_SERIF, when { bold && italic -> Typeface.BOLD_ITALIC; bold -> Typeface.BOLD; italic -> Typeface.ITALIC; else -> Typeface.NORMAL })
        }
}
