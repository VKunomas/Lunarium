package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarTarotCrossMethodology
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotDrawnCard
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopyValence
import app.lunarium.domain.copy.ExposureRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.random.Random

class LunarTarotStage26SimulationTest {
    private val baseDay = CopyDay.civilEpochDay("2026-03-15")!!
    private val ukSpelling = Regex("\\b(armour|armoured|judgement|favour|colour|neighbour|behaviour|honour|centre|grey|labour|candour)\\b", RegexOption.IGNORE_CASE)
    private val quotedTagRegex = Regex("'[a-z]+(?:\\s*/\\s*[a-z]+)?'", RegexOption.IGNORE_CASE)
    private val ruRoots = listOf("итог", "опор", "помех", "стихи")
    private val enRoots = listOf("break", "steady", "verdict", "clear")

    private fun buildReading(
        id: String,
        kind: TarotSpreadKind,
        arcana: List<Int>,
        turned: List<Boolean> = List(arcana.size) { false },
        wave: TarotLunarWave = TarotLunarWave.WAXING_BUILDING,
        element: TarotElement = TarotElement.AIR,
        pattern: TarotSpreadPattern = TarotSpreadPattern.CREATIVE_TENSION,
        voice: GuidanceVoice = GuidanceVoice.WARM,
        style: TarotReadingStyle = TarotReadingStyle.ARCHETYPAL,
        state: CalibrationStateTag? = null,
        question: String = "",
        mixedElements: Boolean = false,
    ): TarotSpreadReading {
        val slots = TarotDeckCatalog.slotKeysFor(kind, wave)
        val cards = arcana.mapIndexed { i, idx ->
            TarotDrawnCard(i, slots[i], idx, "major_${idx.toString().padStart(2, '0')}", turned[i])
        }
        return TarotSpreadReading(
            id = id, spreadKind = kind, epochMillis = 1_773_532_800_000L, dayYmd = "2026-03-15",
            lunarDay = 12, phaseIndex = 3, lunarWave = wave, waxing = true,
            cards = cards, dominantElement = element, turnedCount = turned.count { it },
            pattern = pattern, voice = voice, readingStyle = style, calibrationState = state,
            question = question, mixedElements = mixedElements,
        )
    }

