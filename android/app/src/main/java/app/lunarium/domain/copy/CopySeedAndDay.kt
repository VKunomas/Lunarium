package app.lunarium.domain.copy

import java.util.TimeZone

object CopyHash {
    private const val FNV_OFFSET_BASIS: Long = -3750763034362895579L // 0xcbf29ce484222325
    private const val FNV_PRIME: Long = 0x100000001b3L
    private const val COMBINE_SEED: Long = 0x2545F4914F6CDD1DL
    internal const val GOLDEN_GAMMA: Long = -7046029254386353131L // 0x9E3779B97F4A7C15

    fun fnv1a64(text: String): Long {
        var hash = FNV_OFFSET_BASIS
        val bytes = text.toByteArray(Charsets.UTF_8)
        for (b in bytes) {
            hash = hash xor (b.toLong() and 0xFFL)
            hash *= FNV_PRIME
        }
        return hash
    }

    fun mix64(input: Long): Long {
        var z = input
        z = (z xor (z ushr 30)) * -0x40A7_B892_E31B_1A47L
        z = (z xor (z ushr 27)) * -0x6B2F_B644_ECCE_EE15L
        return z xor (z ushr 31)
    }

    fun combine(vararg parts: Long): Long {
        var acc = COMBINE_SEED
        for (part in parts) {
            acc = mix64(acc xor (part + GOLDEN_GAMMA))
        }
        return acc
    }
}

object CopyDay {
    private const val MILLIS_PER_DAY = 86_400_000L
    private val YMD_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    /**
     * Converts a strict `yyyy-MM-dd` civil date to Unix epoch day (1970-01-01 == 0)
     * using Howard Hinnant's civil-to-days formula. Never returns 0 for missing input.
     */
    fun civilEpochDay(ymd: String?): Int? {
        if (ymd.isNullOrBlank()) return null
        val match = YMD_REGEX.matchEntire(ymd.trim()) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..daysInMonth(year, month)) return null
        return civilToEpochDay(year, month, day)
    }

    fun localEpochDay(nowMillis: Long, tz: TimeZone): Int {
        val localMillis = nowMillis + tz.getOffset(nowMillis).toLong()
        return Math.floorDiv(localMillis, MILLIS_PER_DAY).toInt()
    }

    private fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    private fun civilToEpochDay(year: Int, month: Int, day: Int): Int {
        val y = if (month <= 2) year - 1 else year
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val m = month + if (month > 2) -3 else 9
        val doy = (153 * m + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }
}

enum class CopySurface(val key: String) {
    TAROT_SYNTH("tarot_synth"),
    TAROT_CHIP("tarot_chip"),
    TAROT_DAILY("tarot_daily"),
    WIDGET("widget"),
    PUSH_AM("push_am"),
    PUSH_PM("push_pm"),
    VERDICT("verdict"),
    WHISPER("whisper"),
    ECHO("echo"),
    ARCANA_BRIDGE("arcana_bridge"),
    WIDGET_HEADLINE("widget_hl"),
    WIDGET_BODY("widget_body"),
    PUSH_EVENT("push_event"),
    HERO_HOOK("hero_hook"),
    THEMES("themes"),
    CALIBRATION("calibration"),
    BREATHING("breathing"),
    JOURNAL("journal"),
    COMPANION("companion"),
}

object CopySeed {
    private val BIRTH_DOMAIN_HASH: Long = CopyHash.fnv1a64("birth")
    private val SALT_DOMAIN_HASH: Long = CopyHash.fnv1a64("salt")

    /** Mixes BOTH birth date and install salt so same-birthday users still diverge. */
    fun personSeed(birthEpochDay: Int?, installSalt: Long): Long =
        if (birthEpochDay != null) {
            CopyHash.combine(BIRTH_DOMAIN_HASH, birthEpochDay.toLong(), installSalt)
        } else {
            CopyHash.combine(SALT_DOMAIN_HASH, installSalt)
        }

    fun surfaceSeed(personSeed: Long, surface: CopySurface, localEpochDay: Int, extra: Long = 0L): Long =
        CopyHash.combine(personSeed, CopyHash.fnv1a64(surface.key), localEpochDay.toLong(), extra)
}

