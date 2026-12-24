package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.BiorhythmChannel
import app.lunarium.domain.astronomy.BreathingModeId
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
import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.companion.CompanionConversationBranchesRu
import app.lunarium.domain.companion.CompanionConversationOpeningsRu
import app.lunarium.domain.companion.CompanionCopyPoolsRu
import app.lunarium.domain.copy.CopyDayWindow
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.SalienceCompactLines
import app.lunarium.domain.copy.SalienceLinesRu
import app.lunarium.widget.WidgetPersonalCopyPools
import app.lunarium.widget.WidgetStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Companion to [RussianCopyLintTest]: enforces Carbon Medium §3 style anti-patterns across all
 * RU pools (incl. [SalienceCompactLines] & Mystic widget bodies) plus the full
 * `30 lunar days × 8 phases × {0,5,25,50,85,98,100}% × {PUSH_AM,PUSH_PM} × {SCIENCE,RHYTHM,MYSTIC}`
 * render matrix.
 */
class RussianCopyStyleAndMatrixLintTest {
    private data class Item(val src: String, val text: String, val isTemplate: Boolean = false)

    private val enRuCalqueRegex = Regex(
        """(?iu)(работает\s+на\s+\p{L}+|работает\s+как|(?<![\p{L}])считыва\p{L}*|эмоциональн\p{L}*\s+фон\p{L}*|физическ\p{L}*\s+запас\p{L}*|запас\p{L}*\s+(бодрост|движен|выносливост|энерги)\p{L}*|реальн\p{L}*\s+запас\p{L}*|ровн\p{L}*\s+подач\p{L}*\s+нагрузк\p{L}*|(?<![\p{L}])перезагрузк\p{L}*|инсайт|фидб[эе]к|майндсет|воркфлоу|чек-?ин|блок\p{L}*\s+работ\p{L}*|рабоч\p{L}*\s+контур\p{L}*|смен\p{L}*\s+картинк\p{L}*)""",
    )
    private val bureaucrateseRegex = Regex(
        """(?iu)(способству|обеспечива|осуществля|функциониру|триггер|ресурс|сфокусир|в\s+рамках\s+\p{L}+|без\s+потери\s+качества|ключев\p{L}*\s+задач\p{L}*\s+периода|данн(ый|ая|ое|ые|ого|ому|ым|ом)\s+(период|этап|цикл|день|режим|момент|случа|шаг))""",
    )
    private val coachingFocusRegex = Regex("""(?iu)(?<![\p{L}])фокус\p{L}*""")
    private val opticalContextRegex = Regex("""(?iu)(зрительн|оптич)""")
    private val brokenRussianIdioms = listOf(
        "зашёл в круг", "зашел в круг", "на одной руке", "встают в порядок",
        "задаёт начало", "задает начало", "пройдитесь неспешно свежим воздухом",
        "смещение сдвигает", "контрастнее полнолуния", "итоговые выводы", "формальных обменов",
    )
    private val taskIdLeakRegex = Regex("""(?<![A-Za-z0-9])K-\d{1,2}[a-z]?(?![A-Za-z0-9])""")
    private val lowercaseAfterNewlineRegex = Regex("""(?<!—)\n[а-яёa-z]""")
    private val badLunarDay3Regex = Regex("""(?iu)(?<![\p{L}\d])(?:3|23)-е\s+(?:лунн\p{L}*\s+)?сут\p{L}*""")
    private val unexpandedSlotRegex = Regex("""\{[a-zA-Z_][a-zA-Z0-9_]*\}""")
    private val decimalDotRegex = Regex("""(?<!\d)\d+\.\d+(?!\.\d)""")
    private val dateDotRegex = Regex("""\b\d{2}\.\d{2}\.\d{4}\b""")
    private val arcanaLeakRegex = Regex("""(?iu)(?<![\p{L}])(аркан\p{L}*|таро|arcana|tarot)(?![\p{L}])""")
    private val earthshineRegex = Regex("""(?iu)(пепельн|отражённ\p{L}*\s+земл|тёмная часть диска)""")
    private val terminatorRegex = Regex("""(?iu)(терминатор|лини\p{L}*\s+(света|тени)|границ\p{L}*\s+тени|длинные тени)""")

