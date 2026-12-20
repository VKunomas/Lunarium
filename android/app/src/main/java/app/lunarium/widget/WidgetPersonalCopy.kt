package app.lunarium.widget

import app.lunarium.ui.i18n.AppLanguage
import kotlin.math.min

internal data class WidgetPersonalSignal(
    val isPeak: Boolean,
    val isRising: Boolean,
    val alignmentPct: Int,
    val channel: PersonalBioChannel,
    val birthDateKey: Int,
    val localEpochDay: Long,
    val isMystic: Boolean = false,
    val daysToLunarReturn: Int = 14,
    val criticalChannel: PersonalBioChannel? = null,
    val dailyArcana: String? = null,
    val birthPhase: Double = 0.0,
    val todayPhase: Double = 0.0,
    val todayPhaseIndex: Int = 0,
    val bioPhysical: Float = 0f,
    val bioEmotional: Float = 0f,
    val bioIntellectual: Float = 0f,
)

/**
 * Living, strictly formal-"вы" (RU) and idiomatic (EN) personal widget copy.
 * All headlines stay <= 15 chars and all companion lines stay <= 52 chars (zero "%" duplication).
 * Weaves real Lunar Return countdown, live birth-vs-today phase relation, and Mystic channel+Arcana links.
 */
internal object WidgetPersonalCopy {
    private const val MAX_BODY_CHARS = 52

    fun pick(lang: AppLanguage, s: WidgetPersonalSignal): Pair<String, String> {
        val seed = s.birthDateKey.toLong() * 31L + s.localEpochDay + s.channel.ordinal * 7L
        val arcana = s.dailyArcana?.trim()?.takeIf { it.isNotEmpty() }
        if (s.isMystic && arcana != null) {
            return pickMystic(lang, s, arcana, seed)
        }
        return when {
            s.daysToLunarReturn == 0 -> pickLunarReturnToday(lang, s.channel, seed)
            s.daysToLunarReturn in 1..2 -> pickLunarReturnSoon(lang, s.daysToLunarReturn, s.channel)
            s.criticalChannel != null -> pickCriticalCrossing(lang, s.criticalChannel, seed)
            s.isPeak || s.alignmentPct >= 88 -> pickPeakWindow(lang, s.channel, seed)
            else -> pickEveryday(lang, s, seed)
        }
    }

    private fun pickLunarReturnToday(lang: AppLanguage, channel: PersonalBioChannel, seed: Long): Pair<String, String> {
        val headline = if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_RETURN_TODAY else WidgetPersonalCopyPools.EN_RETURN_TODAY
        val body = when (lang) {
            AppLanguage.RU -> when (channel) {
                PersonalBioChannel.BODY -> pickFrom(seed, listOf("Луна в фазе рождения — опора на ресурс тела", "Цикл обновился — ровная сила на весь день"))
                PersonalBioChannel.EMOTION -> pickFrom(seed, listOf("Луна в фазе рождения — чуткий личный фон", "Цикл обновился — тепло и ясность рядом"))
                PersonalBioChannel.MIND -> pickFrom(seed, listOf("Луна в фазе рождения — ясный фокус дня", "Цикл обновился — точность в планах на день"))
            }
            AppLanguage.EN -> when (channel) {
                PersonalBioChannel.BODY -> pickFrom(seed, listOf("Moon matches birth phase — steady stamina", "Cycle resets today — calm reserve all day"))
                PersonalBioChannel.EMOTION -> pickFrom(seed, listOf("Moon matches birth phase — clearer feelings", "Cycle resets today — quiet warmth holds"))
                PersonalBioChannel.MIND -> pickFrom(seed, listOf("Moon matches birth phase — crisp focus ahead", "Cycle resets today — clear plans unfold"))
            }
        }
        return headline to body
    }

    private fun pickLunarReturnSoon(lang: AppLanguage, days: Int, channel: PersonalBioChannel): Pair<String, String> {
        val d = days.coerceIn(1, 2)
        return if (lang == AppLanguage.RU) {
            val headline = if (d == 1) WidgetPersonalCopyPools.RU_RETURN_1D else WidgetPersonalCopyPools.RU_RETURN_2D
            val sphere = when (channel) {
                PersonalBioChannel.BODY -> "силы сейчас в запасе"
                PersonalBioChannel.EMOTION -> "покой важнее спешки"
                PersonalBioChannel.MIND -> "легко свести итоги"
            }
            val lead = if (d == 1) "Завтра возврат" else "До возврата ${ruDaysWord(d)}"
            headline to "$lead — $sphere"
        } else {
            val headline = if (d == 1) WidgetPersonalCopyPools.EN_RETURN_1D else WidgetPersonalCopyPools.EN_RETURN_2D
            val sphere = when (channel) {
                PersonalBioChannel.BODY -> "energy stays in reserve"
                PersonalBioChannel.EMOTION -> "calm beats rushing"
                PersonalBioChannel.MIND -> "loose ends clear easily"
            }
            headline to "${d}d to return — $sphere"
        }
    }