object CopyPermutation {
    fun permutation(size: Int, seed: Long): IntArray {
        require(size >= 0) { "size must be non-negative, got $size" }
        val arr = IntArray(size) { it }
        var state = seed
        for (i in size - 1 downTo 1) {
            state += CopyHash.GOLDEN_GAMMA
            val rand = CopyHash.mix64(state)
            val j = java.lang.Long.remainderUnsigned(rand, (i + 1).toLong()).toInt()
            val tmp = arr[i]; arr[i] = arr[j]; arr[j] = tmp
        }
        return arr
    }

    internal fun cyclePermutation(cycle: Long, size: Int, seed: Long): IntArray {
        require(size > 0) { "size must be positive, got $size" }
        if (size == 1) return intArrayOf(0)
        // For size 2, repeating cycle 0 keeps every cycle a full permutation with no boundary repeat.
        if (size == 2) return permutation(2, CopyHash.combine(seed, 0L))
        val current = permutation(size, CopyHash.combine(seed, cycle))
        if (cycle > 0L) {
            val prevLast = permutation(size, CopyHash.combine(seed, cycle - 1L))[size - 1]
            if (current[0] == prevLast) {
                val tmp = current[0]; current[0] = current[1]; current[1] = tmp
            }
        }
        return current
    }

    fun bijectiveIndex(position: Long, size: Int, seed: Long): Int {
        require(size > 0) { "size must be positive, got $size" }
        if (size == 1) return 0
        val cycle = position / size.toLong()
        val offset = (position % size.toLong()).toInt()
        return cyclePermutation(cycle, size, seed)[offset]
    }
}

object CopySelector {
    fun <T> select(
        candidates: List<T>,
        idOf: (T) -> String,
        formOf: (T) -> CopySpeechForm,
        allowed: (T) -> Boolean,
        seed: Long,
        position: Long,
        recentIds: Set<String>,
        avoidForms: Set<CopySpeechForm>,
    ): Int {
        require(candidates.isNotEmpty()) { "candidates must not be empty" }
        val n = candidates.size
        val recentRank = HashMap<String, Int>(recentIds.size * 2)
        var rank = 0
        for (id in recentIds) {
            recentRank[id] = rank++
        }
        var maxAllowedRank = -1
        for (item in candidates) {
            if (allowed(item)) {
                val r = recentRank[idOf(item)]
                if (r != null && r > maxAllowedRank) {
                    maxAllowedRank = r
                }
            }
        }
        var tier2 = -1; var tier3 = -1; var tier3Fallback = -1; var tier3FallbackRank = Int.MAX_VALUE
        var tier4 = -1; var tier4Fallback = -1; var tier4FallbackRank = Int.MAX_VALUE; var tier5 = -1
        val cycleOrder = CopyPermutation.cyclePermutation(position / n.toLong(), n, seed)
        val startOffset = (position % n.toLong()).toInt()
        for (k in 0 until n) {
            val idx = cycleOrder[(startOffset + k) % n]
            val item = candidates[idx]
            val isAllowed = allowed(item)
            val itemRank = recentRank[idOf(item)]
            val isNotRecent = itemRank == null
            val formOk = formOf(item) !in avoidForms
            if (isAllowed && isNotRecent && formOk) return idx
            if (tier2 == -1 && isAllowed && isNotRecent) tier2 = idx
            if (isAllowed && formOk && itemRank != null) {
                if (tier3 == -1 && itemRank < maxAllowedRank) tier3 = idx
                if (itemRank < tier3FallbackRank) { tier3Fallback = idx; tier3FallbackRank = itemRank }
            }
            if (isAllowed && itemRank != null) {
                if (tier4 == -1 && itemRank < maxAllowedRank) tier4 = idx
                if (itemRank < tier4FallbackRank) { tier4Fallback = idx; tier4FallbackRank = itemRank }
            }
            if (tier5 == -1) tier5 = idx
        }
        return when {
            tier2 != -1 -> tier2
            tier3 != -1 -> tier3
            tier3Fallback != -1 -> tier3Fallback
            tier4 != -1 -> tier4
            tier4Fallback != -1 -> tier4Fallback
            else -> tier5
        }
    }

    internal const val EXPLORATION_PERCENT = 15L
    internal const val BUBBLE_MIN_TOTAL = 6
    internal const val BUBBLE_SHARE_CAP = 0.35

