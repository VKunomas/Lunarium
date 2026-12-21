package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopySpeechForm as F
import app.lunarium.domain.copy.CopyTags
import app.lunarium.domain.copy.CopyValence as V
import app.lunarium.domain.copy.MetaphorDomain as M

/**
 * Tagged EN synthesis pools (Part C): 3-card trajectories, Small Cross modifiability,
 * and daily Moon/State framing. Restrained literary English; zero soothing over crisis.
 */
internal object LunarTarotSynthesisPoolsEnC {
    private fun v(
        id: String,
        form: F,
        text: String,
        valence: V = V.ANY,
        metaphor: M = M.NONE,
        leansOnSupport: Boolean = false,
    ) = TarotCopyVariant(id, CopyTags(form = form, valence = valence, metaphor = metaphor, leansOnSupport = leansOnSupport), text)

    fun trajectoryThreeCard(arc: TarotTrajectoryArc): List<TarotCopyVariant> = when (arc) {
        TarotTrajectoryArc.CRISIS_TO_RENEWAL -> listOf(
            v("t3_cr_1", F.OBSERVATION, "Sharp strain breaks open toward something bare and livable by the end."),
            v("t3_cr_2", F.CONCRETE_IMAGE, "The brittle frame gives way so sound ground can take weight again.", metaphor = M.ARCHITECTURE),
            v("t3_cr_3", F.ANTI_ADVICE, "Stop propping up debris purely to keep the look of calm.", metaphor = M.ARCHITECTURE),
            v("t3_cr_4", F.MICRO_ACTION, "Sort what cannot be saved from what still merits rebuilding.", metaphor = M.ARCHITECTURE),
            v("t3_cr_5", F.CONTRAST, "Loss comes first here; fresh footing only appears after the break clears."),
            v("t3_cr_6", F.QUESTION, "Which failing arrangement are you still shielding out of habit?"),
            v("t3_cr_7", F.CONCRETE_IMAGE, "Cold air enters a cracked room before the window can be reset.", metaphor = M.NATURE),
            v("t3_cr_8", F.OBSERVATION, "This turn spares little comfort, yet it ends prolonged rot honestly."),
        )
        TarotTrajectoryArc.DEPTH_TO_CLARITY -> listOf(
            v("t3_dc_1", F.OBSERVATION, "The sequence climbs out of quiet doubt toward plain sight."),
            v("t3_dc_2", F.CONCRETE_IMAGE, "Haze thins near the finish, leaving one crisp edge to work from.", valence = V.CALM_ONLY, metaphor = M.LIGHT),
            v("t3_dc_3", F.ANTI_ADVICE, "Avoid calling the final word before the shape finishes settling."),
            v("t3_dc_4", F.MICRO_ACTION, "Write down the single fact that sharpened and stand on it."),
            v("t3_dc_5", F.CONTRAST, "First silence, then outline; guessing early only blurs the ridge.", metaphor = M.ROAD),
            v("t3_dc_6", F.QUESTION, "What looks obvious now that felt tangled a week ago?"),
            v("t3_dc_7", F.CONCRETE_IMAGE, "Sediment drops to the bottom of the glass until water runs clear.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("t3_dc_8", F.OBSERVATION, "Meaning surfaces late in this spread, not on the opening note."),
        )
        TarotTrajectoryArc.IMPULSE_TO_FORM -> listOf(
            v("t3_if_1", F.OBSERVATION, "Raw momentum narrows down into tangible shape by the close."),
            v("t3_if_2", F.CONCRETE_IMAGE, "A loose pencil sketch tightens into clean ink on the page.", metaphor = M.CRAFT),
            v("t3_if_3", F.ANTI_ADVICE, "Refrain from splitting one spark across three unfinished bets.", metaphor = M.LIGHT),
            v("t3_if_4", F.MICRO_ACTION, "Tie the idea to one firm date and one visible result."),
            v("t3_if_5", F.CONTRAST, "Heat starts the move, yet plain borders make it last.", metaphor = M.CRAFT),
            v("t3_if_6", F.QUESTION, "Which single shape keeps the first intent honest without bloat?"),
            v("t3_if_7", F.CONCRETE_IMAGE, "Iron cools fastest once hammered into one useful tool.", metaphor = M.CRAFT),
            v("t3_if_8", F.OBSERVATION, "Finishing beats expanding while the closing card asks for edges."),
        )
        TarotTrajectoryArc.STEADY_CONSOLIDATION -> listOf(
            v("t3_sc_1", F.OBSERVATION, "Across three cards, the line holds and cements ground already won."),
            v("t3_sc_2", F.CONCRETE_IMAGE, "Stone rests square on stone with no wild swings implied.", valence = V.CALM_ONLY, metaphor = M.ARCHITECTURE),
            v("t3_sc_3", F.ANTI_ADVICE, "Leave a working cadence intact instead of poking it out of boredom."),
            v("t3_sc_4", F.MICRO_ACTION, "Protect today's steady stride and finish one routine chore."),
            v("t3_sc_5", F.CONTRAST, "Quiet gains rarely flash, yet they outlast hurried leaps.", valence = V.CALM_ONLY),
            v("t3_sc_6", F.QUESTION, "Where does plain patience do better work than a fresh twist?"),
            v("t3_sc_7", F.CONCRETE_IMAGE, "Mortar sets hardest when left undisturbed overnight.", valence = V.CALM_ONLY, metaphor = M.ARCHITECTURE),
            v("t3_sc_8", F.OBSERVATION, "Nothing calls for reversal here; steadiness carries the weight."),
        )
        TarotTrajectoryArc.INTO_STILLNESS -> listOf(
            v("t3_is_1", F.OBSERVATION, "The closing card points to stillness until the dust settles."),
            v("t3_is_2", F.CONCRETE_IMAGE, "Current eases into quiet slack water ahead of the bend.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("t3_is_3", F.ANTI_ADVICE, "Avoid forcing an answer during a pause; pressure returns only echo."),
            v("t3_is_4", F.MICRO_ACTION, "Step back for a day and read the same facts tomorrow morning."),
            v("t3_is_5", F.CONTRAST, "Holding still looks idle, yet it saves strength for the true turn."),
            v("t3_is_6", F.QUESTION, "What worsens right away if you push before the lull breaks?"),
            v("t3_is_7", F.CONCRETE_IMAGE, "A ringing bell goes silent faster when no hand strikes it again.", metaphor = M.MUSIC),
            v("t3_is_8", F.OBSERVATION, "Time buys more clarity here than another round of talk."),
        )
        TarotTrajectoryArc.DEEP_INCUBATION -> listOf(
            v("t3_di_1", F.OBSERVATION, "The whole stretch sits beneath the surface, still ripening."),
            v("t3_di_2", F.CONCRETE_IMAGE, "Roots deepen underground while the topsoil looks unchanged.", metaphor = M.NATURE),
            v("t3_di_3", F.ANTI_ADVICE, "Resist pulling at the stem every hour just to measure growth.", metaphor = M.NATURE),
            v("t3_di_4", F.MICRO_ACTION, "Note today's reading and wait until the next clear mark."),
            v("t3_di_5", F.CONTRAST, "Outward silence hides real motion; haste would only cut it short."),
            v("t3_di_6", F.QUESTION, "Can you leave this unfinished for a week without stirring it?"),
            v("t3_di_7", F.CONCRETE_IMAGE, "Bread dough rises under cloth, not under an open lid.", metaphor = M.CRAFT),
            v("t3_di_8", F.OBSERVATION, "Early judgment misses what has not yet crossed the surface."),
        )
        TarotTrajectoryArc.INTO_TRIAL -> listOf(
            v("t3_it_1", F.OBSERVATION, "The closing card names a blunt test of durability and nerve.", valence = V.CRISIS_ONLY),
            v("t3_it_2", F.CONCRETE_IMAGE, "Load bears down on the joint; loose bolts will show fast.", metaphor = M.CRAFT),
            v("t3_it_3", F.ANTI_ADVICE, "Stop looking past the crack hoping luck holds the span.", valence = V.CRISIS_ONLY, metaphor = M.ARCHITECTURE),
            v("t3_it_4", F.MICRO_ACTION, "Shore up the fragile spot before peak weight arrives.", metaphor = M.ARCHITECTURE),
            v("t3_it_5", F.CONTRAST, "Comfort fades ahead; preparation decides what survives the squeeze."),
            v("t3_it_6", F.QUESTION, "Which weak point fails first if pressure doubles this week?"),
            v("t3_it_7", F.CONCRETE_IMAGE, "A stiff headwind strips away every loose strap in seconds.", valence = V.CRISIS_ONLY, metaphor = M.NATURE),
            v("t3_it_8", F.OBSERVATION, "Old habits will not carry this stretch; sober cuts come first."),
        )
        TarotTrajectoryArc.PROLONGED_RUPTURE -> listOf(
            v("t3_pr_1", F.OBSERVATION, "Both anchors mark a lasting break; this rift remains open.", valence = V.CRISIS_ONLY),
            v("t3_pr_2", F.CONCRETE_IMAGE, "The fissure cuts straight across and rejects surface patching.", valence = V.CRISIS_ONLY, metaphor = M.ARCHITECTURE),
            v("t3_pr_3", F.ANTI_ADVICE, "Drop any hope that waiting alone mends a broken foundation.", metaphor = M.ARCHITECTURE),
            v("t3_pr_4", F.MICRO_ACTION, "Name the failing approach plainly and stop feeding it today."),
            v("t3_pr_5", F.CONTRAST, "Patience helps calm seasons, yet here delay deepens the damage."),
            v("t3_pr_6", F.QUESTION, "What is the real cost of leaving this split unaddressed?"),
            v("t3_pr_7", F.CONCRETE_IMAGE, "Rain widens a roof seam each week it goes unpatched.", valence = V.CRISIS_ONLY, metaphor = M.WATER),
            v("t3_pr_8", F.OBSERVATION, "There is no soft corner in this line; clean action beats denial."),
        )
        TarotTrajectoryArc.OPEN_MOMENTUM -> listOf(
            v("t3_om_1", F.OBSERVATION, "The arc stays open and answers directly to your next move."),
            v("t3_om_2", F.CONCRETE_IMAGE, "The fork sits right ahead, waiting for your turn of the wrist.", metaphor = M.ROAD),
            v("t3_om_3", F.ANTI_ADVICE, "Avoid stalling until the room to turn narrows on its own.", metaphor = M.ROAD),
            v("t3_om_4", F.MICRO_ACTION, "Pick one heading and take the first reversible step today.", metaphor = M.ROAD),
            v("t3_om_5", F.CONTRAST, "Nothing locks you in yet, though drifting chooses by default."),
            v("t3_om_6", F.QUESTION, "Which small step tests your direction before committing fully?"),
            v("t3_om_7", F.CONCRETE_IMAGE, "A clear lane rewards a firm hand more than loud speed.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("t3_om_8", F.OBSERVATION, "Momentum remains live; your choice sets where it lands."),
        )
    }

    fun modifiabilityCross(d: TarotSpreadDynamics): List<TarotCopyVariant> = when {
        d.trajectory == TarotTrajectoryArc.INTO_TRIAL || d.trajectory == TarotTrajectoryArc.PROLONGED_RUPTURE -> listOf(
            v("mc_cr_1", F.OBSERVATION, "This fourth card names the real cost of leaving things unchanged.", valence = V.CRISIS_ONLY),
            v("mc_cr_2", F.CONCRETE_IMAGE, "Think of a dam crack: brace the second arm before water rises.", valence = V.CRISIS_ONLY, metaphor = M.WATER, leansOnSupport = true),
            v("mc_cr_3", F.ANTI_ADVICE, "Never expect a sharp break to seal itself with polite patience."),
            v("mc_cr_4", F.MICRO_ACTION, "Lean on the support card and alter the move that keeps failing.", leansOnSupport = true),
            v("mc_cr_5", F.CONTRAST, "Damage here is real, yet refusing to act multiplies the bill.", valence = V.CRISIS_ONLY),
            v("mc_cr_6", F.QUESTION, "What single habit makes this fracture worse every time you repeat it?"),
            v("mc_cr_7", F.CONCRETE_IMAGE, "A cracked wall answers to shoring timber, not fresh plaster.", metaphor = M.ARCHITECTURE),
            v("mc_cr_8", F.MICRO_ACTION, "Cut your loss cleanly on the broken point and protect what holds."),
        )
        d.endTurned -> listOf(
            v("mc_et_1", F.OBSERVATION, "Turned, the outcome stays unfinished and open to revision."),
            v("mc_et_2", F.CONCRETE_IMAGE, "Wet plaster on the fourth card still takes the shape of your hand.", metaphor = M.CRAFT),
            v("mc_et_3", F.ANTI_ADVICE, "Avoid freezing in place before addressing the obstacle named here."),
            v("mc_et_4", F.MICRO_ACTION, "Clear the core friction first, then read the fourth card again."),
            v("mc_et_5", F.CONTRAST, "An upright end sets hard; a turned one still swings free."),
            v("mc_et_6", F.QUESTION, "What shifts in the ending if you alter one premise right now?"),
            v("mc_et_7", F.CONCRETE_IMAGE, "Ink still wet on the page can be blotted or rewritten cleanly.", metaphor = M.CRAFT),
            v("mc_et_8", F.OBSERVATION, "Nothing in this closing position is bolted shut."),
        )
        d.startTurned -> listOf(
            v("mc_st_1", F.OBSERVATION, "With the core turned, the root still bends how the ending lands."),
            v("mc_st_2", F.CONCRETE_IMAGE, "A crooked foundation casts its shadow straight onto the roof.", metaphor = M.ARCHITECTURE),
            v("mc_st_3", F.ANTI_ADVICE, "Skip patching the ending while the opening premise stays skewed."),
            v("mc_st_4", F.MICRO_ACTION, "Straighten the first card's tension before touching the outcome."),
            v("mc_st_5", F.CONTRAST, "Fixing the finish feels quicker, yet the bend starts at the base."),
            v("mc_st_6", F.QUESTION, "Which old misunderstanding at the start keeps echoing forward?"),
            v("mc_st_7", F.CONCRETE_IMAGE, "One bent spoke pulls the whole rim off true at every turn.", metaphor = M.CRAFT),
            v("mc_st_8", F.OBSERVATION, "Change the opening knot and the fourth card shifts along with it."),
        )
        else -> listOf(
            v("mc_sd_1", F.OBSERVATION, "This fourth card tracks where your current heading points."),
            v("mc_sd_2", F.CONCRETE_IMAGE, "Like a compass needle, it marks direction rather than sealed fate.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("mc_sd_3", F.ANTI_ADVICE, "Hold the wheel steady until the turn actually takes hold.", metaphor = M.ROAD),
            v("mc_sd_4", F.MICRO_ACTION, "Back the second card steadily so this direction locks in.", leansOnSupport = true),
            v("mc_sd_5", F.CONTRAST, "Habit keeps the needle fixed; one deliberate step shifts the angle."),
            v("mc_sd_6", F.QUESTION, "Does this heading still fit what you want a month from today?"),
            v("mc_sd_7", F.CONCRETE_IMAGE, "Small rudder shifts early move a boat miles from its old track.", metaphor = M.WATER),
            v("mc_sd_8", F.OBSERVATION, "You steer the course by what you repeat next."),
        )
    }

    fun voiceFramingDailyVariants(voice: GuidanceVoice, isTurned: Boolean): List<TarotCopyVariant> = when (voice) {
        GuidanceVoice.PRECISE -> if (isTurned) listOf(
            v("vfd_pt_1", F.OBSERVATION, "The turned aspect points straight to a hitch in the routine."),
            v("vfd_pt_2", F.CONCRETE_IMAGE, "A needle sitting off-zero flags where quiet slack crept in.", metaphor = M.CRAFT),
            v("vfd_pt_3", F.ANTI_ADVICE, "Avoid shrugging off the stall as mere bad luck."),
            v("vfd_pt_4", F.MICRO_ACTION, "Verify the plain facts before adding speed again."),
            v("vfd_pt_5", F.CONTRAST, "Guessing smooths the edge; checking shows the real bend."),
            v("vfd_pt_6", F.QUESTION, "Which detail slipped past your last honest check?"),
            v("vfd_pt_7", F.CONCRETE_IMAGE, "Frost inside a seam widens unless scraped clean first.", metaphor = M.NATURE),
            v("vfd_pt_8", F.OBSERVATION, "Exact attention fixes what loud effort only hides."),
        ) else listOf(
            v("vfd_pu_1", F.OBSERVATION, "Upright, the card sets a sober baseline for today."),
            v("vfd_pu_2", F.CONCRETE_IMAGE, "It reads like a flat steel ruler with zero gloss.", metaphor = M.CRAFT),
            v("vfd_pu_3", F.ANTI_ADVICE, "Drop the habit of gilding facts that already stand sharp."),
            v("vfd_pu_4", F.MICRO_ACTION, "Keep to verifiable details from the very first step."),
            v("vfd_pu_5", F.CONTRAST, "Plain numbers outlast sweeping claims every single time."),
            v("vfd_pu_6", F.QUESTION, "What single fact holds up under cold daylight?"),
            v("vfd_pu_7", F.CONCRETE_IMAGE, "Clear glass lets distortion show at once.", valence = V.CALM_ONLY, metaphor = M.LIGHT),
            v("vfd_pu_8", F.OBSERVATION, "Accuracy carries today farther than speed."),
        )
        GuidanceVoice.WARM -> if (isTurned) listOf(
            v("vfd_wt_1", F.OBSERVATION, "Turned, the day asks you to adjust your pace without blame."),
            v("vfd_wt_2", F.CONCRETE_IMAGE, "Like a dimmed lamp, the room stays clear yet gentler on the eye.", valence = V.CALM_ONLY, metaphor = M.LIGHT),
            v("vfd_wt_3", F.ANTI_ADVICE, "Stop grinding yourself against someone else's clock."),
            v("vfd_wt_4", F.MICRO_ACTION, "Ease the pressure slightly and let the thoughts settle."),
            v("vfd_wt_5", F.CONTRAST, "Harshness drains reserve; steady kindness keeps you upright."),
            v("vfd_wt_6", F.QUESTION, "Where could a softer pace spare needless wear today?"),
            v("vfd_wt_7", F.CONCRETE_IMAGE, "A tight cord lasts longer once you loosen a single turn.", metaphor = M.CRAFT),
            v("vfd_wt_8", F.OBSERVATION, "Rough edges call for honesty first, not self-scolding."),
        ) else listOf(
            v("vfd_wu_1", F.OBSERVATION, "Upright, the day backs an even, grounded human rhythm."),
            v("vfd_wu_2", F.CONCRETE_IMAGE, "Dry ground beneath your boots asks for steady steps, not leaps.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("vfd_wu_3", F.ANTI_ADVICE, "Avoid turning a workable day into an exhausting race.", valence = V.CALM_ONLY),
            v("vfd_wu_4", F.MICRO_ACTION, "Take one thoughtful step at the pace you can keep."),
            v("vfd_wu_5", F.CONTRAST, "Quiet consistency builds more than one frantic burst."),
            v("vfd_wu_6", F.QUESTION, "What small allowance keeps your day humane today?"),
            v("vfd_wu_7", F.CONCRETE_IMAGE, "Warm tea cools best on its own without constant blowing.", valence = V.CALM_ONLY),
            v("vfd_wu_8", F.OBSERVATION, "Staying honest with your limits protects the whole day."),
        )
        GuidanceVoice.FOCUSED -> if (isTurned) listOf(
            v("vfd_ft_1", F.OBSERVATION, "Turned, the card names the knot holding back your day."),
            v("vfd_ft_2", F.CONCRETE_IMAGE, "Clear the obstruction first before opening the valve wide.", metaphor = M.WATER),
            v("vfd_ft_3", F.ANTI_ADVICE, "Hold off on charging ahead while the jam sits behind you."),
            v("vfd_ft_4", F.MICRO_ACTION, "Narrow the plan and clear one blocker before noon."),
            v("vfd_ft_5", F.CONTRAST, "Extra force jams the latch; the exact angle frees it."),
            v("vfd_ft_6", F.QUESTION, "Which single tangle steals half your attention right now?"),
            v("vfd_ft_7", F.CONCRETE_IMAGE, "A wedge pulled clean drops the whole stack back in line.", metaphor = M.CRAFT),
            v("vfd_ft_8", F.OBSERVATION, "One cleared hitch frees more room than five quick errands."),
        ) else listOf(
            v("vfd_fu_1", F.OBSERVATION, "Upright, the day narrows down to one clear move."),
            v("vfd_fu_2", F.CONCRETE_IMAGE, "Aim one arrow cleanly instead of spraying the whole wall.", metaphor = M.BATTLE),
            v("vfd_fu_3", F.ANTI_ADVICE, "Refrain from scattering focus across minor errands."),
            v("vfd_fu_4", F.MICRO_ACTION, "Turn this card into one finished task before dusk."),
            v("vfd_fu_5", F.CONTRAST, "Busy hands hide drift; one closed job proves direction."),
            v("vfd_fu_6", F.QUESTION, "What matters most to finish while your sight stays sharp?"),
            v("vfd_fu_7", F.CONCRETE_IMAGE, "Sharp light cuts a single clean edge across the desk.", metaphor = M.LIGHT),
            v("vfd_fu_8", F.OBSERVATION, "Directness saves hours of circular talk."),
        )
    }

    fun dailyMoonVoiceActionVariants(voice: GuidanceVoice): List<TarotCopyVariant> = when (voice) {
        GuidanceVoice.PRECISE -> listOf(
            v("dmv_p_1", F.OBSERVATION, "Clean facts and order decide more today than loud impulse."),
            v("dmv_p_2", F.CONCRETE_IMAGE, "Check every joint like a carpenter before hanging weight.", metaphor = M.CRAFT),
            v("dmv_p_3", F.ANTI_ADVICE, "Never mistake a sharp hunch for a verified condition."),
            v("dmv_p_4", F.MICRO_ACTION, "Write one premise down and test it in plain daylight.", metaphor = M.LIGHT),
            v("dmv_p_5", F.CONTRAST, "Wishful talk blurs edges; plain terms hold firm."),
            v("dmv_p_6", F.QUESTION, "Which assumption would fail first under close scrutiny?"),
            v("dmv_p_7", F.CONCRETE_IMAGE, "A plumb line catches a lean the bare eye excuses.", metaphor = M.CRAFT),
            v("dmv_p_8", F.OBSERVATION, "Order keeps guesswork out of small decisions."),
        )
        GuidanceVoice.WARM -> listOf(
            v("dmv_w_1", F.OBSERVATION, "An even rhythm rings truer today than sudden sprints.", valence = V.CALM_ONLY),
            v("dmv_w_2", F.CONCRETE_IMAGE, "Keep steady breath, as on a long climb with no hurry.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("dmv_w_3", F.ANTI_ADVICE, "Drop harsh self-talk when progress looks quiet and slow."),
            v("dmv_w_4", F.MICRO_ACTION, "Leave honest breathing room inside today's plans."),
            v("dmv_w_5", F.CONTRAST, "Rushing wears down nerves; steady care lasts past evening."),
            v("dmv_w_6", F.QUESTION, "Where can you stay firm without turning hard?"),
            v("dmv_w_7", F.CONCRETE_IMAGE, "A level path saves strength for the steeper mile ahead.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("dmv_w_8", F.OBSERVATION, "Quiet honesty keeps a tense day manageable."),
        )
        GuidanceVoice.FOCUSED -> listOf(
            v("dmv_f_1", F.OBSERVATION, "One finished task outweighs five half-started pieces today."),
            v("dmv_f_2", F.CONCRETE_IMAGE, "Trim side branches so the trunk carries the whole weight.", metaphor = M.NATURE),
            v("dmv_f_3", F.ANTI_ADVICE, "Stop feeding minor errands at the cost of the core job."),
            v("dmv_f_4", F.MICRO_ACTION, "Pick one job and close it cleanly before nightfall."),
            v("dmv_f_5", F.CONTRAST, "Speed thrills for an hour; completion holds all week."),
            v("dmv_f_6", F.QUESTION, "Which task deserves your freshest hour first?"),
            v("dmv_f_7", F.CONCRETE_IMAGE, "A narrow chisel bites deeper than a wide dull blade.", metaphor = M.CRAFT),
            v("dmv_f_8", F.OBSERVATION, "Trimmer plans leave fewer loose ends behind."),
        )
    }

    fun stateLensVariants(voice: GuidanceVoice, isTurned: Boolean): List<TarotCopyVariant> = when (voice) {
        GuidanceVoice.PRECISE -> if (isTurned) listOf(
            v("stl_pt_1", F.OBSERVATION, "The turned angle points straight to where the math slipped."),
            v("stl_pt_2", F.CONCRETE_IMAGE, "A tilted dial misleads every step until trued again.", metaphor = M.CRAFT),
            v("stl_pt_3", F.ANTI_ADVICE, "Drop the habit of dressing weak claims in tidy prose."),
            v("stl_pt_4", F.MICRO_ACTION, "Find one flawed assumption and re-figure from bare facts."),
            v("stl_pt_5", F.CONTRAST, "Neat phrasing comforts pride; raw figures keep you safe."),
            v("stl_pt_6", F.QUESTION, "What evidence contradicts the story you prefer?"),
            v("stl_pt_7", F.CONCRETE_IMAGE, "A warped rule turns every straight mark crooked.", metaphor = M.CRAFT),
            v("stl_pt_8", F.OBSERVATION, "Clear errors found early cost far less to mend."),
        ) else listOf(
            v("stl_pu_1", F.OBSERVATION, "Upright, the angle sets a crisp baseline for today's calls."),
            v("stl_pu_2", F.CONCRETE_IMAGE, "It hangs like a brass plumb bob showing any lean at once.", metaphor = M.CRAFT),
            v("stl_pu_3", F.ANTI_ADVICE, "Avoid blurring a clean edge with spare caveats."),
            v("stl_pu_4", F.MICRO_ACTION, "Hold one verified marker and check steps against it."),
            v("stl_pu_5", F.CONTRAST, "Extra commentary hides clarity; plain measure reveals it."),
            v("stl_pu_6", F.QUESTION, "What stays solid even if everyone else doubts it?"),
            v("stl_pu_7", F.CONCRETE_IMAGE, "Morning light throws sharp lines across bare stone.", valence = V.CALM_ONLY, metaphor = M.LIGHT),
            v("stl_pu_8", F.OBSERVATION, "Firm standards spare wasted second-guessing."),
        )
        GuidanceVoice.WARM -> if (isTurned) listOf(
            v("stl_wt_1", F.OBSERVATION, "Turned, this angle asks you to ease inner strain and look."),
            v("stl_wt_2", F.CONCRETE_IMAGE, "Slack a taut string slightly before it snaps outright.", metaphor = M.MUSIC),
            v("stl_wt_3", F.ANTI_ADVICE, "Refrain from demanding double work on a heavy day."),
            v("stl_wt_4", F.MICRO_ACTION, "Lower the bar one notch and protect what reserve remains."),
            v("stl_wt_5", F.CONTRAST, "Endurance survives limits; stubbornness burns straight through them."),
            v("stl_wt_6", F.QUESTION, "Which expectation feels needlessly brutal right now?"),
            v("stl_wt_7", F.CONCRETE_IMAGE, "Rest repairs a bruised frame faster than harsh marching.", metaphor = M.ROAD),
            v("stl_wt_8", F.OBSERVATION, "Honesty about fatigue steadies the ground beneath you."),
        ) else listOf(
            v("stl_wu_1", F.OBSERVATION, "Upright, this angle backs a live, sustainable stride.", valence = V.CALM_ONLY),
            v("stl_wu_2", F.CONCRETE_IMAGE, "The track under your boots sits level; walk unhurried.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("stl_wu_3", F.ANTI_ADVICE, "Avoid shattering your rhythm to chase someone's rush."),
            v("stl_wu_4", F.MICRO_ACTION, "Keep an even voice in hard talks and plain errands."),
            v("stl_wu_5", F.CONTRAST, "Measured warmth travels farther than anxious urgency."),
            v("stl_wu_6", F.QUESTION, "What lets you stay steady without closing off?"),
            v("stl_wu_7", F.CONCRETE_IMAGE, "A quiet harbor holds ships safe between shifting winds.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("stl_wu_8", F.OBSERVATION, "Measured effort leaves strength for tomorrow."),
        )
        GuidanceVoice.FOCUSED -> if (isTurned) listOf(
            v("stl_ft_1", F.OBSERVATION, "Turned, the angle flags the single hitch stalling the rest."),
            v("stl_ft_2", F.CONCRETE_IMAGE, "Haul the fallen log off the rut so wheels roll freely.", metaphor = M.ROAD),
            v("stl_ft_3", F.ANTI_ADVICE, "Stop shoving force into a passage that sits blocked."),
            v("stl_ft_4", F.MICRO_ACTION, "Untie one blocking knot ahead of every smaller task.", metaphor = M.CRAFT),
            v("stl_ft_5", F.CONTRAST, "Clearing one jam beats pushing ten side efforts sideways."),
            v("stl_ft_6", F.QUESTION, "What stays stuck until you face that single obstacle?"),
            v("stl_ft_7", F.CONCRETE_IMAGE, "One slipped stone jams a whole millwheel.", metaphor = M.ARCHITECTURE),
            v("stl_ft_8", F.OBSERVATION, "Direct removal beats working around the block forever."),
        ) else listOf(
            v("stl_fu_1", F.OBSERVATION, "Upright, the angle turns mood straight into usable work."),
            v("stl_fu_2", F.CONCRETE_IMAGE, "Weight sits on one pivot; pull cleanly and stop tinkering.", metaphor = M.CRAFT),
            v("stl_fu_3", F.ANTI_ADVICE, "Keep clarity off idle talk and half-formed side errands."),
            v("stl_fu_4", F.MICRO_ACTION, "Lock in one concrete outcome before the day shuts."),
            v("stl_fu_5", F.CONTRAST, "Sharp intent shows in finished deeds, never loud plans."),
            v("stl_fu_6", F.QUESTION, "Which decisive act clears the deck fastest today?"),
            v("stl_fu_7", F.CONCRETE_IMAGE, "One clean strike splits wood along the grain.", metaphor = M.CRAFT),
            v("stl_fu_8", F.OBSERVATION, "Plain follow-through carries the whole weight here."),
        )
    }
}
