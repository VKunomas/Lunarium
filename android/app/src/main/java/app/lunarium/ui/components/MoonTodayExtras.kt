package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.EclipseBody
import app.lunarium.domain.astronomy.EclipseCalculator
import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonDistanceClass
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumAstroCopy
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.TimeZone

private data class MoonHighlightBadge(
    val label: String,
    val color: Color,
)

@Suppress("UNUSED_PARAMETER")
@Composable
fun MoonTodayExtras(
    shownMillis: Long,
    lang: AppLanguage,
    onOpenSkyEvents: () -> Unit = {},
    onOpenBinoculars: () -> Unit = {},
    onOpenMoonDance: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val copy = remember(lang) { astroCopyFor(lang) }
    val highlight = remember(shownMillis / 86_400_000L, lang) {
        resolveTodayHighlight(shownMillis, lang, copy)
    } ?: return

    Box(
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = highlight.label,
            color = highlight.color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .clip(CircleShape)
                .background(highlight.color.copy(alpha = 0.14f))
                .border(1.dp, highlight.color.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

private fun resolveTodayHighlight(
    shownMillis: Long,
    lang: AppLanguage,
    copy: LunariumAstroCopy,
): MoonHighlightBadge? {
    val tz = TimeZone.getDefault()
    val cal = Calendar.getInstance(tz).apply { timeInMillis = shownMillis }
    val year = cal.get(Calendar.YEAR)
    val month1 = cal.get(Calendar.MONTH) + 1
    val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)

    val eclipse = EclipseCalculator.eclipsesInMonth(year, month1, tz).firstOrNull { ev ->
        val ec = Calendar.getInstance(tz).apply { timeInMillis = ev.epochMillis }
        ec.get(Calendar.YEAR) == year && ec.get(Calendar.DAY_OF_YEAR) == dayOfYear
    }
    if (eclipse != null) {
        val label = if (eclipse.body == EclipseBody.LUNAR) {
            if (lang == AppLanguage.RU) "Кровавая Луна" else "Blood Moon"
        } else {
            copy.eclipseTitle(eclipse.body, eclipse.kind)
        }
        val color = if (eclipse.body == EclipseBody.LUNAR) Color(0xFFE05A47) else LunariumColors.AccentGold
        return MoonHighlightBadge(label, color)
    }
    if (LunarDistanceAndEvents.isCalendarBlueMoon(shownMillis, tz)) {
        return MoonHighlightBadge(copy.blueMoonBadge, LunariumColors.AccentSilver)
    }
    val illum = MoonCalculator.info(shownMillis).illum
    val snap = LunarDistanceAndEvents.snapshot(shownMillis)
    if (illum >= 0.95 && snap.distanceClass == MoonDistanceClass.SUPERMOON) {
        return MoonHighlightBadge(copy.supermoonBadge, LunariumColors.ScrubGold)
    }
    return null
}