    /**
     * Learning-aware selection. Hard filters (never relaxed): `allowed`, 30-day self-repeat and
     * consecutive speech form; the 14-day anti-bubble cap is relaxed before they are. Inside the
     * eligible pool a deterministic 15% exploration bucket, a null/neutral [learning] profile and
     * crisis context all fall back to the pure bijective permutation order (same pick as [select]).
     */
    fun <T> selectWeighted(
        candidates: List<T>,
        idOf: (T) -> String,
        formOf: (T) -> CopySpeechForm,
        allowed: (T) -> Boolean,
        seed: Long,
        position: Long,
        recentIds: Set<String>,
        avoidForms: Set<CopySpeechForm>,
        axisOf: (T) -> LifeAxis? = { null },
        toneOf: (T) -> ToneRegister? = { null },
        triggerOf: (T) -> CycleTrigger? = { null },
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
        isCrisisContext: Boolean = false,
        polarityOf: (T) -> EnergyPolarity? = { null },
        dayWindowOf: (T) -> CopyDayWindow = { CopyDayWindow.ANY },
        preferredTone: ToneRegister? = null,
        softenVoice: Boolean = false,
        dominantNoteAxis: LifeAxis? = null,
        preferredPolarity: EnergyPolarity? = null,
        targetDayWindow: CopyDayWindow = CopyDayWindow.ANY,
    ): Int {
        require(candidates.isNotEmpty()) { "candidates must not be empty" }
        val n = candidates.size
        val order = CopyPermutation.cyclePermutation(position / n.toLong(), n, seed)
        val start = (position % n.toLong()).toInt()
        val rank = IntArray(n)
        for (k in 0 until n) rank[order[(start + k) % n]] = k

        val hasPolicy = preferredTone != null || softenVoice || dominantNoteAxis != null ||
            preferredPolarity != null || targetDayWindow != CopyDayWindow.ANY
        val effectiveAllowed: (T) -> Boolean = if (targetDayWindow == CopyDayWindow.ANY) {
            allowed
        } else {
            { item -> allowed(item) && CopyVoicePolicy.isAllowedDayWindow(dayWindowOf(item), targetDayWindow) }
        }

        fun share(count: Int?): Double = ((count ?: 0) + 1).toDouble() / (total14d + 1).toDouble()
        fun overShared(item: T): Boolean = total14d >= BUBBLE_MIN_TOTAL && (
            share(recentForms14d[formOf(item)]) > BUBBLE_SHARE_CAP ||
                axisOf(item)?.let { share(recentAxes14d[it]) > BUBBLE_SHARE_CAP } == true
            )

        val base = candidates.indices.filter { i ->
            val item = candidates[i]
            effectiveAllowed(item) && idOf(item) !in recentIds && formOf(item) !in avoidForms
        }
        val softenedBase = if (softenVoice && base.isNotEmpty()) {
            base.filterNot { i ->
                val item = candidates[i]
                CopyVoicePolicy.isSharpDirective(formOf(item), toneOf(item), polarityOf(item))
            }.ifEmpty { base }
        } else {
            base
        }
        val pool = softenedBase.filterNot { overShared(candidates[it]) }.ifEmpty { softenedBase }
        if (pool.isEmpty()) {
            val fallbackAllowed = if (candidates.any(effectiveAllowed)) effectiveAllowed else allowed
            return select(candidates, idOf, formOf, fallbackAllowed, seed, position, recentIds, avoidForms)
        }
        val byPermutation = pool.minBy { rank[it] }
        val bucket = java.lang.Long.remainderUnsigned(CopyHash.mix64(seed xor position), 100L)
        val inExploration = bucket < EXPLORATION_PERCENT
        if (!hasPolicy && (learning == null || inExploration)) return byPermutation

        fun score(i: Int): Double {
            val item = candidates[i]
            val learned = if (learning == null || inExploration) 0.0 else learning.scoreCandidate(
                axisOf(item), formOf(item), toneOf(item), triggerOf(item), isCrisisContext,
            )
            val policy = if (!hasPolicy) 0.0 else CopyVoicePolicy.biasScore(
                axis = axisOf(item),
                tone = toneOf(item),
                polarity = polarityOf(item),
                preferredTone = preferredTone,
                softenVoice = softenVoice,
                dominantNoteAxis = dominantNoteAxis,
                preferredPolarity = preferredPolarity,
                totalSignals = learning?.totalSignals ?: 0,
            )
            return policy + learned
        }
        var best = byPermutation
        var bestScore = score(best)
        for (i in pool) {
            val s = score(i)
            if (s > bestScore || (s == bestScore && rank[i] < rank[best])) {
                best = i
                bestScore = s
            }
        }
        return best
    }
}
