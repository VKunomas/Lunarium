package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

/**
 * Manual physical-deck entry panel for 1-, 3-, and 4-card Major Arcana spreads.
 * Enforces zero duplicates across slots and provides explicit per-slot orientation toggles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LunarTarotPhysicalDeckPicker(
    slotKeys: List<String>,
    selectedCards: Map<Int, Int>,
    turnedFlags: Map<Int, Boolean>,
    lang: AppLanguage,
    onAssignCard: (slotIndex: Int, arcanaIndex: Int) -> Unit,
    onToggleTurned: (slotIndex: Int, isTurned: Boolean) -> Unit,
    onClear: () -> Unit,
    onBuildSpread: () -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var pickerSlot by remember(slotKeys) { mutableStateOf<Int?>(null) }
    val allFilled = slotKeys.indices.all { selectedCards.containsKey(it) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            color = palette.insetSurface,
            shape = RoundedCornerShape(11.dp),
            border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(LunarTarotPractitionerCopy.physicalSeparateMajorCue(lang), color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, lineHeight = 15.sp)
                Text(LunarTarotPractitionerCopy.physicalDeckHint(lang), color = palette.secondary, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }

        slotKeys.forEachIndexed { idx, slotKey ->
            val slotLabel = remember(slotKey, lang) { LunarTarotCopy.slotLabel(slotKey, lang) }
            val arcanaIdx = selectedCards[idx]
            val isTurned = turnedFlags[idx] == true
            val meta = arcanaIdx?.let { TarotDeckCatalog.metaFor(it) }
            val arcanaCopy = remember(arcanaIdx, lang) { arcanaIdx?.let { LunarTarotCopy.arcana(it, lang) } }
            val hasCard = meta != null && arcanaCopy != null

            Surface(
                color = palette.cardSurface,
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(if (hasCard) 0.9.dp else 0.75.dp, if (hasCard) LunariumColors.AccentGold.copy(alpha = 0.50f) else palette.outerCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(24.dp).clip(RoundedCornerShape(999.dp)).background(palette.badgeBg)
                                .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp)),
                        ) {
                            Text("${idx + 1}", color = LunariumColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(slotLabel, color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 14.sp)
                            Text(
                                text = if (hasCard) "${meta.romanNumeral} · ${arcanaCopy.title}" else LunarTarotPractitionerCopy.slotEmptyLabel(lang),
                                color = if (hasCard) palette.primary else palette.muted,
                                fontSize = 13.5.sp,
                                fontWeight = if (hasCard) FontWeight.Medium else FontWeight.Normal,
                                maxLines = 2,
                                lineHeight = 17.sp,
                            )
                        }
                        PickerPill(
                            label = if (!hasCard) LunarTarotPractitionerCopy.slotEmptyLabel(lang) else LunarTarotPractitionerCopy.changeCardAction(lang),
                            selected = !hasCard,
                            onClick = { LunariumHaptics.tickSoftTap(view); pickerSlot = idx },
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PickerPill(LunarTarotPractitionerCopy.uprightShort(lang), selected = !isTurned) {
                            LunariumHaptics.tickSoftTap(view); onToggleTurned(idx, false)
                        }
                        PickerPill(LunarTarotPractitionerCopy.turnedShort(lang), selected = isTurned) {
                            LunariumHaptics.tickSoftTap(view); onToggleTurned(idx, true)
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickerPill(LunarTarotPractitionerCopy.clearSelectionAction(lang), selected = false, modifier = Modifier.weight(0.9f), enabled = selectedCards.isNotEmpty()) {
                LunariumHaptics.tickSoftTap(view); onClear()
            }
            PickerPill(LunarTarotPractitionerCopy.buildSpreadAction(lang), selected = allFilled, modifier = Modifier.weight(1.3f), enabled = allFilled) {
                LunariumHaptics.tickSoftTap(view); onBuildSpread()
            }
        }
    }

    val openSlot = pickerSlot
    if (openSlot != null && openSlot in slotKeys.indices) {
        val takenByOthers = remember(selectedCards, openSlot) { selectedCards.filterKeys { it != openSlot }.values.toSet() }
        ArcanaSlotPickerDialog(
            slotLabel = "${openSlot + 1} · ${LunarTarotCopy.slotLabel(slotKeys[openSlot], lang)}",
            currentArcana = selectedCards[openSlot],
            takenByOthers = takenByOthers,
            lang = lang,
            onDismiss = { pickerSlot = null },
            onPick = { chosen ->
                LunariumHaptics.tickSoftTap(view)
                onAssignCard(openSlot, chosen)
                val updated = selectedCards + (openSlot to chosen)
                pickerSlot = ((openSlot + 1) until slotKeys.size).firstOrNull { !updated.containsKey(it) }
                    ?: (0 until openSlot).firstOrNull { !updated.containsKey(it) }
            },
        )
    }
}

@Composable
internal fun ArcanaSlotPickerDialog(
    slotLabel: String,
    currentArcana: Int?,
    takenByOthers: Set<Int> = emptySet(),
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    var query by remember { mutableStateOf("") }
    val indices = remember(query, lang) {
        LunarTarotEngine.filterDeckIndices(query, null) { idx -> LunarTarotCopy.searchableText(idx, lang) }
    }

    LunariumDimmerDialog(onDismiss = onDismiss) { requestDismiss ->
        Surface(
            color = palette.elevatedCardSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 12.dp, vertical = 22.dp).fillMaxHeight(0.86f),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(13.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(LunarTarotPractitionerCopy.selectArcanaTitle(lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        Text(LunarTarotPractitionerCopy.slotPickerPrompt(slotLabel, lang), color = palette.primary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 18.sp)
                    }
                    LunariumGoldCloseButton(
                        onClick = requestDismiss,
                        contentDescription = if (lang == AppLanguage.RU) "Закрыть" else "Close",
                        fillColor = palette.insetSurface,
                        borderColor = LunariumNavTokens.GoldBorder,
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.insetSurface)
                        .border(0.75.dp, palette.innerBorder, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    if (query.isEmpty()) Text(LunarTarotCopy.ui(lang).deckSearchPlaceholder, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 2)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.primary, fontSize = 13.sp),
                        cursorBrush = SolidColor(LunariumColors.AccentGold),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    items(indices, key = { it }) { idx ->
                        val meta = TarotDeckCatalog.metaFor(idx)
                        val copy = remember(idx, lang) { LunarTarotCopy.arcana(idx, lang) }
                        val isTaken = idx in takenByOthers
                        val isCurrent = idx == currentArcana
                        val thumb = rememberTarotArtwork(LunarTarotArtworkCache.majorAssetPath(idx), 140)
                        Surface(
                            color = if (isCurrent) palette.badgeBg else palette.cardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isCurrent) 1.2.dp else 0.75.dp, if (isCurrent) LunariumColors.AccentGold else palette.outerCardBorder),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 72.dp).clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isTaken, role = Role.Button) { onPick(idx) },
                        ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 7.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.width(38.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(6.dp)).background(Color(0xFF21150F))
                                            .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = if (isTaken) 0.25f else 0.55f), RoundedCornerShape(6.dp)).alpha(if (isTaken) 0.42f else 1f),
                                    ) {
                                        if (thumb != null) Image(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        else Text(meta.romanNumeral, color = LunariumColors.AccentGold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("${meta.romanNumeral} · ${copy.title}", color = if (isTaken) palette.muted.copy(alpha = 0.55f) else palette.primary, fontSize = 12.sp, fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium, maxLines = 3, lineHeight = 14.5.sp)
                                    if (isTaken) Text(LunarTarotPractitionerCopy.alreadyPickedBadge(lang), color = palette.muted.copy(alpha = 0.78f), fontSize = 10.sp, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerPill(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    val active = selected && enabled
    Surface(
        color = if (active) palette.badgeBg else palette.insetSurface,
        shape = RoundedCornerShape(11.dp),
        border = BorderStroke(0.85.dp, if (active) LunariumColors.AccentGold.copy(alpha = 0.68f) else palette.innerBorder),
        modifier = modifier.clip(RoundedCornerShape(11.dp)).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = label,
            color = when { !enabled -> palette.muted.copy(alpha = 0.45f); selected -> LunariumColors.AccentGold; else -> palette.secondary },
            fontSize = 12.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
}
