package app.lunarium.domain.astronomy

import kotlin.math.floor
import kotlin.random.Random

/**
 * Pure-JVM deterministic engine for Daily Refraction, Spreads, Mirror, and Synodic Analytics.
 */
object LunarTarotEngine {
    const val MAX_QUESTION_LENGTH = 120
    private val WHITESPACE_REGEX = Regex("\\s+")
    private fun sanitizeQuestion(raw: String): String = raw.trim().take(MAX_QUESTION_LENGTH)

    fun computeDailyRefraction(
        synthesis: PersonalDailySynthesis,
        moonInfo: MoonInfo,
        readingStyle: TarotReadingStyle,
        turnedAspectEnabled: Boolean,
        voice: GuidanceVoice,
        gender: ProfileGender,
        activeCalibration: LunarCalibrationSnapshot? = null,
        overrideArcanaIndex: Int? = null,
        forceTurned: Boolean? = null,
    ): TarotRefractionResult {
        val arcanaIdx = (overrideArcanaIndex ?: synthesis.arcanaIndex).mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
        val card = TarotDeckCatalog.metaFor(arcanaIdx)
        val lunarWave = TarotDeckCatalog.lunarWaveFor(moonInfo.phase, moonInfo.nameIndex)
        val lunarDay = floor(moonInfo.age).toInt().coerceIn(0, 29) + 1
        val isTurned = forceTurned ?: computeDailyTurnedFlag(
            arcanaIndex = card.index,
            lunarDay = lunarDay,
            resonancePercent = synthesis.resonanceScorePercent,
            turnedAspectEnabled = turnedAspectEnabled,
        )
        val waveMatches = card.lunarAffinity == lunarWave
        val harmony = computeHarmonyScore(
            synthesis, card, lunarWave, waveMatches, activeCalibration, voice, gender,
        )
        return TarotRefractionResult(
            card = card,
            lunarWave = lunarWave,
            lunarDay = lunarDay,
            resonancePercent = synthesis.resonanceScorePercent,
            isTurned = isTurned,
            readingStyle = readingStyle,
            voice = voice,
            gender = gender,
            activeCalibration = activeCalibration,
            lunarHarmonyScore = harmony,
            waveMatchesAffinity = waveMatches,
        )
    }

    fun computeDailyTurnedFlag(
        arcanaIndex: Int,
        lunarDay: Int,
        resonancePercent: Int,
        turnedAspectEnabled: Boolean,
    ): Boolean {
        if (!turnedAspectEnabled) return false
        val normalizedIdx = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
        val bucket = ((normalizedIdx * 7) + (lunarDay * 13) + (resonancePercent * 3) + 5).mod(10)
        return bucket < 3
    }

    fun shuffledDeckIndices(drawSalt: Long): List<Int> =
        (0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT).shuffled(Random(drawSalt))

    fun createSpreadReading(
        spreadKind: TarotSpreadKind,
        selectedArcanaIndices: List<Int>,
        epochMillis: Long,
        dayYmd: String,
        moonInfo: MoonInfo,
        turnedAspectEnabled: Boolean,
        voice: GuidanceVoice,
        readingStyle: TarotReadingStyle,
        activeCalibration: LunarCalibrationSnapshot? = null,
        seedSalt: Long = epochMillis,
        question: String = "",
        manualTurnedFlags: List<Boolean>? = null,
        isPhysicalDeck: Boolean = false,
    ): TarotSpreadReading {
        val lunarWave = TarotDeckCatalog.lunarWaveFor(moonInfo.phase, moonInfo.nameIndex)
        val lunarDay = floor(moonInfo.age).toInt().coerceIn(0, 29) + 1
        val slotKeys = TarotDeckCatalog.slotKeysFor(spreadKind, lunarWave)
        val normalizedIndices = normalizeSpreadIndices(selectedArcanaIndices, spreadKind.cardCount, seedSalt)
        val useManualFlags = manualTurnedFlags != null && manualTurnedFlags.size == selectedArcanaIndices.size
        val cards = slotKeys.mapIndexed { idx, slotKey ->
            val meta = TarotDeckCatalog.metaFor(normalizedIndices[idx])
            val isTurned = if (useManualFlags && idx < manualTurnedFlags.size) {
                manualTurnedFlags[idx]
            } else {
                turnedAspectEnabled && (((meta.index * 7L + idx * 13L + seedSalt).mod(10)) < 3)
            }
            TarotDrawnCard(idx, slotKey, meta.index, meta.cardId, isTurned)
        }
        val summary = summarizeSpread(cards, lunarWave)
        return TarotSpreadReading(
            id = "spread_${dayYmd}_${spreadKind.key}_$epochMillis", spreadKind = spreadKind,
            epochMillis = epochMillis, dayYmd = dayYmd, lunarDay = lunarDay,
            phaseIndex = moonInfo.nameIndex, lunarWave = lunarWave, waxing = moonInfo.waxing,
            cards = cards, dominantElement = summary.dominantElement, turnedCount = summary.turnedCount,
            pattern = summary.pattern, voice = voice, readingStyle = readingStyle,
            calibrationState = activeCalibration?.stateTag, calibrationAim = activeCalibration?.aimTag,
            question = sanitizeQuestion(question), mixedElements = summary.mixedElements,
            isPhysicalDeck = isPhysicalDeck,
        )
    }

