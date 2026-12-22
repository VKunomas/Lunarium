package app.lunarium.widget

import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.domain.astronomy.TodayWidgetModel
import app.lunarium.ui.i18n.AppLanguage
import java.util.TimeZone

/** Nearest major syzygy: [days] = local calendar days from today (0 = today). */
internal data class SkySyzygy(val isFull: Boolean, val days: Int)

/**
 * Pure celestial copy for the Today widget when no birth date is known: phase, lunar day,
 * illumination and countdown to the nearest Full/New Moon. No personal or filler wording.
 *
 * [headline] is the compact phase name (narrow widths), [headlineFull] the full one.
 * [dayLine] is "День 12 · 87%" (<= 16 chars); [syzygyCompact] fits ~110dp columns (<= 16 chars),
 * [syzygyFull] is the wide, fully spelled-out countdown (<= 24 chars).
 */
internal data class WidgetSkyFacts(
    val headline: String,
    val headlineFull: String,
    val dayLine: String,
    val syzygyCompact: String,
    val syzygyFull: String,
) {
    companion object {
        /** Lunar day 1..30 from moon age in days (age 0.0 .. <1.0 is day 1). */
        fun lunarDay(ageDays: Double): Int =
            (if (ageDays.isNaN()) 0 else Math.floor(ageDays).toInt() + 1).coerceIn(1, 30)

        /**
         * Picks the closest upcoming (or already-today) New/Full Moon. Candidates in the past
         * local days are ignored; on equal days Full Moon wins.
         */
        fun nearestSyzygy(
            nowMillis: Long,
            fullMillis: List<Long>,
            newMillis: List<Long>,
            timeZone: TimeZone = TimeZone.getDefault(),
        ): SkySyzygy {
            val today = WidgetStrings.localEpochDay(nowMillis, timeZone)
            fun best(list: List<Long>): Int? = list
                .map { (WidgetStrings.localEpochDay(it, timeZone) - today).toInt() }
                .filter { it >= 0 }
                .minOrNull()
            val full = best(fullMillis)
            val new = best(newMillis)
            return when {
                full != null && (new == null || full <= new) -> SkySyzygy(isFull = true, days = full)
                new != null -> SkySyzygy(isFull = false, days = new)
                else -> SkySyzygy(isFull = true, days = 0)
            }
        }

        fun compose(
            lang: AppLanguage,
            headline: String,
            headlineFull: String,
            ageDays: Double,
            illumPercent: Int,
            syzygy: SkySyzygy,
        ): WidgetSkyFacts {
            val ru = lang == AppLanguage.RU
            val day = lunarDay(ageDays)
            val dayLine = "${if (ru) "День" else "Day"} $day · ${illumPercent.coerceIn(0, 100)}%"
            val d = syzygy.days.coerceAtLeast(0)
            val name = when {
                ru && syzygy.isFull -> "Полнолуние"
                ru -> "Новолуние"
                syzygy.isFull -> "Full Moon"
                else -> "New Moon"
            }
            val compact: String
            val full: String
            if (d == 0) {
                compact = if (ru) "$name сегодня" else "$name today"
                full = compact
            } else {
                compact = if (ru) "$name · $d д" else "$name · ${d}d"
                full = if (ru) "$name через ${WidgetPersonalCopy.ruDaysWord(d)}" else "$name in $d d"
            }
            return WidgetSkyFacts(headline, headlineFull, dayLine, compact, full)
        }

        fun forModel(
            copy: WidgetCopy,
            model: TodayWidgetModel,
            timeZone: TimeZone = TimeZone.getDefault(),
        ): WidgetSkyFacts {
            val info = model.moonInfo
            val nowMillis = model.epochMillis
            val syzygy = nearestSyzygy(
                nowMillis = nowMillis,
                fullMillis = listOf(info.nextFullMillis, MoonCalculator.phaseNear(nowMillis, MoonQuarter.FULL)),
                newMillis = listOf(info.nextNewMillis, info.prevNewMillis),
                timeZone = timeZone,
            )
            return compose(
                lang = copy.lang,
                headline = copy.compactPhaseName(info.nameIndex),
                headlineFull = copy.phaseName(info.nameIndex),
                ageDays = model.ageDays,
                illumPercent = model.illumPercent,
                syzygy = syzygy,
            )
        }
    }
}