    private fun collectRuCorpus(): List<Item> = buildList {
        MyMoonVerdictPoolsRu.WAVES_PERSONAL.forEach { add(Item("Verdict.P/${it.id}", it.text)) }
        MyMoonVerdictPoolsRu.WAVES_SCIENCE.forEach { add(Item("Verdict.S/${it.id}", it.text)) }
        MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC.forEach { add(Item("Verdict.M/${it.id}", it.text)) }
        MyMoonVerdictPoolsRu.INSIGHTS.forEach { add(Item("Verdict.I/${it.id}", it.text)) }
        MyMoonVerdictPoolsRu.ACTIONS.forEach { add(Item("Verdict.A/${it.id}", it.text)) }
        MyMoonVerdictPoolsRu.JOURNAL_PROMPTS.forEach { add(Item("Verdict.J/${it.id}", it.text)) }
        val pp = PUSH_COPY_POOL_RU
        pp.personalTitles.forEach { add(Item("Push.pT/${it.id}", it.text)) }
        pp.personalBodies.forEach { add(Item("Push.pB/${it.id}", it.text)) }
        pp.scienceTitles.forEach { add(Item("Push.sT/${it.id}", it.text)) }
        pp.scienceBodies.forEach { add(Item("Push.sB/${it.id}", it.text, isTemplate = true)) }
        pp.eventTitles.forEach { add(Item("Push.eT/${it.id}", it.text)) }
        pp.eventBodies.forEach { add(Item("Push.eB/${it.id}", it.text, isTemplate = true)) }
        val wb = WidgetPersonalCopyPools.forLang(AppLanguage.RU)
        listOf(
            "hl" to wb.headlines, "mhl" to wb.mysticHeadlines, "rhl" to wb.returnHeadlines,
            "chl" to wb.criticalHeadlines, "phl" to wb.peakHeadlines, "cb" to wb.compactBodies,
            "eb" to wb.expandedBodies, "mcb" to wb.mysticCompactBodies, "meb" to wb.mysticExpandedBodies,
            "r0" to wb.return0Bodies, "r1" to wb.return1Bodies, "r2" to wb.return2Bodies,
            "crb" to wb.criticalBodies, "pkb" to wb.peakBodies, "shl" to wb.scienceHeadlines,
            "scb" to wb.scienceCompact, "seb" to wb.scienceExpanded,
        ).forEach { (k, list) -> list.forEach { add(Item("Widget.$k/${it.id}", it.text)) } }
        for (phase in 0..7) for (peak in listOf(false, true)) for (m in listOf(false, true)) {
            add(Item("WidgetStr/$phase/$peak/$m", WidgetStrings.personalStateLine(AppLanguage.RU, phase, peak, m)))
        }
        MyMoonThemesPools.allLines(AppLanguage.RU).forEach { add(Item("Themes/${it.id}", it.text)) }
        MyMoonDailyWhisperPools.linesFor(AppLanguage.RU).forEach { add(Item("Whispers/${it.id}", it.text)) }
        MyMoonHookAndBreathingPoolsRu.personalHeroHooks.forEach { add(Item("Hook.P/${it.id}", it.text)) }
        MyMoonHookAndBreathingPoolsRu.scienceHeroHooks.forEach { add(Item("Hook.S/${it.id}", it.text)) }
        MyMoonHookAndBreathingPoolsRu.breathingInvitations.forEach { add(Item("Breath/${it.id}", it.text)) }
        MyMoonHookAndBreathingPoolsRu.eveningEchoPrompts.forEach { add(Item("Echo/${it.id}", it.text)) }
        SalienceLinesRu.lines.forEach { (id, t) -> add(Item("Salience/$id", t)) }
        SalienceCompactLines.allRuLines.forEachIndexed { i, t -> add(Item("SalienceCompact/$i", t)) }
        for (v in GuidanceVoice.entries) {
            add(Item("Voice.t/$v", MyMoonK10gVoiceCopyRu.voiceTitle(v)))
            add(Item("Voice.d/$v", MyMoonK10gVoiceCopyRu.voiceDescription(v)))
            add(Item("Voice.p/$v", MyMoonK10gVoiceCopyRu.voicePreview(v)))
            add(Item("Voice.br/$v", MyMoonK10gVoiceCopyRu.breathingCardInvitation(v, ProfileGender.UNSPECIFIED)))
            add(Item("Voice.ec/$v", MyMoonK10gVoiceCopyRu.eveningEchoPromptText(EveningEchoVoicePrompt(v, ProfileGender.UNSPECIFIED, IntradayLunarWindow.EVENING_SHIFT, CalibrationStateTag.STEADY, "k"))))
            IntradayLunarWindow.entries.forEach { w ->
                add(Item("Voice.w/$w", MyMoonK10gVoiceCopyRu.windowTitle(w)))
                add(Item("Voice.h/$v/$w", MyMoonK10gVoiceCopyRu.heroHook(w, v, ProfileGender.UNSPECIFIED, 4)))
                add(Item("Voice.i/$v/$w", MyMoonK10gVoiceCopyRu.dailyImpulseText(v, w, 4, false, ProfileGender.UNSPECIFIED)))
            }
        }
        CalibrationStateTag.entries.forEach { add(Item("Cal.st/$it", MyMoonK10gCalibrationCopyRu.stateLabel(it))) }
        CalibrationAimTag.entries.forEach { add(Item("Cal.aim/$it", MyMoonK10gCalibrationCopyRu.aimLabel(it))) }
        CalibrationPressureTag.entries.forEach { add(Item("Cal.pr/$it", MyMoonK10gCalibrationCopyRu.pressureLabel(it))) }
        CalibrationNeedTag.entries.forEach { add(Item("Cal.nd/$it", MyMoonK10gCalibrationCopyRu.needLabel(it))) }
        CalibrationHorizon.entries.forEach { add(Item("Cal.hr/$it", MyMoonK10gCalibrationCopyRu.horizonLabel(it))) }
        MyMoonK10gCalibrationCopyRu.resonancePools.forEach { (k, l) -> l.forEach { add(Item("Cal.r/$k/${it.id}", it.text)) } }
        MyMoonK10gCalibrationCopyRu.trapPools.forEach { (k, l) -> l.forEach { add(Item("Cal.t/$k/${it.id}", it.text)) } }
        CycleStateAlignment.entries.forEach { al ->
            val snap = LunarCalibrationSnapshot("s", 0L, "2026-12-23", 1, 0, IntradayLunarWindow.MORNING_VECTOR, CalibrationStateTag.STEADY, CalibrationAimTag.MOVE_WORK, horizon = CalibrationHorizon.REST_OF_DAY)
            val m = CalibrationGuidanceModel(snap, al, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, BreathingModeId.CLEAR_FOCUS, "r", "t", "i", "p")
            add(Item("Cal.gr/$al", MyMoonK10gCalibrationCopyRu.guidanceResonance(m)))
            add(Item("Cal.gt/$al", MyMoonK10gCalibrationCopyRu.guidanceTrap(m)))
            add(Item("Cal.gi/$al", MyMoonK10gCalibrationCopyRu.guidanceIfThen(m)))
        }
        BiorhythmChannel.entries.forEach { ch ->
            listOf(-50, 0, 50).forEach { p -> add(Item("Bio/$ch/$p", MyMoonBiorhythmCopy.channelMeaning(ch, p, AppLanguage.RU))) }
            val syn = MyMoonBiorhythmCopy.synthesisText(ch, BiorhythmChannel.EMOTIONAL, 40, -10, 15, 15, AppLanguage.RU)
            add(Item("Bio.sl/$ch", syn.lead)); add(Item("Bio.sd/$ch", syn.detail))
        }
        arcanaBridgeLines(AppLanguage.RU).forEach { add(Item("Bridge/${it.id}", it.text)) }
        val wc = welcomeAndModeCopyFor(AppLanguage.RU)
        listOf(wc.welcomeTitle, wc.beat1Subtitle, wc.beat1PrimaryCta, wc.skipCta, wc.beat2Title, wc.invalidDateHint, wc.trustWhisper, wc.perceptionSectionTitle, wc.perceptionSectionSubtitle, wc.replayTitle, wc.replaySubtitle)
            .forEachIndexed { i, t -> add(Item("Welcome/$i", t)) }
        PerceptionMode.entries.forEach { m ->
            add(Item("Mode.l/$m", perceptionModeLabel(m, AppLanguage.RU)))
            add(Item("Mode.d/$m", perceptionModeDescription(m, AppLanguage.RU)))
        }
        val nc = notificationCopyFor(AppLanguage.RU)
        listOf(nc.sectionTitle, nc.masterLabel, nc.masterSubtitle, nc.leadLabel, nc.remindersOff, nc.permissionHint, nc.channelDesc, nc.dailyPersonalPureAstroBody, nc.dailyPersonalSymbolicBody, nc.secondImpulseLabel, nc.secondImpulseNotifTitle)
            .forEachIndexed { i, t -> add(Item("Notif/$i", t)) }
        LunarReminderCategory.entries.forEach { cat -> add(Item("Notif.b/$cat", nc.notificationBody(cat, 1_780_253_100_000L, 6, AppLanguage.RU))) }
        listOf(RU_STRINGS.offlineNote, RU_STRINGS.credit, RU_STRINGS.swipeIdle, RU_STRINGS.swipeDragging, RU_STRINGS.swipeReturning, RU_STRINGS.myMoonPreviewBody, RU_STRINGS.worldSub, RU_STRINGS.birthdayHint, RU_STRINGS.birthdayInvalid, RU_STRINGS.hapticsSubtitle)
            .forEachIndexed { i, t -> add(Item("Core.RU/$i", t)) }
        RU_STRINGS.birthdayLines.forEachIndexed { i, t -> add(Item("Core.RU.b/$i", t)) }
        RU_STRINGS.worldCards.forEachIndexed { i, (h, b) -> add(Item("Core.RU.w/$i", "$h\n$b")) }
        // Companion (K-08a) RU pools & UI labels
        val cmp = CompanionCopyPoolsRu.BUNDLE
        cmp.scenes.forEach { add(Item("Companion.scene/${it.id}", it.text)) }
        add(Item("Companion.awaken/flower", cmp.awakenFlower))
        add(Item("Companion.awaken/crystal", cmp.awakenCrystal))
        cmp.milestonesFlower.forEach { (s, t) -> add(Item("Companion.msFlower/$s", t)) }
        cmp.milestonesCrystal.forEach { (s, t) -> add(Item("Companion.msCrystal/$s", t)) }
        cmp.wakeFromSleep.forEachIndexed { i, t -> add(Item("Companion.wake/$i", t)) }
        cmp.patternTemplates.forEach { (k, t) -> add(Item("Companion.pattern/$k", t)) }
        add(Item("Companion.mirror", cmp.mirrorTemplate, isTemplate = true))
        cmp.matchResponses.forEach { (k, t) -> add(Item("Companion.matchResp/$k", t)) }
        cmp.moodChipLabels.forEach { (k, t) -> add(Item("Companion.moodChip/$k", t)) }
        cmp.matchVerdictLabels.forEach { (k, t) -> add(Item("Companion.verdict/$k", t)) }
        cmp.matchAxisLabels.forEach { (k, t) -> add(Item("Companion.axis/$k", t)) }
        cmp.archetypeLabels.forEach { (k, t) -> add(Item("Companion.archetype/$k", t)) }
        // Companion Wave 7A conversation openings & branches (RU)
        val op = CompanionConversationOpeningsRu.POOL
        op.timeLabels.forEach { (w, list) -> list.forEachIndexed { i, t -> add(Item("Conv.time/$w/$i", t)) } }
        op.phaseLabels.forEachIndexed { i, t -> add(Item("Conv.phase/$i", t)) }
        op.timeDistancePrefixes.forEachIndexed { i, t -> add(Item("Conv.dist/$i", t)) }
        op.freshHooks.forEach { add(Item("Conv.hook/${it.id}", it.text)) }
        op.recallTemplates.forEach { add(Item("Conv.recall/${it.id}", it.template, isTemplate = true)) }
        add(Item("Conv.noteRecall/flower", op.noteRecallFlower, isTemplate = true))
        add(Item("Conv.noteRecall/crystal", op.noteRecallCrystal, isTemplate = true))
        (op.turn1OptionsCalm + op.turn1OptionsTense).forEach { add(Item("Conv.t1Opt/${it.id}", it.label)) }
        add(Item("Conv.matchCheck", op.matchCheckPrompt))
        val br = CompanionConversationBranchesRu.POOL
        br.turn2Reactions.forEach { add(Item("Conv.t2/${it.id}", it.text)) }
        add(Item("Conv.contrast/flower", br.contrastFlower))
        add(Item("Conv.contrast/crystal", br.contrastCrystal))
        add(Item("Conv.silClose/flower", br.silenceCloseFlower))
        add(Item("Conv.silClose/crystal", br.silenceCloseCrystal))
        add(Item("Conv.unk/flower", br.unknownFallbackFlower))
        add(Item("Conv.unk/crystal", br.unknownFallbackCrystal))
        (br.turn2Options + br.unknownClarifyOptions).forEach { add(Item("Conv.t2Opt/${it.id}", it.label)) }
        br.turn3Closures.forEach { add(Item("Conv.t3/${it.id}", it.text)) }
    }

