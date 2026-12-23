package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopyDayWindow
import app.lunarium.domain.copy.RussianMorphology
import java.util.concurrent.ConcurrentHashMap

/** Astronomical applicability guards for Science push templates. */
enum class AstroPredicate {
    ANY,
    HAS_TERMINATOR,
    NOT_FULL_MOON,
    CRESCENT_EARTHSHINE,
    NOT_NEW_MOON,
}

/**
 * Pure-JVM guard & formatter ensuring Science and personal push templates never emit
 * diurnal mismatches (`PUSH_AM`/`PUSH_PM`), astro-phase contradictions (`0..100%`),
 * hardcoded RU ordinals (`3-е` -> `3-и`), or lowercase `{phase}` at sentence start.
 */
object PushTemplateGuard {
    private val EARTHSHINE_RE = Regex(
        """(?iu)(пепельн|earthshine|отражённ\p{L}*\s+земл|reflected\s+off\s+earth|bounced\s+off\s+earth|тёмная часть диска|dim section of the disk)""",
    )
    private val NOT_FULL_RE = Regex(
        """(?iu)(контрастнее полнолуни|sharper than[^.?!]*full|при \{illum\} рельеф контраст|low solar angles at \{illum\})""",
    )
    private val TERMINATOR_RE = Regex(
        """(?iu)(терминатор|лини\p{L}*\s+(света|тени)|границ\p{L}*\s+тени|terminator|shadow line|shadow edge|shadow boundary|boundary between daylight and shadow|shadow drift|длинные тени|long[^.?!]*shadow|elongated dark wedges)""",
    )
    private val NOT_NEW_RE = Regex(
        """(?iu)(при \{illum\}[^.?!]*(мор\p{L}*|кратер\p{L}*|рельеф|выдержк|maria|exposure|contrast|bright))""",
    )
    private val MORNING_RE = Regex(
        """(?iu)(?<!\p{L})(утро|утром|утренн\p{L}*|пробуждени\p{L}*|с утра|на рассвете|morning|waking|dawn)(?!\p{L})""",
    )
    private val EVENING_RE = Regex(
        """(?iu)(?<!\p{L})(вечер|вечером|вечерн\p{L}*|перед сном|ко сну|раньше лечь|поздний час|вечернего|уже стемнело|evening|tonight|bedtime|before bed|fall asleep|early night|pre-dawn)(?!\p{L})""",
    )
    private val SENTENCE_START_PHASE_RE = Regex("""(^|[.!?]\s+|\n)\{phase\}""")
    private val RU_DAY_ORD_RE = Regex("""\{day\}-е(?!\p{L})""")
    private val astroCache = ConcurrentHashMap<String, AstroPredicate>()
    private val dayWindowCache = ConcurrentHashMap<String, CopyDayWindow>()

    fun matchesAstro(predicate: AstroPredicate, astro: PushAstronomyFacts): Boolean = when (predicate) {
        AstroPredicate.ANY -> true
        AstroPredicate.HAS_TERMINATOR -> astro.illumPercent in 8..94
        AstroPredicate.NOT_FULL_MOON -> astro.illumPercent <= 92 && astro.phaseIndex != 4
        AstroPredicate.CRESCENT_EARTHSHINE -> astro.illumPercent in 3..42
        AstroPredicate.NOT_NEW_MOON -> astro.illumPercent >= 6 && astro.phaseIndex != 0
    }

    fun inferAstroPredicate(template: String): AstroPredicate =
        astroCache.getOrPut(template) {
            when {
                NOT_FULL_RE.containsMatchIn(template) -> AstroPredicate.NOT_FULL_MOON
                EARTHSHINE_RE.containsMatchIn(template) -> AstroPredicate.CRESCENT_EARTHSHINE
                TERMINATOR_RE.containsMatchIn(template) -> AstroPredicate.HAS_TERMINATOR
                NOT_NEW_RE.containsMatchIn(template) -> AstroPredicate.NOT_NEW_MOON
                else -> AstroPredicate.ANY
            }
        }

    fun inferDayWindow(text: String, explicit: CopyDayWindow = CopyDayWindow.ANY): CopyDayWindow {
        if (explicit != CopyDayWindow.ANY) return explicit
        return dayWindowCache.getOrPut(text) {
            val lower = text.lowercase()
            // Neutral cross-day phrases mentioning both ends remain ANY.
            val hasMorning = MORNING_RE.containsMatchIn(lower)
            val hasEvening = EVENING_RE.containsMatchIn(lower) &&
                !lower.contains("до вечера") &&
                !lower.contains("к вечеру") &&
                !lower.contains("конца вечера") &&
                !lower.contains("оберегает вечер") &&
                !lower.contains("свободный вечер") &&
                !lower.contains("by evening") &&
                !lower.contains("to evening") &&
                !lower.contains("into the evening") &&
                !lower.contains("free evening") &&
                !lower.contains("evening-to-evening")
            when {
                hasMorning && hasEvening -> CopyDayWindow.ANY
                hasMorning -> CopyDayWindow.MORNING_ONLY
                hasEvening -> CopyDayWindow.EVENING_ONLY
                else -> CopyDayWindow.ANY
            }
        }
    }

    fun formatAstro(template: String, astro: PushAstronomyFacts, lang: AppLanguage): String {
        val rawPhase = stringsFor(lang).phases.getOrElse(astro.phaseIndex) { "" }
        val phaseLower = rawPhase.lowercase()
        val phaseCap = rawPhase.replaceFirstChar { it.uppercaseChar() }
        val loc = localeFor(lang)
        val ageStr = if (lang == AppLanguage.RU) {
            RussianMorphology.formatDecimalRu(astro.ageDays, 1)
        } else {
            String.format(loc, "%.1f", astro.ageDays)
        }
        val diamStr = if (lang == AppLanguage.RU) {
            RussianMorphology.formatDecimalRu(astro.angularDiameterArcmin, 1)
        } else {
            String.format(loc, "%.1f", astro.angularDiameterArcmin)
        }
        val dayOrd = if (lang == AppLanguage.RU) {
            RussianMorphology.lunarDayOrdinalRu(astro.lunarDay)
        } else {
            englishOrdinal(astro.lunarDay)
        }
        val withOrdinals = template
            .replace("{day_ord}", dayOrd)
            .let { if (lang == AppLanguage.RU) RU_DAY_ORD_RE.replace(it, dayOrd) else it }
        val withPhaseCase = SENTENCE_START_PHASE_RE.replace(withOrdinals) { m -> "${m.groupValues[1]}$phaseCap" }
        return withPhaseCase
            .replace("{phase}", phaseLower)
            .replace("{illum}", "${astro.illumPercent}%")
            .replace("{day}", astro.lunarDay.toString())
            .replace("{age}", ageStr)
            .replace("{dist}", formatThousands(astro.distanceKm, lang))
            .replace("{diam}", diamStr)
            .replace("{elong}", "${astro.elongationDeg}°")
    }

    private fun englishOrdinal(day: Int): String = when {
        day % 100 in 11..13 -> "${day}th"
        day % 10 == 1 -> "${day}st"
        day % 10 == 2 -> "${day}nd"
        day % 10 == 3 -> "${day}rd"
        else -> "${day}th"
    }

    private fun formatThousands(value: Int, lang: AppLanguage): String {
        val raw = value.toString()
        val sep = if (lang == AppLanguage.RU) " " else ","
        return if (raw.length > 3) raw.dropLast(3) + sep + raw.takeLast(3) else raw
    }
}
