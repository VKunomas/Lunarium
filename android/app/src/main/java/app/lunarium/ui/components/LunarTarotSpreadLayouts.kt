package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotDrawnCard
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/**
 * Curved 22-card face-down fan supporting horizontal finger scrub AND tap with haptic detents.
 */
@Composable
fun TactileTarotFan(
    selectedIndices: List<Int>,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onPickCard: (Int) -> Unit,
    modifier: Modifier = Modifier,
    deckOrder: List<Int> = (0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT).toList(),
) {
    val haptic = LocalHapticFeedback.current
    var focusedIdx by remember(deckOrder) { mutableIntStateOf(-1) }
    val curSelected by rememberUpdatedState(selectedIndices)
    val curDeckOrder by rememberUpdatedState(deckOrder)
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val curOnPick by rememberUpdatedState(onPickCard)

    fun indexAt(x: Float, widthPx: Float): Int =
        ((x / widthPx.coerceAtLeast(1f)).coerceIn(0f, 0.9999f) * TarotDeckCatalog.MAJOR_ARCANA_COUNT)
            .toInt().coerceIn(0, TarotDeckCatalog.MAJOR_ARCANA_COUNT - 1)

    fun commitIndex(candidate: Int) {
        val target = curDeckOrder.getOrElse(candidate) { candidate }
        if (target in curSelected) return
        if (curHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        focusedIdx = -1
        curOnPick(target)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().height(140.dp)
            .pointerInput(Unit) {
                detectTapGestures { pos -> val idx = indexAt(pos.x, size.width.toFloat()); focusedIdx = idx; commitIndex(idx) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { pos ->
                        focusedIdx = indexAt(pos.x, size.width.toFloat())
                        if (curHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val idx = indexAt(change.position.x, size.width.toFloat())
                        if (idx != focusedIdx) { focusedIdx = idx; if (curHaptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    },
                    onDragEnd = { val idx = focusedIdx; if (idx >= 0) commitIndex(idx) else focusedIdx = -1 },
                    onDragCancel = { focusedIdx = -1 },
                )
            },
    ) {
        val cardW = 50.dp; val cardH = 82.dp
        val count = TarotDeckCatalog.MAJOR_ARCANA_COUNT
        val usableW = (maxWidth - cardW).coerceAtLeast(1.dp)

        for (i in 0 until count) {
            val isPicked = deckOrder.getOrElse(i) { i } in selectedIndices
            val isFocused = i == focusedIdx && !isPicked
            val norm = (i / (count - 1).toFloat()) * 2f - 1f
            val xOffset = usableW * (i / (count - 1).toFloat())
            val archDrop = 18.dp * (norm * norm)
            val lift by animateDpAsState(
                targetValue = if (isFocused) (-22).dp else if (isPicked) 12.dp else 0.dp,
                animationSpec = if (reducedMotion) snap() else tween(140, easing = FastOutSlowInEasing),
                label = "fan_lift_$i",
            )
            Surface(
                color = Color(0xFF17110D),
                shape = RoundedCornerShape(9.dp),
                border = BorderStroke(if (isFocused) 1.2.dp else 0.7.dp, if (isFocused) LunariumColors.ScrubGold else LunariumColors.AccentGold.copy(alpha = 0.42f)),
                modifier = Modifier.offset(x = xOffset, y = 26.dp + archDrop + lift).size(cardW, cardH).zIndex(if (isFocused) 30f else i.toFloat())
                    .graphicsLayer {
                        rotationZ = norm * 16f
                        alpha = if (isPicked) 0.22f else 1f
                        scaleX = if (isFocused) 1.08f else 1f
                        scaleY = if (isFocused) 1.08f else 1f
                    },
            ) {
                LunarTarotCardBackCanvas(chargeProgress = if (isFocused) 0.55f else 0f, breathAlpha = 0.28f, compact = true)
            }
        }
    }
}

/**
 * Spatial spread board rendering all 6 Lunarium Tarot spread geometries with sequential flip animation.
 */
@Composable
fun TarotSpreadBoard(
    spreadKind: TarotSpreadKind,
    cards: List<TarotDrawnCard>,
    slotKeys: List<String>,
    revealed: Boolean,
    focusedSlot: Int,
    lang: AppLanguage,
    reducedMotion: Boolean,
    onSelectSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onFlipCard: ((Int) -> Unit)? = null,
    hapticsEnabled: Boolean = true,
) {
    val haptic = LocalHapticFeedback.current
    var flipStep by remember(cards.size, revealed, spreadKind) { mutableIntStateOf(if (!revealed) 0 else if (reducedMotion) cards.size else 0) }
    LaunchedEffect(cards.size, revealed, reducedMotion, spreadKind) {
        if (!revealed) { flipStep = 0; return@LaunchedEffect }
        if (reducedMotion) { flipStep = cards.size; return@LaunchedEffect }
        flipStep = 0
        for (i in 1..cards.size) { delay(150L); flipStep = i }
    }

    @Composable
    fun slot(idx: Int, w: Dp, h: Dp, mod: Modifier = Modifier, labelMaxW: Dp = w + 18.dp) {
        SpreadSlotCard(
            slotIndex = idx, card = cards.getOrNull(idx), slotKey = slotKeys.getOrElse(idx) { "" },
            isRevealed = revealed && flipStep >= idx + 1, isFocused = focusedSlot == idx,
            cardWidth = w, cardHeight = h, labelMaxWidth = labelMaxW, lang = lang, reducedMotion = reducedMotion,
            onClick = { onSelectSlot(idx) },
            onFlip = onFlipCard?.let { cb ->
                {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    cb(idx)
                }
            },
            modifier = mod,
        )
    }

    val boardHeight = when (spreadKind) {
        TarotSpreadKind.MOMENT_PULSE -> 224.dp
        TarotSpreadKind.FORK_IN_PATH -> 296.dp
        TarotSpreadKind.SMALL_CROSS -> 340.dp
        else -> 210.dp
    }
    val palette = LocalMyMoonTextPalette.current

    Surface(
        color = palette.insetSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.95.dp, LunariumColors.AccentGold.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp).height(boardHeight),
            contentAlignment = Alignment.Center,
        ) {
            SpreadBackdropGeometry(spreadKind = spreadKind, modifier = Modifier.matchParentSize())

            when (spreadKind) {
                TarotSpreadKind.MOMENT_PULSE -> slot(0, 114.dp, 171.dp, labelMaxW = 180.dp)
                TarotSpreadKind.FORK_IN_PATH -> Box(Modifier.fillMaxSize()) {
                    slot(0, 72.dp, 108.dp, Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 2.dp).graphicsLayer { rotationZ = -5f }, labelMaxW = 108.dp)
                    slot(1, 72.dp, 108.dp, Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 2.dp).graphicsLayer { rotationZ = 5f }, labelMaxW = 108.dp)
                    slot(2, 72.dp, 108.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp), labelMaxW = 136.dp)
                }
                TarotSpreadKind.POINT_OF_CLARITY -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    for (i in 0..2) slot(i, 82.dp, 123.dp, labelMaxW = 92.dp)
                }
                TarotSpreadKind.DIALOGUE_BOUNDARIES -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    listOf(0, 2, 1).forEach { i -> slot(i, if (i == 2) 82.dp else 76.dp, if (i == 2) 123.dp else 114.dp, Modifier.padding(top = if (i == 2) 0.dp else 10.dp), labelMaxW = if (i == 2) 94.dp else 88.dp) }
                }
                TarotSpreadKind.LUNAR_THRESHOLD -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    listOf(0 to (-6f to 16.dp), 1 to (0f to 0.dp), 2 to (6f to 16.dp)).forEach { (i, st) -> slot(i, 76.dp, 114.dp, Modifier.padding(top = st.second).graphicsLayer { rotationZ = st.first }, labelMaxW = 86.dp) }
                }
                TarotSpreadKind.SMALL_CROSS -> Box(modifier = Modifier.fillMaxSize()) {
                    slot(0, 70.dp, 105.dp, Modifier.align(Alignment.TopCenter).padding(top = 2.dp), labelMaxW = 88.dp)
                    slot(1, 70.dp, 105.dp, Modifier.align(Alignment.CenterStart).padding(start = 2.dp), labelMaxW = 82.dp)
                    slot(2, 70.dp, 105.dp, Modifier.align(Alignment.CenterEnd).padding(end = 2.dp), labelMaxW = 82.dp)
                    slot(3, 70.dp, 105.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp), labelMaxW = 88.dp)
                }
            }
        }
    }
}

