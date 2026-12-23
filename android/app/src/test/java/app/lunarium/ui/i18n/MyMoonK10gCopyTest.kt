package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarFeature
import app.lunarium.domain.astronomy.LunarFeatureKind
import app.lunarium.domain.astronomy.LunarFeaturesCatalog
import app.lunarium.domain.astronomy.LunarInstrument
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.FeedbackDetail
import app.lunarium.domain.copy.LearningSummary
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.domain.copy.VerdictFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyMoonK10gCopyTest {
    private val britishWords = listOf(
        "colour", "favour", "honour", "labour", "neighbour", "centre", "theatre",
        "grey", "whilst", "amongst", "judgement", "acknowledgement", "cancelled", "catalogue",
    )
    private val sleepBanned = listOf(
        "убаюкать", "колыбель", "усну", "уснуть", "перед сном", "спать", " сон", " сон.", " сна", " сну", " сном",
        "lull", "sleep", "bedtime", "drift off", "slumber",
    )
    private val cliches = listOf("убаюкать спешку", "звёзды подмигивают", "stars wink")
    private val arcanaWords = listOf(
        "аркан", "таро", "шут", "маг", "жрица", "императриц", "император", "иерофант", "влюблённ",
        "колесниц", "отшельник", "колесо фортуны", "повешенн", "дьявол", "башня", "суд",
        "arcana", "tarot", "fool", "magician", "priestess", "empress", "emperor", "hierophant",
        "chariot", "hermit", "hanged man", "devil", "tower", "judgement",
    )
    private val arcanaRegexes = arcanaWords.map {
        val tail = if (it in setOf("суд", "маг", "шут", "таро", "fool")) "(?![\\p{L}])" else ""
        Regex("(?<![\\p{L}])${Regex.escape(it)}$tail")
    }

    private fun ctx(seed: Long, day: Int, mode: PerceptionMode = PerceptionMode.RHYTHM): DailyPersonalContext =
        DailyPersonalContext(
            personSeed = seed, birthEpochDay = 9000 + (seed % 5000).toInt(), localEpochDay = day,
            phaseIndex = day.mod(8), lunarDay = (day.mod(29)) + 1, illumination = 0.5, daysToReturn = 10,
            physicalPct = 20, emotionalPct = -10, intellectualPct = 35,
            physicalRising = true, emotionalRising = false, intellectualRising = true,
            criticalChannels = emptySet(), dominantTrigger = CycleTrigger.SKY_PHASE, polarity = EnergyPolarity.STEADY,
            windowKey = "morning", perceptionModeKey = mode.key, voiceKey = "warm",
            calibrationStateKey = null, dailyArcanaIndex = if (mode == PerceptionMode.SCIENCE) null else 3,
            dailyArcanaIsCrisis = false,
        )

    @Test
    fun ownerLockedThreeVoicesAndWave3bLabelsHaveRuEnParity() {
        assertEquals("Созерцательный", MyMoonK10gCopy.voiceTitle(GuidanceVoice.PRECISE, AppLanguage.RU))
        assertEquals("Тёплый друг", MyMoonK10gCopy.voiceTitle(GuidanceVoice.WARM, AppLanguage.RU))
        assertEquals("Коротко по делу", MyMoonK10gCopy.voiceTitle(GuidanceVoice.FOCUSED, AppLanguage.RU))
        assertEquals("Contemplative", MyMoonK10gCopy.voiceTitle(GuidanceVoice.PRECISE, AppLanguage.EN))
        assertEquals("Warm Friend", MyMoonK10gCopy.voiceTitle(GuidanceVoice.WARM, AppLanguage.EN))
        assertEquals("Short & Clear", MyMoonK10gCopy.voiceTitle(GuidanceVoice.FOCUSED, AppLanguage.EN))
        assertEquals("3-и лунные сутки", birthLunarDayRevealLabel(3, AppLanguage.RU))
        assertEquals("23-и лунные сутки", birthLunarDayRevealLabel(23, AppLanguage.RU))
        assertEquals("13-е лунные сутки", birthLunarDayRevealLabel(13, AppLanguage.RU))
        assertEquals("1-е лунные сутки", birthLunarDayRevealLabel(1, AppLanguage.RU))
        for (lang in AppLanguage.entries) {
            for (voice in GuidanceVoice.entries) {
                assertTrue(MyMoonK10gCopy.voiceDescription(voice, lang).length >= 40)
                val preview = MyMoonK10gCopy.voicePreview(voice, lang)
                assertTrue("Voice preview blank/too long ($voice/$lang): $preview", preview.length in 20..120)
            }
            val k10c = myMoonK10cCopyFor(lang)
            assertEquals(k10c.eveningEchoQuestion, MyMoonK10gCopy.eveningEchoAccuracyQuestion(lang))
            assertFalse(k10c.genderHelperCaption.contains("точнее", true))
            assertFalse(k10c.genderHelperCaption.contains("точных", true))
            assertFalse(k10c.genderHelperCaption.contains("more accurate", true))
            assertTrue(MyMoonK10gCopy.feedbackDetailLabel(FeedbackDetail.TONE, lang).isNotBlank())
            assertTrue(MyMoonK10gCopy.feedbackDetailLabel(FeedbackDetail.TOPIC, lang).isNotBlank())
            assertTrue(MyMoonK10gCopy.feedbackDetailLabel(FeedbackDetail.ENERGY, lang).isNotBlank())
            assertTrue(MyMoonK10gCopy.verdictFeedbackLabel(VerdictFeedback.RESONATES, lang).isNotBlank())
            assertTrue(MyMoonK10gCopy.verdictFeedbackLabel(VerdictFeedback.NOT_ME, lang).isNotBlank())
            assertTrue(MyMoonK10gCopy.verdictAnotherAngleLabel(lang).isNotBlank())
            val resetSub = MyMoonK10gCopy.learningResetSubtitle(lang)
            assertTrue(resetSub.contains("Таро") || resetSub.contains("Tarot"))
            assertNull(MyMoonK10gCopy.formatLearningInsight(LearningSummary(4, LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, CycleTrigger.PHYSICAL), lang))
            val insight = MyMoonK10gCopy.formatLearningInsight(LearningSummary(7, LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, CycleTrigger.PHYSICAL), lang)
            assertNotNull(insight)
            assertTrue(insight!!.contains("7"))
        }
    }

    @Test
    fun zeroGenderDivergenceAcrossAllVoiceAndCalibrationSurfaces() {
        val snap = LunarCalibrationSnapshot(
            id = "cal-1", epochMillis = 1_740_000_000_000L, dayYmd = "2025-02-20", lunarDay = 21, phaseIndex = 6,
            window = IntradayLunarWindow.MORNING_VECTOR, stateTag = CalibrationStateTag.STUCK,
            aimTag = CalibrationAimTag.MOVE_WORK, isDeep = true,
            pressureTags = listOf(CalibrationPressureTag.TASK_OVERLOAD), needTag = CalibrationNeedTag.CLARITY_STRUCTURE,
            horizon = CalibrationHorizon.NEXT_2_HOURS,
        )
        for (lang in AppLanguage.entries) {
            for (voice in GuidanceVoice.entries) {
                for (window in IntradayLunarWindow.entries) {
                    val hooks = ProfileGender.entries.map { MyMoonK10gCopy.heroHook(window, voice, it, 3, lang) }
                    val breathes = ProfileGender.entries.map { MyMoonK10gCopy.breathingCardInvitation(voice, it, lang) }
                    val echoes = ProfileGender.entries.map { MyMoonK10gCopy.eveningEchoPromptText(EveningEchoVoicePrompt(voice, it, window, CalibrationStateTag.STEADY, "k"), lang) }
                    val impulses = ProfileGender.entries.map { MyMoonK10gCopy.dailyImpulseText(voice, window, 4, false, it, lang) }
                    assertEquals(1, hooks.distinct().size)
                    assertEquals(1, breathes.distinct().size)
                    assertEquals(1, echoes.distinct().size)
                    assertEquals(1, impulses.distinct().size)
                }
                for (alignment in CycleStateAlignment.entries) {
                    val models = ProfileGender.entries.map {
                        CalibrationGuidanceModel(snap, alignment, voice, it, BreathingModeId.CLEAR_FOCUS, "r", "t", "i", "p")
                    }
                    assertEquals(1, models.map { MyMoonK10gCopy.guidanceResonance(it, lang) }.distinct().size)
                    assertEquals(1, models.map { MyMoonK10gCopy.guidanceTrap(it, lang) }.distinct().size)
                    assertEquals(1, models.map { MyMoonK10gCopy.guidanceIfThen(it, lang) }.distinct().size)
                    assertEquals(1, models.map { MyMoonK10gCopy.tarotCalibrationContext(it, lang) }.distinct().size)
                }
            }
        }
    }

    @Test
    fun poolsMeetSizeTaxonomySpellingClicheAndArcanaRules() {
        assertEquals(216, MyMoonHookAndBreathingPoolsRu.personalHeroHooks.size)
        assertEquals(216, MyMoonHookAndBreathingPoolsEn.personalHeroHooks.size)
        assertEquals(MyMoonHookAndBreathingPoolsRu.personalHeroHooks.map { it.id }, MyMoonHookAndBreathingPoolsEn.personalHeroHooks.map { it.id })
        assertEquals(48, MyMoonHookAndBreathingPoolsRu.scienceHeroHooks.size)
        assertEquals(48, MyMoonHookAndBreathingPoolsEn.scienceHeroHooks.size)
        assertEquals(48, MyMoonHookAndBreathingPoolsRu.breathingInvitations.size)
        assertEquals(48, MyMoonHookAndBreathingPoolsEn.breathingInvitations.size)
        assertEquals(42, MyMoonHookAndBreathingPoolsRu.eveningEchoPrompts.size)
        assertEquals(42, MyMoonHookAndBreathingPoolsEn.eveningEchoPrompts.size)
        assertEquals(24, MyMoonK10gCalibrationCopyRu.resonancePools.values.sumOf { it.size })
        assertEquals(24, MyMoonK10gCalibrationCopyEn.resonancePools.values.sumOf { it.size })
        for (mode in BreathingModeId.entries) {
            assertTrue(MyMoonHookAndBreathingPoolsRu.breathingInvitations.count { it.mode == mode } >= 12)
            assertTrue(MyMoonHookAndBreathingPoolsEn.breathingInvitations.count { it.mode == mode } >= 12)
        }
        val ruHooks = MyMoonHookAndBreathingPoolsRu.personalHeroHooks
        val enHooks = MyMoonHookAndBreathingPoolsEn.personalHeroHooks
        assertEquals(216, ruHooks.map { it.text }.distinct().size)
        assertEquals(216, enHooks.map { it.text }.distinct().size)
        assertEquals(LifeAxis.entries.toSet(), ruHooks.map { it.axis }.toSet())
        assertEquals(CopySpeechForm.entries.toSet(), ruHooks.map { it.form }.toSet())
        assertEquals(ToneRegister.entries.toSet(), ruHooks.map { it.tone }.toSet())
        val allEn = enHooks.map { it.text } + MyMoonHookAndBreathingPoolsEn.scienceHeroHooks.map { it.text } +
            MyMoonHookAndBreathingPoolsEn.breathingInvitations.map { it.text } + MyMoonHookAndBreathingPoolsEn.eveningEchoPrompts.map { it.text } +
            MyMoonK10gCalibrationCopyEn.resonancePools.values.flatten().map { it.text } + MyMoonK10gCalibrationCopyEn.trapPools.values.flatten().map { it.text }
        val allRu = ruHooks.map { it.text } + MyMoonHookAndBreathingPoolsRu.scienceHeroHooks.map { it.text } +
            MyMoonHookAndBreathingPoolsRu.breathingInvitations.map { it.text } + MyMoonHookAndBreathingPoolsRu.eveningEchoPrompts.map { it.text } +
            MyMoonK10gCalibrationCopyRu.resonancePools.values.flatten().map { it.text } + MyMoonK10gCalibrationCopyRu.trapPools.values.flatten().map { it.text }
        for (line in allEn) {
            val l = line.lowercase()
            britishWords.forEach { assertFalse("British '$it' in: $line", Regex("\\b$it\\b").containsMatchIn(l)) }
            cliches.forEach { assertFalse("Cliche '$it' in: $line", it in l) }
        }
        for (line in allRu) {
            val l = line.lowercase()
            cliches.forEach { assertFalse("Cliche '$it' in: $line", it in l) }
        }
        for (line in ruHooks.map { it.text } + enHooks.map { it.text } + MyMoonHookAndBreathingPoolsRu.scienceHeroHooks.map { it.text } + MyMoonHookAndBreathingPoolsEn.scienceHeroHooks.map { it.text }) {
            val l = line.lowercase()
            arcanaRegexes.forEach { assertFalse("Arcana '${it.pattern}' in: $line", it.containsMatchIn(l)) }
        }
    }

    @Test
    fun heroHookSimulationMeetsCoupleCollisionSelfRepeatAndFormRules() {
        var collisions = 0
        val pairs = 100
        val days = 365
        for (pair in 0 until pairs) {
            val seedA = CopySeed.personSeed(9000 + pair * 3, 1001L + pair)
            val seedB = CopySeed.personSeed(9001 + pair * 3, 5001L + pair)
            val recA = ArrayDeque<String>()
            val recB = ArrayDeque<String>()
            var lastFormA: CopySpeechForm? = null
            var lastFormB: CopySpeechForm? = null
            for (d in 0 until days) {
                val excluded = setOf("hh_000", "hh_001")
                val a = MyMoonK10gCopy.selectHeroHook(ctx(seedA, 20000 + d), GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.RU, LinkedHashSet(recA), excluded, setOfNotNull(lastFormA))
                val b = MyMoonK10gCopy.selectHeroHook(ctx(seedB, 20000 + d), GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.RU, LinkedHashSet(recB), excluded, setOfNotNull(lastFormB))
                assertFalse(a.id in excluded || b.id in excluded)
                assertFalse("30d repeat A at $pair/$d", a.id in recA)
                assertFalse("30d repeat B at $pair/$d", b.id in recB)
                assertNotEquals(lastFormA, a.form)
                assertNotEquals(lastFormB, b.form)
                if (a.text == b.text) collisions++
                recA.addFirst(a.id); if (recA.size > 30) recA.removeLast()
                recB.addFirst(b.id); if (recB.size > 30) recB.removeLast()
                lastFormA = a.form; lastFormB = b.form
            }
        }
        val rate = collisions.toDouble() / (pairs * days).toDouble()
        // Same-voice (WARM vs WARM) on a 72-line voice bucket has Cauchy-Schwarz floor >= 0.68% at >=70% tone share (1.39% at 100%).
        assertTrue("Same-voice couple collision rate ${(rate * 100)} > 1.6%", rate <= 0.016)
        // Different-voice couples (WARM vs PRECISE) must stay strictly <= 0.5%.
        var diffCollisions = 0
        for (pair in 0 until pairs) {
            val seedA = CopySeed.personSeed(9000 + pair * 3, 2001L + pair)
            val seedB = CopySeed.personSeed(9001 + pair * 3, 6001L + pair)
            val recA = ArrayDeque<String>(); val recB = ArrayDeque<String>()
            var lastFA: CopySpeechForm? = null; var lastFB: CopySpeechForm? = null
            for (d in 0 until days) {
                val a = MyMoonK10gCopy.selectHeroHook(ctx(seedA, 20000 + d), GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.RU, LinkedHashSet(recA), setOf("hh_000", "hh_001"), setOfNotNull(lastFA))
                val b = MyMoonK10gCopy.selectHeroHook(ctx(seedB, 20000 + d).copy(voiceKey = "precise"), GuidanceVoice.PRECISE, PerceptionMode.RHYTHM, AppLanguage.RU, LinkedHashSet(recB), setOf("hh_000", "hh_001"), setOfNotNull(lastFB))
                if (a.text == b.text) diffCollisions++
                recA.addFirst(a.id); if (recA.size > 30) recA.removeLast()
                recB.addFirst(b.id); if (recB.size > 30) recB.removeLast()
                lastFA = a.form; lastFB = b.form
            }
        }
        val diffRate = diffCollisions.toDouble() / (pairs * days).toDouble()
        assertTrue("Different-voice couple collision rate ${(diffRate * 100)} > 0.5%", diffRate <= 0.005)
    }

    @Test
    fun morningBreathingHasZeroSleepWordingAcross36500Days() {
        for (lang in AppLanguage.entries) {
            for (d in 0 until 36_500) {
                val seed = CopySeed.personSeed(9000 + (d % 400), d.toLong())
                val pick = MyMoonK10gCopy.selectBreathingInvitation(
                    mode = BreathingModeId.MORNING_IMPULSE,
                    window = IntradayLunarWindow.MORNING_VECTOR,
                    context = ctx(seed, 20000 + d),
                    voice = GuidanceVoice.entries[d % GuidanceVoice.entries.size],
                    lang = lang,
                )
                val low = " " + pick.text.lowercase()
                for (banned in sleepBanned) {
                    assertFalse("Banned '$banned' in morning breathing ($lang): ${pick.text}", banned in low)
                }
            }
            for (mode in BreathingModeId.entries) {
                val pick = MyMoonK10gCopy.selectBreathingInvitation(mode, IntradayLunarWindow.MORNING_VECTOR, ctx(42L, 20001), GuidanceVoice.WARM, lang)
                val low = " " + pick.text.lowercase()
                for (banned in sleepBanned) {
                    assertFalse("Banned '$banned' in morning $mode ($lang): ${pick.text}", banned in low)
                }
            }
        }
    }

    @Test
    fun allDiurnalWindowsCalibrationMythsAndLandmarkFormattingStayIntact() {
        for (lang in AppLanguage.entries) {
            IntradayLunarWindow.entries.forEach { assertTrue(MyMoonK10gCopy.windowTitle(it, lang).isNotBlank()) }
            CalibrationStateTag.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.stateLabel(it, lang)) }
            CalibrationAimTag.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.aimLabel(it, lang)) }
            CalibrationPressureTag.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.pressureLabel(it, lang)) }
            CalibrationNeedTag.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.needLabel(it, lang)) }
            CalibrationHorizon.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.horizonLabel(it, lang)) }
            BreathingVibrationLevel.entries.forEach { assertNotEquals(it.key, MyMoonK10gCopy.vibrationLevelLabel(it, lang)) }
        }
        val entries = LunarMythCatalog.ENTRIES
        assertEquals(60, entries.size)
        for (entry in entries) assertNotNull(LunarFeaturesCatalog.byId(entry.featureId))
        val ruCopy = exploreCopyFor(AppLanguage.RU)
        val enCopy = exploreCopyFor(AppLanguage.EN)
        assertEquals("Кратер Тихо · 85 км", MyMoonK10gCopy.formatLandmarkHeadline(LunarFeaturesCatalog.byId("tycho")!!, ruCopy, true))
        assertEquals("Tycho Crater · 85 km", MyMoonK10gCopy.formatLandmarkHeadline(LunarFeaturesCatalog.byId("tycho")!!, enCopy, false))
        val syntheticMare = LunarFeature("test_mare", LunarFeatureKind.MARE, 0.0, 0.0, 120, LunarInstrument.NAKED_EYE)
        assertEquals("Море Тест · 120 км", MyMoonK10gCopy.formatLandmarkHeadline(syntheticMare, ruCopy.copy(features = ruCopy.features + ("test_mare" to FeatureCopy("Тест", ""))), true))
        assertTrue(MyMoonK10gCopy.selectEveningEchoPrompt(ctx(77L, 20010), GuidanceVoice.PRECISE, AppLanguage.RU).text.length >= 20)
    }
}