    private fun pickCriticalCrossing(lang: AppLanguage, critical: PersonalBioChannel, seed: Long): Pair<String, String> {
        val headlines = if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_CRITICAL_HEADLINES else WidgetPersonalCopyPools.EN_CRITICAL_HEADLINES
        val body = when (lang) {
            AppLanguage.RU -> when (critical) {
                PersonalBioChannel.BODY -> pickFrom(seed + 1L, listOf("Тело меняет темп — лучше выбрать мягкий шаг", "Силы перестраиваются — поберегите запас"))
                PersonalBioChannel.EMOTION -> pickFrom(seed + 1L, listOf("Настрой ищет баланс — покой важнее споров", "Чувства ищут покой — будьте бережнее к себе"))
                PersonalBioChannel.MIND -> pickFrom(seed + 1L, listOf("Внимание меняет ритм — не спешите с выводами", "Внимание меняет ритм — пока не делайте выводов"))
            }
            AppLanguage.EN -> when (critical) {
                PersonalBioChannel.BODY -> pickFrom(seed + 1L, listOf("Body shifts gear — gentler pace fits best", "Physical tide turns — demands stay light"))
                PersonalBioChannel.EMOTION -> pickFrom(seed + 1L, listOf("Feelings rebalance — calm beats debating", "Mood shifts gear — room to breathe helps"))
                PersonalBioChannel.MIND -> pickFrom(seed + 1L, listOf("Focus resets today — big calls can wait", "Mental tide turns — double-check details"))
            }
        }
        return pickFrom(seed, headlines) to body
    }

    private fun pickPeakWindow(lang: AppLanguage, channel: PersonalBioChannel, seed: Long): Pair<String, String> {
        val headlines = if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_PEAK_HEADLINES else WidgetPersonalCopyPools.EN_PEAK_HEADLINES
        val body = when (lang) {
            AppLanguage.RU -> when (channel) {
                PersonalBioChannel.BODY -> pickFrom(seed + 1L, listOf("Сильный резонанс с рождением — опора для дел", "Фаза на подъёме — шаг даётся заметно легче"))
                PersonalBioChannel.EMOTION -> pickFrom(seed + 1L, listOf("Сильный резонанс — ясный отклик на важное", "Фаза на подъёме — тёплый и спокойный тон"))
                PersonalBioChannel.MIND -> pickFrom(seed + 1L, listOf("Сильный резонанс — точный взгляд на выбор", "Фаза на подъёме — ясность в решениях"))
            }
            AppLanguage.EN -> when (channel) {
                PersonalBioChannel.BODY -> pickFrom(seed + 1L, listOf("Strong birth resonance — solid stride today", "Phase runs high — effort feels lighter"))
                PersonalBioChannel.EMOTION -> pickFrom(seed + 1L, listOf("Strong birth resonance — grounded mood today", "Phase runs high — warm, clear rapport"))
                PersonalBioChannel.MIND -> pickFrom(seed + 1L, listOf("Strong birth resonance — sharp judgment", "Phase runs high — clear decisions ahead"))
            }
        }
        return pickFrom(seed, headlines) to body
    }

    private fun pickEveryday(lang: AppLanguage, s: WidgetPersonalSignal, seed: Long): Pair<String, String> {
        val tier = everydayTier(s.isRising, s.alignmentPct)
        val headline = pickFrom(seed, (if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_HEADLINES else WidgetPersonalCopyPools.EN_HEADLINES)[s.channel.ordinal][tier])
        val cue = pickFrom(seed + 1L, (if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_BODIES else WidgetPersonalCopyPools.EN_BODIES)[s.channel.ordinal][tier])
        val prefix = if (s.daysToLunarReturn in 3..5) {
            if (lang == AppLanguage.RU) "До возврата ${ruDaysWord(s.daysToLunarReturn)}" else "${s.daysToLunarReturn}d to return"
        } else {
            phaseRelationLead(lang, s.birthPhase, s.todayPhase, s.isRising, seed + 2L)
        }
        val combined = "$prefix — $cue"
        val body = if (combined.length <= MAX_BODY_CHARS) combined else "$prefix · $cue".take(MAX_BODY_CHARS).trimEnd()
        return headline to body
    }

