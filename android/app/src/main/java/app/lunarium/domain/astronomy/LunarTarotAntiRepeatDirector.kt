package app.lunarium.domain.astronomy

import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface

/**
 * Rhetorical form of a complete sentence variant in Level-2 spread synthesis.
 * Adjacent blocks avoid repeating the same speech form for natural cadence.
 */
enum class TarotSpeechForm {
    OBSERVATION,
    CONCRETE_IMAGE,
    ANTI_ADVICE,
    CONCRETE_STEP,
    ;

    fun toCopySpeechForm(): CopySpeechForm = when (this) {
        OBSERVATION -> CopySpeechForm.OBSERVATION
        CONCRETE_IMAGE -> CopySpeechForm.CONCRETE_IMAGE
        ANTI_ADVICE -> CopySpeechForm.ANTI_ADVICE
        CONCRETE_STEP -> CopySpeechForm.MICRO_ACTION
    }

    companion object {
        fun fromCopySpeechForm(form: CopySpeechForm): TarotSpeechForm = when (form) {
            CopySpeechForm.OBSERVATION,
            CopySpeechForm.QUESTION,
            CopySpeechForm.CONTRAST,
            -> OBSERVATION
            CopySpeechForm.CONCRETE_IMAGE -> CONCRETE_IMAGE
            CopySpeechForm.ANTI_ADVICE -> ANTI_ADVICE
            CopySpeechForm.MICRO_ACTION -> CONCRETE_STEP
        }
    }
}

/**
 * Deterministic selection returned by [LunarTarotAntiRepeatDirector.selectVariantIndex].
 */
data class TarotDirectorChoice(
    val index: Int,
    val id: String,
    val speechForm: TarotSpeechForm,
)

/**
 * Pure-JVM Level-2 anti-repeat director for Tarot spread synthesis and daily seeds.
 * Delegates hashing, seeding, and bijective selection to `app.lunarium.domain.copy`.
 */
object LunarTarotAntiRepeatDirector {
    val CRISIS_ARCANA_INDICES: Set<Int> = setOf(13, 15, 16)
    const val DEFAULT_MAX_RECENT_SYNTHESIS_IDS = 48

    private val SALT_BIRTH = 0x2545_F491_4F6C_DD1DL
    private val SALT_DAY = -0x4D94_491C_2D07_0985L
    private val SALT_ARCANA = 0x5851_F42D_4C95_7F2DL
    private val SALT_SEQ = -0x655B_58F5_3B74_8E69L
    private val SALT_TURNED = -0x38D7_3C5E_8B49_37E3L

