package app.lunarium.domain.copy

import app.lunarium.domain.astronomy.PerceptionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShiftAwareAndSemanticTest {
    private fun baseCtx(
        phaseIndex: Int = 2,
        physicalPct: Int = 0,
        emotionalPct: Int = 0,
        intellectualPct: Int = 0,
        polarity: EnergyPolarity = EnergyPolarity.STEADY,
        mode: String = "mystic",
        arcana: Int? = 1,
        crisis: Boolean = false,
        critical: Set<CycleTrigger> = emptySet(),
        softenVoice: Boolean = false,
        dominantNoteStateKey: String? = null,
        daysSinceLastActive: Int = 0,
        consecutiveMisses: Int = 0,
        isSundayEvening: Boolean = false,
    ) = DailyPersonalContext(
        personSeed = 42L,
        birthEpochDay = 9_000,
        localEpochDay = 20_500,
        phaseIndex = phaseIndex,
        lunarDay = 8,
        illumination = 0.5,
        daysToReturn = null,
        physicalPct = physicalPct,
        emotionalPct = emotionalPct,
        intellectualPct = intellectualPct,
        physicalRising = physicalPct >= 0,
        emotionalRising = emotionalPct >= 0,
        intellectualRising = intellectualPct >= 0,
        criticalChannels = critical,
        dominantTrigger = CycleTrigger.PHYSICAL,
        polarity = polarity,
        windowKey = "morning",
        perceptionModeKey = mode,
        voiceKey = "warm",
        calibrationStateKey = null,
        dailyArcanaIndex = if (mode.equals(DailyPersonalContext.SCIENCE_MODE_KEY, ignoreCase = true)) null else arcana,
        dailyArcanaIsCrisis = crisis,
        softenVoice = softenVoice,
        dominantNoteStateKey = dominantNoteStateKey,
        daysSinceLastActive = daysSinceLastActive,
        consecutiveMisses = consecutiveMisses,
        isSundayEvening = isSundayEvening,
    )

    @Test
    fun russianMorphologyCoversOrdinalsPluralsDecimalsLeadsAndDates() {
        assertEquals("1-е", RussianMorphology.lunarDayOrdinalRu(1))
        assertEquals("2-е", RussianMorphology.lunarDayOrdinalRu(2))
        assertEquals("3-и", RussianMorphology.lunarDayOrdinalRu(3))
        assertEquals("13-е", RussianMorphology.lunarDayOrdinalRu(13))
        assertEquals("23-и", RussianMorphology.lunarDayOrdinalRu(23))
        assertEquals("30-е", RussianMorphology.lunarDayOrdinalRu(30))
        assertEquals("3-и лунные сутки", RussianMorphology.lunarDayLabelRu(3))
        assertEquals("23-и лунные сутки", RussianMorphology.lunarDayLabelRu(23))

        assertEquals("день", RussianMorphology.pluralRu(1, "день", "дня", "дней"))
        assertEquals("дня", RussianMorphology.pluralRu(3, "день", "дня", "дней"))
        assertEquals("дней", RussianMorphology.pluralRu(11, "день", "дня", "дней"))
        assertEquals("дней", RussianMorphology.pluralRu(5, "день", "дня", "дней"))

        assertEquals("12,5", RussianMorphology.formatDecimalRu(12.54, 1))
        assertEquals("0,0", RussianMorphology.formatDecimalRu(-0.001, 1))
        assertEquals("+3,2", RussianMorphology.formatSignedDecimalRu(3.21, 1))
        assertEquals("-1,8", RussianMorphology.formatSignedDecimalRu(-1.82, 1))
        assertEquals("0,0", RussianMorphology.formatSignedDecimalRu(0.0, 1))

        assertEquals("в момент события", RussianMorphology.formatLeadUiRu(0))
        assertEquals("за 12 ч", RussianMorphology.formatLeadUiRu(12))
        assertEquals("за сутки", RussianMorphology.formatLeadUiRu(24))
        assertEquals("за 2 дн.", RussianMorphology.formatLeadUiRu(48))

        assertEquals("уже сейчас", RussianMorphology.formatEventCountdownRu(0))
        assertEquals("через 12 ч", RussianMorphology.formatEventCountdownRu(12))
        assertEquals("через сутки", RussianMorphology.formatEventCountdownRu(24))
        assertEquals("через 2 дн.", RussianMorphology.formatEventCountdownRu(48))

        assertEquals("24 декабря, 18:30", RussianMorphology.formatEventDateRu(24, 12, 18, 30))
        assertEquals("5 января, 07:05", RussianMorphology.formatEventDateRu(5, 1, 7, 5))
    }

    @Test
    fun shiftAwareLearningZeroDecayOnPauseDriftReweightingAndL1Migration() {
        var anchor = CopyLearningProfile.EMPTY
        repeat(6) { d ->
            anchor = anchor.recordEveningEcho(
                today = 100 + d,
                accuracy = FeedbackAccuracy.SPOT_ON,
                detail = null,
                axis = LifeAxis.WORK_FOCUS,
                form = CopySpeechForm.QUESTION,
                tone = ToneRegister.WARM,
                activeTriggers = setOf(CycleTrigger.PHYSICAL),
            )
        }
        val beforeWork = anchor.axes.get("WORK_FOCUS").alpha
        assertEquals(7.0, beforeWork, 1e-9)
        assertFalse(anchor.hasShiftedRecently())
        assertEquals(180, anchor.daysSinceLastActive(285))

        // After 180d pause, a single positive signal preserves full anchor weight (0% decay).
        val afterPause = anchor.recordEveningEcho(
            285, FeedbackAccuracy.SPOT_ON, null,
            LifeAxis.BODY_RHYTHM, CopySpeechForm.QUESTION, ToneRegister.WARM, emptySet(),
        )
        assertEquals(beforeWork, afterPause.axes.get("WORK_FOCUS").alpha, 1e-9)
        assertFalse(afterPause.hasShiftedRecently())

        // 6 hits + 4 misses = 40% (< 45%) does not drift yet; 5th miss = 45.4% (>= 45%) triggers soft reweighting (* 0.65).
        var drifted = anchor
        repeat(4) { i ->
            drifted = drifted.recordEveningEcho(
                200 + i, FeedbackAccuracy.DIFFERENT, null,
                LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, emptySet(),
            )
        }
        assertFalse(drifted.hasShiftedRecently())
        assertEquals(4, drifted.consecutiveMisses())
        drifted = drifted.recordEveningEcho(
            204, FeedbackAccuracy.DIFFERENT, null,
            LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, emptySet(),
        )
        assertTrue(drifted.hasShiftedRecently())
        assertEquals(5, drifted.consecutiveMisses())
        assertTrue(drifted.axes.get("WORK_FOCUS").alpha < beforeWork)

        // Axis shift across 4 recent signals triggers reweighting even with 0 misses.
        var axisShifted = anchor
        repeat(4) { i ->
            axisShifted = axisShifted.recordEveningEcho(
                250 + i, FeedbackAccuracy.SPOT_ON, null,
                LifeAxis.BONDS_WARMTH, CopySpeechForm.CONTRAST, ToneRegister.PRECISE, emptySet(),
            )
        }
        assertTrue(axisShifted.hasShiftedRecently())
        assertTrue(axisShifted.axes.get("WORK_FOCUS").alpha < beforeWork)
        assertEquals(0, axisShifted.consecutiveMisses())

        // L2 encode starts with L2| and round-trips exactly.
        val encodedV2 = CopyLearningCodec.encode(drifted)
        assertTrue(encodedV2.startsWith("L2|"))
        assertTrue(encodedV2.toByteArray(Charsets.UTF_8).size < CopyLearningCodec.MAX_BYTES)
        assertEquals(drifted, CopyLearningCodec.decode(encodedV2))

        // Legacy L1 string migrates seamlessly.
        val legacyL1 = "L1|99|6|105~WORK_FOCUS=7000/1000|105~QUESTION=7000/1000|105~WARM=7000/1000|105~PHYSICAL=7000/1000|105~r_mystic=1500/1000"
        val migrated = CopyLearningCodec.decode(legacyL1)
        assertEquals(6, migrated.totalSignals)
        assertEquals(7.0, migrated.axes.get("WORK_FOCUS").alpha, 1e-9)
        assertEquals(1.5, migrated.tarot.get("r_mystic").alpha, 1e-9)
        assertEquals(105, migrated.shiftState.lastActiveDay)
        assertEquals(20, migrated.daysSinceLastActive(125))
    }

    @Test
    fun lexiconSizeAndSemanticAnalyzerMapAllAxesAndStates() {
        assertTrue("Expected 320..450 roots, got ${RuNoteLexicon.rootCount}", RuNoteLexicon.rootCount in 320..450)

        val axisSamples = mapOf(
            LifeAxis.WORK_FOCUS to "Весь день проект, дедлайн, созвон с клиентом и отчет",
            LifeAxis.BODY_RHYTHM to "Плохой сон, бессонница, тело просит прогулку и дыхание",
            LifeAxis.BONDS_WARMTH to "Теплый разговор с близким другом и семьей дома",
            LifeAxis.BOUNDARIES_SILENCE to "Нужны личные границы, тишина и уединение без давления",
            LifeAxis.ORDER_CLOSURE to "Уборка, разобрал шкаф, закрыл список дел и документы",
            LifeAxis.PERSPECTIVE_TIME to "Думаю о смысле жизни, будущем пути и прошлых уроках",
        )
        for ((expected, note) in axisSamples) {
            val res = RuNoteSemanticAnalyzer.analyzeSingleNote(note)
            assertEquals("Axis mismatch for '$note'", expected, res.dominantAxis)
        }

        val fatigue = RuNoteSemanticAnalyzer.analyzeSingleNote("Выжат, сильная усталость, нет сил и не могу уснуть")
        assertEquals(NoteEmotionalState.FATIGUE, fatigue.dominantState)
        assertTrue(fatigue.shouldSoftenVoice)

        val anxiety = RuNoteSemanticAnalyzer.analyzeSingleNote("Тревога и страх не отпускают, сильное волнение и паника")
        assertEquals(NoteEmotionalState.ANXIETY, anxiety.dominantState)
        assertTrue(anxiety.shouldSoftenVoice)

        val tension = RuNoteSemanticAnalyzer.analyzeSingleNote("Раздражение, конфликт и острая ссора, полный аврал")
        assertEquals(NoteEmotionalState.TENSION, tension.dominantState)

        val clarity = RuNoteSemanticAnalyzer.analyzeSingleNote("В голове ясность, спокойствие, собранность и баланс")
        assertEquals(NoteEmotionalState.CLARITY, clarity.dominantState)
        assertFalse(clarity.shouldSoftenVoice)

        val uplift = RuNoteSemanticAnalyzer.analyzeSingleNote("Радость, вдохновение, прилив сил и творческий драйв")
        assertEquals(NoteEmotionalState.UPLIFT_BOUNDARIES, uplift.dominantState)
        assertFalse(uplift.shouldSoftenVoice)
    }

    @Test
    fun extractiveWordMirrorQuotesStrictlyAndFiltersStopWords() {
        val ruNotes = listOf(
            "Сегодня очень нужна тихая вода и пауза перед сном",
            "Просто хочется чтобы была тихая вода и немного тишины",
            "Пауза помогла успокоить дыхание, и снова тишина",
        )
        val mirrors = ExtractiveWordMirror.extractTopMirrors(ruNotes, maxCount = 3, minOccurrences = 2, isRu = true)
        assertTrue(mirrors.isNotEmpty())
        assertTrue(mirrors.any { it.raw.contains("тихая вода") })
        assertTrue(mirrors.all { it.quoted.startsWith("«") && it.quoted.endsWith("»") })
        assertTrue(mirrors.none { it.raw in setOf("сегодня", "очень", "просто", "чтобы", "немного") })
        val lineRu = ExtractiveWordMirror.formatMirrorLine(mirrors, isRu = true)
        assertNotNull(lineRu)
        assertTrue(lineRu!!.contains("«"))
        assertFalse(lineRu.contains("Вы ") || lineRu.contains("Ваш"))

        val enNotes = listOf("I felt quiet rain today", "Again quiet rain helped me pause and pause")
        val enMirrors = ExtractiveWordMirror.extractTopMirrors(enNotes, maxCount = 2, minOccurrences = 2, isRu = false)
        assertTrue(enMirrors.all { it.quoted.startsWith("\"") && it.quoted.endsWith("\"") })
        assertNotNull(ExtractiveWordMirror.formatMirrorLine(enMirrors, isRu = false))
        assertNull(ExtractiveWordMirror.formatMirrorLine(emptyList(), isRu = true))
    }

    @Test
    fun salienceRuleEngineMatchesClustersSoftensRespectsScienceAndFallsBack() {
        assertEquals(36, SalienceRuleEngine.ruleCount())

        val fatWane = SalienceRuleEngine.evaluate(
            baseCtx(phaseIndex = 6, physicalPct = -40, polarity = EnergyPolarity.RESTORE, softenVoice = true, dominantNoteStateKey = NoteEmotionalState.FATIGUE.name),
            isRu = true,
        )
        assertNotNull(fatWane)
        assertTrue(fatWane!!.softened)
        assertTrue(fatWane.ruleId.startsWith("fat_phys_wane_"))

        val anxCrisis = SalienceRuleEngine.evaluate(
            baseCtx(emotionalPct = -50, arcana = 16, crisis = true, softenVoice = true, dominantNoteStateKey = NoteEmotionalState.ANXIETY.name),
            isRu = true,
        )
        assertNotNull(anxCrisis)
        assertTrue(anxCrisis!!.ruleId.startsWith("anx_emo_crisis_"))
        assertTrue(anxCrisis.softened)

        val misses = SalienceRuleEngine.evaluate(baseCtx(consecutiveMisses = 3), isRu = true)
        assertNotNull(misses)
        assertTrue(misses!!.ruleId.startsWith("misses_3_"))

        val pause = SalienceRuleEngine.evaluate(baseCtx(daysSinceLastActive = 10), isRu = true)
        assertNotNull(pause)
        assertTrue(pause!!.ruleId.startsWith("return_7d_"))

        val sunday = SalienceRuleEngine.evaluate(baseCtx(isSundayEvening = true), isRu = false)
        assertNotNull(sunday)
        assertTrue(sunday!!.ruleId.startsWith("sun_eve_"))

        val tension = SalienceRuleEngine.evaluate(
            baseCtx(intellectualPct = 60, physicalPct = -45, dominantNoteStateKey = NoteEmotionalState.TENSION.name),
            isRu = true,
        )
        assertNotNull(tension)
        assertTrue(tension!!.ruleId.startsWith("tens_mind_body_"))

        val clarity = SalienceRuleEngine.evaluate(
            baseCtx(phaseIndex = 2, physicalPct = 40, emotionalPct = 35, polarity = EnergyPolarity.RISE, dominantNoteStateKey = NoteEmotionalState.CLARITY.name),
            isRu = true,
        )
        assertNotNull(clarity)
        assertTrue(clarity!!.ruleId.startsWith("clar_wax_up_"))

        val arcPeak = SalienceRuleEngine.evaluate(
            baseCtx(mode = "MYSTIC", arcana = 19, physicalPct = 70),
            isRu = true,
        )
        assertNotNull(arcPeak)
        assertTrue(arcPeak!!.ruleId.startsWith("arc_peak_"))

        // Science mode must never fire Arcana rules.
        val sciFallback = SalienceRuleEngine.evaluate(
            baseCtx(mode = DailyPersonalContext.SCIENCE_MODE_KEY, arcana = null, physicalPct = 70),
            isRu = true,
        )
        assertNull(sciFallback)

        // SoftenVoice blocks non-softened clusters even when pause/sunday apply.
        val softenedBlocksNonSoft = SalienceRuleEngine.evaluate(
            baseCtx(daysSinceLastActive = 12, isSundayEvening = true, softenVoice = true),
            isRu = true,
        )
        assertNull(softenedBlocksNonSoft)

        // recentRuleIds rotates to another line in the same cluster.
        val secondPick = SalienceRuleEngine.evaluate(
            baseCtx(daysSinceLastActive = 10),
            isRu = true,
            recentRuleIds = setOf(pause.ruleId),
        )
        assertNotNull(secondPick)
        assertNotEquals(pause.ruleId, secondPick!!.ruleId)

        // Basic RU style lint on all 36 SalienceLinesRu lines.
        assertEquals(36, SalienceLinesRu.lines.size)
        assertEquals(36, SalienceLinesEn.lines.size)
        assertEquals(SalienceLinesRu.lines.keys, SalienceLinesEn.lines.keys)
        for ((id, text) in SalienceLinesRu.lines) {
            assertFalse("Capitalized Вы/Ваш in $id", Regex("""\bВ(ы|ас|ам|ами|аш\w*)\b""").containsMatchIn(text))
            assertFalse("оффлайн in $id", text.contains("оффлайн", ignoreCase = true))
        }
    }

    @Test
    fun lensManifestAndCompanionSurfaceAndBuilderForwarding() {
        val sci = LensManifest.forMode(PerceptionMode.SCIENCE)
        assertEquals(WavePoolKind.SCIENCE, sci.wavePool)
        assertTrue(sci.showScienceMetrics)
        assertFalse(sci.allowArcanaBridge)
        assertFalse(sci.allowAstrologyMetaphors)
        assertEquals(WavePoolKind.SCIENCE, LensManifest.wavePoolFor("SCIENCE"))

        val rhy = LensManifest.forModeKey("rhythm")
        assertEquals(WavePoolKind.RHYTHM, rhy.wavePool)
        assertFalse(rhy.allowArcanaBridge)

        val mys = LensManifest.forModeKey("MYSTIC")
        assertEquals(WavePoolKind.MYSTIC, mys.wavePool)
        assertTrue(mys.allowAstrologyMetaphors)
        assertTrue(mys.allowArcanaBridge)
        assertTrue(mys.allowIntuitionVocabulary)
        assertTrue(mys.forbidOfficeJargon)

        assertEquals("companion", CopySurface.COMPANION.key)
        assertTrue(mys.strictMysticPool && mys.forbidCoachingFocus)
        assertFalse(sci.strictMysticPool || rhy.strictMysticPool || sci.forbidCoachingFocus || rhy.forbidCoachingFocus)

        val built = DailyPersonalContextBuilder.build(
            personSeed = 1L, birthEpochDay = 8_000, localEpochDay = 20_000, phaseIndex = 2, lunarDay = 9,
            illumination = 0.5, daysToReturn = null, biorhythmSnapshot = null, windowKey = "MORNING_VECTOR",
            perceptionModeKey = "MYSTIC", voiceKey = "PRECISE", calibrationStateKey = null, dailyArcanaIndex = 7,
            softenVoice = true, dominantNoteStateKey = NoteEmotionalState.FATIGUE.name,
            daysSinceLastActive = 9, consecutiveMisses = 3, isSundayEvening = true,
        )
        assertEquals("mystic", built.perceptionModeKey)
        assertEquals("precise", built.voiceKey)
        assertEquals("morning_vector", built.windowKey)
        assertTrue(built.softenVoice && built.isSundayEvening)
        assertEquals("FATIGUE", built.dominantNoteStateKey)
        assertEquals(9, built.daysSinceLastActive)
        assertEquals(3, built.consecutiveMisses)

        val rhyBuilt = DailyPersonalContextBuilder.build(
            personSeed = 1L, birthEpochDay = 8_000, localEpochDay = 20_000, phaseIndex = 2, lunarDay = 9,
            illumination = 0.5, daysToReturn = null, biorhythmSnapshot = null, windowKey = "morning",
            perceptionModeKey = "RHYTHM", voiceKey = "warm", calibrationStateKey = null, dailyArcanaIndex = 16,
        )
        assertNull(rhyBuilt.dailyArcanaIndex)
        assertFalse(rhyBuilt.dailyArcanaIsCrisis)
        assertEquals(ToneRegister.PRECISE, CopyVoicePolicy.preferredToneForVoice("precise"))
        assertTrue(CopyVoicePolicy.isSharpDirective(CopySpeechForm.MICRO_ACTION, ToneRegister.FOCUSED, EnergyPolarity.STEADY))
        assertEquals(CopyVoicePolicy.SOFTEN_WARM_BIAS, CopyVoicePolicy.biasScore(null, ToneRegister.WARM, null, ToneRegister.FOCUSED, softenVoice = true), 1e-9)
        assertEquals(18, SalienceCompactLines.allRuLines.size)
        assertEquals(18, SalienceCompactLines.allEnLines.size)
        assertTrue((SalienceCompactLines.allRuLines + SalienceCompactLines.allEnLines).all { it.length <= 36 && '%' !in it && "дн." !in it })
        assertNotNull(SalienceCompactLines.evaluateCompact(baseCtx(consecutiveMisses = 3), isRu = true))
        val formatted = app.lunarium.ui.i18n.PushTemplateGuard.formatAstro(
            "{phase}. {day}-е лунные сутки.",
            app.lunarium.ui.i18n.PushAstronomyFacts(phaseIndex = 1, lunarDay = 3, illumPercent = 12, ageDays = 2.5, distanceKm = 384400, angularDiameterArcmin = 31.0),
            app.lunarium.ui.i18n.AppLanguage.RU,
        )
        assertTrue(formatted.startsWith("Растущий") || formatted.first().isUpperCase())
        assertTrue("3-и лунные сутки" in formatted)
    }
}
