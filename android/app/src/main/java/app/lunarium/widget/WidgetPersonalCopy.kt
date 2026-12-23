package app.lunarium.widget

import app.lunarium.data.TagWindowCounts
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.ui.i18n.AppLanguage

internal data class WidgetPersonalSignal(
    val isPeak: Boolean,
    val isRising: Boolean,
    val alignmentPct: Int,
    val channel: PersonalBioChannel,
    val birthDateKey: Int,
    val localEpochDay: Long,
    val isMystic: Boolean = false,
    val daysToLunarReturn: Int = 14,
    val criticalChannel: PersonalBioChannel? = null,
    val dailyArcana: String? = null,
    val birthPhase: Double = 0.0,
    val todayPhase: Double = 0.0,
    val todayPhaseIndex: Int = 0,
    val bioPhysical: Float = 0f,
    val bioEmotional: Float = 0f,
    val bioIntellectual: Float = 0f,
    val personSeed: Long? = null,
    val dailyArcanaIsCrisis: Boolean = false,
)

internal data class WidgetCopyState(
    val recentHeadlineIds: Set<String> = emptySet(),
    val recentBodyIds: Set<String> = emptySet(),
    val avoidHeadlineForms: Set<CopySpeechForm> = emptySet(),
    val avoidBodyForms: Set<CopySpeechForm> = emptySet(),
    val todayUsedIds: Set<String> = emptySet(),
    val todayUsedForms: Set<CopySpeechForm> = emptySet(),
    val recent14dCounts: TagWindowCounts = TagWindowCounts.EMPTY,
    val learning: CopyLearningProfile? = null,
)

internal data class WidgetCardCopy(
    val headlineId: String,
    val headlineForm: CopySpeechForm,
    val headlineAxis: LifeAxis?,
    val headlineTone: ToneRegister?,
    val headline: String,
    val bodyId: String,
    val bodyForm: CopySpeechForm,
    val bodyAxis: LifeAxis?,
    val bodyTone: ToneRegister?,
    val body: String,
    val arcanaBadge: String? = null,
    val isRareEvent: Boolean = false,
)

/**
 * Shared Copy Core widget selector: independent FNV/mix64 seeds for headline and body,
 * bijective permutation + weighted learning with 30-day self-repeat protection, consecutive
 * speech-form guard, 14-day anti-bubble cap, zero half-sentence gluing, and strict mode walls.
 */
internal object WidgetPersonalCopy {

    fun pick(lang: AppLanguage, s: WidgetPersonalSignal): Pair<String, String> {
        val card = pickCard(lang, s)
        return card.headline to card.body
    }

