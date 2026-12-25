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
import app.lunarium.domain.astronomy.TarotArcanaSuit
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.companion.CompanionConversationBranchesRu
import app.lunarium.domain.companion.CompanionConversationOpeningsRu
import app.lunarium.domain.companion.CompanionCopyPoolsRu
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.SalienceLinesRu
import app.lunarium.widget.WidgetPersonalCopyPools
import app.lunarium.widget.WidgetStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * K-10m comprehensive Russian copy lint covering ALL RU pools and render matrices across the app.
 */
class RussianCopyLintTest {
    private data class Entry(val source: String, val text: String, val isMysticWave: Boolean = false, val isTarot: Boolean = false, val isAntiAdvice: Boolean = false, val isTemplate: Boolean = false)

    private val dveNonFemRegex = Regex("""(?iu)(?<![\p{L}])две\s+(?:обычных\s+недели|дня|раза|шага|часа|года|расклада|цикла|пункта|случая|месяца|вечера|утра|момента)(?![\p{L}])""")
    private val badLunarDay3Regex = Regex("""(?iu)(?<![\p{L}\d])(?:3|23)-е\s+лунн\p{L}*\s+сут\p{L}*""")
    private val decimalDotRegex = Regex("""(?<!\d)\d+\.\d+(?!\.\d)""")
    private val dateDotRegex = Regex("""\b\d{2}\.\d{2}\.\d{4}\b""")
    private val prepBeforeDateRegex = Regex("""(?iu)(?<![\p{L}])в\s+\d{2}[-.]\d{2}[-.]\d{4}\b""")
    private val nastupitZaRegex = Regex("""(?iu)наступит\s+за\s+""")
    private val capPoliteVyRegex = Regex("""(?<![\p{L}])(Вы|Ваш|Вашего|Ваше|Вашим|Вам|Вас|Ваши|Ваших|Вашу|Вашей)(?![\p{L}])""")
    private val offlineTypoRegex = Regex("""(?iu)оффлайн""")
    private val mascOnVyRegex = Regex("""(?iu)(самому\s+себе|должен\s+успеть|вы\s+сам(?![\p{L}])|вы\s+готов(?![\p{L}])|вы\s+устал(?![\p{L}])|вы\s+уверен(?![\p{L}]))""")
    private val dupWordRegex = Regex("""(?iu)(?<![\p{L}])(\p{L}{3,})\s+\1(?![\p{L}])""")
    private val unexpandedSlotRegex = Regex("""\{[a-zA-Z_][a-zA-Z0-9_]*\}""")
    private val badCombos = listOf("заметнее крупнее", "увеличенное стекло")
    private val officeJargonRegex = Regex("""(?iu)((?<![\p{L}])чат\p{L}*|созвон\p{L}*|почт\p{L}*|вкладк\p{L}*|письм\p{L}*|дедлайн\p{L}*|мессенджер\p{L}*)""")
    private val intuitionRegex = Regex("""(?iu)(чутьё|чутье|чутья|чутьём|интуици\p{L}*)""")
    private val leadingNeRegex = Regex("""(?iu)^\s*не\s+""")

    private fun sampleCtx(mode: PerceptionMode = PerceptionMode.MYSTIC, arcana: Int? = 0) = DailyPersonalContext(
        personSeed = 42L, birthEpochDay = 8_000, localEpochDay = 20_500, phaseIndex = 4,
        lunarDay = 15, illumination = 0.99, daysToReturn = 14, physicalPct = 20, emotionalPct = 10,
        intellectualPct = 30, physicalRising = true, emotionalRising = false, intellectualRising = true,
        criticalChannels = emptySet(), dominantTrigger = CycleTrigger.PHYSICAL, polarity = EnergyPolarity.RISE,
        windowKey = IntradayLunarWindow.MORNING_VECTOR.key, perceptionModeKey = mode.key,
        voiceKey = GuidanceVoice.WARM.key, calibrationStateKey = null,
        dailyArcanaIndex = arcana, dailyArcanaIsCrisis = false,
    )

