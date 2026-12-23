package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import kotlin.math.abs

data class TarotQuestionChipItem(
    val key: String,
    val text: String,
)

/**
 * Live lunar/biorhythm question suggestions driven by `app.lunarium.domain.copy`
 * (`surfaceSeed` + `CopySelector`), with 30-day anti-repeat and slot facet routing.
 */
fun spreadQuestionChips(
    spread: TarotSpreadKind,
    lunarWave: TarotLunarWave,
    physicalPct: Int,
    emotionalPct: Int,
    intellectualPct: Int,
    calibrationState: String?,
    lang: AppLanguage,
    personSeed: Long,
    localEpochDay: Int,
    recentChipKeys: Set<String> = emptySet(),
    lastSeenDay: Map<String, Int> = emptyMap(),
): List<String> = spreadQuestionChipsWithKeys(
    spread, lunarWave, physicalPct, emotionalPct, intellectualPct,
    calibrationState, lang, personSeed, localEpochDay, recentChipKeys, lastSeenDay,
).map { it.text }

fun spreadQuestionChipsWithKeys(
    spread: TarotSpreadKind,
    lunarWave: TarotLunarWave,
    physicalPct: Int,
    emotionalPct: Int,
    intellectualPct: Int,
    calibrationState: String?,
    lang: AppLanguage,
    personSeed: Long,
    localEpochDay: Int,
    recentChipKeys: Set<String> = emptySet(),
    lastSeenDay: Map<String, Int> = emptyMap(),
): List<TarotQuestionChipItem> {
    val (liveBucket, livePool) = resolveLivePool(
        lunarWave, physicalPct, emotionalPct, intellectualPct, calibrationState, lang,
    )
    val liveChip = selectChipsFromPool(
        pool = livePool,
        bucketKey = liveBucket,
        count = 1,
        personSeed = personSeed,
        localEpochDay = localEpochDay,
        recentChipKeys = recentChipKeys,
        excludedTexts = emptySet(),
        lastSeenDay = lastSeenDay,
    ).first()
    val spreadPool = if (lang == AppLanguage.RU) {
        LunarTarotQuestionChipPoolsRu.spread.getValue(spread)
    } else {
        LunarTarotQuestionChipPoolsEn.spread.getValue(spread)
    }
    val spreadChips = selectChipsFromPool(
        pool = spreadPool,
        bucketKey = "spr_${spread.key}",
        count = 2,
        personSeed = personSeed,
        localEpochDay = localEpochDay,
        recentChipKeys = recentChipKeys,
        excludedTexts = setOf(liveChip.text),
        lastSeenDay = lastSeenDay,
    )
    return listOf(liveChip) + spreadChips
}

@Deprecated("Use spreadQuestionChips with personSeed: Long and localEpochDay: Int.")
fun spreadQuestionChips(
    spread: TarotSpreadKind,
    lunarWave: TarotLunarWave,
    physicalPct: Int,
    emotionalPct: Int,
    intellectualPct: Int,
    calibrationState: String?,
    lang: AppLanguage,
    birthDayIndex: Int = 0,
    localDayIndex: Int = 0,
    recentChipKeys: Set<String> = emptySet(),
): List<String> = spreadQuestionChipsWithKeys(
    spread, lunarWave, physicalPct, emotionalPct, intellectualPct,
    calibrationState, lang,
    personSeed = CopySeed.personSeed(birthDayIndex.takeIf { it != 0 }, 0L),
    localEpochDay = localDayIndex,
    recentChipKeys = recentChipKeys,
).map { it.text }

@Deprecated("Use spreadQuestionChipsWithKeys with personSeed: Long and localEpochDay: Int.")
fun spreadQuestionChipsWithKeys(
    spread: TarotSpreadKind,
    lunarWave: TarotLunarWave,
    physicalPct: Int,
    emotionalPct: Int,
    intellectualPct: Int,
    calibrationState: String?,
    lang: AppLanguage,
    birthDayIndex: Int = 0,
    localDayIndex: Int = 0,
    recentChipKeys: Set<String> = emptySet(),
): List<TarotQuestionChipItem> = spreadQuestionChipsWithKeys(
    spread, lunarWave, physicalPct, emotionalPct, intellectualPct,
    calibrationState, lang,
    personSeed = CopySeed.personSeed(birthDayIndex.takeIf { it != 0 }, 0L),
    localEpochDay = localDayIndex,
    recentChipKeys = recentChipKeys,
)

