package app.lunarium.widget

import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyValence
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.ui.i18n.AppLanguage

/** Language bundle of tagged, self-contained widget copy pools (zero half-sentence gluing). */
internal data class WidgetCopyBundle(
    val headlines: List<TaggedCopyLine>,
    val mysticHeadlines: List<TaggedCopyLine>,
    val returnHeadlines: List<TaggedCopyLine>,
    val criticalHeadlines: List<TaggedCopyLine>,
    val peakHeadlines: List<TaggedCopyLine>,
    val compactBodies: List<TaggedCopyLine>,
    val expandedBodies: List<TaggedCopyLine>,
    val mysticCompactBodies: List<TaggedCopyLine> = emptyList(),
    val mysticExpandedBodies: List<TaggedCopyLine> = emptyList(),
    val return0Bodies: List<TaggedCopyLine>,
    val return1Bodies: List<TaggedCopyLine>,
    val return2Bodies: List<TaggedCopyLine>,
    val criticalBodies: List<TaggedCopyLine>,
    val peakBodies: List<TaggedCopyLine>,
    val scienceHeadlines: List<TaggedCopyLine>,
    val scienceCompact: List<TaggedCopyLine>,
    val scienceExpanded: List<TaggedCopyLine>,
)

/** Shared pool router and compact tag helper for [WidgetCopyPoolsRu] and [WidgetCopyPoolsEn]. */
internal object WidgetPersonalCopyPools {
    const val MAX_HEADLINE_CHARS = 15
    const val MAX_NARROW_BODY_CHARS = 36
    const val MAX_WIDE_BODY_CHARS = 46
    const val MAX_EXPANDED_BODY_CHARS = 110

    fun forLang(lang: AppLanguage): WidgetCopyBundle =
        if (lang == AppLanguage.RU) WidgetCopyPoolsRu.bundle else WidgetCopyPoolsEn.bundle

    internal fun line(
        id: String,
        text: String,
        form: CopySpeechForm,
        axis: LifeAxis,
        tone: ToneRegister,
        trigger: CycleTrigger = CycleTrigger.SKY_PHASE,
        polarity: EnergyPolarity = EnergyPolarity.STEADY,
        valence: CopyValence = CopyValence.ANY,
        compact: Boolean = true,
    ): TaggedCopyLine = TaggedCopyLine(
        id = id, text = text, form = form, axis = axis, tone = tone,
        trigger = trigger, polarity = polarity, valence = valence, compact = compact,
    )
}
