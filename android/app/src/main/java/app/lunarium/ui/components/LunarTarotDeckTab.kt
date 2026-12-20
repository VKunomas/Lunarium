package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotElement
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

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(palette.insetSurface)
                .border(0.8.dp, palette.innerBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(ui.deckSearchPlaceholder, color = palette.muted, fontSize = 13.sp)
                }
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
                    text = "✕",
                    color = palette.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); query = "" }.padding(horizontal = 4.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TarotMattePill(
                label = ui.deckAllElements,
                selected = selectedElement == null,
                onClick = { LunariumHaptics.tickSoftTap(view); selectedElement = null },
            )
            TarotElement.entries.forEach { el ->
                TarotMattePill(
                    label = LunarTarotCopy.elementLabel(el, lang),
                    selected = selectedElement == el,
                    onClick = { LunariumHaptics.tickSoftTap(view); selectedElement = if (selectedElement == el) null else el },
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${filteredIndices.size} ${ui.deckCardCountSuffix}", color = palette.muted, fontSize = 11.5.sp)
            Text(ui.openInDailyHint, color = palette.secondary.copy(alpha = 0.80f), fontSize = 11.sp)
        }

        if (filteredIndices.isEmpty()) {
            TarotMatteCard {
                Text(ui.deckEmptySearch, color = palette.muted, fontSize = 13.5.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filteredIndices, key = { it }) { idx ->
                    DeckGalleryCard(
                        arcanaIndex = idx,
                        lang = lang,
                        onClick = { LunariumHaptics.tickSoftTap(view); onOpenArcana(idx) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeckGalleryCard(
    arcanaIndex: Int,
    lang: AppLanguage,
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
                modifier = Modifier.fillMaxWidth().height(128.dp),
            ) {
                LunarTarotArcanaArt(
                    arcanaIndex = arcanaIndex,
                    romanNumeral = meta.romanNumeral,
                    compact = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = copy.title,
                color = palette.primary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$elementLabel · ${copy.planetaryLabel}",
                color = palette.muted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
