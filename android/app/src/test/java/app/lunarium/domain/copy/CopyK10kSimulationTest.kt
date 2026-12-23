package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalTarotMath
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.MyMoonDailyWhisper
import app.lunarium.ui.i18n.MyMoonDailyWhisperPools
import app.lunarium.ui.i18n.MyMoonHookAndBreathingPoolsEn
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import app.lunarium.ui.i18n.MyMoonK10gCalibrationCopyEn
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.MyMoonThemesPools
import app.lunarium.ui.i18n.MyMoonVerdictPoolsEn
import app.lunarium.ui.i18n.PushAstronomyFacts
import app.lunarium.ui.i18n.PushCopyEngine
import app.lunarium.ui.i18n.PushEventKind
import app.lunarium.ui.i18n.arcanaBridgeLines
import app.lunarium.ui.i18n.myMoonK10CopyFor
import app.lunarium.ui.i18n.selectBridge
import app.lunarium.ui.i18n.selectTheme
import app.lunarium.widget.PersonalBioChannel
import app.lunarium.widget.WidgetCopyState
import app.lunarium.widget.WidgetPersonalCopy
import app.lunarium.widget.WidgetPersonalCopyPools
import app.lunarium.widget.WidgetPersonalSignal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyK10kSimulationTest {
    private class WindowTracker(private val windowDays: Int = 30) {
        private val hist = ArrayDeque<Pair<Int, String>>()
        var lastForm: CopySpeechForm? = null
        var repeats30 = 0
        var formRepeats = 0
        fun recentIds(day: Int): Set<String> {
            while (hist.isNotEmpty() && day - hist.first().first >= windowDays) hist.removeFirst()
            return hist.mapTo(HashSet()) { it.second }
        }
        fun avoidForms(): Set<CopySpeechForm> = lastForm?.let { setOf(it) } ?: emptySet()
        fun record(day: Int, id: String, form: CopySpeechForm, check30: Boolean = true, checkForm: Boolean = true) {
            if (check30 && id in recentIds(day)) repeats30++
            if (checkForm && lastForm == form) formRepeats++
            hist.addLast(day to id); lastForm = form
        }
    }

    private fun ctx(seed: Long, birthDay: Int, day: Int, mode: PerceptionMode, phase: Int, arcana: Int?) =
        DailyPersonalContext(
            personSeed = seed, birthEpochDay = birthDay, localEpochDay = day, phaseIndex = phase,
            lunarDay = (phase * 3 + 2).coerceIn(1, 29), illumination = phase / 7.0, daysToReturn = 14,
            physicalPct = ((day + birthDay) % 160) - 80, emotionalPct = ((day * 3 + birthDay) % 160) - 80,
            intellectualPct = ((day * 5 + birthDay) % 160) - 80, physicalRising = day % 2 == 0,
            emotionalRising = day % 3 == 0, intellectualRising = day % 5 == 0, criticalChannels = emptySet(),
            dominantTrigger = CycleTrigger.entries[phase % 3], polarity = EnergyPolarity.STEADY,
            windowKey = IntradayLunarWindow.MORNING_VECTOR.key, perceptionModeKey = mode.key,
            voiceKey = GuidanceVoice.PRECISE.key, calibrationStateKey = null,
            dailyArcanaIndex = if (mode == PerceptionMode.SCIENCE) null else arcana,
            dailyArcanaIsCrisis = mode != PerceptionMode.SCIENCE && arcana in setOf(13, 15, 16),
        )

    private fun widgetSignal(seed: Long, birthDay: Int, day: Int, phase: Int, isMystic: Boolean, arcana: Int) =
        WidgetPersonalSignal(
            isPeak = false, isRising = day % 2 == 0, alignmentPct = 40 + ((day + birthDay) % 40),
            channel = PersonalBioChannel.entries[(day + birthDay) % 3], birthDateKey = birthDay,
            localEpochDay = day.toLong(), isMystic = isMystic, daysToLunarReturn = 14,
            criticalChannel = null, dailyArcana = if (isMystic) "Arcana $arcana" else null,
            todayPhaseIndex = phase, personSeed = seed, dailyArcanaIsCrisis = isMystic && arcana in setOf(13, 15, 16),
        )

    private fun astro(phase: Int, day: Int) = PushAstronomyFacts(
        phaseIndex = phase, lunarDay = (day % 29) + 1, illumPercent = if (phase == 0) 0 else ((phase * 14) % 100),
        ageDays = phase * 3.6, distanceKm = 363_000 + (day % 40_000), angularDiameterArcmin = 31.2,
    )

    private fun norm(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
    private val britishRegex = Regex("""(?i)\b(favour|judgement|neighbour|colour|centre)\b""")
    private val arcanaLeakRegex = Regex("""(?iu)(?<![\p{L}])(аркан\p{L}*|таро|arcana|tarot)(?![\p{L}])""")
    private val fullMoonLeakRegex = Regex("""(?iu)(полнолуни\p{L}*|ярк\p{L}* пик|полный диск|full moon|bright peak|peak light)""")
    private val morningSleepLeakRegex = Regex("""(?iu)(перед сном|уснут\p{L}*|заснут\p{L}*|ко сну|глубокого сна|fall asleep|deep sleep|before bed|bedtime)""")

    @Test
    fun unifiedSimulation_100PairsBy365Days_ruAndEn_allCrossSurfaceBudgets() {
        val pairs = 100; val days = 365; val baseDay = 20_442; val totalPairDays = pairs * days
        val summary = StringBuilder("K10K_SIM_OK ")
        for (lang in AppLanguage.entries) {
            var wCol = 0; var amCol = 0; var pmCol = 0; var hhCol = 0
            var vWaveCol = 0; var vInsCol = 0; var vActCol = 0; var vAnyCol = 0
            var formMatch = 0; var formTotal = 0; var crossEcho = 0; var wLimitErr = 0
            var newMoonErr = 0; var sleepErr = 0; var rhythmArcanaErr = 0; var self30Err = 0; var form2Err = 0
            for (p in 0 until pairs) {
                val bA = 7_300 + p * 37; val bB = bA + 1
                val sA = CopySeed.personSeed(bA, 1_000L + p * 2L); val sB = CopySeed.personSeed(bB, 1_001L + p * 2L)
                val mode = if (p % 3 == 0) PerceptionMode.MYSTIC else PerceptionMode.RHYTHM
                val wHlA = WindowTracker(); val wBdA = WindowTracker(); val wHlB = WindowTracker(); val wBdB = WindowTracker()
                val amA = WindowTracker(); val pmA = WindowTracker(); val amB = WindowTracker(); val pmB = WindowTracker()
                val hhA = WindowTracker(); val hhB = WindowTracker()
                val vwA = WindowTracker(); val viA = WindowTracker(); val vaA = WindowTracker()
                val vwB = WindowTracker(); val viB = WindowTracker(); val vaB = WindowTracker()
                val whA = WindowTracker(); val whB = WindowTracker()
                val echoA = WindowTracker(); val echoB = WindowTracker()
                val brA = WindowTracker(); val brB = WindowTracker()
                for (d in 0 until days) {
                    val day = baseDay + d; val phase = (day / 4) % 8; val facts = astro(phase, day)
                    val arcA = (p + d) % 22; val arcB = (p + d + 5) % 22
                    val cA = ctx(sA, bA, day, mode, phase, arcA); val cB = ctx(sB, bB, day, mode, phase, arcB)
                    val wA = WidgetPersonalCopy.pickCard(lang, widgetSignal(sA, bA, day, phase, mode == PerceptionMode.MYSTIC, arcA),
                        WidgetCopyState(wHlA.recentIds(day), wBdA.recentIds(day), wHlA.avoidForms(), wBdA.avoidForms()))
                    val wB = WidgetPersonalCopy.pickCard(lang, widgetSignal(sB, bB, day, phase, mode == PerceptionMode.MYSTIC, arcB),
                        WidgetCopyState(wHlB.recentIds(day), wBdB.recentIds(day), wHlB.avoidForms(), wBdB.avoidForms()))
                    if (wA.headline.length > 15 || wA.body.length > 36 || wB.headline.length > 15 || wB.body.length > 36) wLimitErr++
                    if (wA.headline == wB.headline && wA.body == wB.body) wCol++
                    wHlA.record(day, wA.headlineId, wA.headlineForm); wBdA.record(day, wA.bodyId, wA.bodyForm)
                    wHlB.record(day, wB.headlineId, wB.headlineForm); wBdB.record(day, wB.bodyId, wB.bodyForm)
                    val pAmA = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, cA, mode, lang, facts, amA.recentIds(day), amA.avoidForms(), setOf(wA.headlineId, wA.bodyId))
                    val pAmB = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, cB, mode, lang, facts, amB.recentIds(day), amB.avoidForms(), setOf(wB.headlineId, wB.bodyId))
                    if (pAmA.title == pAmB.title && pAmA.body == pAmB.body) amCol++
                    amA.record(day, pAmA.bodyId, pAmA.form); amB.record(day, pAmB.bodyId, pAmB.form)
                    val pPmA = PushCopyEngine.selectDailyPush(CopySurface.PUSH_PM, cA, mode, lang, facts, pmA.recentIds(day), pmA.avoidForms(), setOf(wA.headlineId, wA.bodyId, pAmA.bodyId))
                    val pPmB = PushCopyEngine.selectDailyPush(CopySurface.PUSH_PM, cB, mode, lang, facts, pmB.recentIds(day), pmB.avoidForms(), setOf(wB.headlineId, wB.bodyId, pAmB.bodyId))
                    if (pPmA.title == pPmB.title && pPmA.body == pPmB.body) pmCol++
                    pmA.record(day, pPmA.bodyId, pPmA.form); pmB.record(day, pPmB.bodyId, pPmB.form)
                    val hA = MyMoonK10gCopy.selectHeroHook(cA, GuidanceVoice.PRECISE, mode, lang, hhA.recentIds(day), setOf(wA.headlineId, wA.bodyId, pAmA.bodyId, pPmA.bodyId), hhA.avoidForms())
                    val hB = MyMoonK10gCopy.selectHeroHook(cB, GuidanceVoice.PRECISE, mode, lang, hhB.recentIds(day), setOf(wB.headlineId, wB.bodyId, pAmB.bodyId, pPmB.bodyId), hhB.avoidForms())
                    if (hA.text == hB.text) hhCol++
                    hhA.record(day, hA.id, hA.form); hhB.record(day, hB.id, hB.form)
                    val textsA = listOf(norm(wA.headline), norm(wA.body), norm(pAmA.body.substringBefore('\n')), norm(pPmA.body), norm(hA.text))
                    val idsA = listOf(wA.headlineId, wA.bodyId, pAmA.bodyId, pPmA.bodyId, hA.id)
                    if (textsA.toSet().size != textsA.size || idsA.toSet().size != idsA.size) crossEcho++
                    if (mode == PerceptionMode.RHYTHM && (wA.arcanaBadge != null || arcanaLeakRegex.containsMatchIn("${wA.headline} ${wA.body} ${pAmA.body} ${pPmA.body}"))) rhythmArcanaErr++
                    val vA = MyMoonK10cVerdictCopy.selectVerdictDirected(cA, lang, mode, false, vwA.recentIds(day) + viA.recentIds(day) + vaA.recentIds(day), vwA.avoidForms())
                    val vB = MyMoonK10cVerdictCopy.selectVerdictDirected(cB, lang, mode, false, vwB.recentIds(day) + viB.recentIds(day) + vaB.recentIds(day), vwB.avoidForms())
                    val wm = vA.wave == vB.wave; val im = vA.insight == vB.insight; val am = vA.action == vB.action
                    if (wm) vWaveCol++; if (im) vInsCol++; if (am) vActCol++; if (wm || im || am) vAnyCol++
                    vwA.record(day, vA.variantIds[0], vA.form); viA.record(day, vA.variantIds[1], vA.form, checkForm = false); vaA.record(day, vA.variantIds[2], vA.form, checkForm = false)
                    vwB.record(day, vB.variantIds[0], vB.form); viB.record(day, vB.variantIds[1], vB.form, checkForm = false); vaB.record(day, vB.variantIds[2], vB.form, checkForm = false)
                    val wpA = MyMoonDailyWhisper.selectWhisperForDay(lang, 60, day, bA, 1_000L + p * 2L, whA.recentIds(day), whA.avoidForms())
                    val wpB = MyMoonDailyWhisper.selectWhisperForDay(lang, 60, day, bB, 1_001L + p * 2L, whB.recentIds(day), whB.avoidForms())
                    whA.record(day, wpA.id, wpA.form); whB.record(day, wpB.id, wpB.form)
                    if (phase == 0 && fullMoonLeakRegex.containsMatchIn(selectTheme(phase, cA, lang).text)) newMoonErr++
                    val ecA = MyMoonK10gCopy.selectEveningEchoPrompt(cA, GuidanceVoice.WARM, lang, echoA.recentIds(day), echoA.avoidForms())
                    val ecB = MyMoonK10gCopy.selectEveningEchoPrompt(cB, GuidanceVoice.WARM, lang, echoB.recentIds(day), echoB.avoidForms())
                    echoA.record(day, ecA.id, ecA.form); echoB.record(day, ecB.id, ecB.form)
                    val bInvA = MyMoonK10gCopy.selectBreathingInvitation(BreathingModeId.MORNING_IMPULSE, IntradayLunarWindow.MORNING_VECTOR, cA, GuidanceVoice.FOCUSED, lang, brA.recentIds(day), brA.avoidForms())
                    val bInvB = MyMoonK10gCopy.selectBreathingInvitation(BreathingModeId.MORNING_IMPULSE, IntradayLunarWindow.MORNING_VECTOR, cB, GuidanceVoice.FOCUSED, lang, brB.recentIds(day), brB.avoidForms())
                    if (morningSleepLeakRegex.containsMatchIn(bInvA.text) || morningSleepLeakRegex.containsMatchIn(bInvB.text)) sleepErr++
                    brA.record(day, bInvA.id, bInvA.form, check30 = false, checkForm = false); brB.record(day, bInvB.id, bInvB.form, check30 = false, checkForm = false)
                    if (wA.bodyForm == wB.bodyForm) formMatch++; if (pAmA.form == pAmB.form) formMatch++
                    if (pPmA.form == pPmB.form) formMatch++; if (hA.form == hB.form) formMatch++; formTotal += 4
                }
                val trackers = listOf(wHlA, wBdA, wHlB, wBdB, amA, pmA, amB, pmB, hhA, hhB, vwA, vwB, whA, whB, echoA, echoB)
                self30Err += trackers.sumOf { it.repeats30 } + listOf(viA, vaA, viB, vaB).sumOf { it.repeats30 }
                form2Err += trackers.sumOf { it.formRepeats }
            }
            val pct = { n: Int -> 100.0 * n / totalPairDays }
            val formPct = 100.0 * formMatch / formTotal
            summary.append("[$lang w=${"%.3f".format(pct(wCol))}% am=${"%.3f".format(pct(amCol))}% pm=${"%.3f".format(pct(pmCol))}% hh=${"%.3f".format(pct(hhCol))}% vW=${"%.2f".format(pct(vWaveCol))}% vI=${"%.2f".format(pct(vInsCol))}% vA=${"%.2f".format(pct(vActCol))}% vAny=${"%.2f".format(pct(vAnyCol))}% form=${"%.2f".format(formPct)}% echo=$crossEcho s30=$self30Err f2=$form2Err wLim=$wLimitErr nm=$newMoonErr slp=$sleepErr rArc=$rhythmArcanaErr] ")
            assertTrue("$lang widget ${pct(wCol)}%", pct(wCol) <= 0.5)
            assertTrue("$lang AM ${pct(amCol)}%", pct(amCol) <= 0.5)
            assertTrue("$lang PM ${pct(pmCol)}%", pct(pmCol) <= 0.5)
            assertTrue("$lang Hero ${pct(hhCol)}%", pct(hhCol) <= 0.5)
            assertTrue("$lang vW ${pct(vWaveCol)}%", pct(vWaveCol) <= 2.0)
            assertTrue("$lang vI ${pct(vInsCol)}%", pct(vInsCol) <= 2.0)
            assertTrue("$lang vA ${pct(vActCol)}%", pct(vActCol) <= 2.0)
            assertTrue("$lang vAny ${pct(vAnyCol)}%", pct(vAnyCol) <= 7.5)
            assertTrue("$lang form $formPct%", formPct <= 22.0)
            assertEquals("$lang cross-surface echo", 0, crossEcho)
            assertEquals("$lang 30-day self-repeat", 0, self30Err)
            assertEquals("$lang 2-consecutive-day form repeat", 0, form2Err)
            assertEquals("$lang widget char limit", 0, wLimitErr)
            assertEquals("$lang New Moon peak bug", 0, newMoonErr)
            assertEquals("$lang morning-sleep mismatch", 0, sleepErr)
            assertEquals("$lang Rhythm Arcana leak", 0, rhythmArcanaErr)
        }
        println(summary.toString())
    }

    @Test
    fun surfaceInvariants_scienceMysticEventCalibration_arcanaSingleSource_genderAndUsSpelling() {
        for (lang in AppLanguage.entries) {
            val master = LunarTarotCopy.allArcana(lang)
            val myMoon = myMoonK10CopyFor(lang).majorArcana
            assertEquals(22, master.size); assertEquals(22, myMoon.size)
            for (i in 0 until 22) {
                assertEquals(master[i].romanNumeral, myMoon[i].numeral)
                assertEquals(master[i].title, myMoon[i].name)
                assertEquals(master[i].directResource, myMoon[i].insight)
                val cMystic = ctx(99L + i, 8_000, 20_500, PerceptionMode.MYSTIC, i % 8, i)
                val bridge = selectBridge(i, PerceptionMode.MYSTIC, cMystic, lang)!!
                assertNotEquals(norm(master[i].directResource), norm(bridge.text))
                assertNotEquals(norm(master[i].classicalSymbolism), norm(bridge.text))
                assertNull(selectBridge(i, PerceptionMode.RHYTHM, cMystic, lang))
                assertNull(selectBridge(i, PerceptionMode.SCIENCE, cMystic, lang))
            }
            val cSci = ctx(77L, 8_000, 20_500, PerceptionMode.SCIENCE, 0, null)
            val wSci = WidgetPersonalCopy.pickScience(lang, 77L, 20_500)
            val pSci = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, cSci, PerceptionMode.SCIENCE, lang, astro(0, 20_500))
            val evSci = PushCopyEngine.selectEventPush(PushEventKind.NEW_MOON, 77L, 20_500, PerceptionMode.SCIENCE, lang, "18:00", "2h")
            assertNull(wSci.arcanaBadge)
            assertFalse(arcanaLeakRegex.containsMatchIn("${wSci.headline} ${wSci.body} ${pSci.body} ${evSci.body}"))
            assertFalse(fullMoonLeakRegex.containsMatchIn(pSci.body))
            for (voice in GuidanceVoice.entries) {
                for (win in IntradayLunarWindow.entries) {
                    assertEquals(MyMoonK10gCopy.heroHook(win, voice, ProfileGender.FEMALE, 0, lang), MyMoonK10gCopy.heroHook(win, voice, ProfileGender.MALE, 0, lang))
                    assertEquals(MyMoonK10gCopy.heroHook(win, voice, ProfileGender.MALE, 0, lang), MyMoonK10gCopy.heroHook(win, voice, ProfileGender.UNSPECIFIED, 0, lang))
                }
                val snap = LunarCalibrationSnapshot("s1", 0L, "2026-12-23", 1, 0, IntradayLunarWindow.MORNING_VECTOR, CalibrationStateTag.STEADY, CalibrationAimTag.MOVE_WORK, horizon = CalibrationHorizon.REST_OF_DAY)
                val gF = CalibrationGuidanceModel(snap, CycleStateAlignment.HARMONY, voice, ProfileGender.FEMALE, BreathingModeId.CLEAR_FOCUS, "r", "t", "i", "p")
                val gM = gF.copy(gender = ProfileGender.MALE); val gN = gF.copy(gender = ProfileGender.UNSPECIFIED)
                assertEquals(MyMoonK10gCopy.guidanceResonance(gF, lang), MyMoonK10gCopy.guidanceResonance(gM, lang))
                assertEquals(MyMoonK10gCopy.guidanceTrap(gM, lang), MyMoonK10gCopy.guidanceTrap(gN, lang))
                assertEquals(MyMoonK10gCopy.guidanceIfThen(gF, lang), MyMoonK10gCopy.guidanceIfThen(gN, lang))
            }
        }
        val wb = WidgetPersonalCopyPools.forLang(AppLanguage.EN); val pb = PushCopyEngine.poolFor(AppLanguage.EN)
        val allEnTexts = buildList {
            listOf(wb.headlines, wb.mysticHeadlines, wb.returnHeadlines, wb.criticalHeadlines, wb.peakHeadlines,
                wb.compactBodies, wb.expandedBodies, wb.return0Bodies, wb.return1Bodies, wb.return2Bodies,
                wb.criticalBodies, wb.peakBodies, wb.scienceHeadlines, wb.scienceCompact, wb.scienceExpanded)
                .forEach { l -> l.forEach { add(it.text) } }
            (pb.personalBodies + pb.scienceBodies).forEach { add(it.text) }
            (pb.personalTitles + pb.scienceTitles + pb.eventTitles).forEach { add(it.text) }
            pb.eventBodies.forEach { add(it.text) }
            (MyMoonHookAndBreathingPoolsEn.personalHeroHooks + MyMoonHookAndBreathingPoolsEn.scienceHeroHooks).forEach { add(it.text) }
            MyMoonHookAndBreathingPoolsEn.breathingInvitations.forEach { add(it.text) }
            MyMoonHookAndBreathingPoolsEn.eveningEchoPrompts.forEach { add(it.text) }
            (MyMoonVerdictPoolsEn.WAVES_PERSONAL + MyMoonVerdictPoolsEn.WAVES_SCIENCE + MyMoonVerdictPoolsEn.INSIGHTS + MyMoonVerdictPoolsEn.ACTIONS + MyMoonVerdictPoolsEn.JOURNAL_PROMPTS).forEach { add(it.text) }
            MyMoonThemesPools.allLines(AppLanguage.EN).forEach { add(it.text) }
            MyMoonDailyWhisperPools.linesFor(AppLanguage.EN).forEach { add(it.text) }
            arcanaBridgeLines(AppLanguage.EN).forEach { add(it.text) }
            (MyMoonK10gCalibrationCopyEn.resonancePools.values + MyMoonK10gCalibrationCopyEn.trapPools.values).forEach { l -> l.forEach { add(it.text) } }
        }
        val britishHits = allEnTexts.filter { britishRegex.containsMatchIn(it) }
        assertTrue("British spellings found: $britishHits", britishHits.isEmpty())
    }

    @Test
    fun offlineLearning_codec_hitRateLift_antiBubble_twins_tarotIsolation_crisisInvariant() {
        val prefAxes = setOf(LifeAxis.WORK_FOCUS, LifeAxis.ORDER_CLOSURE, LifeAxis.BOUNDARIES_SILENCE)
        val prefForms = setOf(CopySpeechForm.QUESTION, CopySpeechForm.MICRO_ACTION, CopySpeechForm.ANTI_ADVICE)
        val pool = MyMoonHookAndBreathingPoolsEn.personalHeroHooks
        var coldHits = 0; var learnedHits = 0; val trials = 40
        for (t in 0 until trials) {
            val seed = 500L + t * 17L
            val recC = HashSet<String>(); val recL = HashSet<String>()
            val winL = ArrayDeque<Triple<Int, LifeAxis, CopySpeechForm>>()
            var lastFC: CopySpeechForm? = null; var lastFL: CopySpeechForm? = null
            var profile = CopyLearningProfile.EMPTY
            for (d in 0 until 28) {
                while (winL.isNotEmpty() && d - winL.first().first >= 14) winL.removeFirst()
                val c = ctx(seed, 8_000 + t, 20_000 + d, PerceptionMode.RHYTHM, d % 8, d % 22)
                val f14 = winL.groupingBy { it.third }.eachCount(); val a14 = winL.groupingBy { it.second }.eachCount()
                val pickC = MyMoonK10gCopy.selectHeroHook(c, GuidanceVoice.PRECISE, PerceptionMode.RHYTHM, AppLanguage.EN, recC, emptySet(), setOfNotNull(lastFC))
                recC += pickC.id; lastFC = pickC.form
                val pickL = MyMoonK10gCopy.selectHeroHook(c, GuidanceVoice.PRECISE, PerceptionMode.RHYTHM, AppLanguage.EN, recL, emptySet(), setOfNotNull(lastFL), profile, f14, a14, winL.size)
                recL += pickL.id; lastFL = pickL.form
                val axisOk = pickL.axis in prefAxes; val formOk = pickL.form in prefForms
                val hit = axisOk && formOk
                val (acc, detail) = when {
                    hit -> FeedbackAccuracy.SPOT_ON to null
                    axisOk -> FeedbackAccuracy.PARTIAL to FeedbackDetail.TONE
                    formOk -> FeedbackAccuracy.PARTIAL to FeedbackDetail.TOPIC
                    else -> FeedbackAccuracy.DIFFERENT to null
                }
                profile = profile.recordEveningEcho(20_000 + d, acc, detail, pickL.axis, pickL.form, pickL.tone, setOf(CycleTrigger.PHYSICAL))
                if (hit || (!axisOk && !formOk)) profile = profile.recordVerdictFeedback(20_000 + d, if (hit) VerdictFeedback.RESONATES else VerdictFeedback.NOT_ME, pickL.axis, pickL.form, pickL.tone, setOf(CycleTrigger.PHYSICAL))
                winL.addLast(Triple(d, pickL.axis, pickL.form))
                if (d >= 14) { if (pickC.axis in prefAxes && pickC.form in prefForms) coldHits++; if (hit) learnedHits++ }
            }
            val maxF = (winL.groupingBy { it.third }.eachCount().values.maxOrNull() ?: 0) / winL.size.toDouble()
            val maxA = (winL.groupingBy { it.second }.eachCount().values.maxOrNull() ?: 0) / winL.size.toDouble()
            assertTrue("Trailing 14d form share $maxF", maxF <= 0.35 + 1e-6)
            assertTrue("Trailing 14d axis share $maxA", maxA <= 0.35 + 1e-6)
            assertTrue("Encoded profile >= 4096 bytes", CopyLearningCodec.encode(profile).toByteArray(Charsets.UTF_8).size < 4096)
        }
        val liftPp = (learnedHits - coldHits) * 100.0 / (trials * 14)
        assertTrue("Hit-rate lift ${"%.2f".format(liftPp)} pp < 35 pp", liftPp >= 35.0)
        var div = 0; var tot = 0
        for (k in 0 until 40) {
            val seed = CopySeed.personSeed(9_000 + k, 42_000L + k)
            var pA = CopyLearningProfile.EMPTY; var pB = CopyLearningProfile.EMPTY
            repeat(6) {
                pA = pA.recordEveningEcho(it, FeedbackAccuracy.SPOT_ON, null, LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, setOf(CycleTrigger.PHYSICAL))
                pB = pB.recordEveningEcho(it, FeedbackAccuracy.SPOT_ON, null, LifeAxis.BONDS_WARMTH, CopySpeechForm.CONTRAST, ToneRegister.PRECISE, setOf(CycleTrigger.EMOTIONAL))
            }
            val rA = HashSet<String>(); val rB = HashSet<String>(); var lfA: CopySpeechForm? = null; var lfB: CopySpeechForm? = null
            for (d in 0 until 10) {
                val c = ctx(seed, 9_000 + k, 21_000 + d, PerceptionMode.RHYTHM, d % 8, d % 22)
                val hA = MyMoonK10gCopy.selectHeroHook(c, GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.EN, rA, emptySet(), setOfNotNull(lfA), pA)
                val hB = MyMoonK10gCopy.selectHeroHook(c, GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.EN, rB, emptySet(), setOfNotNull(lfB), pB)
                if (hA.id != hB.id) div++; tot++
                rA += hA.id; rB += hB.id; lfA = hA.form; lfB = hB.form
            }
        }
        val twinDiv = div.toDouble() / tot
        assertTrue("Twin divergence $twinDiv < 0.85", twinDiv >= 0.85)
        val base = CopyLearningProfile.EMPTY.recordEveningEcho(100, FeedbackAccuracy.SPOT_ON, null, LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, setOf(CycleTrigger.PHYSICAL))
        val afterTarot = base.recordTarotResonance(100, TarotResonanceEvent("e1", 100, "cross", listOf(1), "mystic", null, null, "resonated", emptyList()), LifeAxis.BONDS_WARMTH, CopySpeechForm.CONTRAST, ToneRegister.PRECISE)
        assertEquals(1.5, afterTarot.axes.get("BONDS_WARMTH").alpha, 1e-9)
        assertEquals(base.triggers, afterTarot.triggers)
        assertEquals(BetaCount(1.5, 1.0), afterTarot.tarot.get("r_mystic"))
        assertEquals(BetaCount(1.5, 1.0), afterTarot.tarot.get("s_cross"))
        assertTrue(CopyLearningCodec.encode(afterTarot).toByteArray(Charsets.UTF_8).size < 4096)
        for (crisisArc in listOf(13, 15, 16)) {
            assertTrue(ctx(123L, 8_000, 20_500, PerceptionMode.MYSTIC, 4, crisisArc).dailyArcanaIsCrisis)
            assertEquals(0.0, afterTarot.scoreCandidate(LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, CycleTrigger.PHYSICAL, true), 0.0)
            assertEquals(
                CopySelector.selectWeighted(pool, { it.id }, { it.form }, { true }, 123L, 5L, emptySet(), emptySet(), learning = null, isCrisisContext = true),
                CopySelector.selectWeighted(pool, { it.id }, { it.form }, { true }, 123L, 5L, emptySet(), emptySet(), axisOf = { it.axis }, toneOf = { it.tone }, learning = afterTarot, isCrisisContext = true),
            )
        }
        val d1 = PersonalTarotMath.computeDailySynthesis(631_195_200_000L, 1_766_448_000_000L)
        val d2 = PersonalTarotMath.computeDailySynthesis(631_195_200_000L, 1_766_448_000_000L)
        assertEquals(d1.arcanaIndex, d2.arcanaIndex); assertEquals(d1.biorhythm, d2.biorhythm)
        assertTrue(BiorhythmClassicAnalyzer.isCriticalPoint(-0.1f, 0.0f, 0.1f) && !BiorhythmClassicAnalyzer.isCriticalPoint(0.4f, 0.5f, 0.6f))
        println("K10K_LEARN_OK lift_pp=${"%.2f".format(liftPp)} twin_div=${"%.2f".format(twinDiv * 100)}% encoded_bytes=${CopyLearningCodec.encode(afterTarot).toByteArray(Charsets.UTF_8).size}")
    }
}
