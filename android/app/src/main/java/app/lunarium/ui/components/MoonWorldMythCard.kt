package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.domain.astronomy.LunarFeatureKind
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.domain.astronomy.LunarMythEntry
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.exploreCopyFor
import app.lunarium.ui.theme.LunariumColors

private val MattePillBg = Color(0x1FFFFFFF)

@Composable
fun MoonWorldMythCard(
    lang: AppLanguage,
    epochMillis: Long,
    phaseIndex: Int,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val todayMyth = remember(epochMillis / 86_400_000L, phaseIndex) {
        LunarMythCatalog.forDay(epochMillis, phaseIndex)
    }
    var showReader by remember { mutableStateOf(false) }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.34f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                showReader = true
            },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MyMoonK10gCopy.mythSectionKicker(lang).uppercase(),
                    color = LunariumColors.AccentGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                )
                Surface(
                    shape = CircleShape,
                    color = MattePillBg,
                    border = BorderStroke(1.dp, LunariumColors.Border),
                ) {
                    Text(
                        text = MyMoonK10gCopy.mythBrowseAllTitle(lang),
                        color = LunariumColors.AccentSilver,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Text(
                text = MyMoonK10gCopy.mythTitle(todayMyth.id, lang),
                color = LunariumColors.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = MyMoonK10gCopy.mythCulture(todayMyth.id, lang),
                color = LunariumColors.Muted,
                fontSize = 11.5.sp,
            )
            Text(
                text = MyMoonK10gCopy.mythTeaser(todayMyth.id, lang),
                color = LunariumColors.AccentSilver.copy(alpha = 0.86f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
        }
    }

    if (showReader) {
        MythReaderDialog(
            initialMyth = todayMyth,
            lang = lang,
            onDismiss = { showReader = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoonWorldTelescopeBridgeCard(
    lang: AppLanguage,
    epochMillis: Long,
    onOpenTelescopeFeature: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val feature = remember(epochMillis / 86_400_000L) {
        LunarMythCatalog.featuredLandmark(epochMillis)
    }
    val exploreCopy = remember(lang) { exploreCopyFor(lang) }
    val fc = exploreCopy.featureCopy(feature.id)
    val kindLabel = if (feature.kind == LunarFeatureKind.MARE) exploreCopy.mareLabel else exploreCopy.craterLabel

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MyMoonK10gCopy.telescopeBridgeKicker(lang).uppercase(),
                    color = LunariumColors.Muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.7.sp,
                )
                Text(
                    text = "$kindLabel · ${exploreCopy.diameterText(feature.diameterKm)}",
                    color = LunariumColors.AccentSilver,
                    fontSize = 11.sp,
                )
            }
            Text(
                text = fc.name,
                color = LunariumColors.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (fc.hint.isNotBlank()) {
                Text(
                    text = fc.hint,
                    color = LunariumColors.AccentSilver.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        onOpenTelescopeFeature(feature.id)
                    },
                    shape = CircleShape,
                    color = MattePillBg,
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = MyMoonK10gCopy.telescopeBridgeCta(lang),
                        color = LunariumColors.Text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MythReaderDialog(
    initialMyth: LunarMythEntry,
    lang: AppLanguage,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    var selectedId by remember(initialMyth.id) { mutableStateOf(initialMyth.id) }
    val closeDesc = if (lang == AppLanguage.RU) "Закрыть" else "Close"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true, usePlatformDefaultWidth = false),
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
                    Text(
                        text = MyMoonK10gCopy.mythBrowseAllTitle(lang),
                        color = LunariumColors.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    LunariumCloseCircleButton(closeDesc, onDismiss)
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(LunarMythCatalog.ENTRIES, key = { it.id }) { entry ->
                        val selected = entry.id == selectedId
                        Surface(
                            onClick = {
                                LunariumHaptics.tickSoftTap(view)
                                selectedId = entry.id
                            },
                            shape = CircleShape,
                            color = if (selected) MattePillBg else Color.Transparent,
                            border = BorderStroke(
                                1.dp,
                                if (selected) LunariumColors.AccentGold.copy(alpha = 0.55f) else LunariumColors.Border,
                            ),
                        ) {
                            Text(
                                text = MyMoonK10gCopy.mythTitle(entry.id, lang),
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
                    Text(
                        text = MyMoonK10gCopy.mythCulture(selectedId, lang),
                        color = LunariumColors.Muted,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = MyMoonK10gCopy.mythFullStory(selectedId, lang),
                        color = LunariumColors.Text,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    Surface(
                        color = Color(0x18FFFFFF),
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
