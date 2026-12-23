package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.DailyVerdictTone
import app.lunarium.domain.astronomy.LensVerdictComputation
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.domain.copy.CopyHash
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CopyVoicePolicy
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.domain.copy.WavePoolKind

data class VerdictThreePartCopy(
    val waveTitle: String,
    val waveBody: String,
    val blindSpotTitle: String,
    val blindSpotBody: String,
    val doTitle: String,
    val doBody: String,
    val dontTitle: String,
    val dontBody: String,
)

/** Structured Level-2 Verdict output routed through [CopySelector.selectWeighted]. */
data class DirectedVerdictSelection(
    val variantIds: List<String>,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
    val wave: String,
    val insight: String,
    val action: String,
    val arcanaBridge: String? = null,
)

/** Selected daily journal reflection prompt (`CopySurface.JOURNAL`). */
data class JournalPromptSelection(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

object MyMoonK10cVerdictCopy {
    private const val ALT_SALT = 0x51A7_E9C3L
    private const val INSIGHT_SALT = 0x1029_3847L
    private const val ACTION_SALT = 0x7F6E_5D4CL

    /**
     * Level-2 compositional Verdict backed by [CopySelector.selectWeighted].
     * [arcanaBridge] is populated ONLY in [PerceptionMode.MYSTIC] via [selectBridge] and is
     * strictly `null` in SCIENCE and RHYTHM. [alternateAngle] shifts seed salt and excludes
     * primary IDs/form so the daily "Another angle" button always delivers a fresh perspective.
     */
    fun selectVerdictDirected(
        context: DailyPersonalContext,
        lang: AppLanguage,
        mode: PerceptionMode = PerceptionMode.fromKey(context.perceptionModeKey),
        alternateAngle: Boolean = false,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
        dominantNoteAxis: LifeAxis? = null,
    ): DirectedVerdictSelection {
        val isScience = LensManifest.forMode(mode).wavePool == WavePoolKind.SCIENCE
        val voiceSalt = CopyVoicePolicy.voiceSalt(context.voiceKey)
        val modeVoiceSalt = CopyHash.combine(CopyHash.fnv1a64(mode.key), voiceSalt)
        val preferredTone = if (isScience) null else CopyVoicePolicy.preferredToneForVoice(context.voiceKey)
        val soften = !isScience && context.softenVoice
        val preferredPolarity = if (isScience) null else context.polarity
        val targetDayWindow = CopyVoicePolicy.dayWindowForKey(context.windowKey)
        val pos = context.localEpochDay.toLong().coerceAtLeast(0L)
        fun pickSlot(pool: List<TaggedCopyLine>, slotSalt: Long, extraRecent: Set<String>, extraAvoid: Set<CopySpeechForm>): TaggedCopyLine {
            val seed = CopySeed.surfaceSeed(context.personSeed, CopySurface.VERDICT, context.localEpochDay, CopyHash.combine(modeVoiceSalt, slotSalt))
            val idx = CopySelector.selectWeighted(
                candidates = pool, idOf = { it.id }, formOf = { it.form }, allowed = { true },
                seed = seed, position = pos, recentIds = extraRecent, avoidForms = extraAvoid,
                axisOf = { it.axis }, toneOf = { it.tone }, triggerOf = { it.trigger },
                polarityOf = { it.polarity }, dayWindowOf = { it.dayWindow },
                learning = if (isScience) null else learning,
                recentForms14d = recentForms14d, recentAxes14d = recentAxes14d,
                total14d = total14d, isCrisisContext = !isScience && context.dailyArcanaIsCrisis,
                preferredTone = preferredTone, softenVoice = soften,
                dominantNoteAxis = if (isScience) null else dominantNoteAxis,
                preferredPolarity = preferredPolarity, targetDayWindow = targetDayWindow,
            )
            return pool[idx]
        }
        val waves = wavesFor(lang, mode)
        val insights = insightsFor(lang)
        val actions = actionsFor(lang)
        val w0 = pickSlot(waves, 0L, recentIds, avoidForms)
        val i0 = pickSlot(insights, INSIGHT_SALT, recentIds, avoidForms + w0.form)
        val a0 = pickSlot(actions, ACTION_SALT, recentIds, avoidForms + w0.form + i0.form)
        val (w, ins, act) = if (!alternateAngle) Triple(w0, i0, a0) else {
            val altRecent = recentIds + setOf(w0.id, i0.id, a0.id)
            val w1 = pickSlot(waves, ALT_SALT, altRecent, avoidForms + w0.form)
            val i1 = pickSlot(insights, INSIGHT_SALT xor ALT_SALT, altRecent, avoidForms + i0.form + w1.form)
            val a1 = pickSlot(actions, ACTION_SALT xor ALT_SALT, altRecent, avoidForms + a0.form + w1.form)
            Triple(w1, i1, a1)
        }
        val bridge = if (LensManifest.forMode(mode).allowArcanaBridge) {
            selectBridge(context.dailyArcanaIndex, mode, context, lang, recentIds, avoidForms, learning)?.text
        } else null
        return DirectedVerdictSelection(listOf(w.id, ins.id, act.id), w.form, w.axis, w.tone, w.text, ins.text, act.text, bridge)
    }

    fun selectJournalPrompt(
        context: DailyPersonalContext,
        lang: AppLanguage,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
    ): JournalPromptSelection {
        val pool = journalPromptsFor(lang)
        val seed = CopySeed.surfaceSeed(context.personSeed, CopySurface.JOURNAL, context.localEpochDay, CopyHash.fnv1a64(context.voiceKey))
        val pick = pool[
            CopySelector.selectWeighted(
                candidates = pool, idOf = { it.id }, formOf = { it.form }, allowed = { true },
                seed = seed, position = context.localEpochDay.toLong().coerceAtLeast(0L),
                recentIds = recentIds, avoidForms = avoidForms, axisOf = { it.axis }, toneOf = { it.tone },
                learning = learning, isCrisisContext = context.dailyArcanaIsCrisis,
            ),
        ]
        return JournalPromptSelection(pick.id, pick.text, pick.form, pick.axis, pick.tone)
    }

    /** Legacy 3-part Verdict facade kept backward-compatible, now backed by the 54-item Level-2 pools. */
    fun buildVerdictThreePart(
        lang: AppLanguage,
        @Suppress("UNUSED_PARAMETER") gender: ProfileGender,
        comp: LensVerdictComputation,
        pureAstronomy: Boolean,
    ): VerdictThreePartCopy {
        val mode = if (pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM
        val waves = wavesFor(lang, mode)
        val insights = insightsFor(lang)
        val actions = actionsFor(lang)
        val lensBase = comp.lens.ordinal * 9
        val w = waves[(lensBase + comp.waveIndex + comp.tone.ordinal * 3) % waves.size].text
        val blind = insights[(lensBase + comp.blindSpotIndex + 1) % insights.size].text
        val doStr = actions[(lensBase + comp.doIndex) % actions.size].text
        val dontPool = actions.filter { it.form == CopySpeechForm.ANTI_ADVICE }.ifEmpty { actions }
        val dontStr = dontPool[(comp.lens.ordinal * 2 + comp.dontIndex) % dontPool.size].text
        return if (lang == AppLanguage.RU) {
            val lead = when (comp.tone) {
                DailyVerdictTone.RADIANT_FLOW -> "Ясный поток"
                DailyVerdictTone.FOCUSED_MOMENTUM -> "Тонус собранный"
                DailyVerdictTone.BALANCED_HARMONY -> "Темп ровный"
                DailyVerdictTone.GENTLE_REFLECTION -> "Бережный ритм"
            }
            VerdictThreePartCopy("Настрой дня", "$lead. $w", "Слепая зона дня", blind, "✓ Лучше поддержать", doStr, "✕ Стоит отложить", dontStr)
        } else {
            val lead = when (comp.tone) {
                DailyVerdictTone.RADIANT_FLOW -> "Clear flow"
                DailyVerdictTone.FOCUSED_MOMENTUM -> "Focused momentum"
                DailyVerdictTone.BALANCED_HARMONY -> "Balanced pace"
                DailyVerdictTone.GENTLE_REFLECTION -> "Gentle pacing"
            }
            VerdictThreePartCopy("Tone of the Day", "$lead. $w", "Blind Spot", blind, "✓ Worth supporting", doStr, "✕ Better to postpone", dontStr)
        }
    }

    fun dialogueChipsFor(lang: AppLanguage, lens: VerdictFocusLens): List<String> = when (lang) {
        AppLanguage.RU -> when (lens) {
            VerdictFocusLens.GENERAL -> listOf("Главный акцент", "Общая картина", "Точка опоры", "Где осторожнее")
            VerdictFocusLens.WORK -> listOf("Главный приоритет", "Общая картина", "Шансы на успех", "Риск не сделать")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Тёплый разговор", "Личные границы", "Точка сближения", "Чего избежать")
            VerdictFocusLens.ENERGY -> listOf("Восстановить силы", "Пик активности", "Где взять ресурс", "Что утомляет")
        }
        AppLanguage.EN -> when (lens) {
            VerdictFocusLens.GENERAL -> listOf("Main priority", "Big picture", "Window of luck", "Where to pause")
            VerdictFocusLens.WORK -> listOf("Key priority", "Big picture", "Odds of success", "Risk of delay")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Warm talk", "Clear boundaries", "Shared ground", "What to avoid")
            VerdictFocusLens.ENERGY -> listOf("Restore stamina", "Peak window", "Energy boost", "What drains it")
        }
    }

    fun dailyIntrigueLine(
        lang: AppLanguage,
        @Suppress("UNUSED_PARAMETER") gender: ProfileGender,
        index: Int,
    ): String {
        val idx = ((index % 6) + 6) % 6
        val list = if (lang == AppLanguage.EN) EN_INTRIGUE else RU_INTRIGUE
        return list[idx]
    }

    /** Delegates cleanly to [selectBridge] from `ArcanaDailyBridge.kt` (single Arcana bridge source). */
    fun tarotMysticDetail(
        lang: AppLanguage,
        @Suppress("UNUSED_PARAMETER") gender: ProfileGender,
        arcanaIndex: Int,
    ): String {
        val idx = ((arcanaIndex % 22) + 22) % 22
        val ctx = DailyPersonalContext(
            personSeed = idx.toLong(),
            birthEpochDay = null,
            localEpochDay = 0,
            phaseIndex = 0,
            lunarDay = 1,
            illumination = 0.0,
            daysToReturn = null,
            physicalPct = 0,
            emotionalPct = 0,
            intellectualPct = 0,
            physicalRising = false,
            emotionalRising = false,
            intellectualRising = false,
            criticalChannels = emptySet(),
            dominantTrigger = CycleTrigger.SKY_PHASE,
            polarity = EnergyPolarity.STEADY,
            windowKey = "legacy",
            perceptionModeKey = PerceptionMode.MYSTIC.key,
            voiceKey = "warm",
            calibrationStateKey = null,
            dailyArcanaIndex = idx,
            dailyArcanaIsCrisis = idx in setOf(13, 15, 16),
        )
        return selectBridge(idx, PerceptionMode.MYSTIC, ctx, lang)?.text.orEmpty()
    }

    fun journalReflectionPrompt(
        lang: AppLanguage,
        @Suppress("UNUSED_PARAMETER") gender: ProfileGender,
        phaseIndex: Int,
        lens: VerdictFocusLens,
    ): String {
        val pool = journalPromptsFor(lang)
        val normPhase = ((phaseIndex % 8) + 8) % 8
        return pool[(normPhase * 4 + lens.ordinal) % pool.size].text
    }

    fun patternEnergySummary(lang: AppLanguage, @Suppress("UNUSED_PARAMETER") gender: ProfileGender, phaseName: String, sharePercent: Int): String =
        if (lang == AppLanguage.EN) "Highest energy & inspiration clustered under $phaseName ($sharePercent% of peak entries)."
        else "Чаще всего подъём и вдохновение приходили в фазу «$phaseName» ($sharePercent%)."

    fun patternCalmSummary(lang: AppLanguage, @Suppress("UNUSED_PARAMETER") gender: ProfileGender, phaseName: String, sharePercent: Int): String =
        if (lang == AppLanguage.EN) "Calmest & most reflective days aligned with $phaseName ($sharePercent% of calm entries)."
        else "Самое ровное и спокойное состояние приходило в фазу «$phaseName» ($sharePercent%)."

    fun dailyPushBody(lang: AppLanguage, gender: ProfileGender, comp: LensVerdictComputation, pureAstronomy: Boolean): String =
        "${comp.scorePercent}% · ${buildVerdictThreePart(lang, gender, comp, pureAstronomy).waveBody}"

    private fun wavesFor(lang: AppLanguage, mode: PerceptionMode): List<TaggedCopyLine> =
        when (lang) {
            AppLanguage.RU -> when (LensManifest.forMode(mode).wavePool) {
                WavePoolKind.SCIENCE -> MyMoonVerdictPoolsRu.WAVES_SCIENCE
                WavePoolKind.MYSTIC -> MyMoonVerdictPoolsMysticRu.WAVES_MYSTIC
                WavePoolKind.RHYTHM -> MyMoonVerdictPoolsRu.WAVES_PERSONAL
            }
            AppLanguage.EN -> when (LensManifest.forMode(mode).wavePool) {
                WavePoolKind.SCIENCE -> MyMoonVerdictPoolsEn.WAVES_SCIENCE
                WavePoolKind.MYSTIC -> MyMoonVerdictPoolsMysticEn.WAVES_MYSTIC
                WavePoolKind.RHYTHM -> MyMoonVerdictPoolsEn.WAVES_PERSONAL
            }
        }

    private fun insightsFor(lang: AppLanguage): List<TaggedCopyLine> =
        if (lang == AppLanguage.RU) MyMoonVerdictPoolsRu.INSIGHTS else MyMoonVerdictPoolsEn.INSIGHTS

    private fun actionsFor(lang: AppLanguage): List<TaggedCopyLine> =
        if (lang == AppLanguage.RU) MyMoonVerdictPoolsRu.ACTIONS else MyMoonVerdictPoolsEn.ACTIONS

    private fun journalPromptsFor(lang: AppLanguage): List<TaggedCopyLine> =
        if (lang == AppLanguage.RU) MyMoonVerdictPoolsRu.JOURNAL_PROMPTS else MyMoonVerdictPoolsEn.JOURNAL_PROMPTS

    private val EN_INTRIGUE = listOf(
        "One quiet conversation today carries more weight than a noisy schedule.",
        "Your lunar rhythm favors finishing one lingering thread before starting three new ones.",
        "Notice what feels effortless this morning — that is where today's tide runs strongest.",
        "A small shift in pacing unlocks clarity you could not force yesterday.",
        "Protect an unhurried hour today; the best idea arrives when you stop rushing.",
        "Today's phase rewards honest simplicity over elaborate plans.",
    )

    private val RU_INTRIGUE = listOf(
        "Сегодня ваш фокус особенно точен в одном главном шаге — лишний шум не собьёт с пути.",
        "Лунный ритм мягко подсказывает, где легко завершить старый узел без лишнего усилия.",
        "То, что утром даётся легко и без нажима, сегодня приведёт к лучшему результату.",
        "Одно спокойное решение днём сбережёт силы на всю оставшуюся неделю.",
        "Прислушайтесь к первой тихой идее — в ней больше опоры, чем в спешке.",
        "Сегодняшняя фаза любит честную простоту: меньше суеты, больше ясного присутствия.",
    )
}
