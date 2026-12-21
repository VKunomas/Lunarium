package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopyMood
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyValence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotSynthesisPoolsTest {
    private val bannedRu = listOf(
        "подсвечивает", "точка опоры", "точку опоры", "для трекинга",
        "приглашает к", "приглашая", "бережно", "бережный", "скрытое трение",
        "фокус внимания", "внутреннее согласие", "женская интуиция", "мужской расчёт",
        "твердый курс", "твёрдый курс", "ресурсное состояние", "поток изобилия",
        "вибрации", "вселенная подсказывает", "чутьё", "чутье", "женск", "мужск",
        "спокойное согласие внутри", "затык", "засор в трубе", "залп по стене",
        "знаменье", "плесовая вода", "косметика", "конфликт противоборствующих",
    )

    private val bannedEn = listOf(
        "feminine intuition", "masculine logic", "inner agreement", "firm course",
        "abundance flow", "vibrations", "universe whispers", "inviting you to",
        "safe space", "hidden friction", "focus of attention", "point of support",
        "for tracking", "gentle reminder", "illuminates",
        "over-index", "line item", "half-open tabs", "stress-test", "slot two",
        "action cut", "small tails", "bottleneck",
    )

    private val bannedPrefixesRu = listOf("Итог:", "Итог не приговор", "Коротко и точно:", "Спокойный взгляд:", "К делу:", "По стихиям")
    private val bannedPrefixesEn = listOf("Bottom line:", "Not a verdict:", "Plainly put:", "Steady note:", "Action cut:", "By element")
    private val ukSpelling = Regex("\\b(armour|armoured|judgement|favour|colour|neighbour|behaviour|honour|centre|grey|labour|candour)\\b", RegexOption.IGNORE_CASE)

    private val crisisSofteners = listOf(
        "всё сложится мягко", "все сложится мягко", "само пройдёт", "само пройдет",
        "мягко пройдёт", "мягко пройдет", "everything will gently work out", "softly pass",
    )

    private val badPunct = listOf("..", ".,", ",.", "?.", "!.", ";;", "::", ". (")

    private fun dynamics(
        dignity: TarotElementalDignity,
        left: TarotElement,
        right: TarotElement,
        trajectory: TarotTrajectoryArc,
        startTurned: Boolean = false,
        endTurned: Boolean = false,
    ) = TarotSpreadDynamics(dignity, left, right, trajectory, startTurned, endTurned)

    private fun allDynamicsSamples(): List<TarotSpreadDynamics> = listOf(
        dynamics(TarotElementalDignity.SAME_ELEMENT, TarotElement.AIR, TarotElement.AIR, TarotTrajectoryArc.STEADY_CONSOLIDATION),
        dynamics(TarotElementalDignity.FRIENDLY_ACTIVE, TarotElement.FIRE, TarotElement.AIR, TarotTrajectoryArc.IMPULSE_TO_FORM),
        dynamics(TarotElementalDignity.FRIENDLY_RECEPTIVE, TarotElement.WATER, TarotElement.EARTH, TarotTrajectoryArc.DEPTH_TO_CLARITY),
        dynamics(TarotElementalDignity.CONTRARY_FIRE_WATER, TarotElement.FIRE, TarotElement.WATER, TarotTrajectoryArc.INTO_TRIAL),
        dynamics(TarotElementalDignity.CONTRARY_AIR_EARTH, TarotElement.AIR, TarotElement.EARTH, TarotTrajectoryArc.PROLONGED_RUPTURE),
        dynamics(TarotElementalDignity.NEUTRAL_FIRE_EARTH, TarotElement.FIRE, TarotElement.EARTH, TarotTrajectoryArc.OPEN_MOMENTUM, startTurned = true),
        dynamics(TarotElementalDignity.NEUTRAL_WATER_AIR, TarotElement.WATER, TarotElement.AIR, TarotTrajectoryArc.CRISIS_TO_RENEWAL, endTurned = true),
    )

    private fun openerOf(text: String): String =
        text.lowercase()
            .replace(Regex("[^\\p{L}\\s]"), " ")
            .trim()
            .split(Regex("\\s+"))
            .take(2)
            .joinToString(" ")

    private fun assertPool(
        name: String,
        list: List<TarotCopyVariant>,
        lang: AppLanguage,
        maxLength: Int = 140,
        requireCrisisSafe: Boolean = true,
    ) {
        assertEquals("$name needs exactly 8 variants, got ${list.size}", 8, list.size)
        assertEquals("$name ids must be unique", list.size, list.map { it.id }.distinct().size)
        assertEquals("$name texts must be distinct", list.size, list.map { it.text }.distinct().size)
        assertTrue("$name needs >= 4 distinct CopySpeechForm values", list.map { it.form }.distinct().size >= 4)

        val anyCount = list.count { it.tags.valence == CopyValence.ANY }
        assertTrue("$name needs >= 3 ANY-valence variants, got $anyCount", anyCount >= 3)

        if (requireCrisisSafe) {
            val fullCrisisMood = CopyMood(hasCrisis = true, crisisInSupport = true)
            val safeCount = list.count { it.tags.allowedIn(fullCrisisMood) }
            assertTrue("$name needs >= 3 crisis+support-safe variants, got $safeCount", safeCount >= 3)
        }

        val openerCounts = list.groupingBy { openerOf(it.text) }.eachCount()
        val worstOpener = openerCounts.maxByOrNull { it.value }
        assertTrue("$name opener overused ($worstOpener)", (worstOpener?.value ?: 0) <= 2)

        val banned = if (lang == AppLanguage.RU) bannedRu else bannedEn
        val prefixes = if (lang == AppLanguage.RU) bannedPrefixesRu else bannedPrefixesEn

        for (item in list) {
            val t = item.text
            assertTrue("$name:${item.id} too short (${t.length}): $t", t.length >= 25)
            assertTrue("$name:${item.id} too long (${t.length} > $maxLength): $t", t.length <= maxLength)
            assertTrue("$name:${item.id} must start uppercase: $t", t.first().isUpperCase())
            assertTrue("$name:${item.id} must end with .!? : $t", t.last() in setOf('.', '!', '?'))
            assertTrue("$name:${item.id} bad punctuation: $t", badPunct.none { t.contains(it) })
            assertTrue("$name:${item.id} forbidden prefix: $t", prefixes.none { t.contains(it, ignoreCase = true) })
            val low = t.lowercase()
            val hit = banned.firstOrNull { low.contains(it) }
            assertTrue("$name:${item.id} banned phrase '$hit' in: $t", hit == null)
            if (lang == AppLanguage.EN) {
                assertTrue("$name:${item.id} UK spelling in: $t", ukSpelling.find(t) == null)
            }
        }
    }

    @Test
    fun allRuPoolsMeetValenceTagLengthPrefixFreeAndAntiRepeatInvariants() {
        val ruA = LunarTarotSynthesisPoolsRuA
        val ruB = LunarTarotSynthesisPoolsRuB
        val seenForms = mutableSetOf<CopySpeechForm>()
        val crisisArcs = setOf(TarotTrajectoryArc.INTO_TRIAL, TarotTrajectoryArc.PROLONGED_RUPTURE, TarotTrajectoryArc.CRISIS_TO_RENEWAL)

        for (d in allDynamicsSamples()) {
            val pools = listOf(
                "ru.digCross.${d.dignity}" to ruA.dignityCross(d),
                "ru.dig3.${d.dignity}" to ruA.dignityThreeCard(d, "Путь А и Путь Б"),
                "ru.mod.${d.trajectory}" to ruA.modifiabilityCross(d),
            )
            pools.forEach { (n, p) -> assertPool(n, p, AppLanguage.RU); p.forEach { seenForms += it.form } }
        }
        for (arc in TarotTrajectoryArc.entries) {
            val tc = ruA.trajectoryCross(arc)
            val t3 = ruA.trajectoryThreeCard(arc)
            assertPool("ru.trajCross.$arc", tc, AppLanguage.RU)
            assertPool("ru.traj3.$arc", t3, AppLanguage.RU)
            (tc + t3).forEach { seenForms += it.form }
            if (arc in crisisArcs) {
                assertTrue("ru crisis softener in $arc", (tc + t3).none { v -> crisisSofteners.any { v.text.lowercase().contains(it) } })
            }
        }
        for (p in TarotSpreadPattern.entries) assertPool("ru.pat.$p", ruB.patternVariants(p), AppLanguage.RU)
        for (s in TarotReadingStyle.entries) {
            assertPool("ru.styleCross.$s", ruB.styleCrossVariants(s), AppLanguage.RU)
            assertPool("ru.styleSpread.$s", ruB.styleSpreadVariants(s), AppLanguage.RU)
        }
        for (voice in GuidanceVoice.entries) {
            assertPool("ru.vcCross.$voice", ruB.voiceClosingCrossVariants(voice), AppLanguage.RU, maxLength = 110)
            assertPool("ru.vcSpread.$voice", ruB.voiceClosingSpreadVariants(voice), AppLanguage.RU, maxLength = 110)
            assertPool("ru.moonAction.$voice", ruB.dailyMoonVoiceActionVariants(voice), AppLanguage.RU)
            for (turned in listOf(false, true)) {
                assertPool("ru.frame.$voice.$turned", ruB.voiceFramingDailyVariants(voice, turned), AppLanguage.RU)
                assertPool("ru.stateLens.$voice.$turned", ruB.stateLensVariants(voice, turned), AppLanguage.RU)
            }
        }
        assertEquals("Expected all 6 CopySpeechForm values used in RU pools", CopySpeechForm.entries.toSet(), seenForms + ruB.patternVariants(TarotSpreadPattern.LUNAR_CONVERGENCE).map { it.form })
    }

    @Test
    fun allEnPoolsMeetValenceTagLengthPrefixFreeAndAntiRepeatInvariants() {
        val enA = LunarTarotSynthesisPoolsEnA
        val enB = LunarTarotSynthesisPoolsEnB
        val seenForms = mutableSetOf<CopySpeechForm>()
        val crisisArcs = setOf(TarotTrajectoryArc.INTO_TRIAL, TarotTrajectoryArc.PROLONGED_RUPTURE, TarotTrajectoryArc.CRISIS_TO_RENEWAL)

        for (d in allDynamicsSamples()) {
            val pools = listOf(
                "en.digCross.${d.dignity}" to enA.dignityCross(d),
                "en.dig3.${d.dignity}" to enA.dignityThreeCard(d, "Path A vs Path B"),
                "en.mod.${d.trajectory}" to enA.modifiabilityCross(d),
            )
            pools.forEach { (n, p) -> assertPool(n, p, AppLanguage.EN); p.forEach { seenForms += it.form } }
        }
        for (arc in TarotTrajectoryArc.entries) {
            val tc = enA.trajectoryCross(arc)
            val t3 = enA.trajectoryThreeCard(arc)
            assertPool("en.trajCross.$arc", tc, AppLanguage.EN)
            assertPool("en.traj3.$arc", t3, AppLanguage.EN)
            (tc + t3).forEach { seenForms += it.form }
            if (arc in crisisArcs) {
                assertTrue("en crisis softener in $arc", (tc + t3).none { v -> crisisSofteners.any { v.text.lowercase().contains(it) } })
            }
        }
        for (p in TarotSpreadPattern.entries) assertPool("en.pat.$p", enB.patternVariants(p), AppLanguage.EN)
        for (s in TarotReadingStyle.entries) {
            assertPool("en.styleCross.$s", enB.styleCrossVariants(s), AppLanguage.EN)
            assertPool("en.styleSpread.$s", enB.styleSpreadVariants(s), AppLanguage.EN)
        }
        for (voice in GuidanceVoice.entries) {
            assertPool("en.vcCross.$voice", enB.voiceClosingCrossVariants(voice), AppLanguage.EN, maxLength = 110)
            assertPool("en.vcSpread.$voice", enB.voiceClosingSpreadVariants(voice), AppLanguage.EN, maxLength = 110)
            assertPool("en.moonAction.$voice", enB.dailyMoonVoiceActionVariants(voice), AppLanguage.EN)
            for (turned in listOf(false, true)) {
                assertPool("en.frame.$voice.$turned", enB.voiceFramingDailyVariants(voice, turned), AppLanguage.EN)
                assertPool("en.stateLens.$voice.$turned", enB.stateLensVariants(voice, turned), AppLanguage.EN)
            }
        }
        assertTrue("Expected at least 5 CopySpeechForm values across EN dynamics+trajectory pools", seenForms.size >= 5)
    }

    @Test
    fun ruAndEnPoolsHaveBranchParityAndModifiabilityCoversAllFourBranches() {
        val crisis = dynamics(TarotElementalDignity.CONTRARY_AIR_EARTH, TarotElement.AIR, TarotElement.EARTH, TarotTrajectoryArc.INTO_TRIAL, endTurned = true)
        val endTurn = dynamics(TarotElementalDignity.SAME_ELEMENT, TarotElement.FIRE, TarotElement.FIRE, TarotTrajectoryArc.OPEN_MOMENTUM, endTurned = true)
        val startTurn = dynamics(TarotElementalDignity.SAME_ELEMENT, TarotElement.FIRE, TarotElement.FIRE, TarotTrajectoryArc.OPEN_MOMENTUM, startTurned = true)
        val steady = dynamics(TarotElementalDignity.SAME_ELEMENT, TarotElement.EARTH, TarotElement.EARTH, TarotTrajectoryArc.STEADY_CONSOLIDATION)

        val ruBranches = listOf(crisis, endTurn, startTurn, steady).map { LunarTarotSynthesisPoolsRuA.modifiabilityCross(it).first().id }
        val enBranches = listOf(crisis, endTurn, startTurn, steady).map { LunarTarotSynthesisPoolsEnA.modifiabilityCross(it).first().id }
        assertEquals(4, ruBranches.distinct().size)
        assertEquals(4, enBranches.distinct().size)

        // Structural parity: identical branch pool counts across all RU/EN synthesis pools.
        for (d in allDynamicsSamples()) {
            assertEquals(LunarTarotSynthesisPoolsRuA.dignityCross(d).size, LunarTarotSynthesisPoolsEnA.dignityCross(d).size)
            assertEquals(LunarTarotSynthesisPoolsRuA.dignityThreeCard(d, "A").size, LunarTarotSynthesisPoolsEnA.dignityThreeCard(d, "A").size)
            assertEquals(LunarTarotSynthesisPoolsRuA.modifiabilityCross(d).size, LunarTarotSynthesisPoolsEnA.modifiabilityCross(d).size)
        }
        for (arc in TarotTrajectoryArc.entries) {
            assertEquals(LunarTarotSynthesisPoolsRuA.trajectoryCross(arc).size, LunarTarotSynthesisPoolsEnA.trajectoryCross(arc).size)
            assertEquals(LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(arc).size, LunarTarotSynthesisPoolsEnA.trajectoryThreeCard(arc).size)
        }
        for (p in TarotSpreadPattern.entries) {
            assertEquals(LunarTarotSynthesisPoolsRuB.patternVariants(p).size, LunarTarotSynthesisPoolsEnB.patternVariants(p).size)
        }
        for (v in GuidanceVoice.entries) {
            assertEquals(LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(v).size, LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(v).size)
            assertEquals(LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(v).size, LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(v).size)
        }
    }

    @Test
    fun crisisValenceDoesNotBlockAllOptionsInAnySinglePool() {
        val crisisNoSupport = CopyMood(hasCrisis = true, crisisInSupport = false)
        val crisisWithSupport = CopyMood(hasCrisis = true, crisisInSupport = true)
        val allPools = buildList {
            allDynamicsSamples().forEach { d ->
                addAll(listOf(
                    LunarTarotSynthesisPoolsRuA.dignityCross(d), LunarTarotSynthesisPoolsEnA.dignityCross(d),
                    LunarTarotSynthesisPoolsRuA.dignityThreeCard(d, "A"), LunarTarotSynthesisPoolsEnA.dignityThreeCard(d, "A"),
                    LunarTarotSynthesisPoolsRuA.modifiabilityCross(d), LunarTarotSynthesisPoolsEnA.modifiabilityCross(d),
                ))
            }
            TarotTrajectoryArc.entries.forEach { a ->
                addAll(listOf(
                    LunarTarotSynthesisPoolsRuA.trajectoryCross(a), LunarTarotSynthesisPoolsEnA.trajectoryCross(a),
                    LunarTarotSynthesisPoolsRuA.trajectoryThreeCard(a), LunarTarotSynthesisPoolsEnA.trajectoryThreeCard(a),
                ))
            }
            TarotSpreadPattern.entries.forEach { p ->
                addAll(listOf(LunarTarotSynthesisPoolsRuB.patternVariants(p), LunarTarotSynthesisPoolsEnB.patternVariants(p)))
            }
            TarotReadingStyle.entries.forEach { s ->
                addAll(listOf(
                    LunarTarotSynthesisPoolsRuB.styleCrossVariants(s), LunarTarotSynthesisPoolsEnB.styleCrossVariants(s),
                    LunarTarotSynthesisPoolsRuB.styleSpreadVariants(s), LunarTarotSynthesisPoolsEnB.styleSpreadVariants(s),
                ))
            }
            GuidanceVoice.entries.forEach { v ->
                addAll(listOf(
                    LunarTarotSynthesisPoolsRuB.voiceClosingCrossVariants(v), LunarTarotSynthesisPoolsEnB.voiceClosingCrossVariants(v),
                    LunarTarotSynthesisPoolsRuB.voiceClosingSpreadVariants(v), LunarTarotSynthesisPoolsEnB.voiceClosingSpreadVariants(v),
                ))
            }
        }
        allPools.forEachIndexed { idx, pool ->
            assertTrue("Pool #$idx empty under crisisNoSupport", pool.any { it.tags.allowedIn(crisisNoSupport) })
            assertTrue("Pool #$idx empty under crisisWithSupport", pool.any { it.tags.allowedIn(crisisWithSupport) })
        }
    }
}