    private fun collectAllRuEntries(): List<Entry> = buildList {
        // 1. Verdict pools
        MyMoonVerdictPoolsRu.WAVES_PERSONAL.forEach { add(Entry("Verdict.PERSONAL/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonVerdictPoolsRu.WAVES_SCIENCE.forEach { add(Entry("Verdict.SCIENCE/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC.forEach { add(Entry("Verdict.MYSTIC/${it.id}", it.text, isMysticWave = true, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonVerdictPoolsRu.INSIGHTS.forEach { add(Entry("Verdict.INSIGHTS/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonVerdictPoolsRu.ACTIONS.forEach { add(Entry("Verdict.ACTIONS/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonVerdictPoolsRu.JOURNAL_PROMPTS.forEach { add(Entry("Verdict.JOURNAL/${it.id}", it.text)) }

        // 2. Push pools
        val pp = PUSH_COPY_POOL_RU
        pp.personalTitles.forEach { add(Entry("Push.pTitle/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        pp.personalBodies.forEach { add(Entry("Push.pBody/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        pp.scienceTitles.forEach { add(Entry("Push.sTitle/${it.id}", it.text)) }
        pp.scienceBodies.forEach { add(Entry("Push.sBody/${it.id}", it.text, isTemplate = true)) }
        pp.eventTitles.forEach { add(Entry("Push.eTitle/${it.id}", it.text)) }
        pp.eventBodies.forEach { add(Entry("Push.eBody/${it.id}", it.text, isTemplate = true)) }
        val sampleFacts = PushAstronomyFacts(4, 15, 98, 14.5, 384_400, 31.2, 178)
        for (mode in listOf(PerceptionMode.SCIENCE, PerceptionMode.RHYTHM)) {
            val daily = PushCopyEngine.selectDailyPush(CopySurface.PUSH_AM, sampleCtx(mode, null), mode, AppLanguage.RU, sampleFacts)
            add(Entry("Push.renderedDaily/$mode.title", daily.title))
            add(Entry("Push.renderedDaily/$mode.body", daily.body))
        }
        val ncRender = notificationCopyFor(AppLanguage.RU)
        for (kind in PushEventKind.entries) {
            for (h in listOf(0, 1, 3, 6, 12, 24, 48)) {
                val ev = PushCopyEngine.selectEventPush(kind, 42L, 20_500 + h, PerceptionMode.SCIENCE, AppLanguage.RU, "31.05.2026, 18:45", ncRender.formatCountdownLead(h, AppLanguage.RU))
                add(Entry("Push.renderedEv/$kind/$h.title", ev.title))
                add(Entry("Push.renderedEv/$kind/$h.body", ev.body))
            }
        }

        // 3. Widget pools + WidgetStrings state matrix
        val wb = WidgetPersonalCopyPools.forLang(AppLanguage.RU)
        listOf(
            "hl" to wb.headlines, "mhl" to wb.mysticHeadlines, "rhl" to wb.returnHeadlines,
            "chl" to wb.criticalHeadlines, "phl" to wb.peakHeadlines, "cb" to wb.compactBodies,
            "eb" to wb.expandedBodies, "r0" to wb.return0Bodies, "r1" to wb.return1Bodies,
            "r2" to wb.return2Bodies, "crb" to wb.criticalBodies, "pkb" to wb.peakBodies,
            "shl" to wb.scienceHeadlines, "scb" to wb.scienceCompact, "seb" to wb.scienceExpanded,
        ).forEach { (tag, list) ->
            list.forEach { add(Entry("Widget.$tag/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        }
        for (phase in 0..7) {
            for (isPeak in listOf(false, true)) {
                for (isMystic in listOf(false, true)) {
                    add(Entry("WidgetStrings.state/$phase/$isPeak/$isMystic", WidgetStrings.personalStateLine(AppLanguage.RU, phase, isPeak, isMystic)))
                }
            }
        }

        // 4. Themes & Whispers & Hook/Breathing
        MyMoonThemesPools.allLines(AppLanguage.RU).forEach { add(Entry("Themes/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonDailyWhisperPools.linesFor(AppLanguage.RU).forEach { add(Entry("Whispers/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonHookAndBreathingPoolsRu.personalHeroHooks.forEach { add(Entry("Hook.personal/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonHookAndBreathingPoolsRu.scienceHeroHooks.forEach { add(Entry("Hook.science/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonHookAndBreathingPoolsRu.breathingInvitations.forEach { add(Entry("Breathing/${it.id}", it.text, isAntiAdvice = it.form == CopySpeechForm.ANTI_ADVICE)) }
        MyMoonHookAndBreathingPoolsRu.eveningEchoPrompts.forEach { add(Entry("Echo/${it.id}", it.text)) }

        // 5. Voice copy
        for (v in GuidanceVoice.entries) {
            add(Entry("Voice.title/$v", MyMoonK10gVoiceCopyRu.voiceTitle(v)))
            add(Entry("Voice.desc/$v", MyMoonK10gVoiceCopyRu.voiceDescription(v)))
            add(Entry("Voice.preview/$v", MyMoonK10gVoiceCopyRu.voicePreview(v)))
            add(Entry("Voice.breath/$v", MyMoonK10gVoiceCopyRu.breathingCardInvitation(v, ProfileGender.UNSPECIFIED)))
            add(Entry("Voice.echo/$v", MyMoonK10gVoiceCopyRu.eveningEchoPromptText(EveningEchoVoicePrompt(v, ProfileGender.UNSPECIFIED, IntradayLunarWindow.EVENING_SHIFT, CalibrationStateTag.STEADY, "k"))))
            for (w in IntradayLunarWindow.entries) {
                add(Entry("Voice.win/$w", MyMoonK10gVoiceCopyRu.windowTitle(w)))
                add(Entry("Voice.hook/$v/$w", MyMoonK10gVoiceCopyRu.heroHook(w, v, ProfileGender.UNSPECIFIED, 4)))
                add(Entry("Voice.imp/$v/$w", MyMoonK10gVoiceCopyRu.dailyImpulseText(v, w, 4, false, ProfileGender.UNSPECIFIED)))
            }
        }

        // 6. Calibration
        CalibrationStateTag.entries.forEach { add(Entry("Cal.state/$it", MyMoonK10gCalibrationCopyRu.stateLabel(it))) }
        CalibrationAimTag.entries.forEach { add(Entry("Cal.aim/$it", MyMoonK10gCalibrationCopyRu.aimLabel(it))) }
        CalibrationPressureTag.entries.forEach { add(Entry("Cal.press/$it", MyMoonK10gCalibrationCopyRu.pressureLabel(it))) }
        CalibrationNeedTag.entries.forEach { add(Entry("Cal.need/$it", MyMoonK10gCalibrationCopyRu.needLabel(it))) }
        CalibrationHorizon.entries.forEach { add(Entry("Cal.hor/$it", MyMoonK10gCalibrationCopyRu.horizonLabel(it))) }
        MyMoonK10gCalibrationCopyRu.sliderLabels().let { (a, b, c) -> listOf(a, b, c).forEachIndexed { i, t -> add(Entry("Cal.slider/$i", t)) } }
        MyMoonK10gCalibrationCopyRu.resonancePools.forEach { (k, v) -> v.forEach { add(Entry("Cal.res/$k/${it.id}", it.text)) } }
        MyMoonK10gCalibrationCopyRu.trapPools.forEach { (k, v) -> v.forEach { add(Entry("Cal.trap/$k/${it.id}", it.text)) } }
        for (al in CycleStateAlignment.entries) {
            val snap = LunarCalibrationSnapshot("s", 0L, "2026-12-23", 1, 0, IntradayLunarWindow.MORNING_VECTOR, CalibrationStateTag.STEADY, CalibrationAimTag.MOVE_WORK, horizon = CalibrationHorizon.REST_OF_DAY)
            val m = CalibrationGuidanceModel(snap, al, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, BreathingModeId.CLEAR_FOCUS, "r", "t", "i", "p")
            add(Entry("Cal.gRes/$al", MyMoonK10gCalibrationCopyRu.guidanceResonance(m)))
            add(Entry("Cal.gTrap/$al", MyMoonK10gCalibrationCopyRu.guidanceTrap(m)))
            add(Entry("Cal.gIfThen/$al", MyMoonK10gCalibrationCopyRu.guidanceIfThen(m)))
        }

        // 7. Biorhythm & Myths
        for (ch in BiorhythmChannel.entries) {
            for (pct in listOf(-50, 0, 50)) {
                add(Entry("Bio.ch/$ch/$pct", MyMoonBiorhythmCopy.channelMeaning(ch, pct, AppLanguage.RU)))
            }
            val syn = MyMoonBiorhythmCopy.synthesisText(ch, BiorhythmChannel.EMOTIONAL, 40, -10, 15, 15, AppLanguage.RU)
            add(Entry("Bio.synLead/$ch", syn.lead))
            add(Entry("Bio.synDet/$ch", syn.detail))
        }
        listOf(
            MyMoonK10gMythsRuPart1.ENTRIES, MyMoonK10gMythsRuPart2.ENTRIES,
            MyMoonK10gMythsRuPart3.ENTRIES, MyMoonK10gMythsRuPart4.ENTRIES,
        ).forEachIndexed { part, map ->
            map.forEach { (id, m) ->
                add(Entry("Myth$part/$id.title", m.title))
                add(Entry("Myth$part/$id.culture", m.culture))
                add(Entry("Myth$part/$id.teaser", m.teaser))
                add(Entry("Myth$part/$id.full", m.fullStory))
                add(Entry("Myth$part/$id.refl", m.reflection))
            }
        }

        // 8. Arcana bridges (all 22) & Tarot spread matrix
        arcanaBridgeLines(AppLanguage.RU).forEach { add(Entry("ArcanaBridge/${it.id}", it.text, isTarot = true)) }
        for (i in 0 until 22) {
            selectBridge(i, PerceptionMode.MYSTIC, sampleCtx(PerceptionMode.MYSTIC, i), AppLanguage.RU)?.let {
                add(Entry("ArcanaBridge.sel/$i", it.text, isTarot = true))
            }
            val card = TarotCardMeta(i, "major_$i", if (i < 10) "0$i" else "$i", TarotArcanaSuit.MAJOR, TarotElement.entries[i % 4], TarotLunarWave.entries[i % 4], "moon")
            val ref = TarotRefractionResult(card, TarotLunarWave.entries[i % 4], 15, 72, i % 2 == 1, TarotReadingStyle.ARCHETYPAL, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, null, 60, true)
            add(Entry("Tarot.underMoon/$i", LunarTarotSpreadCopyRu.underTodaysMoonDirected(ref, 42L, 20_500).text, isTarot = true))
            add(Entry("Tarot.voiceLead/$i", LunarTarotSpreadCopyRu.voiceFramingLeadDirected(GuidanceVoice.entries[i % 3], i, i % 2 == 1, 42L, 20_500).text, isTarot = true))
        }
        TarotSpreadKind.entries.forEach { kind ->
            val m = LunarTarotCopy.spreadMeta(kind, AppLanguage.RU)
            add(Entry("Tarot.spreadMeta/$kind", "${m.title} — ${m.subtitle}", isTarot = true))
        }

        // 9. Salience & Welcome/Mode (all 30 lunar days)
        SalienceLinesRu.lines.forEach { (id, text) -> add(Entry("Salience/$id", text)) }
        val wc = welcomeAndModeCopyFor(AppLanguage.RU)
        listOf(wc.welcomeTitle, wc.beat1Subtitle, wc.beat1PrimaryCta, wc.skipCta, wc.beat2Title, wc.invalidDateHint, wc.trustWhisper, wc.perceptionSectionTitle, wc.perceptionSectionSubtitle, wc.replayTitle, wc.replaySubtitle)
            .forEachIndexed { i, t -> add(Entry("Welcome/$i", t)) }
        PerceptionMode.entries.forEach { m ->
            add(Entry("Mode.lbl/$m", perceptionModeLabel(m, AppLanguage.RU)))
            add(Entry("Mode.desc/$m", perceptionModeDescription(m, AppLanguage.RU)))
        }
        for (d in 1..30) {
            add(Entry("LunarDay/$d", birthLunarDayRevealLabel(d, AppLanguage.RU)))
        }

        // 10. Notifications (0, 1, 3, 6, 12, 24, 48 h) & Help & Core
        val nc = notificationCopyFor(AppLanguage.RU)
        listOf(nc.sectionTitle, nc.masterLabel, nc.masterSubtitle, nc.leadLabel, nc.remindersOff, nc.permissionHint, nc.channelDesc, nc.dailyPersonalPureAstroBody, nc.dailyPersonalSymbolicBody)
            .forEachIndexed { i, t -> add(Entry("Notif.static/$i", t)) }
        val sampleMs = 1_780_253_100_000L // 2026-05-31 18:45 UTC
        for (h in listOf(0, 1, 3, 6, 12, 24, 48)) {
            add(Entry("Notif.lead/$h", nc.formatLead(h, AppLanguage.RU)))
            add(Entry("Notif.cd/$h", nc.formatCountdownLead(h, AppLanguage.RU)))
            for (cat in LunarReminderCategory.entries) {
                add(Entry("Notif.body/$cat/$h", nc.notificationBody(cat, sampleMs, h, AppLanguage.RU)))
            }
        }
        ModalHelpTopic.entries.forEach { t ->
            val sp = LunariumModalHelpCopy.spec(t, AppLanguage.RU)
            add(Entry("Help/$t.title", sp.title))
            add(Entry("Help/$t.body", sp.body))
        }
        val core = RU_STRINGS
        listOf(core.offlineNote, core.credit, core.swipeIdle, core.swipeDragging, core.swipeReturning, core.myMoonPreviewBody, core.worldSub, core.birthdayHint, core.birthdayInvalid, core.hapticsSubtitle)
            .forEachIndexed { i, t -> add(Entry("Core/$i", t)) }
        core.birthdayLines.forEachIndexed { i, t -> add(Entry("Core.bday/$i", t)) }
        core.facts.forEachIndexed { i, t -> add(Entry("Core.fact/$i", t)) }
        core.worldCards.forEachIndexed { i, (h, b) -> add(Entry("Core.wc/$i", "$h — $b")) }

        // 11. Companion (K-08a) full-day scenes, milestones, wake, combinatorics, match & UI labels
        val cmp = CompanionCopyPoolsRu.BUNDLE
        cmp.scenes.forEach { add(Entry("Companion.scene/${it.id}", it.text, isMysticWave = it.isMysticOnly)) }
        add(Entry("Companion.awaken/flower", cmp.awakenFlower))
        add(Entry("Companion.awaken/crystal", cmp.awakenCrystal))
        cmp.milestonesFlower.forEach { (s, t) -> add(Entry("Companion.msFlower/$s", t)) }
        cmp.milestonesCrystal.forEach { (s, t) -> add(Entry("Companion.msCrystal/$s", t)) }
        cmp.wakeFromSleep.forEachIndexed { i, t -> add(Entry("Companion.wake/$i", t)) }
        cmp.patternTemplates.forEach { (k, t) -> add(Entry("Companion.pattern/$k", t)) }
        add(Entry("Companion.mirror", cmp.mirrorTemplate, isTemplate = true))
        cmp.matchResponses.forEach { (k, t) -> add(Entry("Companion.matchResp/$k", t)) }
        cmp.moodChipLabels.forEach { (k, t) -> add(Entry("Companion.moodChip/$k", t)) }
        cmp.matchVerdictLabels.forEach { (k, t) -> add(Entry("Companion.verdict/$k", t)) }
        cmp.matchAxisLabels.forEach { (k, t) -> add(Entry("Companion.axis/$k", t)) }
        cmp.archetypeLabels.forEach { (k, t) -> add(Entry("Companion.archetype/$k", t)) }

        // 12. Companion Wave 7A conversation openings & branches (RU)
        val op = CompanionConversationOpeningsRu.POOL
        op.timeLabels.forEach { (w, list) -> list.forEachIndexed { i, t -> add(Entry("Conv.time/$w/$i", t)) } }
        op.phaseLabels.forEachIndexed { i, t -> add(Entry("Conv.phase/$i", t)) }
        op.timeDistancePrefixes.forEachIndexed { i, t -> add(Entry("Conv.dist/$i", t)) }
        op.freshHooks.forEach { add(Entry("Conv.hook/${it.id}", it.text, isMysticWave = it.isMysticOnly)) }
        op.recallTemplates.forEach { add(Entry("Conv.recall/${it.id}", it.template, isTemplate = true)) }
        add(Entry("Conv.noteRecall/flower", op.noteRecallFlower, isTemplate = true))
        add(Entry("Conv.noteRecall/crystal", op.noteRecallCrystal, isTemplate = true))
        (op.turn1OptionsCalm + op.turn1OptionsTense).forEach { add(Entry("Conv.t1Opt/${it.id}", it.label)) }
        CompanionConversationOpeningsRu.SCENARIOS.forEach { sc ->
            add(Entry("Conv.scenario/${sc.id}", sc.question))
            sc.options.forEach { add(Entry("Conv.scOpt/${it.id}", it.label)) }
        }
        add(Entry("Conv.matchCheck", op.matchCheckPrompt))
        val br = CompanionConversationBranchesRu.POOL
        br.turn2Reactions.forEach { add(Entry("Conv.t2/${it.id}", it.text)) }
        add(Entry("Conv.contrast/flower", br.contrastFlower))
        add(Entry("Conv.contrast/crystal", br.contrastCrystal))
        add(Entry("Conv.silClose/flower", br.silenceCloseFlower))
        add(Entry("Conv.silClose/crystal", br.silenceCloseCrystal))
        add(Entry("Conv.unk/flower", br.unknownFallbackFlower))
        add(Entry("Conv.unk/crystal", br.unknownFallbackCrystal))
        (br.turn2Options + br.unknownClarifyOptions).forEach { add(Entry("Conv.t2Opt/${it.id}", it.label)) }
        br.turn3Closures.forEach { add(Entry("Conv.t3/${it.id}", it.text)) }
    }

    private fun checkEntry(e: Entry, violations: MutableList<String>) {
        val text = e.text
        val lower = text.lowercase()
        val noDates = dateDotRegex.replace(text, "")
        if (dveNonFemRegex.containsMatchIn(text)) violations += "DVE_NON_FEM [${e.source}]: $text"
        if (badLunarDay3Regex.containsMatchIn(text)) violations += "LUNAR_DAY_3E [${e.source}]: $text"
        if (decimalDotRegex.containsMatchIn(noDates)) violations += "DECIMAL_DOT [${e.source}]: $text"
        if (prepBeforeDateRegex.containsMatchIn(text)) violations += "PREP_BEFORE_DATE [${e.source}]: $text"
        if (nastupitZaRegex.containsMatchIn(text)) violations += "NASTUPIT_ZA [${e.source}]: $text"
        if (capPoliteVyRegex.containsMatchIn(text)) {
            val hit = capPoliteVyRegex.findAll(text).firstOrNull { m ->
                val before = text.substring(0, m.range.first).trimEnd()
                before.isNotEmpty() && before.last() !in setOf('.', '!', '?', '«', '"', '—', ':', '\n')
            }
            if (hit != null) violations += "CAP_VY(${hit.value}) [${e.source}]: $text"
        }
        if (offlineTypoRegex.containsMatchIn(text)) violations += "OFFLAIN_TYPO [${e.source}]: $text"
        if (mascOnVyRegex.containsMatchIn(text)) violations += "MASC_ON_VY [${e.source}]: $text"
        if (dupWordRegex.containsMatchIn(text)) violations += "DUP_WORD [${e.source}]: $text"
        badCombos.forEach { if (lower.contains(it)) violations += "BAD_COMBO($it) [${e.source}]: $text" }
        if (!e.isTemplate && unexpandedSlotRegex.containsMatchIn(text)) violations += "UNEXPANDED_SLOT [${e.source}]: $text"
        if (e.isMysticWave && officeJargonRegex.containsMatchIn(text)) violations += "MYSTIC_OFFICE_JARGON [${e.source}]: $text"
        val checkIntuition = e.source.startsWith("Widget") || e.source.startsWith("Push") || e.source.startsWith("Verdict.PERSONAL") || e.source.startsWith("Verdict.SCIENCE")
        if (!e.isTarot && checkIntuition && intuitionRegex.containsMatchIn(text)) {
            violations += "INTUITION_OUTSIDE_TAROT [${e.source}]: $text"
        }
    }

    @Test
    fun allRuCopyPoolsAndMatricesPassRussianLint() {
        val entries = collectAllRuEntries()
        assertTrue("Expected large RU corpus, got ${entries.size}", entries.size >= 1000)

        val violations = mutableListOf<String>()
        entries.forEach { checkEntry(it, violations) }

        val antiLines = entries.filter { it.isAntiAdvice }
        val neLeading = antiLines.count { leadingNeRegex.containsMatchIn(it.text) }
        val neRatio = if (antiLines.isEmpty()) 0.0 else neLeading.toDouble() / antiLines.size.toDouble()
        if (neRatio > 0.35) {
            violations += "ANTI_ADVICE leading 'Не ' ratio ${(neRatio * 100).toInt()}% ($neLeading/${antiLines.size}) > 35%"
        }

        // Verify 3-и and 23-и specifically.
        assertTrue(birthLunarDayRevealLabel(3, AppLanguage.RU).contains("3-и"))
        assertTrue(birthLunarDayRevealLabel(23, AppLanguage.RU).contains("23-и"))

        assertEquals(
            "RussianCopyLintTest found ${violations.size} violation(s):\n" + violations.take(50).joinToString("\n"),
            0,
            violations.size,
        )
        println("RUSSIAN_COPY_LINT_OK entries=${entries.size} anti_ne=$neLeading/${antiLines.size} (${"%.1f".format(neRatio * 100)}%)")
    }
}