    @Test
    fun ruStyleAntiPatternsAndTaskIdLeaksAreZero() {
        val violations = mutableListOf<String>()
        val items = collectRuCorpus()
        assertTrue("Expected large RU style corpus, got ${items.size}", items.size >= 1500)
        for (item in items) {
            val t = item.text
            val lower = t.lowercase()
            enRuCalqueRegex.find(t)?.let { violations += "CALQUE(${it.value}) [${item.src}]: $t" }
            bureaucrateseRegex.find(t)?.let { violations += "BUREAU(${it.value}) [${item.src}]: $t" }
            if (coachingFocusRegex.containsMatchIn(t) && !opticalContextRegex.containsMatchIn(t)) {
                violations += "COACHING_FOCUS [${item.src}]: $t"
            }
            brokenRussianIdioms.forEach { id -> if (lower.contains(id)) violations += "IDIOM($id) [${item.src}]: $t" }
            taskIdLeakRegex.find(t)?.let { violations += "TASK_ID(${it.value}) [${item.src}]: $t" }
            if (lowercaseAfterNewlineRegex.containsMatchIn(t)) violations += "LOWER_AFTER_NL [${item.src}]: $t"
        }
        // Check key EN strings for task ID leaks (catches K-10 in EN_STRINGS.myMoonPreviewBody).
        val enChecks = listOf(EN_STRINGS.myMoonPreviewBody, EN_STRINGS.offlineNote, EN_STRINGS.birthdayHint)
        enChecks.forEachIndexed { i, s ->
            taskIdLeakRegex.find(s)?.let { violations += "EN_TASK_ID(${it.value}) [EN_STRINGS/$i]: $s" }
        }
        assertEquals(
            "RussianCopyStyleAndMatrixLintTest style violations (${violations.size}):\n" + violations.take(60).joinToString("\n"),
            0,
            violations.size,
        )
        println("RU_STYLE_LINT_OK items=${items.size}")
    }