    private fun allPoolVariants(lang: AppLanguage): List<TarotCopyVariant> = buildList {
        val ru = lang == AppLanguage.RU
        val dignities = listOf(
            TarotSpreadDynamics(TarotElementalDignity.SAME_ELEMENT, TarotElement.AIR, TarotElement.AIR, TarotTrajectoryArc.STEADY_CONSOLIDATION, false, false),
            TarotSpreadDynamics(TarotElementalDignity.FRIENDLY_ACTIVE, TarotElement.FIRE, TarotElement.AIR, TarotTrajectoryArc.IMPULSE_TO_FORM, false, false),
            TarotSpreadDynamics(TarotElementalDignity.FRIENDLY_RECEPTIVE, TarotElement.WATER, TarotElement.EARTH, TarotTrajectoryArc.DEPTH_TO_CLARITY, false, false),
            TarotSpreadDynamics(TarotElementalDignity.CONTRARY_FIRE_WATER, TarotElement.FIRE, TarotElement.WATER, TarotTrajectoryArc.INTO_TRIAL, false, false),
            TarotSpreadDynamics(TarotElementalDignity.CONTRARY_AIR_EARTH, TarotElement.AIR, TarotElement.EARTH, TarotTrajectoryArc.PROLONGED_RUPTURE, false, false),
            TarotSpreadDynamics(TarotElementalDignity.NEUTRAL_FIRE_EARTH, TarotElement.FIRE, TarotElement.EARTH, TarotTrajectoryArc.OPEN_MOMENTUM, true, false),
            TarotSpreadDynamics(TarotElementalDignity.NEUTRAL_WATER_AIR, TarotElement.WATER, TarotElement.AIR, TarotTrajectoryArc.CRISIS_TO_RENEWAL, false, true),
        )
        dignities.forEach { d ->
            addAll(if (ru) LunarTarotSynthesisPoolsRuA.dignityCross(d) else LunarTarotSynthesisPoolsEnA.dignityCross(d))
            addAll(if (ru) LunarTarotSynthesisPoolsRuA.dignityThreeCard(d, "A") else LunarTarotSynthesisPoolsEnA.dignityThreeCard(d, "A"))
            addAll(if (ru) LunarTarotSynthesisPoolsRuA.modifiabilityCross(d) else LunarTarotSynthesisPoolsEnA.modifiabilityCross(d))
        }
        TarotTrajectoryArc.entries.forEach { a ->
            addAll(if (ru) LunarTarotSynthesisPoolsRuA.trajectoryCross(a) else LunarTarotSynthesisPoolsEnA.trajectoryCross(a))
            addAll(if (ru) LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(a) else LunarTarotSynthesisPoolsEnA.trajectoryThreeCard(a))
        }
        TarotSpreadPattern.entries.forEach { p ->
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.patternVariants(p) else LunarTarotSynthesisPoolsEnB.patternVariants(p))
        }
        TarotReadingStyle.entries.forEach { s ->
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.styleCrossVariants(s) else LunarTarotSynthesisPoolsEnB.styleCrossVariants(s))
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.styleSpreadVariants(s) else LunarTarotSynthesisPoolsEnB.styleSpreadVariants(s))
        }
        GuidanceVoice.entries.forEach { v ->
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(v) else LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(v))
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(v) else LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(v))
            addAll(if (ru) LunarTarotSynthesisPoolsRuB.dailyMoonVoiceActionVariants(v) else LunarTarotSynthesisPoolsEnB.dailyMoonVoiceActionVariants(v))
            listOf(false, true).forEach { turned ->
                addAll(if (ru) LunarTarotSynthesisPoolsRuB.voiceFramingDailyVariants(v, turned) else LunarTarotSynthesisPoolsEnB.voiceFramingDailyVariants(v, turned))
                addAll(if (ru) LunarTarotSynthesisPoolsRuB.stateLensVariants(v, turned) else LunarTarotSynthesisPoolsEnB.stateLensVariants(v, turned))
            }
        }
    }

    private fun blockPoolSizeByPrefix(id: String): Int =
        when {
            id.contains("state_note") -> 1
            else -> 8
        }

    private fun sentencesOf(text: String): List<String> =
        text.split(Regex("(?<=[.!?])\\s+(?=[\\p{Lu}«\"])"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun twoWordOpener(sentence: String): String =
        sentence.lowercase()
            .replace(Regex("[^\\p{L}\\s]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .take(2)
            .joinToString(" ")

    private fun checkProseHygiene(label: String, text: String, lang: AppLanguage, checkLengthBand: Boolean) {
        assertTrue("$label contains raw '/': $text", !text.contains('/'))
        assertTrue("$label contains quoted tag: $text", quotedTagRegex.find(text) == null)
        assertTrue("$label contains 'slot two': $text", !text.lowercase().contains("slot two"))
        if (lang == AppLanguage.EN) {
            assertTrue("$label UK spelling '${ukSpelling.find(text)?.value}': $text", ukSpelling.find(text) == null)
        }
        val sentences = sentencesOf(text)
        val openers = sentences.map(::twoWordOpener).filter { it.isNotEmpty() }
        assertEquals("$label repeated 2-word opener in $openers | $text", openers.size, openers.distinct().size)

        val lower = text.lowercase()
        val roots = if (lang == AppLanguage.RU) ruRoots else enRoots
        for (root in roots) {
            val regex = if (lang == AppLanguage.RU) Regex(Regex.escape(root)) else Regex("\\b${Regex.escape(root)}\\w*\\b")
            val count = regex.findAll(lower).count()
            assertTrue("$label root '$root' repeated $count times (> 2): $text", count <= 2)
        }
        if (checkLengthBand) {
            assertTrue("$label length ${text.length} out of [200..620]: $text", text.length in 200..620)
        }
    }

    @Test
    fun tenSameKindSpreadsInOneDayHaveZeroWindowRepeatsFor8PlusPoolsAndGoodProse() {
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1992-07-19"), 0L)
        val cardsByKind = mapOf(
            TarotSpreadKind.MOMENT_PULSE to listOf(1),
            TarotSpreadKind.FORK_IN_PATH to listOf(1, 4, 17),
            TarotSpreadKind.POINT_OF_CLARITY to listOf(2, 9, 19),
            TarotSpreadKind.DIALOGUE_BOUNDARIES to listOf(4, 6, 11),
            TarotSpreadKind.LUNAR_THRESHOLD to listOf(3, 8, 21),
            TarotSpreadKind.SMALL_CROSS to listOf(1, 4, 2, 19),
        )
        for (lang in AppLanguage.entries) {
            for (kind in TarotSpreadKind.entries) {
                val ns = "tarot_synth.${kind.key}"
                var log = emptyList<ExposureRecord>()
                val reading = buildReading(
                    "same_${kind.key}", kind, cardsByKind.getValue(kind),
                    voice = GuidanceVoice.FOCUSED, style = TarotReadingStyle.ARCHETYPAL,
                )
                val first8ByBlock = mutableMapOf<Int, MutableSet<String>>()
                var prevIds = emptySet<String>()
                val texts = mutableSetOf<String>()
                for (pos in 0 until 10) {
                    val recent = CopyExposureLog.recentIdsLastN(log, ns, 10 * 8)
                    val directed = LunarTarotCopy.spreadSynthesisDirected(
                        reading, lang, personSeed, baseDay, position = pos.toLong(), recentIds = recent,
                    )
                    assertTrue("$lang/$kind/$pos produced empty variant ids", directed.usedVariantIds.isNotEmpty())
                    val curSet = directed.usedVariantIds.toSet()
                    assertEquals("$lang/$kind/$pos duplicate id inside one spread", directed.usedVariantIds.size, curSet.size)
                    directed.usedVariantIds.forEachIndexed { idx, vid ->
                        if (blockPoolSizeByPrefix(vid) >= 8) {
                            if (pos < 8) {
                                val seen = first8ByBlock.getOrPut(idx) { mutableSetOf() }
                                assertTrue("$lang/$kind pos=$pos repeated '$vid' inside first 8 window (block $idx)", seen.add(vid))
                            }
                            assertTrue("$lang/$kind pos=$pos back-to-back repeat '$vid'", vid !in prevIds)
                        }
                    }
                    assertTrue("$lang/$kind pos=$pos duplicate paragraph text", texts.add(directed.text))
                    checkProseHygiene("$lang/$kind/$pos", directed.text, lang, checkLengthBand = kind != TarotSpreadKind.MOMENT_PULSE)
                    prevIds = curSet
                    log = CopyExposureLog.record(log, ns, directed.usedVariantIds, baseDay)
                }
            }
        }
    }

    @Test
    fun couplesDivergeAcross365DaysIncludingAdjacentBirthsAndNullSalt() {
        val birthBase = CopyDay.civilEpochDay("1990-06-15")!!
        val pairSpecs = listOf(
            "gap_1" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 1, 0L)),
            "gap_2" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 2, 0L)),
            "gap_3" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 3, 0L)),
            "gap_4" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 4, 0L)),
            "gap_7" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 7, 0L)),
            "gap_28" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 28, 0L)),
            "gap_365" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 365, 0L)),
            "null_vs_null_salt" to (CopySeed.personSeed(null, 11_111L) to CopySeed.personSeed(null, 22_222L)),
            "null_vs_1970_01_01" to (CopySeed.personSeed(null, 11_111L) to CopySeed.personSeed(0, 0L)),
        )
        val cal = LunarCalibrationSnapshot(
            "c1", 1_773_532_800_000L, "2026-03-15", 14, 4,
            IntradayLunarWindow.MIDDAY_CHECKIN, CalibrationStateTag.STEADY, CalibrationAimTag.MOVE_WORK,
        )
        for (lang in AppLanguage.entries) {
            for ((label, seeds) in pairSpecs) {
                var moonSame = 0
                var leadSame = 0
                var stateSame = 0
                var chipDiff = 0
                for (d in 0 until 365) {
                    val day = baseDay + d
                    val card = TarotDeckCatalog.metaFor(d % 22)
                    val ref = TarotRefractionResult(
                        card, TarotLunarWave.entries[d % 4], (d % 29) + 1, 65, d % 3 == 0,
                        TarotReadingStyle.ARCHETYPAL, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED,
                        cal, 70, false,
                    )
                    if (LunarTarotCopy.underTodaysMoonDirected(ref, lang, seeds.first, day).usedVariantIds ==
                        LunarTarotCopy.underTodaysMoonDirected(ref, lang, seeds.second, day).usedVariantIds
                    ) moonSame++
                    if (LunarTarotCopy.voiceFramingLeadDirected(ref.voice, card.index, ref.isTurned, lang, seeds.first, day).usedVariantIds ==
                        LunarTarotCopy.voiceFramingLeadDirected(ref.voice, card.index, ref.isTurned, lang, seeds.second, day).usedVariantIds
                    ) leadSame++
                    if (LunarTarotCopy.stateOverlayDirected(ref, lang, seeds.first, day).usedVariantIds ==
                        LunarTarotCopy.stateOverlayDirected(ref, lang, seeds.second, day).usedVariantIds
                    ) stateSame++
                    val chipsA = spreadQuestionChipsWithKeys(TarotSpreadKind.SMALL_CROSS, ref.lunarWave, 50, 50, 50, null, lang, seeds.first, day).map { it.key }
                    val chipsB = spreadQuestionChipsWithKeys(TarotSpreadKind.SMALL_CROSS, ref.lunarWave, 50, 50, 50, null, lang, seeds.second, day).map { it.key }
                    if (chipsA != chipsB) chipDiff++
                }
                assertTrue("$lang/$label moon same-id rate $moonSame/365 > 20%", moonSame <= 73)
                assertTrue("$lang/$label lead same-id rate $leadSame/365 > 20%", leadSame <= 73)
                assertTrue("$lang/$label state same-id rate $stateSame/365 > 20%", stateSame <= 73)
                assertTrue("$lang/$label chip divergence $chipDiff/365 < 95%", chipDiff >= 347)
            }
        }
    }

    @Test
    fun crisisInEverySlotAloneForbidsCalmOnlyAndSupportDependentLines() {
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1991-04-12"), 0L)
        val safeBase = listOf(1, 4, 2, 19)

        for (lang in AppLanguage.entries) {
            val variants = allPoolVariants(lang)
            val calmOnlyIds = variants.filter { it.tags.valence == CopyValence.CALM_ONLY }.map { it.id }.toSet()
            val leansOnSupportIds = variants.filter { it.tags.leansOnSupport }.map { it.id }.toSet()
            for (crisisCard in listOf(13, 15, 16)) {
                for (kind in TarotSpreadKind.entries) {
                    val supportSlot = LunarTarotCrossMethodology.supportSlotFor(kind)
                    for (slot in 0 until kind.cardCount) {
                        val arcana = safeBase.take(kind.cardCount).toMutableList().apply { this[slot] = crisisCard }
                        val reading = buildReading("cr_${kind.key}_${slot}_$crisisCard", kind, arcana)
                        for (pos in 0L until 8L) {
                            val d = LunarTarotCopy.spreadSynthesisDirected(reading, lang, personSeed, baseDay, position = pos)
                            val calmHits = d.usedVariantIds.filter { it in calmOnlyIds }
                            assertTrue("$lang/$kind slot=$slot card=$crisisCard used CALM_ONLY $calmHits", calmHits.isEmpty())
                            if (slot == supportSlot) {
                                val supHits = d.usedVariantIds.filter { it in leansOnSupportIds }
                                assertTrue("$lang/$kind support crisis used leansOnSupport $supHits", supHits.isEmpty())
                            }
                        }
                    }
                }
                // Daily crisis card check.
                val cal = LunarCalibrationSnapshot("c", 1_773_532_800_000L, "2026-03-15", 14, 4, IntradayLunarWindow.MIDDAY_CHECKIN, CalibrationStateTag.STEADY, CalibrationAimTag.MOVE_WORK)
                val ref = TarotRefractionResult(TarotDeckCatalog.metaFor(crisisCard), TarotLunarWave.WANING_RELEASE, 22, 60, false, TarotReadingStyle.ARCHETYPAL, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, cal, 60, false)
                for (pos in 0L until 8L) {
                    val ids = LunarTarotCopy.underTodaysMoonDirected(ref, lang, personSeed, baseDay, pos).usedVariantIds +
                        LunarTarotCopy.voiceFramingLeadDirected(ref.voice, crisisCard, false, lang, personSeed, baseDay, pos).usedVariantIds +
                        LunarTarotCopy.stateOverlayDirected(ref, lang, personSeed, baseDay, pos).usedVariantIds
                    val calmHits = ids.filter { it in calmOnlyIds }
                    assertTrue("$lang daily card=$crisisCard used CALM_ONLY $calmHits", calmHits.isEmpty())
                }
            }
        }
    }

    @Test
    fun screenEqualsReplayCompactExportBudgetGenderInvarianceAndTimezoneRollback() {
        val rng = Random(20_261_221L)
        val longQuestion = "Q".repeat(120)
        for (i in 0 until 200) {
            val lang = AppLanguage.entries[i % 2]
            val kind = TarotSpreadKind.entries[i % TarotSpreadKind.entries.size]
            val arcana = List(kind.cardCount) { rng.nextInt(22) }
            val turned = List(kind.cardCount) { rng.nextBoolean() }
            val reading = buildReading(
                "rp_$i", kind, arcana, turned,
                wave = TarotLunarWave.entries[rng.nextInt(4)],
                element = TarotElement.entries[rng.nextInt(4)],
                pattern = TarotSpreadPattern.entries[rng.nextInt(TarotSpreadPattern.entries.size)],
                voice = GuidanceVoice.entries[rng.nextInt(3)],
                style = TarotReadingStyle.entries[rng.nextInt(3)],
                state = if (rng.nextBoolean()) CalibrationStateTag.entries[rng.nextInt(7)] else null,
                question = if (i % 5 == 0) longQuestion else "",
                mixedElements = rng.nextBoolean(),
            )
            val seed = rng.nextLong()
            val day = baseDay + rng.nextInt(-30, 30)
            val directed = LunarTarotCopy.spreadSynthesisDirected(reading, lang, seed, day, position = i.toLong())
            val replayed = LunarTarotCopy.spreadSynthesisReplay(reading, lang, reading.voice, directed.usedVariantIds)
            assertEquals("Screen != replay at $i ($lang/$kind)", directed.text, replayed)

            val compact = LunarTarotCopy.compactSpreadExportText(reading, lang, directed.usedVariantIds, longQuestion)
            assertTrue("Compact export exceeded 420 chars (${compact.length}) at $i ($lang/$kind): $compact", compact.length <= 420)
        }

        // Gender invariance across deprecated gender-bearing shims & directed APIs.
        val sampleReading = buildReading("g", TarotSpreadKind.SMALL_CROSS, listOf(1, 4, 2, 19))
        for (lang in AppLanguage.entries) {
            val refU = LunarTarotCopy.spreadSynthesis(sampleReading, ProfileGender.UNSPECIFIED, lang)
            assertEquals(refU, LunarTarotCopy.spreadSynthesis(sampleReading, ProfileGender.FEMALE, lang))
            assertEquals(refU, LunarTarotCopy.spreadSynthesis(sampleReading, ProfileGender.MALE, lang))
            val leadU = LunarTarotCopy.voiceFramingLead(GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, false, lang)
            assertEquals(leadU, LunarTarotCopy.voiceFramingLead(GuidanceVoice.WARM, ProfileGender.FEMALE, false, lang))
            assertEquals(leadU, LunarTarotCopy.voiceFramingLead(GuidanceVoice.WARM, ProfileGender.MALE, false, lang))
        }

        // Time zones UTC-12, UTC+14 and 1-day clock rollback never erase history.
        val nowMillis = 1_773_532_800_000L // 2026-03-15T00:00:00Z
        val dayMinus12 = CopyDay.localEpochDay(nowMillis, TimeZone.getTimeZone("GMT-12:00"))
        val dayPlus14 = CopyDay.localEpochDay(nowMillis, TimeZone.getTimeZone("GMT+14:00"))
        assertTrue("Expected UTC+14 day >= UTC-12 day", dayPlus14 >= dayMinus12 + 1)

        var log = CopyExposureLog.record(emptyList(), "tarot_synth.small_cross", listOf("v1", "v2"), dayPlus14)
        log = CopyExposureLog.prune(log, today = dayPlus14 - 1, windowDays = 30)
        val afterRollback = CopyExposureLog.recentIdsLastN(log, "tarot_synth.small_cross", 10)
        assertEquals(setOf("v1", "v2"), afterRollback)
    }
}
