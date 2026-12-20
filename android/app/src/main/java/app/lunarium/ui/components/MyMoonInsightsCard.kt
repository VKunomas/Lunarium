package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.MyMoonInsightsMath
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonDailyWhisper
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.i18n.myMoonK10bCopyFor
import app.lunarium.ui.i18n.polishCopyFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard

@Composable
fun MyMoonInsightsCard(
    evaluation: BirthDateEvaluation?,
    strings: LunariumStrings,
    pureAstronomy: Boolean = false,
    k10bCopy: MyMoonK10bCopy? = null,
) {
    val polish = remember(strings.lang) { polishCopyFor(strings.lang) }
    val defaultK10b = remember(strings.lang) { myMoonK10bCopyFor(strings.lang) }
    val resolvedK10b = k10bCopy ?: defaultK10b
    val palette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(polish.insightsTitle, color = palette.sectionHeaderGold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            if (evaluation == null) {
                Text(polish.insightsEmptyBody, color = palette.muted, fontSize = 13.sp, lineHeight = 19.sp)
            } else {
                val insights = remember(evaluation.noonMillis) {
                    MyMoonInsightsMath.compute(evaluation.noonMillis)
                }
                val cyclesText = String.format(localeFor(strings.lang), "%.1f", insights.lunarCyclesLived)
                val bdayDate = formatShortDate(insights.nextLunarBirthdayMillis, strings.lang)
                val bdayLead = "${polish.inDaysPrefix} ${formatAgeDays(insights.daysUntilLunarBirthday, strings)}"

                InsightStatRow(polish.nextLunarBdayLabel, "$bdayDate ($bdayLead)")
                Spacer(Modifier.height(8.dp))
                InsightStatRow(polish.cyclesLivedLabel, cyclesText)
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = palette.divider)
                Spacer(Modifier.height(10.dp))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(polish.similarityLabel, color = palette.muted, fontSize = 12.sp)
                    Text("${insights.phaseSimilarityPercent}%", color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(palette.insetSurface)
                        .border(1.dp, palette.innerBorder, CircleShape),
                ) {
                    val frac = (insights.phaseSimilarityPercent / 100f).coerceIn(0f, 1f)
                    if (frac > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .clip(CircleShape)
                                .background(LunariumColors.AccentGold),
                        )
                    }
                }
                val resonanceLine = when {
                    insights.phaseSimilarityPercent >= 70 -> resolvedK10b.birthResonanceHigh
                    insights.phaseSimilarityPercent >= 40 -> resolvedK10b.birthResonanceMid
                    else -> resolvedK10b.birthResonanceLow
                }
                Spacer(Modifier.height(7.dp))
                Text(
                    text = resonanceLine,
                    color = LunariumColors.AccentGold.copy(alpha = 0.92f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 17.sp,
                )
                if (!pureAstronomy) {
                    val whisper = remember(strings.lang, insights.phaseSimilarityPercent, evaluation.noonMillis) {
                        MyMoonDailyWhisper.pickWhisper(
                            lang = strings.lang,
                            similarityPercent = insights.phaseSimilarityPercent,
                            birthNoonMillis = evaluation.noonMillis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = whisper,
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightStatRow(label: String, value: String) {
    val palette = LocalMyMoonTextPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
