package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.TagWindowCounts
import app.lunarium.domain.astronomy.BiorhythmChannel
import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.PersonalDailySynthesis
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.selectTheme
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Calm Luxury classic (-100%..+100%) 23/28/33-day biorhythm summary card with unified expand button.
 */
@Composable
fun MyMoonBiorhythmsSectionCard(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    modifier: Modifier = Modifier,
    lang: AppLanguage = AppLanguage.RU,
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
    onOpenDetail: () -> Unit = {},
) {
    val bio = synthesis.biorhythm
    val classic = remember(bio) { BiorhythmClassicAnalyzer.analyze(bio) }
    val isRu = lang == AppLanguage.RU
    val cyclesLabel = if (isRu) "23 · 28 · 33 дня" else "23 · 28 · 33 days"
    val detailsCd = if (isRu) "Подробнее о биоритмах" else "Biorhythm details"
    val hasCritical = classic.todayCriticalChannels.isNotEmpty()
    val criticalNote = if (hasCritical) {
        val names = classic.todayCriticalChannels.map { channelShortName(it, copy) }
        MyMoonK10gCopy.criticalDayDetail(names, lang)
    } else ""

    val pSigned = (bio.physical * 100f).roundToInt().coerceIn(-100, 100)
    val eSigned = (bio.emotional * 100f).roundToInt().coerceIn(-100, 100)
    val iSigned = (bio.intellectual * 100f).roundToInt().coerceIn(-100, 100)
    val avgSigned = ((pSigned + eSigned + iSigned) / 3f).roundToInt().coerceIn(-100, 100)
    val synthesisText = remember(synthesis.dominantBioChannel, synthesis.lowBioChannel, pSigned, eSigned, iSigned, avgSigned, lang) {
        buildBiorhythmSynthesisText(synthesis.dominantBioChannel, synthesis.lowBioChannel, pSigned, eSigned, iSigned, avgSigned, lang)
    }

    val textPalette = DarkLeatherTextPalette
    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onOpenDetail),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = k10bCopy.biorhythmSectionTitle,
                        color = textPalette.sectionHeaderGold,
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cyclesLabel,
                        color = textPalette.muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val badgeText = if (hasCritical) MyMoonK10gCopy.criticalDayBadge(lang) else MyMoonK10gCopy.formatSignedPercent(avgSigned)
                    Surface(
                        color = textPalette.badgeBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.65.dp, if (hasCritical) textPalette.sectionHeaderGold.copy(alpha = 0.44f) else textPalette.sectionHeaderGold.copy(alpha = 0.34f)),
                        modifier = Modifier.height(LUNARIUM_BADGE_HEIGHT),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = badgeText,
                                color = textPalette.badgeText,
                                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    LunariumExpandCircleButton(contentDescription = detailsCd, onClick = onOpenDetail)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompactBiorhythmPill(copy.physicalLabel, pSigned, classic.physical.rising, classic.physical.isCritical, LunariumColors.AccentGold, Modifier.weight(1f))
                CompactBiorhythmPill(copy.emotionalLabel, eSigned, classic.emotional.rising, classic.emotional.isCritical, LunariumColors.AccentGold, Modifier.weight(1f))
                CompactBiorhythmPill(copy.intellectualLabel, iSigned, classic.intellectual.rising, classic.intellectual.isCritical, LunariumColors.AccentGold, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = synthesisText.lead,
                color = textPalette.secondary,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
            )
            if (criticalNote.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = criticalNote,
                    color = textPalette.badgeText.copy(alpha = 0.94f),
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                )
            }
        }
    }
}

private fun channelShortName(ch: BiorhythmChannel, copy: MyMoonK10Copy): String = when (ch) {
    BiorhythmChannel.PHYSICAL -> copy.physicalLabel
    BiorhythmChannel.EMOTIONAL -> copy.emotionalLabel
    BiorhythmChannel.INTELLECTUAL -> copy.intellectualLabel
}

@Composable
private fun CompactBiorhythmPill(
    label: String,
    signedPercent: Int,
    rising: Boolean,
    isCritical: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val arrowDir = if (rising) LunariumArrowDirection.UpRight else LunariumArrowDirection.DownRight
    val fillFrac = (abs(signedPercent).coerceIn(0, 100) / 100f).coerceAtLeast(0.06f)
    val textPalette = LocalMyMoonTextPalette.current
    val valueColor = if (isCritical) textPalette.badgeText else textPalette.primary
    val arrowColor = if (isCritical) textPalette.sectionHeaderGold else accentColor
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(textPalette.insetSurface)
            .border(0.65.dp, if (isCritical) textPalette.sectionHeaderGold.copy(alpha = 0.42f) else textPalette.innerBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(arrowColor))
            Text(
                text = label,
                color = if (isCritical) textPalette.primary.copy(alpha = 0.90f) else textPalette.muted,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = MyMoonK10gCopy.formatSignedPercent(signedPercent),
                color = valueColor,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
            )
            LunariumVectorArrow(direction = arrowDir, color = arrowColor, sizeDp = 11.dp, strokeWidthDp = 1.5.dp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(textPalette.divider),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFrac)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background((if (signedPercent >= 0) accentColor else textPalette.muted).copy(alpha = 0.85f)),
            )
        }
    }
}

/**
 * Modular daily lunar aspect card (retained for backwards compatibility; merged into MyMoonHeroSection).
 */
@Composable
fun MyMoonLunarAspectCard(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
    lang: AppLanguage = AppLanguage.RU,
    dailyContext: DailyPersonalContext? = null,
    copyCoreStore: CopyCoreStore? = null,
) {
    val lunarDayBadge = remember(copy.passportLunarDayTemplate, synthesis.lunarDay) {
        String.format(Locale.US, copy.passportLunarDayTemplate, synthesis.lunarDay)
    }
    val themeSelection = remember(dailyContext, synthesis.todayPhaseIndex, lang, copyCoreStore) {
        dailyContext?.let { ctx ->
            val counts = copyCoreStore?.recent14dCounts(ctx.localEpochDay) ?: TagWindowCounts.EMPTY
            selectTheme(
                phaseIndex = synthesis.todayPhaseIndex, context = ctx, lang = lang,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.THEMES, ctx.localEpochDay).orEmpty(),
                avoidForms = copyCoreStore?.avoidForms(CopySurface.THEMES, ctx.localEpochDay).orEmpty(),
                learning = copyCoreStore?.loadLearningProfile(),
                recentForms14d = counts.forms, recentAxes14d = counts.axes, total14d = counts.total,
            )
        }
    }
    LaunchedEffect(dailyContext?.localEpochDay, themeSelection?.id) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = themeSelection ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.THEMES, sel.id, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    val horoscopeTheme = themeSelection?.text ?: remember(copy.horoscopeThemes, synthesis.todayPhaseIndex) {
        if (copy.horoscopeThemes.isEmpty()) "" else copy.horoscopeThemes[((synthesis.todayPhaseIndex % copy.horoscopeThemes.size) + copy.horoscopeThemes.size) % copy.horoscopeThemes.size]
    }
    val textPalette = DarkLeatherTextPalette
    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(k10bCopy.horoscopeSectionTitle, color = textPalette.sectionHeaderGold, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                Text(lunarDayBadge, color = textPalette.muted, fontSize = 11.sp, maxLines = 1)
            }
            if (horoscopeTheme.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(horoscopeTheme, color = textPalette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
            }
        }
    }
}
