package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

@Composable
internal fun LunarTarotDeckTab(
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    mirrorEntries: List<TarotMirrorEntry> = emptyList(),
    onOpenArcana: (Int) -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var query by remember { mutableStateOf("") }
    var selectedElement by remember { mutableStateOf<TarotElement?>(null) }

    val filteredIndices = remember(query, selectedElement, lang) {
        LunarTarotEngine.filterDeckIndices(
            query = query,
            elementFilter = selectedElement,
            searchableTextFor = { idx -> LunarTarotCopy.searchableText(idx, lang) },
        )
    }
    val drawCounts = remember(mirrorEntries) {
        buildMap {
            mirrorEntries.forEach { entry ->
                entry.cardIndices.forEach { rawIdx ->
                    val norm = rawIdx.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
                    put(norm, (get(norm) ?: 0) + 1)
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().padding(start = 14.dp, end = 14.dp, top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(palette.insetSurface)
                .border(0.8.dp, palette.innerBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) Text(ui.deckSearchPlaceholder, color = palette.muted, fontSize = 13.sp, overflow = TextOverflow.Clip)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.primary, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Text(
                    text = "✕", color = palette.muted, fontSize = 13.sp,
                    modifier = Modifier.clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); query = "" }.padding(horizontal = 4.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeckElementPill(ui.deckAllElements, selectedElement == null, Modifier.weight(ui.deckAllElements.length + 2.2f)) {
                LunariumHaptics.tickSoftTap(view); selectedElement = null
            }
            TarotElement.entries.forEach { el ->
                val label = LunarTarotCopy.elementLabel(el, lang)
                DeckElementPill(label, selectedElement == el, Modifier.weight(label.length + 2.2f)) {
                    LunariumHaptics.tickSoftTap(view)
                    selectedElement = if (selectedElement == el) null else el
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val countLabel = if (filteredIndices.size == TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
                if (lang == AppLanguage.RU) "22 Старших Аркана" else "22 Major Arcana"
            } else {
                if (lang == AppLanguage.RU) "${filteredIndices.size} из ${TarotDeckCatalog.MAJOR_ARCANA_COUNT}"
                else "${filteredIndices.size} of ${TarotDeckCatalog.MAJOR_ARCANA_COUNT}"
            }
            val canonLabel = if (lang == AppLanguage.RU) "Уэйта–Смит" else "Rider–Waite–Smith"
            Text(
                text = countLabel,
                color = palette.secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Text(
                text = canonLabel,
                color = palette.muted,
                fontSize = 11.5.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }

        if (filteredIndices.isEmpty()) {
            TarotMatteCard { Text(ui.deckEmptySearch, color = palette.muted, fontSize = 13.5.sp, overflow = TextOverflow.Clip) }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 52.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filteredIndices, key = { it }) { idx ->
                    DeckGalleryCard(
                        arcanaIndex = idx,
                        lang = lang,
                        drawCount = drawCounts[idx] ?: 0,
                        onClick = { LunariumHaptics.tickSoftTap(view); onOpenArcana(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckElementPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Surface(
        color = if (selected) palette.badgeBg else palette.insetSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.72f) else palette.innerBorder),
        modifier = modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = if (selected) LunariumColors.AccentGold else palette.secondary,
                fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, softWrap = true,
                overflow = TextOverflow.Clip, textAlign = TextAlign.Center,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun DeckGalleryCard(
    arcanaIndex: Int,
    lang: AppLanguage,
    drawCount: Int,
    onClick: () -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    val meta = TarotDeckCatalog.metaFor(arcanaIndex)
    val copy = remember(arcanaIndex, lang) { LunarTarotCopy.arcana(arcanaIndex, lang) }
    val elementLabel = remember(meta.element, lang) { LunarTarotCopy.elementLabel(meta.element, lang) }

    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, palette.outerCardBorder),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Surface(
                color = palette.elevatedCardSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f),
            ) {
                Box(Modifier.fillMaxSize()) {
                    LunarTarotArcanaArt(
                        arcanaIndex = arcanaIndex,
                        romanNumeral = meta.romanNumeral,
                        compact = true,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (drawCount > 0) {
                        Text(
                            text = "×$drawCount",
                            color = LunariumColors.AccentGold,
                            fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .align(Alignment.TopStart).padding(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xD424160F))
                                .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.58f), RoundedCornerShape(999.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = "${meta.romanNumeral} · ${copy.title}",
                color = palette.primary, fontSize = 13.5.sp, lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                maxLines = 2, softWrap = true, overflow = TextOverflow.Clip,
            )
            Text(
                text = "$elementLabel · ${copy.planetaryLabel}",
                color = palette.muted, fontSize = 11.sp, lineHeight = 14.sp,
                textAlign = TextAlign.Center, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip,
            )
        }
    }
}
