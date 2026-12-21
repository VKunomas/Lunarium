package app.lunarium.ui.passport

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotDrawnCard
import app.lunarium.ui.components.LunarTarotArtworkCache
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy

/** Pure-JVM rectangle representing one card slot inside the 1080×1440 diamond cross PNG export. */
internal data class CrossCardSlotRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/** Pure-JVM line segment for subtle gold cross axes drawn behind the 4 diamond plates. */
internal data class CrossAxisSegment(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
)

/** Computed diamond cross layout geometry for the 4-card Small Cross PNG export. */
internal data class CrossExportLayout(
    val slots: List<CrossCardSlotRect>,
    val verticalAxis: CrossAxisSegment,
    val horizontalAxis: CrossAxisSegment,
    val centerX: Float,
    val centerY: Float,
    val synthesisTopY: Float,
)

internal const val CROSS_CARD_WIDTH = 144f
internal const val CROSS_CARD_HEIGHT = 216f
internal const val CROSS_CENTER_X = 540f
internal const val CROSS_LEFT_CX = 236f
internal const val CROSS_RIGHT_CX = 844f
internal const val CROSS_VERTICAL_STEP = 302f
internal const val CROSS_SYNTHESIS_CLEARANCE_Y = 88f

/** Pure-JVM geometry helper computing 4 non-overlapping 2:3 diamond plates and safe synthesis top Y. */
internal fun computeCrossExportSlots(contentTopY: Float): CrossExportLayout {
    val halfW = CROSS_CARD_WIDTH / 2f
    val top0 = contentTopY + 6f
    val top3 = top0 + CROSS_VERTICAL_STEP
    val midTop = (top0 + top3) / 2f
    val slot0 = CrossCardSlotRect(CROSS_CENTER_X - halfW, top0, CROSS_CENTER_X + halfW, top0 + CROSS_CARD_HEIGHT)
    val slot1 = CrossCardSlotRect(CROSS_LEFT_CX - halfW, midTop, CROSS_LEFT_CX + halfW, midTop + CROSS_CARD_HEIGHT)
    val slot2 = CrossCardSlotRect(CROSS_RIGHT_CX - halfW, midTop, CROSS_RIGHT_CX + halfW, midTop + CROSS_CARD_HEIGHT)
    val slot3 = CrossCardSlotRect(CROSS_CENTER_X - halfW, top3, CROSS_CENTER_X + halfW, top3 + CROSS_CARD_HEIGHT)
    val cy = midTop + CROSS_CARD_HEIGHT / 2f
    return CrossExportLayout(
        slots = listOf(slot0, slot1, slot2, slot3),
        verticalAxis = CrossAxisSegment(CROSS_CENTER_X, slot0.centerY, CROSS_CENTER_X, slot3.centerY),
        horizontalAxis = CrossAxisSegment(slot1.centerX, cy, slot2.centerX, cy),
        centerX = CROSS_CENTER_X,
        centerY = cy,
        synthesisTopY = slot3.bottom + CROSS_SYNTHESIS_CLEARANCE_Y,
    )
}

/** Draws subtle gold cross axes and the 4 diamond Small Cross plates, returning safe synthesisTopY. */
internal fun drawSmallCrossPlates(
    context: Context,
    canvas: Canvas,
    cards: List<TarotDrawnCard>,
    lang: AppLanguage,
    contentTopY: Float,
): Float {
    val layout = computeCrossExportSlots(contentTopY)
    val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = LunarTarotCardExporter.GOLD
        alpha = 72
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(layout.verticalAxis.startX, layout.verticalAxis.startY, layout.verticalAxis.endX, layout.verticalAxis.endY, axisPaint)
    canvas.drawLine(layout.horizontalAxis.startX, layout.horizontalAxis.startY, layout.horizontalAxis.endX, layout.horizontalAxis.endY, axisPaint)
    canvas.drawCircle(layout.centerX, layout.centerY, 16f, axisPaint)

    val titlePaint = LunarTarotCardExporter.makePaint(LunarTarotCardExporter.TEXT, 19f, bold = true)
    val slotPaint = LunarTarotCardExporter.makePaint(LunarTarotCardExporter.GOLD, 17f)
    var maxBottomLabelY = layout.slots.last().bottom
    layout.slots.forEachIndexed { idx, slot ->
        val drawn = cards.getOrNull(idx) ?: return@forEachIndexed
        val plateRect = RectF(slot.left, slot.top, slot.right, slot.bottom)
        val bmp = LunarTarotArtworkCache.loadTarotBitmapSync(context, LunarTarotArtworkCache.majorAssetPath(drawn.arcanaIndex), 220)
        LunarTarotCardExporter.drawArcanaArtPlate(canvas, plateRect, bmp, drawn.isTurned, TarotDeckCatalog.metaFor(drawn.arcanaIndex).romanNumeral)
        val labelY = slot.bottom + 6f
        val cardCopy = LunarTarotCopy.arcana(drawn.arcanaIndex, lang)
        val titleH = LunarTarotCardExporter.drawCenteredText(
            canvas, cardCopy.title, slot.centerX, labelY, 220, titlePaint,
            LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y, maxLines = 2, lineSpacingPx = 1f,
        )
        val slotH = LunarTarotCardExporter.drawCenteredText(
            canvas, LunarTarotCopy.slotLabel(drawn.slotKey, lang), slot.centerX, labelY + titleH + 1f, 220, slotPaint,
            LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y, maxLines = 1, lineSpacingPx = 1f,
        )
        if (idx == 3) maxBottomLabelY = maxOf(maxBottomLabelY, labelY + titleH + 1f + slotH)
    }
    return maxOf(layout.synthesisTopY, maxBottomLabelY + 14f)
}