    fun flipCardInSpread(reading: TarotSpreadReading, slotIndex: Int): TarotSpreadReading {
        if (slotIndex !in reading.cards.indices) return reading
        val updatedCards = reading.cards.mapIndexed { idx, card ->
            if (idx == slotIndex) card.copy(isTurned = !card.isTurned) else card
        }
        val summary = summarizeSpread(updatedCards, reading.lunarWave)
        return reading.copy(
            cards = updatedCards,
            dominantElement = summary.dominantElement,
            turnedCount = summary.turnedCount,
            pattern = summary.pattern,
            mixedElements = summary.mixedElements,
        )
    }

    fun reconstructSpreadReading(
        entry: TarotMirrorEntry,
        voice: GuidanceVoice = GuidanceVoice.WARM,
    ): TarotSpreadReading {
        val slotKeys = TarotDeckCatalog.slotKeysFor(entry.spreadKind, entry.lunarWave)
        val cards = slotKeys.mapIndexed { idx, slotKey ->
            val meta = TarotDeckCatalog.metaFor(entry.cardIndices.getOrElse(idx) { 0 })
            TarotDrawnCard(idx, slotKey, meta.index, meta.cardId, entry.turnedFlags.getOrElse(idx) { false })
        }
        val summary = summarizeSpread(cards, entry.lunarWave)
        val resolvedVoice = entry.voiceKey
            ?.let { key -> GuidanceVoice.entries.firstOrNull { it.key == key } }
            ?: voice
        return TarotSpreadReading(
            id = entry.id, spreadKind = entry.spreadKind, epochMillis = entry.epochMillis,
            dayYmd = entry.dayYmd, lunarDay = entry.lunarDay, phaseIndex = entry.phaseIndex,
            lunarWave = entry.lunarWave, waxing = entry.waxing, cards = cards,
            dominantElement = summary.dominantElement, turnedCount = summary.turnedCount, pattern = summary.pattern,
            voice = resolvedVoice, readingStyle = entry.readingStyle,
            calibrationState = entry.calibrationState, calibrationAim = null,
            question = sanitizeQuestion(entry.question), mixedElements = summary.mixedElements,
            isPhysicalDeck = entry.isPhysicalDeck,
        )
    }

    private data class SpreadSummary(
        val dominantElement: TarotElement,
        val turnedCount: Int,
        val pattern: TarotSpreadPattern,
        val mixedElements: Boolean,
    )

    private fun summarizeSpread(cards: List<TarotDrawnCard>, lunarWave: TarotLunarWave): SpreadSummary {
        val elements = cards.map { TarotDeckCatalog.metaFor(it.arcanaIndex).element }
        val counts = elements.groupingBy { it }.eachCount()
        val dominant = elements.maxByOrNull { counts.getValue(it) } ?: TarotElement.AIR
        val mixedElements = cards.size > 1 && (counts.values.maxOrNull() ?: 0) < 2
        val turnedCount = cards.count { it.isTurned }
        val pattern = when {
            cards.size <= 1 -> TarotSpreadPattern.SINGLE_ANCHOR
            elements.distinct().size == 1 -> TarotSpreadPattern.ELEMENTAL_HARMONY
            turnedCount >= 2 -> TarotSpreadPattern.INWARD_REFLECTION
            cards.any { TarotDeckCatalog.metaFor(it.arcanaIndex).lunarAffinity == lunarWave } -> TarotSpreadPattern.LUNAR_CONVERGENCE
            else -> TarotSpreadPattern.CREATIVE_TENSION
        }
        return SpreadSummary(dominant, turnedCount, pattern, mixedElements)
    }