    @Test
    fun fullPushRenderMatrix_30x8x7x2x3_zeroContradictionsLeaksOrGrammarBugs() {
        val illums = listOf(0, 5, 25, 50, 85, 98, 100)
        val surfaces = listOf(CopySurface.PUSH_AM, CopySurface.PUSH_PM)
        val modes = listOf(PerceptionMode.SCIENCE, PerceptionMode.RHYTHM, PerceptionMode.MYSTIC)
        val violations = mutableListOf<String>()
        var renders = 0
        for (lunarDay in 1..30) {
            for (phase in 0..7) {
                for (illum in illums) {
                    val astro = PushAstronomyFacts(
                        phaseIndex = phase, lunarDay = lunarDay, illumPercent = illum,
                        ageDays = (lunarDay - 1) + 0.4, distanceKm = 384_400,
                        angularDiameterArcmin = 31.2, elongationDeg = (phase * 45).coerceAtMost(180),
                    )
                    for (surface in surfaces) {
                        val expectedWin = if (surface == CopySurface.PUSH_AM) CopyDayWindow.MORNING_ONLY else CopyDayWindow.EVENING_ONLY
                        val forbiddenWin = if (surface == CopySurface.PUSH_AM) CopyDayWindow.EVENING_ONLY else CopyDayWindow.MORNING_ONLY
                        for (mode in modes) {
                            val epochDay = 20_000 + lunarDay * 13 + phase * 3 + illum
                            val ctx = DailyPersonalContext(
                                personSeed = 100L + lunarDay * 31L + phase * 7L + illum,
                                birthEpochDay = 9_000, localEpochDay = epochDay,
                                phaseIndex = phase, lunarDay = lunarDay, illumination = illum / 100.0,
                                daysToReturn = 14, physicalPct = 20, emotionalPct = 10, intellectualPct = 30,
                                physicalRising = true, emotionalRising = false, intellectualRising = true,
                                criticalChannels = emptySet(), dominantTrigger = CycleTrigger.SKY_PHASE,
                                polarity = EnergyPolarity.STEADY,
                                windowKey = if (surface == CopySurface.PUSH_AM) "morning" else "evening",
                                perceptionModeKey = mode.key, voiceKey = GuidanceVoice.WARM.key,
                                calibrationStateKey = null,
                                dailyArcanaIndex = if (mode == PerceptionMode.MYSTIC) lunarDay % 22 else null,
                                dailyArcanaIsCrisis = false,
                            )
                            val sel = PushCopyEngine.selectDailyPush(surface, ctx, mode, AppLanguage.RU, astro)
                            renders++
                            val mainBody = sel.body.substringBefore('\n')
                            val full = "${sel.title}\n${sel.body}"
                            val noDates = dateDotRegex.replace(full, "")
                            val tag = "d=$lunarDay p=$phase i=$illum% $surface $mode"
                            if (unexpandedSlotRegex.containsMatchIn(full)) violations += "SLOT [$tag]: $full"
                            if (badLunarDay3Regex.containsMatchIn(full)) violations += "ORD3 [$tag]: $full"
                            if (decimalDotRegex.containsMatchIn(noDates)) violations += "DEC_DOT [$tag]: $full"
                            if (taskIdLeakRegex.containsMatchIn(full)) violations += "TASK_ID [$tag]: $full"
                            if (lowercaseAfterNewlineRegex.containsMatchIn(sel.body)) violations += "LOWER_NL [$tag]: ${sel.body}"
                            val titleWin = PushTemplateGuard.inferDayWindow(sel.title)
                            val bodyWin = PushTemplateGuard.inferDayWindow(mainBody)
                            if (titleWin == forbiddenWin || bodyWin == forbiddenWin) {
                                violations += "DIURNAL($expectedWin) [$tag]: ${sel.title} | $mainBody"
                            }
                            if (mode != PerceptionMode.MYSTIC && arcanaLeakRegex.containsMatchIn(full)) {
                                violations += "ARCANA_LEAK [$tag]: $full"
                            }
                            if (mode == PerceptionMode.SCIENCE) {
                                if ((illum < 8 || illum > 94) && terminatorRegex.containsMatchIn(full)) {
                                    violations += "ASTRO_TERM [$tag]: $full"
                                }
                                if ((illum < 3 || illum > 42) && earthshineRegex.containsMatchIn(full)) {
                                    violations += "ASTRO_EARTH [$tag]: $full"
                                }
                                val phaseName = RU_STRINGS.phases[phase]
                                val phaseLower = phaseName.lowercase()
                                if (mainBody.startsWith(phaseLower) && phaseLower != phaseName) {
                                    violations += "LOWER_PHASE_START [$tag]: $mainBody"
                                }
                            }
                        }
                    }
                }
            }
        }
        assertEquals(30 * 8 * 7 * 2 * 3, renders)
        assertEquals(
            "Matrix lint violations (${violations.size}):\n" + violations.take(50).joinToString("\n"),
            0,
            violations.size,
        )
        println("PUSH_MATRIX_LINT_OK renders=$renders")
    }
}