fun slotFacetText(
    slotKey: String,
    arcana: TarotArcanaProfileCopy,
    isTurned: Boolean,
): String {
    val slotFacet = when (slotKey) {
        "clarity_shadow", "threshold_truth", "threshold_release", "cross_obstacle" -> arcana.shadowTrap
        "fork_path_a", "fork_path_b", "clarity_step", "threshold_growth", "threshold_harvest", "cross_outcome" -> arcana.workAndDecisions
        "dialogue_other", "dialogue_bridge" -> arcana.relationships
        "fork_criterion", "dialogue_self", "threshold_support", "threshold_keep", "threshold_rest", "cross_support" -> arcana.innerGuidance
        "moment_anchor", "clarity_essence", "threshold_seed", "threshold_peak", "cross_essence" -> arcana.directResource
        else -> arcana.directResource
    }
    if (!isTurned) return slotFacet
    val turned = arcana.turnedAspectHint
    return if (slotFacet == turned) turned else "$turned\n\n$slotFacet"
}

private fun resolveCalibrationTag(raw: String?): CalibrationStateTag? {
    val normalized = raw?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return null
    return CalibrationStateTag.entries.firstOrNull {
        it.key == normalized || it.name.lowercase() == normalized
    }
}

private fun resolveLivePool(
    lunarWave: TarotLunarWave,
    physicalPct: Int,
    emotionalPct: Int,
    intellectualPct: Int,
    calibrationState: String?,
    lang: AppLanguage,
): Pair<String, List<TarotQuestionChipItem>> {
    val ru = lang == AppLanguage.RU
    resolveCalibrationTag(calibrationState)?.let { tag ->
        val pool = if (ru) LunarTarotQuestionChipPoolsRu.calibration.getValue(tag)
        else LunarTarotQuestionChipPoolsEn.calibration.getValue(tag)
        return "cal_${tag.key}" to pool
    }
    val axes = listOf("phys" to physicalPct, "emo" to emotionalPct, "intel" to intellectualPct)
    val lowest = axes.minByOrNull { it.second } ?: ("phys" to 0)
    val highest = axes.maxByOrNull { it.second } ?: ("intel" to 0)
    val hasLow = lowest.second <= -85
    val hasHigh = highest.second >= 85
    if (hasLow && (!hasHigh || abs(lowest.second) >= highest.second)) {
        val pool = if (ru) LunarTarotQuestionChipPoolsRu.bioLow.getValue(lowest.first)
        else LunarTarotQuestionChipPoolsEn.bioLow.getValue(lowest.first)
        return "bio_lo_${lowest.first}" to pool
    }
    if (hasHigh) {
        val pool = if (ru) LunarTarotQuestionChipPoolsRu.bioHigh.getValue(highest.first)
        else LunarTarotQuestionChipPoolsEn.bioHigh.getValue(highest.first)
        return "bio_hi_${highest.first}" to pool
    }
    val wavePool = if (ru) LunarTarotQuestionChipPoolsRu.lunarWave.getValue(lunarWave)
    else LunarTarotQuestionChipPoolsEn.lunarWave.getValue(lunarWave)
    return "wave_${lunarWave.key}" to wavePool
}

internal fun selectChipsFromPool(
    pool: List<TarotQuestionChipItem>,
    bucketKey: String,
    count: Int,
    personSeed: Long,
    localEpochDay: Int,
    recentChipKeys: Set<String> = emptySet(),
    excludedTexts: Set<String> = emptySet(),
    lastSeenDay: Map<String, Int> = emptyMap(),
): List<TarotQuestionChipItem> {
    if (pool.isEmpty() || count <= 0) return emptyList()
    val seed = CopySeed.surfaceSeed(
        personSeed = personSeed,
        surface = CopySurface.TAROT_CHIP,
        localEpochDay = localEpochDay,
        extra = CopyHash.fnv1a64(bucketKey),
    )
    val chosen = mutableListOf<TarotQuestionChipItem>()
    val chosenKeys = mutableSetOf<String>()
    val chosenTexts = excludedTexts.toMutableSet()
    var position = 0L

    while (chosen.size < count && chosenKeys.size < pool.size) {
        val remaining = pool.filter { it.key !in chosenKeys && it.text !in chosenTexts }
        if (remaining.isEmpty()) break
        val hasUnseen = remaining.any { it.key !in recentChipKeys }
        val oldestDay = if (!hasUnseen && lastSeenDay.isNotEmpty()) {
            remaining.minOfOrNull { lastSeenDay[it.key] ?: Int.MIN_VALUE }
        } else null
        val allowedPredicate: (TarotQuestionChipItem) -> Boolean = { item ->
            item.key !in chosenKeys &&
                item.text !in chosenTexts &&
                (oldestDay == null || (lastSeenDay[item.key] ?: Int.MIN_VALUE) == oldestDay)
        }
        val idx = CopySelector.select(
            candidates = pool,
            idOf = { it.key },
            formOf = { CopySpeechForm.QUESTION },
            allowed = allowedPredicate,
            seed = seed,
            position = position,
            recentIds = recentChipKeys,
            avoidForms = emptySet(),
        )
        val picked = pool[idx]
        if (chosenKeys.add(picked.key)) {
            chosen += picked
            chosenTexts += picked.text
        }
        position += 1L
    }
    return chosen
}