    private fun pickMystic(lang: AppLanguage, s: WidgetPersonalSignal, arcana: String, seed: Long): Pair<String, String> {
        val tier = everydayTier(s.isRising, s.alignmentPct)
        val headline = when {
            s.daysToLunarReturn == 0 -> if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_RETURN_TODAY else WidgetPersonalCopyPools.EN_MYSTIC_RETURN_TODAY
            s.daysToLunarReturn == 1 -> if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_RETURN_1D else WidgetPersonalCopyPools.EN_MYSTIC_RETURN_1D
            s.daysToLunarReturn == 2 -> if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_RETURN_2D else WidgetPersonalCopyPools.EN_MYSTIC_RETURN_2D
            s.criticalChannel != null -> pickFrom(seed, if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_CRITICAL_HEADLINES else WidgetPersonalCopyPools.EN_MYSTIC_CRITICAL_HEADLINES)
            s.isPeak || s.alignmentPct >= 88 -> pickFrom(seed, if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_PEAK_HEADLINES else WidgetPersonalCopyPools.EN_MYSTIC_PEAK_HEADLINES)
            else -> pickFrom(seed, (if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_HEADLINES else WidgetPersonalCopyPools.EN_MYSTIC_HEADLINES)[tier])
        }
        val chCue = pickFrom(
            seed + 1L,
            (if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_CHANNEL else WidgetPersonalCopyPools.EN_MYSTIC_CHANNEL)[s.channel.ordinal],
        )
        val tail = when {
            s.daysToLunarReturn == 0 -> if (lang == AppLanguage.RU) "возврат" else "return"
            s.daysToLunarReturn in 1..5 -> if (lang == AppLanguage.RU) ruDaysWord(s.daysToLunarReturn) else "${s.daysToLunarReturn}d"
            s.criticalChannel != null -> if (lang == AppLanguage.RU) "поворот" else "pivot"
            s.isPeak || s.alignmentPct >= 88 -> if (lang == AppLanguage.RU) "пик" else "peak"
            else -> pickFrom(seed + 2L, (if (lang == AppLanguage.RU) WidgetPersonalCopyPools.RU_MYSTIC_TIER_TAIL else WidgetPersonalCopyPools.EN_MYSTIC_TIER_TAIL)[tier])
        }
        val full = "$arcana · $chCue — $tail"
        val compact = "$arcana · $chCue"
        val body = when {
            full.length <= MAX_BODY_CHARS -> full
            compact.length <= MAX_BODY_CHARS -> compact
            else -> arcana.take(MAX_BODY_CHARS)
        }
        return headline to body
    }

    internal fun phaseRelationLead(lang: AppLanguage, birthPhase: Double, todayPhase: Double, isRising: Boolean, seed: Long): String {
        val rawDiff = ((todayPhase - birthPhase) % 1.0 + 1.0) % 1.0
        val deltaDeg = min(rawDiff, 1.0 - rawDiff) * 360.0
        val pool = when (lang) {
            AppLanguage.RU -> when {
                deltaDeg <= 22.0 -> WidgetPersonalCopyPools.RU_PHASE_CONJUNCTION
                deltaDeg <= 65.0 -> WidgetPersonalCopyPools.RU_PHASE_NEAR
                deltaDeg in 75.0..105.0 -> WidgetPersonalCopyPools.RU_PHASE_SQUARE
                deltaDeg in 105.0..140.0 -> WidgetPersonalCopyPools.RU_PHASE_TRINE
                deltaDeg >= 158.0 -> WidgetPersonalCopyPools.RU_PHASE_OPPOSITION
                isRising -> WidgetPersonalCopyPools.RU_PHASE_TOWARD
                else -> WidgetPersonalCopyPools.RU_PHASE_AWAY
            }
            AppLanguage.EN -> when {
                deltaDeg <= 22.0 -> WidgetPersonalCopyPools.EN_PHASE_CONJUNCTION
                deltaDeg <= 65.0 -> WidgetPersonalCopyPools.EN_PHASE_NEAR
                deltaDeg in 75.0..105.0 -> WidgetPersonalCopyPools.EN_PHASE_SQUARE
                deltaDeg in 105.0..140.0 -> WidgetPersonalCopyPools.EN_PHASE_TRINE
                deltaDeg >= 158.0 -> WidgetPersonalCopyPools.EN_PHASE_OPPOSITION
                isRising -> WidgetPersonalCopyPools.EN_PHASE_TOWARD
                else -> WidgetPersonalCopyPools.EN_PHASE_AWAY
            }
        }
        return pickFrom(seed, pool)
    }

    internal fun ruDaysWord(days: Int): String = when {
        days % 100 in 11..14 -> "$days дней"
        days % 10 == 1 -> "$days день"
        days % 10 in 2..4 -> "$days дня"
        else -> "$days дней"
    }

    private fun everydayTier(isRising: Boolean, alignmentPct: Int): Int = when {
        isRising && alignmentPct >= 55 -> 0
        isRising -> 1
        alignmentPct >= 45 -> 2
        else -> 3
    }

    private fun <T> pickFrom(seed: Long, list: List<T>): T {
        val size = list.size.toLong()
        return list[(((seed % size) + size) % size).toInt()]
    }
}
