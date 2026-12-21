package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyValence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LunarTarotPoolsLintRuTest {
    private val wordRegex = Regex("[\\p{L}]+")

    private val bannedSubstrings = listOf(
        "энерги",
        "вселенн",
        "трансформац",
        "затык",
        "засор",
        "залп",
        "знаменье",
        "плесов",
        "косметик",
        "противоборствующ",
        "чутьё",
        "интуиц",
        "перегнёте палку",
    )

    private val bannedPrefixes = listOf(
        "итог:",
        "итог не приговор",
        "коротко и точно:",
        "спокойный взгляд:",
        "к делу:",
        "по стихиям",
    )

    private val bannedGenderedWords = setOf(
        "должен", "должна", "устал", "устала", "готов", "готова",
        "согласен", "согласна", "строг", "строга", "уверен", "уверена",
    )

    private val genderedPastRegex = Regex("\\b(?:я|вы)\\s+(?:\\p{L}+\\s+)?\\p{L}+(?:л|ла)\\b")

    private val bannedChipPresuppositions = listOf("иллюзи", "самообман")

    private val ruStopWords = setOf(
        "как", "что", "где", "кто", "чем", "или", "для", "без", "при", "про", "над", "под",
        "это", "этот", "эта", "эти", "того", "том", "там", "тут", "уже", "ещё", "если",
        "пока", "меня", "мне", "мой", "моя", "моё", "мои", "свой", "своя", "своё", "свои",
        "себя", "себе", "нас", "нам", "ваш", "ваша", "не", "ни", "на", "по", "из", "от",
        "до", "за", "со", "во", "ко", "об", "же", "ли", "бы", "то",
    )

    private data class Branch(val name: String, val poolGroup: String, val variants: List<TarotCopyVariant>, val maxLen: Int = 140)

    private fun sampleDynamics(dignity: TarotElementalDignity, arc: TarotTrajectoryArc, startTurned: Boolean, endTurned: Boolean) =
        TarotSpreadDynamics(
            dignity = dignity,
            leftElement = TarotElement.FIRE,
            rightElement = TarotElement.WATER,
            trajectory = arc,
            startTurned = startTurned,
            endTurned = endTurned,
        )

    private fun allSynthesisBranches(): List<Branch> = buildList {
        for (d in TarotElementalDignity.entries) {
            add(Branch("dignityCross/$d", "RuA.dignityCross", LunarTarotSynthesisPoolsRuA.dignityCross(sampleDynamics(d, TarotTrajectoryArc.OPEN_MOMENTUM, false, false))))
            for (axis in listOf("По стихиям (Путь А и Путь Б)", "По стихиям (ваша сторона и другая сторона)", "По стихиям (ось расклада)")) {
                add(Branch("dignityThreeCard/$d/$axis", "RuA.dignityThreeCard", LunarTarotSynthesisPoolsRuA.dignityThreeCard(sampleDynamics(d, TarotTrajectoryArc.OPEN_MOMENTUM, false, false), axis)))
            }
        }
        for (arc in TarotTrajectoryArc.entries) {
            add(Branch("trajectoryCross/$arc", "RuC.trajectoryCross", LunarTarotSynthesisPoolsRuA.trajectoryCross(arc)))
            add(Branch("trajectoryThreeCard/$arc", "RuC.trajectoryThreeCard", LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(arc)))
        }
        val modCases = listOf(
            "crisis" to sampleDynamics(TarotElementalDignity.SAME_ELEMENT, TarotTrajectoryArc.INTO_TRIAL, false, false),
            "endTurned" to sampleDynamics(TarotElementalDignity.SAME_ELEMENT, TarotTrajectoryArc.OPEN_MOMENTUM, false, true),
            "startTurned" to sampleDynamics(TarotElementalDignity.SAME_ELEMENT, TarotTrajectoryArc.OPEN_MOMENTUM, true, false),
            "direct" to sampleDynamics(TarotElementalDignity.SAME_ELEMENT, TarotTrajectoryArc.OPEN_MOMENTUM, false, false),
        )
        for ((name, dyn) in modCases) {
            add(Branch("modifiabilityCross/$name", "RuA.modifiabilityCross", LunarTarotSynthesisPoolsRuA.modifiabilityCross(dyn)))
        }
        for (p in TarotSpreadPattern.entries) {
            add(Branch("pattern/$p", "RuB.pattern", LunarTarotSynthesisPoolsRuB.patternVariants(p)))
        }
        for (s in TarotReadingStyle.entries) {
            add(Branch("styleCross/$s", "RuB.styleCross", LunarTarotSynthesisPoolsRuB.styleCrossVariants(s)))
            add(Branch("styleSpread/$s", "RuB.styleSpread", LunarTarotSynthesisPoolsRuB.styleSpreadVariants(s)))
        }
        for (v in GuidanceVoice.entries) {
            add(Branch("voiceClosingCross/$v", "RuB.voiceClosingCross", LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(v), maxLen = 110))
            add(Branch("voiceClosingSpread/$v", "RuB.voiceClosingSpread", LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(v), maxLen = 110))
            add(Branch("dailyMoonVoice/$v", "RuB.dailyMoonVoice", LunarTarotSynthesisPoolsRuB.dailyMoonVoiceActionVariants(v)))
            for (t in listOf(false, true)) {
                add(Branch("voiceFramingDaily/$v/$t", "RuB.voiceFramingDaily", LunarTarotSynthesisPoolsRuB.voiceFramingDailyVariants(v, t)))
                add(Branch("stateLens/$v/$t", "RuB.stateLens", LunarTarotSynthesisPoolsRuB.stateLensVariants(v, t)))
            }
        }
    }

    private fun firstWord(text: String): String =
        wordRegex.find(text.lowercase())?.value.orEmpty()

    private fun contentWords(text: String): Set<String> =
        wordRegex.findAll(text.lowercase())
            .map { it.value }
            .filter { it.length >= 4 && it !in ruStopWords }
            .toSet()

    @Test
    fun synthesisPoolsMeetSizeTagsUniquenessLengthAndStyleRules() {
        val branches = allSynthesisBranches()
        val seenIdsByCanonicalBranch = mutableMapOf<String, String>()
        val poolAntiCounts = mutableMapOf<String, Pair<Int, Int>>()

        for (branch in branches) {
            val isAxisDup = branch.name.startsWith("dignityThreeCard/") && !branch.name.endsWith("ось расклада)")
            assertTrue("Branch ${branch.name} has < 8 items (${branch.variants.size})", branch.variants.size >= 8)

            val anyCount = branch.variants.count { it.tags.valence == CopyValence.ANY }
            assertTrue("Branch ${branch.name} has < 3 ANY items ($anyCount)", anyCount >= 3)

            val openerCounts = mutableMapOf<String, Int>()
            for (variant in branch.variants) {
                if (!isAxisDup) {
                    val prev = seenIdsByCanonicalBranch.put(variant.id, branch.name)
                    assertTrue("Duplicate variant id '${variant.id}' in ${branch.name} and $prev", prev == null)
                }
                assertTrue(
                    "Line too long (${variant.text.length} > ${branch.maxLen}) in ${branch.name}/${variant.id}: ${variant.text}",
                    variant.text.length <= branch.maxLen,
                )
                val lower = variant.text.lowercase()
                for (banned in bannedSubstrings) {
                    assertFalse("Banned word '$banned' in ${branch.name}/${variant.id}: ${variant.text}", lower.contains(banned))
                }
                for (prefix in bannedPrefixes) {
                    assertFalse("Banned prefix '$prefix' in ${branch.name}/${variant.id}: ${variant.text}", lower.startsWith(prefix))
                }
                val words = wordRegex.findAll(lower).map { it.value }.toList()
                for (w in words) {
                    assertFalse("Gendered word '$w' in ${branch.name}/${variant.id}: ${variant.text}", w in bannedGenderedWords)
                }
                assertFalse("Gendered past-tense in ${branch.name}/${variant.id}: ${variant.text}", genderedPastRegex.containsMatchIn(lower))
                val opener = firstWord(variant.text)
                openerCounts[opener] = (openerCounts[opener] ?: 0) + 1

                if (!isAxisDup && variant.tags.form == CopySpeechForm.ANTI_ADVICE) {
                    val (neCount, total) = poolAntiCounts[branch.poolGroup] ?: (0 to 0)
                    val startsWithNe = if (opener == "не") 1 else 0
                    poolAntiCounts[branch.poolGroup] = (neCount + startsWithNe) to (total + 1)
                }
            }
            for ((opener, count) in openerCounts) {
                assertTrue(
                    "Opener '$opener' repeated $count/${branch.variants.size} (> 2/8) in ${branch.name}",
                    count <= 2,
                )
            }
        }

        for ((poolGroup, counts) in poolAntiCounts) {
            val (neCount, total) = counts
            assertTrue(
                "ANTI_ADVICE starting with 'Не' too high in $poolGroup: $neCount/$total (> 40%)",
                neCount * 10 <= total * 4,
            )
        }
    }

    @Test
    fun questionChipPoolsMeetSizeLengthOpenerAndQualityRules() {
        val buckets: List<Pair<String, List<TarotQuestionChipItem>>> = buildList {
            LunarTarotQuestionChipPoolsRu.calibration.forEach { (k, v) -> add("cal_${k.key}" to v) }
            LunarTarotQuestionChipPoolsRu.bioLow.forEach { (k, v) -> add("bio_lo_$k" to v) }
            LunarTarotQuestionChipPoolsRu.bioHigh.forEach { (k, v) -> add("bio_hi_$k" to v) }
            LunarTarotQuestionChipPoolsRu.lunarWave.forEach { (k, v) -> add("wave_${k.key}" to v) }
            LunarTarotQuestionChipPoolsRu.spread.forEach { (k, v) -> add("spr_${k.key}" to v) }
        }
        assertEquals("Expected 23 chip buckets", 23, buckets.size)

        val allKeys = mutableSetOf<String>()
        for ((bucketName, items) in buckets) {
            assertTrue("Bucket $bucketName has < 15 items (${items.size})", items.size >= 15)
            val openerCounts = mutableMapOf<String, Int>()
            val bucketContent = items.map { contentWords(it.text) }

            for (i in items.indices) {
                val item = items[i]
                assertTrue("Duplicate chip key '${item.key}'", allKeys.add(item.key))
                assertTrue(
                    "Chip too long (${item.text.length} > 44) in $bucketName/${item.key}: ${item.text}",
                    item.text.length <= 44,
                )
                val lower = item.text.lowercase()
                for (banned in bannedSubstrings) {
                    assertFalse("Banned word '$banned' in chip ${item.key}: ${item.text}", lower.contains(banned))
                }
                for (presup in bannedChipPresuppositions) {
                    assertFalse("Presupposition '$presup' in chip ${item.key}: ${item.text}", lower.contains(presup))
                }
                val words = wordRegex.findAll(lower).map { it.value }.toList()
                for (w in words) {
                    assertFalse("Gendered word '$w' in chip ${item.key}: ${item.text}", w in bannedGenderedWords)
                }
                assertFalse("Gendered past-tense in chip ${item.key}: ${item.text}", genderedPastRegex.containsMatchIn(lower))
                val opener = firstWord(item.text)
                openerCounts[opener] = (openerCounts[opener] ?: 0) + 1

                for (j in i + 1 until items.size) {
                    val shared = bucketContent[i].intersect(bucketContent[j])
                    assertTrue(
                        "Near-duplicate chips in $bucketName (${item.key} vs ${items[j].key}): share $shared",
                        shared.size < 3,
                    )
                }
            }
            for ((opener, count) in openerCounts) {
                assertTrue(
                    "Chip opener '$opener' share too high in $bucketName: $count/${items.size} (> 25%)",
                    count * 4 <= items.size,
                )
            }
        }

        val fork = LunarTarotQuestionChipPoolsRu.spread.getValue(app.lunarium.domain.astronomy.TarotSpreadKind.FORK_IN_PATH)
        assertEquals("spr_fork_0", fork[0].key)
        assertTrue("spr_fork_0 should ask about cost of both paths: ${fork[0].text}", fork[0].text.contains("цен") && fork[0].text.contains("двух"))
        assertEquals("spr_fork_2", fork[2].key)
        assertTrue("spr_fork_2 should ask gain/loss of option A: ${fork[2].text}", fork[2].text.contains("получу") && fork[2].text.contains("А"))
    }

    @Test
    fun arcanaRuHasNoBannedChutyoAndAllPoolFilesStayWithin400Lines() {
        val base = File("src/main/java/app/lunarium/ui/i18n")
        val poolFiles = listOf(
            "LunarTarotSynthesisPoolsRuA.kt",
            "LunarTarotSynthesisPoolsRuB.kt",
            "LunarTarotSynthesisPoolsRuC.kt",
            "LunarTarotQuestionChipPoolsRu.kt",
        )
        for (name in poolFiles) {
            val file = File(base, name)
            assertTrue("Missing $name", file.exists())
            val lines = file.readLines().size
            assertTrue("$name exceeds 400 lines ($lines)", lines <= 400)
        }
        for (name in listOf("LunarTarotArcanaCopyRuA.kt", "LunarTarotArcanaCopyRuB.kt")) {
            val text = File(base, name).readText().lowercase()
            assertFalse("$name still contains 'чутьё'", text.contains("чутьё"))
        }
    }
}