@Composable
private fun SpreadBackdropGeometry(spreadKind: TarotSpreadKind, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.5f
        val lineCol = LunariumColors.AccentGold.copy(alpha = 0.24f)
        val stroke = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round)
        when (spreadKind) {
            TarotSpreadKind.MOMENT_PULSE -> {
                drawCircle(lineCol, radius = size.minDimension * 0.44f, center = Offset(cx, cy), style = stroke)
                drawCircle(lineCol.copy(alpha = 0.14f), radius = size.minDimension * 0.54f, center = Offset(cx, cy), style = stroke)
            }
            TarotSpreadKind.FORK_IN_PATH -> {
                drawLine(lineCol, Offset(cx, h * 0.72f), Offset(w * 0.20f, h * 0.28f), stroke.width)
                drawLine(lineCol, Offset(cx, h * 0.72f), Offset(w * 0.80f, h * 0.28f), stroke.width)
            }
            TarotSpreadKind.POINT_OF_CLARITY, TarotSpreadKind.DIALOGUE_BOUNDARIES -> {
                drawLine(lineCol, Offset(w * 0.16f, cy), Offset(w * 0.84f, cy), stroke.width)
            }
            TarotSpreadKind.LUNAR_THRESHOLD -> {
                val arc = Path().apply { moveTo(w * 0.12f, h * 0.66f); quadraticTo(cx, h * 0.14f, w * 0.88f, h * 0.66f) }
                drawPath(arc, lineCol, style = stroke)
            }
            TarotSpreadKind.SMALL_CROSS -> {
                drawLine(lineCol, Offset(cx, h * 0.18f), Offset(cx, h * 0.82f), stroke.width)
                drawLine(lineCol, Offset(w * 0.16f, cy), Offset(w * 0.84f, cy), stroke.width)
                drawCircle(lineCol, radius = 9.dp.toPx(), center = Offset(cx, cy), style = stroke)
            }
        }
    }
}

