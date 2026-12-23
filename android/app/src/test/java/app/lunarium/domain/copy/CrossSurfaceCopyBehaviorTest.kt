package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.MyMoonVerdictPoolsMysticRu
import app.lunarium.ui.i18n.MyMoonVerdictPoolsRu
import app.lunarium.ui.i18n.PushAstronomyFacts
import app.lunarium.ui.i18n.PushCopyEngine
import app.lunarium.ui.i18n.PushTemplateGuard
import app.lunarium.widget.PersonalBioChannel
import app.lunarium.widget.WidgetPersonalCopy
import app.lunarium.widget.WidgetPersonalCopyPools
import app.lunarium.widget.WidgetPersonalSignal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * K-10m Wave-2 cross-surface behavioral verification:
 * 1. Cold-start voice switching (`PRECISE/WARM/FOCUSED`) changes output & reaches >= 70% matching tone share.
 * 2. Strict lens isolation across SCIENCE / RHYTHM / MYSTIC (incl. Mystic-only widget headlines & bodies).
 * 3. Note fatigue/anxiety activates `softenVoice = true` and suppresses sharp directives across surfaces.
 * 4. Zero diurnal leaks (`PUSH_AM` vs `PUSH_PM`) and zero astro-template contradictions across 0..100% / 30 days.
 */
class CrossSurfaceCopyBehaviorTest {
    private fun ctx(
        seed: Long,
        day: Int,
        mode: PerceptionMode = PerceptionMode.RHYTHM,
        voice: GuidanceVoice = GuidanceVoice.WARM,
        window: IntradayLunarWindow = IntradayLunarWindow.MORNING_VECTOR,
        phase: Int = day.mod(8),
        lunarDay: Int = day.mod(30) + 1,
        soften: Boolean = false,
        noteState: NoteEmotionalState? = null,
    ): DailyPersonalContext = DailyPersonalContext(
        personSeed = seed, birthEpochDay = 9_000, localEpochDay = day,
        phaseIndex = phase, lunarDay = lunarDay, illumination = phase / 7.0, daysToReturn = 14,
        physicalPct = if (soften) -35 else 15, emotionalPct = if (soften) -30 else 10, intellectualPct = 20,
        physicalRising = !soften, emotionalRising = !soften, intellectualRising = true,
        criticalChannels = emptySet(), dominantTrigger = CycleTrigger.SKY_PHASE,
        polarity = if (soften) EnergyPolarity.RESTORE else EnergyPolarity.STEADY,
        windowKey = window.key, perceptionModeKey = mode.key, voiceKey = voice.key,
        calibrationStateKey = null,
        dailyArcanaIndex = if (LensManifest.forMode(mode).allowArcanaBridge) day.mod(22) else null,
        dailyArcanaIsCrisis = false,
        dominantNoteStateKey = noteState?.name,
        softenVoice = soften,
    )

    private fun widgetSignal(seed: Long, day: Int, mode: PerceptionMode) = WidgetPersonalSignal(
        isPeak = false, isRising = true, alignmentPct = 55,
        channel = PersonalBioChannel.BODY, birthDateKey = 9_000,
        localEpochDay = day.toLong(), isMystic = mode == PerceptionMode.MYSTIC,
        daysToLunarReturn = 14, criticalChannel = null,
        dailyArcana = if (mode == PerceptionMode.MYSTIC) "Луна" else null,
        todayPhaseIndex = day.mod(8), personSeed = seed, dailyArcanaIsCrisis = false,
    )

