package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.copy.CopySpeechForm as F
import app.lunarium.domain.copy.CopyTags
import app.lunarium.domain.copy.CopyValence as V
import app.lunarium.domain.copy.MetaphorDomain as M

/**
 * Tagged EN synthesis pools (Part B): Pattern, Optics, and Voice Closings.
 * Delegates daily Moon/State framing to [LunarTarotSynthesisPoolsEnC].
 */
internal object LunarTarotSynthesisPoolsEnB {
    private fun v(
        id: String,
        form: F,
        text: String,
        valence: V = V.ANY,
        metaphor: M = M.NONE,
        leansOnSupport: Boolean = false,
    ) = TarotCopyVariant(id, CopyTags(form = form, valence = valence, metaphor = metaphor, leansOnSupport = leansOnSupport), text)

    fun patternVariants(pattern: TarotSpreadPattern): List<TarotCopyVariant> = when (pattern) {
        TarotSpreadPattern.SINGLE_ANCHOR -> listOf(
            v("pat_sa_1", F.OBSERVATION, "One card holds the center cleanly without side scatter."),
            v("pat_sa_2", F.CONCRETE_IMAGE, "The whole frame hangs on a single nail: plain and honest.", metaphor = M.CRAFT),
            v("pat_sa_3", F.ANTI_ADVICE, "Avoid inventing a second plot when one clear mark suffices."),
            v("pat_sa_4", F.MICRO_ACTION, "Keep this lone marker in plain sight through the day."),
            v("pat_sa_5", F.CONTRAST, "Less detail leaves less room to dodge the real point."),
            v("pat_sa_6", F.QUESTION, "What distracts you from this single plain answer today?"),
            v("pat_sa_7", F.CONCRETE_IMAGE, "One beacon on dark ground beats ten flickering lanterns.", metaphor = M.LIGHT),
            v("pat_sa_8", F.OBSERVATION, "Simplicity removes excuses for drifting sideways."),
        )
        TarotSpreadPattern.ELEMENTAL_HARMONY -> listOf(
            v("pat_eh_1", F.OBSERVATION, "All cards share one element, pulling in a single current."),
            v("pat_eh_2", F.CONCRETE_IMAGE, "One colored thread runs straight through without knots.", valence = V.CALM_ONLY, metaphor = M.CRAFT),
            v("pat_eh_3", F.ANTI_ADVICE, "Guard against leaning too hard on one gift until balance slips."),
            v("pat_eh_4", F.MICRO_ACTION, "Point this unified tone at one finished piece of work."),
            v("pat_eh_5", F.CONTRAST, "Agreement builds force fast, yet leaves blind spots unchallenged."),
            v("pat_eh_6", F.QUESTION, "Which quiet counter-habit keeps this strength from going rigid?"),
            v("pat_eh_7", F.CONCRETE_IMAGE, "Three oars pulling the same side swing a boat in circles.", metaphor = M.WATER),
            v("pat_eh_8", F.OBSERVATION, "Shared nature amplifies both gift and excess here."),
        )
        TarotSpreadPattern.CREATIVE_TENSION -> listOf(
            v("pat_ct_1", F.OBSERVATION, "Mixed elements pull two ways and ask for a real choice."),
            v("pat_ct_2", F.CONCRETE_IMAGE, "Two strings stretch unevenly; tune both before playing.", metaphor = M.MUSIC),
            v("pat_ct_3", F.ANTI_ADVICE, "Drop polite compromises that paper over a real split."),
            v("pat_ct_4", F.MICRO_ACTION, "Name the one honest piece worth keeping from each side."),
            v("pat_ct_5", F.CONTRAST, "Friction stings at first, yet clarity seldom arrives flat."),
            v("pat_ct_6", F.QUESTION, "Which side actually serves your long aim, not today's mood?"),
            v("pat_ct_7", F.CONCRETE_IMAGE, "Steel sharpens only where blade meets stubborn stone.", metaphor = M.CRAFT),
            v("pat_ct_8", F.OBSERVATION, "Disagreement between cards maps the real fork in front of you."),
        )
        TarotSpreadPattern.INWARD_REFLECTION -> listOf(
            v("pat_ir_1", F.OBSERVATION, "Turned cards lead: change starts inside before it shows."),
            v("pat_ir_2", F.CONCRETE_IMAGE, "You adjust gears beneath the lid, never by forcing the hands.", metaphor = M.CRAFT),
            v("pat_ir_3", F.ANTI_ADVICE, "Avoid demanding outer wins before clearing inner drag."),
            v("pat_ir_4", F.MICRO_ACTION, "Untangle one quiet friction inside before acting outward."),
            v("pat_ir_5", F.CONTRAST, "Outer hustle looks busy; inward repair removes the real brake."),
            v("pat_ir_6", F.QUESTION, "What private reluctance stalls your hand even when you know better?"),
            v("pat_ir_7", F.CONCRETE_IMAGE, "A still surface shows depth the moment wind dies down.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("pat_ir_8", F.OBSERVATION, "Honest self-sight matters more here than loud action."),
        )
        TarotSpreadPattern.LUNAR_CONVERGENCE -> listOf(
            v("pat_lc_1", F.OBSERVATION, "The spread meets today's lunar wave squarely and sharpens it."),
            v("pat_lc_2", F.CONCRETE_IMAGE, "The oar drops straight with the tide, sparing wasted pull.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("pat_lc_3", F.ANTI_ADVICE, "Refrain from rowing sideways out of stubborn pride.", metaphor = M.WATER),
            v("pat_lc_4", F.MICRO_ACTION, "Time your key move to fit today's turn of the phase."),
            v("pat_lc_5", F.CONTRAST, "Fighting the hour burns nerve; matching timing saves it."),
            v("pat_lc_6", F.QUESTION, "What becomes easier once you stop rushing this exact phase?"),
            v("pat_lc_7", F.CONCRETE_IMAGE, "Wind and canvas agree, carrying weight with modest effort.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("pat_lc_8", F.OBSERVATION, "Timing backs this reading without softening what needs work."),
        )
    }

    fun styleCrossVariants(style: TarotReadingStyle): List<TarotCopyVariant> = when (style) {
        TarotReadingStyle.ARCHETYPAL -> listOf(
            v("sc_psy_1", F.OBSERVATION, "Through psychology, the cross shows where you spend your nerve."),
            v("sc_psy_2", F.CONCRETE_IMAGE, "Four arms sketch habitual reflexes across one plain grid.", metaphor = M.CRAFT),
            v("sc_psy_3", F.ANTI_ADVICE, "Stop blaming outer weather alone; half the lever sits in you."),
            v("sc_psy_4", F.MICRO_ACTION, "Notice which role feels familiar: bracing or blocking."),
            v("sc_psy_5", F.CONTRAST, "Circumstance sets the stage; reflex writes the next line."),
            v("sc_psy_6", F.QUESTION, "Which old defense shows up here out of pure habit?"),
            v("sc_psy_7", F.CONCRETE_IMAGE, "A worn footpath pulls boots back into the same rut.", metaphor = M.ROAD),
            v("sc_psy_8", F.OBSERVATION, "Naming your reflex strips away half its quiet pull."),
        )
        TarotReadingStyle.CLASSICAL -> listOf(
            v("sc_sym_1", F.OBSERVATION, "In symbolism, the four arms hold the question in proportion."),
            v("sc_sym_2", F.CONCRETE_IMAGE, "The cross works like brass dividers weighing both sides.", metaphor = M.CRAFT),
            v("sc_sym_3", F.ANTI_ADVICE, "Avoid ripping one card loose; sense lives inside the pairing."),
            v("sc_sym_4", F.MICRO_ACTION, "Read center against outcome, then support against resistance."),
            v("sc_sym_5", F.CONTRAST, "One emblem shouts alone; four together tell the whole sentence."),
            v("sc_sym_6", F.QUESTION, "Which figure in this quartet anchors the others?"),
            v("sc_sym_7", F.CONCRETE_IMAGE, "Four compass posts frame a square field without guesswork.", metaphor = M.ROAD),
            v("sc_sym_8", F.OBSERVATION, "Classical reading favors structure over quick mood."),
        )
        TarotReadingStyle.MYSTIC -> listOf(
            v("sc_mys_1", F.OBSERVATION, "Through a mystic lens, intent meets tonight's quiet pull."),
            v("sc_mys_2", F.CONCRETE_IMAGE, "Four emblems sit like points inside one lunar circle.", metaphor = M.LIGHT),
            v("sc_mys_3", F.ANTI_ADVICE, "Leave the omen unhurried; meaning opens in silence."),
            v("sc_mys_4", F.MICRO_ACTION, "Hold the sharpest image quietly for a full breath."),
            v("sc_mys_5", F.CONTRAST, "Haste grasps the surface; stillness hears the undertone."),
            v("sc_mys_6", F.QUESTION, "Which single image stays lit once you close your eyes?"),
            v("sc_mys_7", F.CONCRETE_IMAGE, "Moonlight picks out stone edges noon glare flattens out.", valence = V.CALM_ONLY, metaphor = M.LIGHT),
            v("sc_mys_8", F.OBSERVATION, "Symbols ask for attention, never hurried translation."),
        )
    }

    fun styleSpreadVariants(style: TarotReadingStyle): List<TarotCopyVariant> = when (style) {
        TarotReadingStyle.ARCHETYPAL -> listOf(
            v("ss_psy_1", F.OBSERVATION, "Through psychology, these cards mirror how you choose today."),
            v("ss_psy_2", F.CONCRETE_IMAGE, "They act as a plain glass reflecting habit, never decree.", metaphor = M.LIGHT),
            v("ss_psy_3", F.ANTI_ADVICE, "Drop the hunt for outside culprits; inspect your own reflex."),
            v("ss_psy_4", F.MICRO_ACTION, "Catch the very first impulse this topic stirs up."),
            v("ss_psy_5", F.CONTRAST, "Story excuses delay; plain sight exposes the pattern."),
            v("ss_psy_6", F.QUESTION, "What familiar role did you step into before thinking?"),
            v("ss_psy_7", F.CONCRETE_IMAGE, "A clear mirror shows dust without inventing it.", metaphor = M.LIGHT),
            v("ss_psy_8", F.OBSERVATION, "Seeing the habit leaves room to answer differently."),
        )
        TarotReadingStyle.CLASSICAL -> listOf(
            v("ss_sym_1", F.OBSERVATION, "In symbolism, the emblems link plain intent with timing."),
            v("ss_sym_2", F.CONCRETE_IMAGE, "Read the cards like letters in one short phrase.", metaphor = M.CRAFT),
            v("ss_sym_3", F.ANTI_ADVICE, "Avoid flattening old imagery into literal fortune-telling."),
            v("ss_sym_4", F.MICRO_ACTION, "Trace one thread tying neighboring positions together."),
            v("ss_sym_5", F.CONTRAST, "Single glyphs amuse; full phrasing tells the truth."),
            v("ss_sym_6", F.QUESTION, "Which neighboring pair sets the sharpest turn here?"),
            v("ss_sym_7", F.CONCRETE_IMAGE, "A mason sets stone beside stone before checking the line.", metaphor = M.ARCHITECTURE),
            v("ss_sym_8", F.OBSERVATION, "Weight sits in the sequence, not any lone card."),
        )
        TarotReadingStyle.MYSTIC -> listOf(
            v("ss_mys_1", F.OBSERVATION, "Through a mystic lens, your question meets the night tide."),
            v("ss_mys_2", F.CONCRETE_IMAGE, "The spread answers like sky reflected in dark still water.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("ss_mys_3", F.ANTI_ADVICE, "Keep a living symbol out of stiff ledger boxes."),
            v("ss_mys_4", F.MICRO_ACTION, "Carry the starkest emblem into tomorrow morning's quiet."),
            v("ss_mys_5", F.CONTRAST, "Logic measures distance; omen lights the doorway."),
            v("ss_mys_6", F.QUESTION, "What unspoken echo lingered after reading these cards?"),
            v("ss_mys_7", F.CONCRETE_IMAGE, "Low embers glow longest once the loud flame drops.", metaphor = M.LIGHT),
            v("ss_mys_8", F.OBSERVATION, "Some answers arrive as recognition rather than proof."),
        )
    }

    fun voiceClosingCrossVariants(voice: GuidanceVoice): List<TarotCopyVariant> = when (voice) {
        GuidanceVoice.PRECISE -> listOf(
            v("vcc_p_1", F.OBSERVATION, "Hard facts settle this reading, never clever guesswork."),
            v("vcc_p_2", F.CONCRETE_IMAGE, "Wipe haze off the slate and keep only what holds.", metaphor = M.CRAFT),
            v("vcc_p_3", F.ANTI_ADVICE, "Stop arguing with plain proof just to defend noise."),
            v("vcc_p_4", F.MICRO_ACTION, "Check one key fact today and clear the real obstacle."),
            v("vcc_p_5", F.CONTRAST, "Sharp notes cut faster than pages of gentle excuses."),
            v("vcc_p_6", F.QUESTION, "Which single claim breaks first under plain daylight?"),
            v("vcc_p_7", F.CONCRETE_IMAGE, "Trim mortar clean before laying the next heavy stone.", metaphor = M.ARCHITECTURE),
            v("vcc_p_8", F.OBSERVATION, "Accuracy spares you another round of the same cost."),
        )
        GuidanceVoice.WARM -> listOf(
            v("vcc_w_1", F.OBSERVATION, "Steady pacing carries farther than hard pushing today.", valence = V.CALM_ONLY),
            v("vcc_w_2", F.CONCRETE_IMAGE, "Grip the support card like a rail on steep wooden stairs.", metaphor = M.ARCHITECTURE, leansOnSupport = true),
            v("vcc_w_3", F.ANTI_ADVICE, "Refrain from driving yourself past what truly holds."),
            v("vcc_w_4", F.MICRO_ACTION, "Move evenly from the support card one step at a time.", leansOnSupport = true),
            v("vcc_w_5", F.CONTRAST, "Harsh speed empties reserve; calm care preserves it.", valence = V.CALM_ONLY),
            v("vcc_w_6", F.QUESTION, "What keeps your footing humane while tension stays high?"),
            v("vcc_w_7", F.CONCRETE_IMAGE, "A steady breath steadies cold hands before hard work.", valence = V.CALM_ONLY),
            v("vcc_w_8", F.OBSERVATION, "Stay honest about strain and guard your reserve closely."),
        )
        GuidanceVoice.FOCUSED -> listOf(
            v("vcc_f_1", F.OBSERVATION, "The hinge of this cross sits squarely on the support card.", leansOnSupport = true),
            v("vcc_f_2", F.CONCRETE_IMAGE, "Narrow four arms into one arrow aimed at one mark.", metaphor = M.BATTLE),
            v("vcc_f_3", F.ANTI_ADVICE, "Avoid splitting effort across four fronts at once.", metaphor = M.BATTLE),
            v("vcc_f_4", F.MICRO_ACTION, "Turn the support card into one concrete act today.", leansOnSupport = true),
            v("vcc_f_5", F.CONTRAST, "Scatter wastes force; one clean strike moves the load."),
            v("vcc_f_6", F.QUESTION, "Which single move clears the most ground before dusk?"),
            v("vcc_f_7", F.CONCRETE_IMAGE, "Drive one straight peg rather than five loose stakes.", metaphor = M.CRAFT),
            v("vcc_f_8", F.OBSERVATION, "Pick the hinge point and leave the rest untouched."),
        )
    }

    fun voiceClosingSpreadVariants(voice: GuidanceVoice): List<TarotCopyVariant> = when (voice) {
        GuidanceVoice.PRECISE -> listOf(
            v("vcs_p_1", F.OBSERVATION, "Plain facts split a live path from fond hope."),
            v("vcs_p_2", F.CONCRETE_IMAGE, "Strip off the dry husk and hold the bare seed.", metaphor = M.NATURE),
            v("vcs_p_3", F.ANTI_ADVICE, "Stop feeding theory where solid proof runs thin."),
            v("vcs_p_4", F.MICRO_ACTION, "Verify the main claim and trim every spare branch."),
            v("vcs_p_5", F.CONTRAST, "Wishful talk flatters; exact footing keeps you whole."),
            v("vcs_p_6", F.QUESTION, "What remains standing if you drop the best-case hope?"),
            v("vcs_p_7", F.CONCRETE_IMAGE, "True scales care nothing for polite excuses.", metaphor = M.CRAFT),
            v("vcs_p_8", F.OBSERVATION, "Crisp judgment leaves far fewer loose ends behind."),
        )
        GuidanceVoice.WARM -> listOf(
            v("vcs_w_1", F.OBSERVATION, "An even pace saves more strength than any sprint.", valence = V.CALM_ONLY),
            v("vcs_w_2", F.CONCRETE_IMAGE, "Take the clear stretch of road without rushing ahead.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("vcs_w_3", F.ANTI_ADVICE, "Avoid shouting an ending into place before it ripens."),
            v("vcs_w_4", F.MICRO_ACTION, "Choose one honest step you can carry without strain."),
            v("vcs_w_5", F.CONTRAST, "Urgency frays nerve; quiet follow-through endures.", valence = V.CALM_ONLY),
            v("vcs_w_6", F.QUESTION, "Where can you stay firm while sparing needless harshness?"),
            v("vcs_w_7", F.OBSERVATION, "This reading is heavy, and facing that plainly is already steady ground.", valence = V.CRISIS_ONLY),
            v("vcs_w_8", F.OBSERVATION, "Measure steps by truth and steadiness, never hurry."),
        )
        GuidanceVoice.FOCUSED -> listOf(
            v("vcs_f_1", F.OBSERVATION, "A spread earns its keep in one real action."),
            v("vcs_f_2", F.CONCRETE_IMAGE, "Close with a firm period, never another ellipsis."),
            v("vcs_f_3", F.ANTI_ADVICE, "Stop piling new notes over one finished choice."),
            v("vcs_f_4", F.MICRO_ACTION, "Turn this reading into one done act before dusk."),
            v("vcs_f_5", F.CONTRAST, "Thinking clarifies aim; doing settles the question."),
            v("vcs_f_6", F.QUESTION, "What single act proves you actually heard this spread?"),
            v("vcs_f_7", F.CONCRETE_IMAGE, "Set one wedge squarely and strike it home cleanly.", metaphor = M.CRAFT),
            v("vcs_f_8", F.OBSERVATION, "Fewer moves executed cleanly outweigh grand intent."),
        )
    }

    fun voiceFramingDailyVariants(voice: GuidanceVoice, isTurned: Boolean): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsEnC.voiceFramingDailyVariants(voice, isTurned)

    fun dailyMoonVoiceActionVariants(voice: GuidanceVoice): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsEnC.dailyMoonVoiceActionVariants(voice)

    fun stateLensVariants(voice: GuidanceVoice, isTurned: Boolean): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsEnC.stateLensVariants(voice, isTurned)
}
