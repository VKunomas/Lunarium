package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopyMood
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyValence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lint assertions for all tagged EN Tarot synthesis pools, question chip pools,
 * and US-spelling / em-dash hygiene in EN Major Arcana copy.
 */
class LunarTarotPoolsLintEnTest {

    private data class Branch(
        val name: String,
        val poolGroup: String,
        val variants: List<TarotCopyVariant>,
        val isCloser: Boolean = false,
    )

    private val bannedSubstrings = listOf(
        "energy", "universe", "journey", "embrace", "unlock", "navigate",
        "over-index", "line item", "tabs", "stress-test", "slot two",
        "small tails", "bottleneck", "snag", "quit ",
    )

    private val bannedPrefixes = listOf(
        "bottom line:", "not a verdict:", "plainly put:",
        "steady note:", "action cut:", "by element",
    )

    private val ukSpellingRegex = Regex(
        """\b(armour|armoured|judgement|favour|colour|neighbour|behaviour|honour|centre|grey|candour|labour)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val contractionRegex = Regex(
        """\b(don't|doesn't|didn't|won't|wouldn't|can't|couldn't|shouldn't|isn't|aren't|wasn't|weren't|haven't|hasn't|hadn't|it's|that's|what's|who's|there's|here's|where's|i'm|i've|i'll|i'd|you're|you've|you'll|you'd|we're|we've|we'll|they're|they've|they'll|let's)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val antiAdviceForbiddenLead = Regex(
        """^\s*(do not|stop|never)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val wordRegex = Regex("[A-Za-z]+")

    private val stopWords = setOf(
        "what", "which", "where", "when", "that", "this", "these", "those",
        "with", "from", "into", "over", "under", "than", "then", "does",
        "will", "have", "been", "your", "their", "them", "they", "here",
        "there", "only", "just", "even", "still", "also", "both", "each",
        "some", "more", "most", "much", "many", "before", "after", "about",
        "without", "within", "should", "could", "would", "today", "right",
        "keep", "make", "take", "give", "hold", "stay", "come", "real",
    )

    private fun sampleDynamics(
        dignity: TarotElementalDignity = TarotElementalDignity.SAME_ELEMENT,
        trajectory: TarotTrajectoryArc = TarotTrajectoryArc.OPEN_MOMENTUM,
        startTurned: Boolean = false,
        endTurned: Boolean = false,
    ): TarotSpreadDynamics {
        val (l, r) = when (dignity) {
            TarotElementalDignity.SAME_ELEMENT -> TarotElement.EARTH to TarotElement.EARTH
            TarotElementalDignity.FRIENDLY_ACTIVE -> TarotElement.FIRE to TarotElement.AIR
            TarotElementalDignity.FRIENDLY_RECEPTIVE -> TarotElement.WATER to TarotElement.EARTH
            TarotElementalDignity.CONTRARY_FIRE_WATER -> TarotElement.FIRE to TarotElement.WATER
            TarotElementalDignity.CONTRARY_AIR_EARTH -> TarotElement.AIR to TarotElement.EARTH
            TarotElementalDignity.NEUTRAL_FIRE_EARTH -> TarotElement.FIRE to TarotElement.EARTH
            TarotElementalDignity.NEUTRAL_WATER_AIR -> TarotElement.WATER to TarotElement.AIR
        }
        return TarotSpreadDynamics(
            dignity = dignity,
            leftElement = l,
            rightElement = r,
            trajectory = trajectory,
            startTurned = startTurned,
            endTurned = endTurned,
        )
    }

    private fun allBranches(): List<Branch> = buildList {
        TarotElementalDignity.entries.forEach { d ->
            add(Branch("dignityCross.$d", "EnA", LunarTarotSynthesisPoolsEnA.dignityCross(sampleDynamics(dignity = d))))
            add(
                Branch(
                    "dignityThreeCard.$d",
                    "EnA",
                    LunarTarotSynthesisPoolsEnA.dignityThreeCard(
                        sampleDynamics(dignity = d),
                        "By element (your side vs the other side)",
                    ),
                ),
            )
        }
        TarotTrajectoryArc.entries.forEach { arc ->
            add(Branch("trajectoryCross.$arc", "EnA", LunarTarotSynthesisPoolsEnA.trajectoryCross(arc)))
            add(Branch("trajectoryThreeCard.$arc", "EnC", LunarTarotSynthesisPoolsEnC.trajectoryThreeCard(arc)))
        }
        add(Branch("modifiability.crisis", "EnC", LunarTarotSynthesisPoolsEnC.modifiabilityCross(sampleDynamics(trajectory = TarotTrajectoryArc.INTO_TRIAL))))
        add(Branch("modifiability.endTurned", "EnC", LunarTarotSynthesisPoolsEnC.modifiabilityCross(sampleDynamics(endTurned = true))))
        add(Branch("modifiability.startTurned", "EnC", LunarTarotSynthesisPoolsEnC.modifiabilityCross(sampleDynamics(startTurned = true))))
        add(Branch("modifiability.steady", "EnC", LunarTarotSynthesisPoolsEnC.modifiabilityCross(sampleDynamics())))
        TarotSpreadPattern.entries.forEach { p ->
            add(Branch("pattern.$p", "EnB", LunarTarotSynthesisPoolsEnB.patternVariants(p)))
        }
        TarotReadingStyle.entries.forEach { s ->
            add(Branch("styleCross.$s", "EnB", LunarTarotSynthesisPoolsEnB.styleCrossVariants(s)))
            add(Branch("styleSpread.$s", "EnB", LunarTarotSynthesisPoolsEnB.styleSpreadVariants(s)))
        }
        GuidanceVoice.entries.forEach { voice ->
            add(Branch("voiceClosingCross.$voice", "EnB", LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(voice), isCloser = true))
            add(Branch("voiceClosingSpread.$voice", "EnB", LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(voice), isCloser = true))
            add(Branch("dailyMoonVoice.$voice", "EnC", LunarTarotSynthesisPoolsEnC.dailyMoonVoiceActionVariants(voice)))
            listOf(false, true).forEach { turned ->
                add(Branch("voiceFramingDaily.$voice.$turned", "EnC", LunarTarotSynthesisPoolsEnC.voiceFramingDailyVariants(voice, turned)))
                add(Branch("stateLens.$voice.$turned", "EnC", LunarTarotSynthesisPoolsEnC.stateLensVariants(voice, turned)))
            }
        }
    }

    private fun allChipBuckets(): List<Pair<String, List<TarotQuestionChipItem>>> = buildList {
        CalibrationStateTag.entries.forEach { add("cal.${it.name}" to LunarTarotQuestionChipPoolsEn.calibration.getValue(it)) }
        listOf("phys", "emo", "intel").forEach { add("bioLo.$it" to LunarTarotQuestionChipPoolsEn.bioLow.getValue(it)) }
        listOf("phys", "emo", "intel").forEach { add("bioHi.$it" to LunarTarotQuestionChipPoolsEn.bioHigh.getValue(it)) }
        TarotLunarWave.entries.forEach { add("wave.${it.name}" to LunarTarotQuestionChipPoolsEn.lunarWave.getValue(it)) }
        TarotSpreadKind.entries.forEach { add("spr.${it.name}" to LunarTarotQuestionChipPoolsEn.spread.getValue(it)) }
    }

    private fun ruChipBuckets(): Map<String, List<TarotQuestionChipItem>> = buildMap {
        CalibrationStateTag.entries.forEach { put("cal.${it.name}", LunarTarotQuestionChipPoolsRu.calibration.getValue(it)) }
        listOf("phys", "emo", "intel").forEach { put("bioLo.$it", LunarTarotQuestionChipPoolsRu.bioLow.getValue(it)) }
        listOf("phys", "emo", "intel").forEach { put("bioHi.$it", LunarTarotQuestionChipPoolsRu.bioHigh.getValue(it)) }
        TarotLunarWave.entries.forEach { put("wave.${it.name}", LunarTarotQuestionChipPoolsRu.lunarWave.getValue(it)) }
        TarotSpreadKind.entries.forEach { put("spr.${it.name}", LunarTarotQuestionChipPoolsRu.spread.getValue(it)) }
    }

    @Test
    fun synthesisPoolsMeetSizeTagsUniquenessAndStyleRules() {
        val branches = allBranches()
        val seenIds = mutableSetOf<String>()
        val usedForms = mutableSetOf<CopySpeechForm>()
        val antiTotals = mutableMapOf<String, Int>()
        val antiForbidden = mutableMapOf<String, Int>()

        for (branch in branches) {
            assertTrue("${branch.name} must have >= 8 variants, got ${branch.variants.size}", branch.variants.size >= 8)
            val anyCount = branch.variants.count { it.tags.valence == CopyValence.ANY }
            assertTrue("${branch.name} must have >= 3 ANY variants, got $anyCount", anyCount >= 3)

            val crisisSafe = branch.variants.filter { it.tags.allowedIn(CopyMood(hasCrisis = true, crisisInSupport = true)) }
            assertTrue("${branch.name} needs >= 3 variants safe in full crisis, got ${crisisSafe.size}", crisisSafe.size >= 3)

            val openerCounts = mutableMapOf<String, Int>()
            for (v in branch.variants) {
                assertTrue("Duplicate synthesis ID '${v.id}' in ${branch.name}", seenIds.add(v.id))
                usedForms += v.form
                val maxLen = if (branch.isCloser) 110 else 140
                assertTrue("${branch.name}/${v.id} exceeds $maxLen chars (${v.text.length}): '${v.text}'", v.text.length <= maxLen)

                val lower = v.text.lowercase()
                bannedSubstrings.forEach { bad ->
                    assertFalse("${branch.name}/${v.id} contains banned '$bad': '${v.text}'", lower.contains(bad))
                }
                bannedPrefixes.forEach { prefix ->
                    assertFalse("${branch.name}/${v.id} contains banned prefix '$prefix': '${v.text}'", lower.contains(prefix))
                }
                assertFalse("${branch.name}/${v.id} contains UK spelling: '${v.text}'", ukSpellingRegex.containsMatchIn(v.text))

                val firstWord = wordRegex.find(lower)?.value.orEmpty()
                assertTrue("${branch.name}/${v.id} missing first word", firstWord.isNotEmpty())
                openerCounts[firstWord] = (openerCounts[firstWord] ?: 0) + 1

                if (v.form == CopySpeechForm.ANTI_ADVICE) {
                    antiTotals[branch.poolGroup] = (antiTotals[branch.poolGroup] ?: 0) + 1
                    if (antiAdviceForbiddenLead.containsMatchIn(v.text)) {
                        antiForbidden[branch.poolGroup] = (antiForbidden[branch.poolGroup] ?: 0) + 1
                    }
                }
            }
            val worstOpener = openerCounts.maxByOrNull { it.value }
            assertTrue(
                "${branch.name} repeats opener '${worstOpener?.key}' ${worstOpener?.value} times (max 2)",
                (worstOpener?.value ?: 0) <= 2,
            )
        }

        assertEquals("All 6 CopySpeechForm values must be used", CopySpeechForm.entries.toSet(), usedForms)
        for ((pool, total) in antiTotals) {
            val bad = antiForbidden[pool] ?: 0
            assertTrue(
                "Pool $pool ANTI_ADVICE starting with Do not/Stop/Never is $bad/$total (> 40%)",
                bad * 10 <= total * 4,
            )
        }
    }

    @Test
    fun chipPoolsMeetSizeLengthOpenerAndDedupRules() {
        val enBuckets = allChipBuckets()
        val seenKeys = mutableSetOf<String>()

        for ((bucketName, items) in enBuckets) {
            assertTrue("$bucketName must have >= 15 chips, got ${items.size}", items.size >= 15)

            val openerCounts = mutableMapOf<String, Int>()
            val contentSets = mutableListOf<Pair<TarotQuestionChipItem, Set<String>>>()
            for (chip in items) {
                assertTrue("Duplicate chip key '${chip.key}'", seenKeys.add(chip.key))
                assertTrue("${chip.key} exceeds 44 chars (${chip.text.length}): '${chip.text}'", chip.text.length <= 44)
                val lower = chip.text.lowercase()
                bannedSubstrings.forEach { bad ->
                    assertFalse("${chip.key} contains banned '$bad': '${chip.text}'", lower.contains(bad))
                }
                assertFalse("${chip.key} contains UK spelling: '${chip.text}'", ukSpellingRegex.containsMatchIn(chip.text))
                assertFalse("${chip.key} contains contraction: '${chip.text}'", contractionRegex.containsMatchIn(chip.text))
                assertFalse("${chip.key} contains wishful presupposition: '${chip.text}'", lower.contains("wishful") || lower.contains("illusion") || lower.contains("self-deception"))

                val firstWord = wordRegex.find(lower)?.value.orEmpty()
                openerCounts[firstWord] = (openerCounts[firstWord] ?: 0) + 1
                val words = wordRegex.findAll(lower)
                    .map { it.value }
                    .filter { it.length >= 4 && it !in stopWords }
                    .toSet()
                contentSets += chip to words
            }
            val maxAllowedOpener = (items.size * 0.25).toInt()
            val worst = openerCounts.maxByOrNull { it.value }
            assertTrue(
                "$bucketName opener '${worst?.key}' used ${worst?.value}/${items.size} (max $maxAllowedOpener)",
                (worst?.value ?: 0) <= maxAllowedOpener,
            )
            for (i in contentSets.indices) {
                for (j in i + 1 until contentSets.size) {
                    val shared = contentSets[i].second.intersect(contentSets[j].second)
                    assertTrue(
                        "$bucketName near-duplicate ${contentSets[i].first.key} & ${contentSets[j].first.key} share $shared",
                        shared.size < 3,
                    )
                }
            }
        }
    }

    @Test
    fun chipPoolIdsMatchRuChipPoolIds() {
        val enBuckets = allChipBuckets()
        val ruBuckets = ruChipBuckets()
        for ((bucketName, items) in enBuckets) {
            val ruKeys = ruBuckets.getValue(bucketName).map { it.key }.toSet()
            val enKeys = items.map { it.key }.toSet()
            assertEquals("Chip ID mismatch between EN and RU in $bucketName", ruKeys, enKeys)
        }
    }

    @Test
    fun arcanaCopyEnUsesUsSpellingAndSpacedEmDashes() {
        for (i in 0 until 22) {
            val p = if (i <= 10) LunarTarotArcanaCopyEnA.profile(i) else LunarTarotArcanaCopyEnB.profile(i)
            val fields = listOf(
                p.title, p.archetypeKeywords, p.directResource, p.shadowTrap,
                p.reflectionQuestion, p.relationships, p.workAndDecisions,
                p.innerGuidance, p.classicalSymbolism, p.turnedAspectHint,
            )
            for (field in fields) {
                assertFalse("Arcana $i has UK spelling in '$field'", ukSpellingRegex.containsMatchIn(field))
                if ('—' in field) {
                    assertFalse(
                        "Arcana $i has unspaced em dash in '$field'",
                        Regex("""\S—|—\S""").containsMatchIn(field),
                    )
                }
            }
        }
    }
}