    fun pickCard(
        lang: AppLanguage,
        s: WidgetPersonalSignal,
        state: WidgetCopyState = WidgetCopyState(),
        expanded: Boolean = false,
    ): WidgetCardCopy {
        val bundle = WidgetPersonalCopyPools.forLang(lang)
        val seedBase = s.personSeed ?: CopySeed.personSeed(s.birthDateKey, 0L)
        val dayPos = s.localEpochDay and 0x7FFF_FFFFL
        val isReturnToday = s.daysToLunarReturn == 0
        val isReturn1d = s.daysToLunarReturn == 1
        val isReturn2d = s.daysToLunarReturn == 2
        val isCritical = s.criticalChannel != null
        val isHighPeak = s.isPeak || s.alignmentPct >= 88
        val isRare = isReturnToday || isReturn1d || isReturn2d || isCritical || isHighPeak

        val hlPool: List<TaggedCopyLine> = when {
            isReturnToday || isReturn1d || isReturn2d -> bundle.returnHeadlines
            isCritical -> bundle.criticalHeadlines
            isHighPeak -> bundle.peakHeadlines
            s.isMystic -> bundle.mysticHeadlines + bundle.headlines
            else -> bundle.headlines
        }
        val bodyPool: List<TaggedCopyLine> = when {
            isReturnToday -> bundle.return0Bodies
            isReturn1d -> bundle.return1Bodies
            isReturn2d -> bundle.return2Bodies
            isCritical -> bundle.criticalBodies
            isHighPeak -> bundle.peakBodies
            expanded -> bundle.expandedBodies
            else -> bundle.compactBodies
        }

        val hlSeed = CopySeed.surfaceSeed(seedBase, CopySurface.WIDGET_HEADLINE, 0, extra = if (s.isMystic) 31L else 0L)
        val bdSeed = CopySeed.surfaceSeed(seedBase, CopySurface.WIDGET_BODY, 0)
        val hlIdx = CopySelector.selectWeighted(
            candidates = hlPool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = hlSeed,
            position = dayPos,
            recentIds = state.recentHeadlineIds + state.todayUsedIds,
            avoidForms = state.avoidHeadlineForms + state.todayUsedForms,
            axisOf = { it.axis },
            toneOf = { it.tone },
            triggerOf = { it.trigger },
            learning = state.learning,
            recentForms14d = state.recent14dCounts.forms,
            recentAxes14d = state.recent14dCounts.axes,
            total14d = state.recent14dCounts.total,
            isCrisisContext = s.dailyArcanaIsCrisis,
        )
        val hl = hlPool[hlIdx]

        val bdIdx = CopySelector.selectWeighted(
            candidates = bodyPool,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = bdSeed,
            position = dayPos,
            recentIds = state.recentBodyIds + state.todayUsedIds + hl.id,
            avoidForms = state.avoidBodyForms + state.todayUsedForms + hl.form,
            axisOf = { it.axis },
            toneOf = { it.tone },
            triggerOf = { it.trigger },
            learning = state.learning,
            recentForms14d = state.recent14dCounts.forms,
            recentAxes14d = state.recent14dCounts.axes,
            total14d = state.recent14dCounts.total,
            isCrisisContext = s.dailyArcanaIsCrisis,
        )
        val bd = bodyPool[bdIdx]

        val badge = if (s.isMystic) s.dailyArcana?.trim()?.takeIf { it.isNotEmpty() } else null
        return WidgetCardCopy(
            headlineId = hl.id, headlineForm = hl.form, headlineAxis = hl.axis, headlineTone = hl.tone,
            headline = hl.text,
            bodyId = bd.id, bodyForm = bd.form, bodyAxis = bd.axis, bodyTone = bd.tone,
            body = bd.text,
            arcanaBadge = badge,
            isRareEvent = isRare,
        )
    }

    /** Strictly scientific astronomical observation picker (zero personal/tarot/biorhythm cues). */
    fun pickScience(
        lang: AppLanguage,
        personSeed: Long,
        localEpochDay: Int,
        expanded: Boolean = false,
        state: WidgetCopyState = WidgetCopyState(),
    ): WidgetCardCopy {
        val bundle = WidgetPersonalCopyPools.forLang(lang)
        val dayPos = localEpochDay.toLong() and 0x7FFF_FFFFL
        val hlSeed = CopySeed.surfaceSeed(personSeed, CopySurface.WIDGET_HEADLINE, 0, extra = 11L)
        val bdSeed = CopySeed.surfaceSeed(personSeed, CopySurface.WIDGET_BODY, 0, extra = 17L)
        val hlIdx = CopySelector.selectWeighted(
            candidates = bundle.scienceHeadlines,
            idOf = { it.id }, formOf = { it.form }, allowed = { true },
            seed = hlSeed, position = dayPos,
            recentIds = state.recentHeadlineIds, avoidForms = state.avoidHeadlineForms,
        )
        val hl = bundle.scienceHeadlines[hlIdx]
        val pool = if (expanded) bundle.scienceExpanded else bundle.scienceCompact
        val bdIdx = CopySelector.selectWeighted(
            candidates = pool,
            idOf = { it.id }, formOf = { it.form }, allowed = { true },
            seed = bdSeed, position = dayPos,
            recentIds = state.recentBodyIds + hl.id, avoidForms = state.avoidBodyForms,
        )
        val bd = pool[bdIdx]
        return WidgetCardCopy(
            headlineId = hl.id, headlineForm = hl.form, headlineAxis = null, headlineTone = null,
            headline = hl.text,
            bodyId = bd.id, bodyForm = bd.form, bodyAxis = null, bodyTone = null,
            body = bd.text,
            arcanaBadge = null,
            isRareEvent = false,
        )
    }

    internal fun ruDaysWord(days: Int): String = when {
        days % 100 in 11..14 -> "$days дней"
        days % 10 == 1 -> "$days день"
        days % 10 in 2..4 -> "$days дня"
        else -> "$days дней"
    }
}