@Composable
private fun SpreadSlotCard(
    slotIndex: Int,
    card: TarotDrawnCard?,
    slotKey: String,
    isRevealed: Boolean,
    isFocused: Boolean,
    cardWidth: Dp,
    cardHeight: Dp,
    labelMaxWidth: Dp,
    lang: AppLanguage,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    onFlip: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val angle by animateFloatAsState(
        targetValue = if (isRevealed && card != null) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(420, easing = FastOutSlowInEasing),
        label = "spread_flip_$slotIndex",
    )
    val showFront = angle >= 90f && card != null
    val displayRot = if (showFront) angle - 180f else angle
    val label = remember(slotKey, slotIndex, lang) { "${slotIndex + 1} · ${LunarTarotCopy.slotLabel(slotKey, lang)}" }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Surface(
            color = Color(0xFF17110D),
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(
                width = if (isFocused && showFront) 1.4.dp else 0.85.dp,
                color = if (isFocused && showFront) LunariumColors.ScrubGold else if (card != null) LunariumColors.AccentGold.copy(alpha = 0.45f) else LunariumColors.Border,
            ),
            modifier = Modifier.size(cardWidth, cardHeight).graphicsLayer { rotationY = displayRot; cameraDistance = 12f * density }
                .clip(RoundedCornerShape(11.dp)).clickable(enabled = showFront, role = Role.Button, onClick = onClick),
        ) {
            when {
                card == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("${slotIndex + 1}", color = LunariumColors.Muted.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                !showFront -> LunarTarotCardBackCanvas(breathAlpha = 0.32f, compact = true)
                else -> {
                    val meta = TarotDeckCatalog.metaFor(card.arcanaIndex)
                    LunarTarotArcanaArt(
                        arcanaIndex = card.arcanaIndex,
                        romanNumeral = meta.romanNumeral,
                        isTurned = card.isTurned,
                        compact = true,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
        Text(
            text = label, color = if (isFocused && showFront) LunariumColors.AccentGold else LunariumColors.Muted,
            fontSize = 10.sp, lineHeight = 11.5.sp, fontWeight = if (isFocused && showFront) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.widthIn(max = labelMaxWidth),
        )
    }
}

@Composable
internal fun TarotFlip180CircleButton(
    isTurned: Boolean,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    size: Dp = LunariumNavTokens.CircleDiameter,
    reducedMotion: Boolean = false,
    cardTitle: String = "",
    onClick: () -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    val ringRotation by animateFloatAsState(
        targetValue = if (isTurned) -180f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 280),
        label = "tarot_flip_ring",
    )
    val ringColor = LunariumColors.AccentGold.copy(alpha = if (isTurned) 0.96f else 0.72f)
    val bgColor = if (isTurned) Color(0x3AD9B272) else palette.insetSurface
    val desc = if (cardTitle.isNotBlank()) LunarTarotPractitionerCopy.flipCardContentDesc(cardTitle, isTurned, lang) else LunarTarotPractitionerCopy.flipCardAction(lang)
    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = desc }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(size).clip(CircleShape).background(bgColor))
        Canvas(Modifier.requiredSize(size + 10.dp).graphicsLayer { rotationZ = ringRotation }) {
            val scale = if (size >= 35.dp) 1f else 0.86f
            val strokePx = 1.4.dp.toPx()
            val ringR = (size.toPx() - strokePx) / 2f
            val center = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
            val arcSize = Size(ringR * 2f, ringR * 2f)
            val startAngle = -135f
            val sweepAngle = -282f
            drawArc(ringColor, startAngle, sweepAngle, useCenter = false, topLeft = Offset(center.x - ringR, center.y - ringR), size = arcSize, style = Stroke(strokePx, cap = StrokeCap.Round))
            val endRad = Math.toRadians((startAngle + sweepAngle).toDouble())
            val rx = cos(endRad).toFloat(); val ry = sin(endRad).toFloat()
            val tangentRad = endRad - Math.PI / 2.0
            val tx = cos(tangentRad).toFloat(); val ty = sin(tangentRad).toFloat()
            val end = Offset(center.x + ringR * rx, center.y + ringR * ry)
            val tipFwd = 4.4.dp.toPx() * scale; val tailBack = 3.8.dp.toPx() * scale; val halfW = 3.3.dp.toPx() * scale
            val base = Offset(end.x - tx * tailBack, end.y - ty * tailBack)
            val arrowPath = Path().apply {
                moveTo(end.x + tx * tipFwd, end.y + ty * tipFwd)
                lineTo(base.x + rx * halfW, base.y + ry * halfW)
                lineTo(base.x - rx * halfW, base.y - ry * halfW)
                close()
            }
            drawPath(arrowPath, color = ringColor, style = Fill)
        }
        Text(
            text = "180°",
            color = if (isTurned) LunariumColors.AccentGold else palette.badgeText,
            fontSize = if (size >= 35.dp) 10.sp else 8.5.sp,
            lineHeight = if (size >= 35.dp) 11.sp else 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.3).sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
        )
    }
}