    fun buildDailyMirrorEntry(
        refraction: TarotRefractionResult,
        epochMillis: Long,
        dayYmd: String,
        moonInfo: MoonInfo,
        usedVariantIds: List<String> = emptyList(),
        voiceKey: String? = null,
        isPhysicalDeck: Boolean = false,
        note: String = "",
    ): TarotMirrorEntry = TarotMirrorEntry(
        id = "daily_$dayYmd", epochMillis = epochMillis, dayYmd = dayYmd, isDaily = true,
        spreadKind = TarotSpreadKind.MOMENT_PULSE, cardIndices = listOf(refraction.card.index),
        turnedFlags = listOf(refraction.isTurned), lunarDay = refraction.lunarDay, phaseIndex = moonInfo.nameIndex,
        waxing = moonInfo.waxing, lunarWave = refraction.lunarWave, readingStyle = refraction.readingStyle,
        calibrationState = refraction.activeCalibration?.stateTag,
        usedVariantIds = usedVariantIds,
        voiceKey = voiceKey,
        isPhysicalDeck = isPhysicalDeck,
        note = note.trim().take(160),
    )

    fun buildSpreadMirrorEntry(
        reading: TarotSpreadReading,
        usedVariantIds: List<String> = emptyList(),
        voiceKey: String? = null,
        note: String = "",
    ): TarotMirrorEntry = TarotMirrorEntry(
        id = reading.id, epochMillis = reading.epochMillis, dayYmd = reading.dayYmd, isDaily = false,
        spreadKind = reading.spreadKind, cardIndices = reading.cards.map { it.arcanaIndex },
        turnedFlags = reading.cards.map { it.isTurned }, lunarDay = reading.lunarDay, phaseIndex = reading.phaseIndex,
        waxing = reading.waxing, lunarWave = reading.lunarWave, readingStyle = reading.readingStyle,
        calibrationState = reading.calibrationState, question = sanitizeQuestion(reading.question),
        usedVariantIds = usedVariantIds,
        voiceKey = voiceKey,
        isPhysicalDeck = reading.isPhysicalDeck,
        note = note.trim().take(160),
    )

