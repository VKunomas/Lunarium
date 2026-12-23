package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonDarkLeather
import app.lunarium.ui.theme.drawMyMoonLeatherTexture
import kotlin.math.roundToInt

private data class BioExtremaMarker(val peakOffsetDays: Int, val peakSignedPct: Int, val lowOffsetDays: Int, val lowSignedPct: Int)

/**
 * Full-screen detail sheet for classic (-100%..+100%) 23/28/33-day biorhythms, zero-crossings & critical days.
 */
@Composable
fun MyMoonBiorhythmDetailSheet(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
    lang: AppLanguage = strings.lang,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
) {
    val isRu = lang == AppLanguage.RU
    val snap = synthesis.biorhythm
    val classic = remember(snap) { BiorhythmClassicAnalyzer.analyze(snap) }
    val pSigned = (snap.physical * 100f).roundToInt().coerceIn(-100, 100)
    val eSigned = (snap.emotional * 100f).roundToInt().coerceIn(-100, 100)
    val iSigned = (snap.intellectual * 100f).roundToInt().coerceIn(-100, 100)
    val avgSigned = ((pSigned + eSigned + iSigned) / 3f).roundToInt().coerceIn(-100, 100)
    val upcomingCriticals = remember(snap, classic) { classic.upcomingCriticals.ifEmpty { scanUpcomingCriticals(snap) } }
    val physMarker = remember(snap.physicalCurve) { findUpcomingExtrema(snap.physicalCurve) }
    val emoMarker = remember(snap.emotionalCurve) { findUpcomingExtrema(snap.emotionalCurve) }
    val intelMarker = remember(snap.intellectualCurve) { findUpcomingExtrema(snap.intellectualCurve) }
    val comboSynthesis = remember(synthesis.dominantBioChannel, synthesis.lowBioChannel, pSigned, eSigned, iSigned, avgSigned, lang, gender) {
        buildBiorhythmSynthesisText(synthesis.dominantBioChannel, synthesis.lowBioChannel, pSigned, eSigned, iSigned, avgSigned, lang, gender)
    }

    val palette = LocalMyMoonTextPalette.current
    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.78f) { requestDismiss ->
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Surface(
                    color = Color.Transparent, shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, palette.outerCardBorder), modifier = Modifier.fillMaxSize(),
                ) {
                    Column(modifier = Modifier.fillMaxSize().drawBehind { drawMyMoonLeatherTexture(MyMoonDarkLeather) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(k10bCopy.biorhythmSectionTitle, color = palette.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(if (isRu) "23 / 28 / 33 дня · -100..+100%" else "23 / 28 / 33 days · -100..+100%", color = palette.muted, fontSize = 12.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                    Surface(color = palette.badgeBg, shape = RoundedCornerShape(999.dp), border = BorderStroke(0.6.dp, LunariumColors.AccentGold.copy(alpha = 0.42f))) {
                                        Text(MyMoonK10gCopy.formatSignedPercent(avgSigned), color = LunariumColors.AccentGold, style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            LunariumModalActionPair(topic = ModalHelpTopic.BIORHYTHMS, lang = lang, onClose = requestDismiss, circleFillColor = palette.insetSurface)
                        }
                        HorizontalDivider(color = palette.divider)
                        Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            MyMoonBiorhythmChart(snapshot = snap, copy = copy, lang = lang)
                            Text(if (isRu) "Окно 15 дней: центр — сегодня, ось 0% — критические переходы" else "15-day window: center is today, 0% dashed axis marks critical crossings", color = palette.muted, fontSize = 11.5.sp)

                            if (classic.todayCriticalChannels.isNotEmpty() || upcomingCriticals.isNotEmpty()) {
                                CriticalDaysCalloutCard(classic.todayCriticalChannels, upcomingCriticals, copy, lang, isRu)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.cardSurface)
                                    .border(0.75.dp, palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(13.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Text(if (isRu) "Синтез трёх ритмов сегодня" else "Today's Rhythm Combination", color = palette.secondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(comboSynthesis.lead, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                                Text(comboSynthesis.detail, color = palette.primary.copy(alpha = 0.88f), fontSize = 13.sp, lineHeight = 18.5.sp)
                            }

                            BioChannelDetailCard(copy.physicalLabel, pSigned, classic.physical.rising, classic.physical.isCritical, LunariumColors.AccentGold, channelMeaning(BiorhythmChannel.PHYSICAL, pSigned, isRu), physMarker, lang, isRu)
                            BioChannelDetailCard(copy.emotionalLabel, eSigned, classic.emotional.rising, classic.emotional.isCritical, LunariumColors.AccentSilver, channelMeaning(BiorhythmChannel.EMOTIONAL, eSigned, isRu), emoMarker, lang, isRu)
                            BioChannelDetailCard(copy.intellectualLabel, iSigned, classic.intellectual.rising, classic.intellectual.isCritical, INTELLECTUAL_BLUE, channelMeaning(BiorhythmChannel.INTELLECTUAL, iSigned, isRu), intelMarker, lang, isRu)
                        }
                    }
            }
        }
    }
}

@Composable
private fun CriticalDaysCalloutCard(
    todayChannels: List<BiorhythmChannel>, upcoming: List<BiorhythmCriticalDay>, copy: MyMoonK10Copy, lang: AppLanguage, isRu: Boolean,
) {
    val palette = LocalMyMoonTextPalette.current
    val labelFor: (BiorhythmChannel) -> String = {
        when (it) {
            BiorhythmChannel.PHYSICAL -> copy.physicalLabel
            BiorhythmChannel.EMOTIONAL -> copy.emotionalLabel
            BiorhythmChannel.INTELLECTUAL -> copy.intellectualLabel
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(LunariumColors.AccentGold.copy(alpha = 0.08f))
            .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.42f), RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(MyMoonK10gCopy.criticalDayBadge(lang), color = LunariumColors.AccentGold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        if (todayChannels.isNotEmpty()) {
            Text("${formatOffset(0, isRu)}: ${MyMoonK10gCopy.criticalDayDetail(todayChannels.map(labelFor), lang)}", color = palette.primary, fontSize = 13.sp, lineHeight = 18.sp)
        }
        upcoming.take(3).forEach { day ->
            Text("${formatOffset(day.dayOffset, isRu)}: ${MyMoonK10gCopy.criticalDayDetail(day.channels.map(labelFor), lang)}", color = palette.secondary, fontSize = 12.5.sp, lineHeight = 17.5.sp)
        }
    }
}

@Composable
private fun BioChannelDetailCard(
    title: String, signedPct: Int, rising: Boolean, isCritical: Boolean, accentColor: Color, meaning: String, marker: BioExtremaMarker, lang: AppLanguage, isRu: Boolean,
) {
    val palette = LocalMyMoonTextPalette.current
    val arrowDir = if (rising) LunariumArrowDirection.UpRight else LunariumArrowDirection.DownRight
    val tierColor = LunariumColors.AccentGold
    val tierLabel = when {
        isCritical -> MyMoonK10gCopy.criticalDayBadge(lang)
        signedPct >= 35 -> if (isRu) "Подъём" else "High"
        signedPct >= -30 -> if (isRu) "Ровно" else "Balanced"
        else -> if (isRu) "Восстановление" else "Recovery"
    }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.cardSurface)
            .border(0.7.dp, if (isCritical) LunariumColors.AccentGold.copy(alpha = 0.48f) else palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(accentColor))
                Text(title, color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tierLabel, color = tierColor, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(MyMoonK10gCopy.formatSignedPercent(signedPct), color = palette.primary, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
                    LunariumVectorArrow(direction = arrowDir, color = tierColor, sizeDp = 13.dp, strokeWidthDp = 1.6.dp)
                }
            }
        }
        Text(meaning, color = palette.primary.copy(alpha = 0.88f), fontSize = 12.5.sp, lineHeight = 17.5.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val peakStr = MyMoonK10gCopy.formatSignedPercent(marker.peakSignedPct)
            val lowStr = MyMoonK10gCopy.formatSignedPercent(marker.lowSignedPct)
            MarkerChip(if (isRu) "Пик: ${formatOffset(marker.peakOffsetDays, true)} ($peakStr)" else "Peak: ${formatOffset(marker.peakOffsetDays, false)} ($peakStr)", LunariumColors.AccentGold, Modifier.weight(1f))
            MarkerChip(if (isRu) "Спад: ${formatOffset(marker.lowOffsetDays, true)} ($lowStr)" else "Low: ${formatOffset(marker.lowOffsetDays, false)} ($lowStr)", palette.muted, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MarkerChip(label: String, accentColor: Color, modifier: Modifier = Modifier) {
    val palette = LocalMyMoonTextPalette.current
    Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(palette.insetSurface)
            .border(0.6.dp, accentColor.copy(alpha = 0.32f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = palette.secondary, style = TextStyle(fontSize = 11.sp, fontFeatureSettings = "tnum"), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun scanUpcomingCriticals(snap: BiorhythmSnapshot): List<BiorhythmCriticalDay> {
    val half = snap.physicalCurve.size / 2; val last = snap.physicalCurve.lastIndex
    if (half <= 0 || last <= half) return emptyList()
    return (half + 1..last).mapNotNull { idx ->
        val chans = buildList {
            if (isZeroCrossing(snap.physicalCurve, idx)) add(BiorhythmChannel.PHYSICAL)
            if (isZeroCrossing(snap.emotionalCurve, idx)) add(BiorhythmChannel.EMOTIONAL)
            if (isZeroCrossing(snap.intellectualCurve, idx)) add(BiorhythmChannel.INTELLECTUAL)
        }
        if (chans.isEmpty()) null else BiorhythmCriticalDay(idx - half, chans)
    }
}

private fun isZeroCrossing(curve: List<Float>, idx: Int): Boolean {
    val cur = curve.getOrNull(idx) ?: return false
    return BiorhythmClassicAnalyzer.isCriticalPoint(curve.getOrNull(idx - 1), cur, curve.getOrNull(idx + 1))
}

private fun findUpcomingExtrema(curve: List<Float>): BioExtremaMarker {
    if (curve.isEmpty()) return BioExtremaMarker(0, 0, 0, 0)
    val half = curve.size / 2; val last = curve.lastIndex
    var peakIdx = -1; var lowIdx = -1
    for (i in (half + 1) until last) {
        if (peakIdx < 0 && curve[i] >= curve[i - 1] && curve[i] >= curve[i + 1]) peakIdx = i
        if (lowIdx < 0 && curve[i] <= curve[i - 1] && curve[i] <= curve[i + 1]) lowIdx = i
    }
    if (peakIdx < 0) peakIdx = (half..last).maxByOrNull { curve[it] } ?: half
    if (lowIdx < 0) lowIdx = (half..last).minByOrNull { curve[it] } ?: half
    val toSigned: (Float) -> Int = { v -> (v * 100f).roundToInt().coerceIn(-100, 100) }
    return BioExtremaMarker(peakIdx - half, toSigned(curve[peakIdx]), lowIdx - half, toSigned(curve[lowIdx]))
}

private fun formatOffset(days: Int, isRu: Boolean): String = when (days) {
    0 -> if (isRu) "сегодня" else "today"
    1 -> if (isRu) "завтра" else "tomorrow"
    else -> if (isRu) "+$days дн." else "+${days}d"
}

private fun channelMeaning(channel: BiorhythmChannel, signedPct: Int, isRu: Boolean): String {
    val tier = if (signedPct >= 35) 0 else if (signedPct >= -30) 1 else 2
    val en = mapOf(
        BiorhythmChannel.PHYSICAL to listOf("Positive stamina and bodily momentum — ideal for movement and demanding tasks.", "Balanced physical baseline near zero — keep a steady rhythm with brief breaks.", "Restorative negative phase — prioritize sleep, hydration, and light mobility."),
        BiorhythmChannel.EMOTIONAL to listOf("Warm emotional attunement and intuition — great for sincere talks and creativity.", "Even mood tone near neutral — steady grounding without sharp swings.", "Restorative emotional trough — protect quiet boundaries and avoid heated debates."),
        BiorhythmChannel.INTELLECTUAL to listOf("Sharp focus and analytical clarity — tackle planning, learning, and decisions.", "Steady mental pace — reliable progress on structured tasks without rushing.", "Mental recovery phase — lean on checklists and avoid dense decisions late."),
    )
    val ru = mapOf(
        BiorhythmChannel.PHYSICAL to listOf("Положительная волна выносливости — тело охотно откликается на движение и активные дела.", "Переходный физический фон около нуля — держите ровный темп с короткими паузами.", "Восстановительная фаза — берегите сон, тёплую воду и мягкую разминку вместо перегруза."),
        BiorhythmChannel.EMOTIONAL to listOf("Положительная душевная чуткость — удачно для искренних разговоров и творчества.", "Нейтральное эмоциональное поле — легко удерживать равновесие без лишних качелей.", "Период внутренней перезагрузки — берегите границы и не решайте острых вопросов сгоряча."),
        BiorhythmChannel.INTELLECTUAL to listOf("Высокая ясность ума — время для сложных расчётов, писем и решений.", "Устойчивая концентрация — хорошо идут планомерные дела без спешки.", "Фаза тихого отдыха для ума — опирайтесь на короткие списки и не перегружайте вечер."),
    )
    return (if (isRu) ru else en)[channel]!![tier]
}

internal data class BiorhythmSynthesisText(val lead: String, val detail: String)

internal fun buildBiorhythmSynthesisText(
    dominantChannel: BiorhythmChannel,
    lowChannel: BiorhythmChannel,
    pSigned: Int,
    eSigned: Int,
    iSigned: Int,
    avgSigned: Int,
    lang: AppLanguage,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
): BiorhythmSynthesisText {
    val fmt = MyMoonK10gCopy::formatSignedPercent
    if (lang != AppLanguage.RU) {
        return when {
            avgSigned >= 35 -> BiorhythmSynthesisText(
                lead = "All three waves run positive (${fmt(avgSigned)})",
                detail = "Stamina, mood, and clarity reinforce one another today.",
            )
            avgSigned <= -30 -> BiorhythmSynthesisText(
                lead = "Restorative phase (${fmt(avgSigned)})",
                detail = "Favor unhurried pacing and leave quiet pauses between tasks.",
            )
            else -> {
                val lead = when (dominantChannel) {
                    BiorhythmChannel.PHYSICAL -> "Today's anchor — physical tone (${fmt(pSigned)})"
                    BiorhythmChannel.EMOTIONAL -> "Today's anchor — emotional attunement (${fmt(eSigned)})"
                    BiorhythmChannel.INTELLECTUAL -> "Today's anchor — mental clarity (${fmt(iSigned)})"
                }
                val guard = when (lowChannel) {
                    BiorhythmChannel.PHYSICAL -> "heavy physical strain"
                    BiorhythmChannel.EMOTIONAL -> "emotional friction"
                    BiorhythmChannel.INTELLECTUAL -> "mental multitasking"
                }
                BiorhythmSynthesisText(lead = lead, detail = "Lean on this rhythm while leaving extra margin around $guard.")
            }
        }
    }
    val ready = if (gender == ProfileGender.UNSPECIFIED) "ритмы особенно слажены" else "вы особенно собраны"
    return when {
        avgSigned >= 35 -> BiorhythmSynthesisText(
            lead = "Все три волны в плюсе (${fmt(avgSigned)})",
            detail = "Сегодня $ready — энергия, чувства и ясность мысли усиливают друг друга.",
        )
        avgSigned <= -30 -> BiorhythmSynthesisText(
            lead = "Ритмы в восстановительной фазе (${fmt(avgSigned)})",
            detail = "Держите мягкий темп и оставьте больше воздуха между делами.",
        )
        else -> {
            val lead = when (dominantChannel) {
                BiorhythmChannel.PHYSICAL -> "Опора дня — физический тонус (${fmt(pSigned)})"
                BiorhythmChannel.EMOTIONAL -> "Опора дня — эмоциональная чуткость (${fmt(eSigned)})"
                BiorhythmChannel.INTELLECTUAL -> "Опора дня — ясный ум (${fmt(iSigned)})"
            }
            val guard = when (lowChannel) {
                BiorhythmChannel.PHYSICAL -> "силового перегруза"
                BiorhythmChannel.EMOTIONAL -> "лишней эмоциональной нагрузки"
                BiorhythmChannel.INTELLECTUAL -> "перегруза мелкими решениями"
            }
            BiorhythmSynthesisText(lead = lead, detail = "Опирайтесь на этот ресурс и бережно прикрывайте зону $guard.")
        }
    }
}
