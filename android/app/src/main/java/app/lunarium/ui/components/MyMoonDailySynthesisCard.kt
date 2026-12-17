package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BiorhythmChannel
import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.PersonalDailySynthesis
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.screens.GlassCard
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val COMPACT_INTELLECTUAL_BLUE = Color(0xFF8AB8FF)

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
    onOpenDetail: () -> Unit = {},
) {
    val bio = synthesis.biorhythm
    val classic = remember(bio) { BiorhythmClassicAnalyzer.analyze(bio) }
    val isRu = lang == AppLanguage.RU
    val cyclesLabel = if (isRu) "Циклы: 23 / 28 / 33 дня" else "Cycles: 23 / 28 / 33 days"
    val detailsCd = if (isRu) "Подробнее о биоритмах" else "Biorhythm details"
    val peakLead = k10bCopy.bioPeakLead[synthesis.dominantBioChannel.name].orEmpty()
    val restHint = k10bCopy.bioRestHint[synthesis.lowBioChannel.name].orEmpty()
    val insightLine = when {
        classic.todayCriticalChannels.isNotEmpty() -> {
            val names = classic.todayCriticalChannels.map { channelShortName(it, copy) }
            "${MyMoonK10gCopy.criticalDayBadge(lang)} · ${MyMoonK10gCopy.criticalDayDetail(names, lang)}"
        }
        peakLead.isNotBlank() && restHint.isNotBlank() -> "$peakLead · $restHint"
        peakLead.isNotBlank() -> peakLead
        else -> restHint
    }

    val pSigned = (bio.physical * 100f).roundToInt().coerceIn(-100, 100)
    val eSigned = (bio.emotional * 100f).roundToInt().coerceIn(-100, 100)
    val iSigned = (bio.intellectual * 100f).roundToInt().coerceIn(-100, 100)
    val avgSigned = ((pSigned + eSigned + iSigned) / 3f).roundToInt().coerceIn(-100, 100)

    Box(modifier = modifier.fillMaxWidth()) {
        GlassCard(onClick = onOpenDetail) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = k10bCopy.biorhythmSectionTitle,
                        color = LunariumColors.Text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cyclesLabel,
                        color = LunariumColors.Muted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val hasCrit = classic.todayCriticalChannels.isNotEmpty()
                    val badgeText = if (hasCrit) MyMoonK10gCopy.criticalDayBadge(lang) else MyMoonK10gCopy.formatSignedPercent(avgSigned)
                    Surface(
                        color = if (hasCrit) LunariumColors.AccentGold.copy(alpha = 0.12f) else Color(0x48121728),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.65.dp, if (hasCrit) LunariumColors.AccentGold.copy(alpha = 0.55f) else LunariumColors.Border),
                    ) {
                        Text(
                            text = badgeText,
                            color = if (hasCrit) LunariumColors.AccentGold else LunariumColors.AccentSilver,
                            style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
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
                CompactBiorhythmPill(copy.emotionalLabel, eSigned, classic.emotional.rising, classic.emotional.isCritical, LunariumColors.AccentSilver, Modifier.weight(1f))
                CompactBiorhythmPill(copy.intellectualLabel, iSigned, classic.intellectual.rising, classic.intellectual.isCritical, COMPACT_INTELLECTUAL_BLUE, Modifier.weight(1f))
            }
            if (insightLine.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = insightLine,
                    color = if (classic.todayCriticalChannels.isNotEmpty()) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
    val arrow = if (rising) "↗" else "↘"
    val fillFrac = (abs(signedPercent).coerceIn(0, 100) / 100f).coerceAtLeast(0.06f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x3D0B1020))
            .border(0.65.dp, if (isCritical) LunariumColors.AccentGold.copy(alpha = 0.62f) else LunariumColors.Border.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f).padding(end = 2.dp),
            ) {
                Box(Modifier.size(5.5.dp).clip(CircleShape).background(accentColor))
                Text(label, color = LunariumColors.Muted, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = "${MyMoonK10gCopy.formatSignedPercent(signedPercent)} $arrow",
                color = if (isCritical) LunariumColors.AccentGold else LunariumColors.Text,
                style = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(LunariumColors.Border.copy(alpha = 0.45f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFrac)
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background((if (signedPercent >= 0) accentColor else LunariumColors.Muted).copy(alpha = 0.85f)),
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
) {
    val lunarDayBadge = remember(copy.passportLunarDayTemplate, synthesis.lunarDay) {
        String.format(Locale.US, copy.passportLunarDayTemplate, synthesis.lunarDay)
    }
    val horoscopeTheme = remember(copy.horoscopeThemes, synthesis.horoscopeIndex) {
        if (copy.horoscopeThemes.isEmpty()) "" else copy.horoscopeThemes[synthesis.horoscopeIndex % copy.horoscopeThemes.size]
    }
    Box(modifier = modifier.fillMaxWidth()) {
        GlassCard {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(k10bCopy.horoscopeSectionTitle, color = LunariumColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                Text(lunarDayBadge, color = LunariumColors.Muted, fontSize = 11.sp, maxLines = 1)
            }
            if (horoscopeTheme.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(horoscopeTheme, color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 13.5.sp, lineHeight = 19.sp)
            }
        }
    }
}
