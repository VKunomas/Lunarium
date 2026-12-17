package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.domain.astronomy.LunarMythEntry
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LunariumColors

private val DialogPillBg = Color(0x1FFFFFFF)
private val DialogReflectionBg = Color(0x18FFFFFF)

@Composable
internal fun MythReaderDialog(
    initialMyth: LunarMythEntry,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val entries = LunarMythCatalog.ENTRIES
    var selectedId by remember(initialMyth.id) { mutableStateOf(initialMyth.id) }
    val selectedIdx = remember(selectedId, entries) {
        entries.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    val closeDesc = if (lang == AppLanguage.RU) "Закрыть" else "Close"

    LaunchedEffect(initialMyth.id) {
        val idx = entries.indexOfFirst { it.id == initialMyth.id }
        if (idx > 0) listState.scrollToItem(idx)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, LunariumColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    ) {
                        Text(
                            text = MyMoonK10gCopy.mythBrowseAllTitle(lang),
                            color = LunariumColors.Text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${selectedIdx + 1}/${entries.size}",
                            color = LunariumColors.AccentGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    LunariumCloseCircleButton(closeDesc, onDismiss)
                }
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(entries, key = { _, e -> e.id }) { index, entry ->
                        val selected = entry.id == selectedId
                        Surface(
                            onClick = {
                                LunariumHaptics.tickSoftTap(view)
                                selectedId = entry.id
                            },
                            shape = CircleShape,
                            color = if (selected) DialogPillBg else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) LunariumColors.AccentGold.copy(alpha = 0.55f) else LunariumColors.Border,
                            ),
                        ) {
                            Text(
                                text = "${index + 1}. ${MyMoonK10gCopy.mythTitle(entry.id, lang)}",
                                color = if (selected) LunariumColors.Text else LunariumColors.Muted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = LunariumColors.Border)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = MyMoonK10gCopy.mythTitle(selectedId, lang),
                        color = LunariumColors.AccentGold,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = CircleShape,
                        color = DialogPillBg,
                        border = BorderStroke(1.dp, LunariumColors.Border),
                    ) {
                        Text(
                            text = MyMoonK10gCopy.mythCulture(selectedId, lang),
                            color = LunariumColors.AccentSilver,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = MyMoonK10gCopy.mythFullStory(selectedId, lang),
                        color = LunariumColors.Text,
                        fontSize = 14.sp,
                        lineHeight = 20.5.sp,
                    )
                    Surface(
                        color = DialogReflectionBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = MyMoonK10gCopy.mythReflectionPrompt(selectedId, lang),
                            color = LunariumColors.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