    fun computeSynodicAnalytics(
        entries: List<TarotMirrorEntry>,
        moonInfo: MoonInfo,
    ): TarotSynodicAnalytics {
        val cycleStart = minOf(moonInfo.prevNewMillis, moonInfo.nextNewMillis)
        val cycleEnd = maxOf(moonInfo.prevNewMillis, moonInfo.nextNewMillis)
        val cycleEntries = entries.filter { it.epochMillis in cycleStart..cycleEnd }
        val cardCounts = HashMap<Int, Int>()
        val elementCounts = TarotElement.entries.associateWith { 0 }.toMutableMap()
        val stateCounts = HashMap<CalibrationStateTag, MutableMap<Int, Int>>()
        for (entry in cycleEntries) {
            for (rawIdx in entry.cardIndices) {
                val meta = TarotDeckCatalog.metaFor(rawIdx)
                cardCounts[meta.index] = (cardCounts[meta.index] ?: 0) + 1
                elementCounts[meta.element] = (elementCounts[meta.element] ?: 0) + 1
                entry.calibrationState?.let { state ->
                    val map = stateCounts.getOrPut(state) { HashMap() }
                    map[meta.index] = (map[meta.index] ?: 0) + 1
                }
            }
        }
        val topArcana = cardCounts.entries
            .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            .take(3)
            .map { it.key to it.value }
        val dominantElement = elementCounts.entries
            .filter { it.value > 0 }
            .sortedWith(compareByDescending<Map.Entry<TarotElement, Int>> { it.value }.thenBy { it.key.ordinal })
            .firstOrNull()?.key
        val stateTop = stateCounts.mapValues { (_, counts) ->
            counts.entries.sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key }).first().key
        }
        return TarotSynodicAnalytics(
            cycleStartMillis = cycleStart,
            cycleEndMillis = cycleEnd,
            totalEntries = cycleEntries.size,
            resonatedCount = cycleEntries.count { it.resonance == TarotResonanceTag.RESONATED },
            differentCount = cycleEntries.count { it.resonance == TarotResonanceTag.DIFFERENT },
            topArcana = topArcana,
            elementCounts = elementCounts.toMap(),
            dominantElement = dominantElement,
            waxingCount = cycleEntries.count { it.waxing },
            waningCount = cycleEntries.count { !it.waxing },
            stateTopArcana = stateTop,
        )
    }

    fun filterDeckIndices(
        query: String,
        elementFilter: TarotElement?,
        searchableTextFor: (Int) -> String,
    ): List<Int> {
        val tokens = query.trim().lowercase().split(WHITESPACE_REGEX).filter { it.isNotEmpty() }
        return TarotDeckCatalog.majorArcana
            .asSequence()
            .filter { elementFilter == null || it.element == elementFilter }
            .filter { meta ->
                if (tokens.isEmpty()) true
                else {
                    val haystack = "${searchableTextFor(meta.index)} ${meta.romanNumeral} ${meta.index} ${meta.cardId}".lowercase()
                    tokens.all { haystack.contains(it) }
                }
            }
            .map { it.index }
            .toList()
    }

    private fun normalizeSpreadIndices(
        selectedArcanaIndices: List<Int>,
        targetCount: Int,
        seedSalt: Long,
    ): List<Int> {
        val result = ArrayList<Int>(targetCount)
        val seen = HashSet<Int>(targetCount)
        for (raw in selectedArcanaIndices) {
            if (result.size >= targetCount) break
            val normalized = raw.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
            if (seen.add(normalized)) result.add(normalized)
        }
        val start = seedSalt.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
        var step = 0
        while (result.size < targetCount && step < TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
            val candidate = (start + step * 7).mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
            if (seen.add(candidate)) result.add(candidate)
            step++
        }
        return result
    }

    private fun computeHarmonyScore(
        synthesis: PersonalDailySynthesis,
        card: TarotCardMeta,
        lunarWave: TarotLunarWave,
        waveMatches: Boolean,
        activeCalibration: LunarCalibrationSnapshot?,
        voice: GuidanceVoice,
        gender: ProfileGender,
    ): Int {
        val base = 38 + ((synthesis.resonanceScorePercent.coerceIn(0, 100) * 42) / 100)
        val waveBonus = when {
            waveMatches -> 12
            isWaxingWave(card.lunarAffinity) == isWaxingWave(lunarWave) -> 4
            else -> 0
        }
        val calibrationDelta = activeCalibration?.let { snapshot ->
            val alignment = LunarCalibrationEngine.evaluate(snapshot, synthesis, voice, gender).alignment
            val shift = when (alignment) {
                CycleStateAlignment.HARMONY -> 6
                CycleStateAlignment.EBB_VALIDATED -> 4
                CycleStateAlignment.PEAK_VS_FATIGUE -> -3
                CycleStateAlignment.FRICTION_STAGNATION -> -5
                CycleStateAlignment.FRICTION_CONFLICT -> -6
                CycleStateAlignment.ANXIOUS_OVERDRIVE -> -7
            }
            shift + if (elementMatchesState(card.element, snapshot.stateTag)) 2 else 0
        } ?: 0
        return (base + waveBonus + calibrationDelta).coerceIn(35, 98)
    }

    private fun isWaxingWave(wave: TarotLunarWave): Boolean =
        wave == TarotLunarWave.NEW_SEEDING || wave == TarotLunarWave.WAXING_BUILDING

    private fun elementMatchesState(element: TarotElement, state: CalibrationStateTag): Boolean = when (state) {
        CalibrationStateTag.ENERGIZED -> element == TarotElement.FIRE || element == TarotElement.AIR
        CalibrationStateTag.STEADY -> element == TarotElement.EARTH || element == TarotElement.WATER
        CalibrationStateTag.LOW_ENERGY -> element == TarotElement.WATER || element == TarotElement.EARTH
        CalibrationStateTag.STUCK -> element == TarotElement.FIRE || element == TarotElement.AIR
        CalibrationStateTag.ANXIOUS -> element == TarotElement.EARTH || element == TarotElement.WATER
        CalibrationStateTag.CONFLICT -> element == TarotElement.AIR || element == TarotElement.WATER
        CalibrationStateTag.UNCERTAIN -> element == TarotElement.AIR || element == TarotElement.FIRE
    }
}