    @Test
    fun coldStartVoiceSwitch_changesOutputAndHits70PctToneShare() {
        val samples = 180
        for (voice in GuidanceVoice.entries) {
            val expectedTone = CopyVoicePolicy.preferredToneFor(voice)
            var hhHit = 0; var wHit = 0; var pushHit = 0; var vHit = 0; var diffFromWarm = 0
            for (i in 0 until samples) {
                val seed = CopySeed.personSeed(8_500 + i * 7, 100L + i)
                val day = 20_500 + i
                val c = ctx(seed, day, PerceptionMode.RHYTHM, voice)
                val hh = MyMoonK10gCopy.selectHeroHook(c, voice, PerceptionMode.RHYTHM, AppLanguage.RU)
                val w = WidgetPersonalCopy.pickCard(AppLanguage.RU, widgetSignal(seed, day, PerceptionMode.RHYTHM), personalContext = c)
                val astro = PushAstronomyFacts(c.phaseIndex, c.lunarDay, 50, 14.0, 384_400, 31.2, 90)
                val p = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, c, PerceptionMode.RHYTHM, AppLanguage.RU, astro)
                val v = MyMoonK10cVerdictCopy.selectVerdictDirected(c, AppLanguage.RU, PerceptionMode.RHYTHM)
                if (hh.tone == expectedTone) hhHit++
                if (w.bodyTone == expectedTone) wHit++
                if (p.tone == expectedTone) pushHit++
                if (v.tone == expectedTone) vHit++
                if (voice != GuidanceVoice.WARM) {
                    val cw = c.copy(voiceKey = GuidanceVoice.WARM.key)
                    val hhW = MyMoonK10gCopy.selectHeroHook(cw, GuidanceVoice.WARM, PerceptionMode.RHYTHM, AppLanguage.RU)
                    val wW = WidgetPersonalCopy.pickCard(AppLanguage.RU, widgetSignal(seed, day, PerceptionMode.RHYTHM), personalContext = cw)
                    val pW = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, cw, PerceptionMode.RHYTHM, AppLanguage.RU, astro)
                    val vW = MyMoonK10cVerdictCopy.selectVerdictDirected(cw, AppLanguage.RU, PerceptionMode.RHYTHM)
                    if (hh.id != hhW.id && w.bodyId != wW.bodyId && p.bodyId != pW.bodyId && v.variantIds != vW.variantIds) diffFromWarm++
                }
            }
            val hhShare = hhHit.toDouble() / samples
            val wShare = wHit.toDouble() / samples
            val pShare = pushHit.toDouble() / samples
            val vShare = vHit.toDouble() / samples
            assertTrue("HeroHook $voice tone share ${hhShare * 100}% < 70%", hhShare >= 0.70)
            assertTrue("Widget $voice tone share ${wShare * 100}% < 70%", wShare >= 0.70)
            assertTrue("Push $voice tone share ${pShare * 100}% < 70%", pShare >= 0.70)
            assertTrue("Verdict $voice tone share ${vShare * 100}% < 70%", vShare >= 0.70)
            if (voice != GuidanceVoice.WARM) {
                assertTrue("Voice switch $voice should diverge across all 4 surfaces", diffFromWarm > samples / 2)
            }
        }
    }

    @Test
    fun lensIsolation_strictMysticWidgetsAndZeroArcanaOutsideMystic() {
        val sciIds = MyMoonVerdictPoolsRu.WAVES_SCIENCE.map { it.id }.toSet()
        val rhyIds = MyMoonVerdictPoolsRu.WAVES_PERSONAL.map { it.id }.toSet()
        val mysIds = MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC.map { it.id }.toSet()
        assertTrue((sciIds intersect rhyIds).isEmpty())
        assertTrue((sciIds intersect mysIds).isEmpty())
        assertTrue((rhyIds intersect mysIds).isEmpty())

        assertFalse(LensManifest.forMode(PerceptionMode.SCIENCE).allowArcanaBridge)
        assertFalse(LensManifest.forMode(PerceptionMode.RHYTHM).allowArcanaBridge)
        assertTrue(LensManifest.forMode(PerceptionMode.MYSTIC).allowArcanaBridge)
        assertTrue(LensManifest.forMode(PerceptionMode.MYSTIC).strictMysticPool)

        val normSci = DailyPersonalContextBuilder.build(
            personSeed = 1L, birthEpochDay = 9_000, localEpochDay = 20_500,
            phaseIndex = 4, lunarDay = 15, illumination = 0.99, daysToReturn = 14,
            biorhythmSnapshot = null, windowKey = "MORNING_VECTOR",
            perceptionModeKey = "SCIENCE", voiceKey = "PRECISE",
            calibrationStateKey = null, dailyArcanaIndex = 16,
        )
        val normRhy = normSci.copy(perceptionModeKey = "rhythm", dailyArcanaIndex = null)
        val normRhyBuilt = DailyPersonalContextBuilder.build(
            personSeed = 1L, birthEpochDay = 9_000, localEpochDay = 20_500,
            phaseIndex = 4, lunarDay = 15, illumination = 0.99, daysToReturn = 14,
            biorhythmSnapshot = null, windowKey = "MORNING_VECTOR",
            perceptionModeKey = "RHYTHM", voiceKey = "WARM",
            calibrationStateKey = null, dailyArcanaIndex = 16,
        )
        assertNull(normSci.dailyArcanaIndex)
        assertNull(normRhyBuilt.dailyArcanaIndex)
        assertFalse(normRhyBuilt.dailyArcanaIsCrisis)
        assertEquals("morning_vector", normSci.windowKey)
        assertEquals("precise", normSci.voiceKey)
        assertEquals("rhythm", normRhy.perceptionModeKey)

        for (lang in AppLanguage.entries) {
            val bundle = WidgetPersonalCopyPools.forLang(lang)
            val mHl = bundle.mysticHeadlines.map { it.id }.toSet()
            val mCb = bundle.mysticCompactBodies.map { it.id }.toSet()
            val mEb = bundle.mysticExpandedBodies.map { it.id }.toSet()
            assertEquals(18, mHl.size); assertEquals(18, mCb.size); assertEquals(12, mEb.size)
            for (d in 0 until 30) {
                val cMys = ctx(77L + d, 20_500 + d, PerceptionMode.MYSTIC, GuidanceVoice.WARM)
                val sig = widgetSignal(77L + d, 20_500 + d, PerceptionMode.MYSTIC)
                val compact = WidgetPersonalCopy.pickCard(lang, sig, expanded = false, personalContext = cMys)
                val expanded = WidgetPersonalCopy.pickCard(lang, sig, expanded = true, personalContext = cMys)
                assertTrue("Mystic headline escaped pool: ${compact.headlineId}", compact.headlineId in mHl)
                assertTrue("Mystic compact body escaped pool: ${compact.bodyId}", compact.bodyId in mCb)
                assertTrue("Mystic expanded body escaped pool: ${expanded.bodyId}", expanded.bodyId in mEb)
                assertNotNull(compact.arcanaBadge)
            }
        }
    }

    @Test
    fun noteFatigueAndAnxiety_softenVoiceAndSuppressSharpDirectives() {
        val fat = RuNoteSemanticAnalyzer.analyzeNotes(listOf("Сегодня сильная усталость, нет сил, выдохлась"))
        val anx = RuNoteSemanticAnalyzer.analyzeNotes(listOf("Очень тревожно и страшно, переживаю весь день"))
        assertTrue(fat.shouldSoftenVoice)
        assertTrue(anx.shouldSoftenVoice)
        assertEquals(NoteEmotionalState.FATIGUE, fat.dominantState)
        assertEquals(NoteEmotionalState.ANXIETY, anx.dominantState)

        // Even with FOCUSED voice + 100 signals, softenVoice stays at full strength.
        assertEquals(CopyVoicePolicy.SOFTEN_WARM_BIAS, CopyVoicePolicy.effectiveVoiceBias(100, softenVoice = true), 1e-9)
        assertEquals(CopyVoicePolicy.VOICE_BIAS, CopyVoicePolicy.effectiveVoiceBias(0, softenVoice = false), 1e-9)

        val bundles = WidgetPersonalCopyPools.forLang(AppLanguage.RU)
        val pushRu = PushCopyEngine.poolFor(AppLanguage.RU)
        for (i in 0 until 60) {
            val seed = 500L + i * 19L
            val day = 20_600 + i
            val c = ctx(seed, day, PerceptionMode.RHYTHM, GuidanceVoice.FOCUSED, soften = true, noteState = if (i % 2 == 0) NoteEmotionalState.FATIGUE else NoteEmotionalState.ANXIETY)
            val hh = MyMoonK10gCopy.selectHeroHook(c, GuidanceVoice.FOCUSED, PerceptionMode.RHYTHM, AppLanguage.RU)
            val w = WidgetPersonalCopy.pickCard(AppLanguage.RU, widgetSignal(seed, day, PerceptionMode.RHYTHM), personalContext = c)
            val astro = PushAstronomyFacts(c.phaseIndex, c.lunarDay, 45, 12.0, 384_400, 31.2, 85)
            val p = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, c, PerceptionMode.RHYTHM, AppLanguage.RU, astro)
            val v = MyMoonK10cVerdictCopy.selectVerdictDirected(c, AppLanguage.RU, PerceptionMode.RHYTHM)
            val wLine = (bundles.compactBodies + bundles.mysticCompactBodies).firstOrNull { it.id == w.bodyId }
            val pLine = pushRu.personalBodies.firstOrNull { it.id == p.bodyId }
            assertFalse("Sharp directive leaked in HeroHook: ${hh.id}", CopyVoicePolicy.isSharpDirective(hh.form, hh.tone, EnergyPolarity.RISE) && hh.tone == ToneRegister.FOCUSED)
            assertFalse("Sharp directive leaked in Verdict: ${v.variantIds[0]}", CopyVoicePolicy.isSharpDirective(v.form, v.tone, EnergyPolarity.STEADY))
            if (wLine != null) assertFalse("Sharp directive leaked in Widget: ${wLine.id}", CopyVoicePolicy.isSharpDirective(wLine.form, wLine.tone, wLine.polarity))
            if (pLine != null) assertFalse("Sharp directive leaked in Push: ${pLine.id}", CopyVoicePolicy.isSharpDirective(pLine.form, pLine.tone, pLine.polarity))
        }
    }

    @Test
    fun zeroDiurnalLeaksAndAstroTemplateContradictions() {
        val illums = listOf(0, 2, 5, 20, 50, 80, 95, 99, 100)
        for (lunarDay in 1..30) {
            for (illum in illums) {
                val phase = when {
                    illum <= 2 -> 0
                    illum >= 98 -> 4
                    else -> (lunarDay % 7) + 1
                }
                val astro = PushAstronomyFacts(phase, lunarDay, illum, lunarDay - 0.5, 384_400, 31.0, 90)
                for (surface in listOf(CopySurface.PUSH_AM, CopySurface.PUSH_PM)) {
                    val forbidden = if (surface == CopySurface.PUSH_AM) CopyDayWindow.EVENING_ONLY else CopyDayWindow.MORNING_ONLY
                    val c = ctx(300L + lunarDay * 11L + illum, 20_700 + lunarDay, PerceptionMode.SCIENCE, GuidanceVoice.PRECISE, phase = phase, lunarDay = lunarDay)
                    val p = PushCopyEngine.selectDailyPush(surface, c, PerceptionMode.SCIENCE, AppLanguage.RU, astro)
                    assertTrue("Diurnal leak on $surface: ${p.body}", PushTemplateGuard.inferDayWindow(p.body) != forbidden)
                    assertFalse("Bad 3-е/23-е ordinal: ${p.body}", Regex("""(?iu)(?:3|23)-е\s+(?:лунн\p{L}*\s+)?сут""").containsMatchIn(p.body))
                    if (illum == 0 || illum == 100) {
                        assertFalse("Terminator at $illum%: ${p.body}", p.body.lowercase().contains("терминатор"))
                        assertFalse("Earthshine at $illum%: ${p.body}", p.body.lowercase().contains("пепельн"))
                    }
                }
            }
        }
    }
}