    fun isCrisisArcana(arcanaIndex: Int): Boolean =
        arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT) in CRISIS_ARCANA_INDICES

    /**
     * Parses `YYYY-MM-DD` to integer days since 1970-01-01 using Howard Hinnant's civil formula.
     * Returns `0` for null, blank, or invalid calendar dates.
     */
    @Deprecated("Use CopyDay.civilEpochDay(ymd) which returns null for missing/invalid dates.")
    fun dayIndexFromYmd(ymd: String?): Int = CopyDay.civilEpochDay(ymd) ?: 0

    /**
     * Contract C3 spread synthesis seed driven by [personSeed] and [localEpochDay].
     */
    fun computeSpreadSeed(
        reading: TarotSpreadReading,
        personSeed: Long,
        localEpochDay: Int,
    ): Long {
        val cardsHash = reading.cards.fold(0L) { acc, card ->
            val turnedBit = if (card.isTurned) 1L else 0L
            CopyHash.combine(acc, (card.arcanaIndex.toLong() + 1L) * 2L + turnedBit)
        }
        val extra = CopyHash.combine(CopyHash.fnv1a64(reading.spreadKind.key), cardsHash)
        return CopySeed.surfaceSeed(personSeed, CopySurface.TAROT_SYNTH, localEpochDay, extra)
    }

    /**
     * Contract C3 daily refraction seed driven by [personSeed], [localEpochDay], and the real arcana index.
     */
    fun computeDailySeed(
        personSeed: Long,
        localEpochDay: Int,
        arcanaIndex: Int,
        isTurned: Boolean = false,
    ): Long {
        val normalizedArcana = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT).toLong()
        val extra = normalizedArcana * 2L + if (isTurned) 1L else 0L
        return CopySeed.surfaceSeed(personSeed, CopySurface.TAROT_DAILY, localEpochDay, extra)
    }

    @Deprecated("Use computeSpreadSeed(reading, personSeed, localEpochDay).")
    fun computeSpreadSeed(
        reading: TarotSpreadReading,
        birthDayIndex: Int = 0,
        sequenceIndex: Int = 0,
    ): Long {
        var h = CopyHash.combine(
            reading.epochMillis,
            (reading.spreadKind.ordinal.toLong() + 1L) * SALT_ARCANA,
            (reading.lunarWave.ordinal.toLong() + 1L) * SALT_DAY,
            (reading.dominantElement.ordinal.toLong() + 1L) * SALT_BIRTH,
            CopyHash.fnv1a64(reading.dayYmd),
        )
        for (card in reading.cards) {
            val turnedBit = if (card.isTurned) SALT_TURNED else 0L
            h = CopyHash.combine(h, ((card.arcanaIndex.toLong() + 1L) * 0x9E37L) xor turnedBit)
        }
        return CopyHash.combine(h, birthDayIndex.toLong() * SALT_BIRTH, sequenceIndex.toLong() * SALT_SEQ)
    }

    @Deprecated("Use computeDailySeed(personSeed, localEpochDay, arcanaIndex, isTurned).")
    fun computeDailySeed(
        birthDayIndex: Int,
        localDayIndex: Int,
        arcanaIndex: Int,
    ): Long {
        val personSeed = CopySeed.personSeed(if (birthDayIndex == 0) null else birthDayIndex, 0L)
        return computeDailySeed(personSeed, localDayIndex, arcanaIndex, isTurned = false)
    }

    fun selectVariantIndex(
        blockKey: String,
        variantIds: List<String>,
        speechForms: List<TarotSpeechForm>,
        seed: Long,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<TarotSpeechForm> = emptySet(),
        allowed: (Int) -> Boolean = { true },
        position: Long = 0L,
    ): TarotDirectorChoice {
        require(variantIds.isNotEmpty()) { "variantIds must not be empty for block '$blockKey'" }

        fun formAt(idx: Int): TarotSpeechForm =
            speechForms.getOrElse(idx) {
                TarotSpeechForm.entries[idx.mod(TarotSpeechForm.entries.size)]
            }

        val blockSeed = CopyHash.combine(seed, CopyHash.fnv1a64(blockKey))
        val avoidCopyForms = avoidForms.mapTo(mutableSetOf()) { it.toCopySpeechForm() }
        val pickedIdx = CopySelector.select(
            candidates = variantIds.indices.toList(),
            idOf = { variantIds[it] },
            formOf = { formAt(it).toCopySpeechForm() },
            allowed = allowed,
            seed = blockSeed,
            position = position,
            recentIds = recentIds,
            avoidForms = avoidCopyForms,
        )
        return TarotDirectorChoice(
            index = pickedIdx,
            id = variantIds[pickedIdx],
            speechForm = formAt(pickedIdx),
        )
    }

    /**
     * FIFO deduplicated ring buffer keeping the most recent [maxSize] unique non-blank IDs.
     * Re-recording an existing ID refreshes its recency to the tail.
     */
    fun updateRecentSynthesisIds(
        existing: List<String>,
        newlyUsed: Collection<String>,
        maxSize: Int = DEFAULT_MAX_RECENT_SYNTHESIS_IDS,
    ): List<String> {
        if (maxSize <= 0) return emptyList()
        val ordered = LinkedHashSet<String>()
        for (id in existing) {
            val clean = id.trim()
            if (clean.isNotEmpty()) ordered.add(clean)
        }
        for (id in newlyUsed) {
            val clean = id.trim()
            if (clean.isEmpty()) continue
            ordered.remove(clean)
            ordered.add(clean)
        }
        val list = ordered.toList()
        return if (list.size <= maxSize) list else list.subList(list.size - maxSize, list.size)
    }

    internal fun mix64(input: Long): Long = CopyHash.mix64(input)
}
