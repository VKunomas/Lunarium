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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.domain.astronomy.MyMoonInsightsMath
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonDailyWhisper
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.i18n.polishCopyFor
import app.lunarium.ui.screens.GlassCard
import app.lunarium.ui.theme.LunariumColors

@Composable
fun MyMoonInsightsCard(
    evaluation: BirthDateEvaluation?,
    strings: LunariumStrings,
) {
    val polish = remember(strings.lang) { polishCopyFor(strings.lang) }

    GlassCard {
        Text(polish.insightsTitle, color = LunariumColors.AccentGold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        if (evaluation == null) {
            Text(polish.insightsEmptyBody, color = LunariumColors.Muted, fontSize = 13.sp, lineHeight = 19.sp)
        } else {
            val insights = remember(evaluation.noonMillis) {
                MyMoonInsightsMath.compute(evaluation.noonMillis)
            }
            val cyclesText = String.format(localeFor(strings.lang), "%.1f", insights.lunarCyclesLived)
            val bdayDate = formatShortDate(insights.nextLunarBirthdayMillis, strings.lang)
            val bdayLead = "${polish.inDaysPrefix} ${formatAgeDays(insights.daysUntilLunarBirthday, strings)}"
            val whisper = remember(strings.lang, insights.phaseSimilarityPercent, evaluation.noonMillis) {
                MyMoonDailyWhisper.pickWhisper(
                    lang = strings.lang,
                    similarityPercent = insights.phaseSimilarityPercent,
                    birthNoonMillis = evaluation.noonMillis,
                )
            }

            InsightStatRow(polish.nextLunarBdayLabel, "$bdayDate ($bdayLead)")
            Spacer(Modifier.height(8.dp))
            InsightStatRow(polish.cyclesLivedLabel, cyclesText)
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = LunariumColors.Border)
            Spacer(Modifier.height(10.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(polish.similarityLabel, color = LunariumColors.Muted, fontSize = 12.sp)
                Text("${insights.phaseSimilarityPercent}%", color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(LunariumColors.SurfaceElevated)
                    .border(1.dp, LunariumColors.Border, CircleShape),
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
            Spacer(Modifier.height(8.dp))
            Text(
                text = whisper,
                color = LunariumColors.AccentSilver,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun InsightStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = LunariumColors.Muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
