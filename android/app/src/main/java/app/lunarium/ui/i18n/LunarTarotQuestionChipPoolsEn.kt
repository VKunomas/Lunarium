package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotSpreadKind

/**
 * Author-crafted US English question chip pools (23 buckets x 15 = 345 questions).
 * Mirrors exact keys and Fork 0/2 semantics in [LunarTarotQuestionChipPoolsRu].
 */
internal object LunarTarotQuestionChipPoolsEn {
    private fun c(key: String, text: String) = TarotQuestionChipItem(key, text)

    val calibration: Map<CalibrationStateTag, List<TarotQuestionChipItem>> = mapOf(
        CalibrationStateTag.ENERGIZED to listOf(
            c("cal_energized_0", "Where should this surge of drive go?"), c("cal_energized_1", "Which hard task merits my focus now?"),
            c("cal_energized_2", "Where does speed help, and where restraint?"), c("cal_energized_3", "What can I close before pace slows?"),
            c("cal_energized_4", "How do I keep effort off minor errands?"), c("cal_energized_5", "Which overdue start fits this lift?"),
            c("cal_energized_6", "Is my rush aimed at what truly counts?"), c("cal_energized_7", "One bold step or three steady checks?"),
            c("cal_energized_8", "Who needs a clear answer from me today?"), c("cal_energized_9", "Can I finish one clear piece by dusk?"),
            c("cal_energized_10", "At what hour should I stop pushing?"), c("cal_energized_11", "Does boldness outrun judgment right now?"),
            c("cal_energized_12", "Should I test this spark on a small scale?"), c("cal_energized_13", "Will acting early create needless friction?"),
            c("cal_energized_14", "What single result makes the lift count?"),
        ),
        CalibrationStateTag.STEADY to listOf(
            c("cal_steady_0", "What deserves cementing while calm holds?"), c("cal_steady_1", "Which loose end can I tidy right now?"),
            c("cal_steady_2", "Where does even pace reveal fresh detail?"), c("cal_steady_3", "What can I simplify before urgency hits?"),
            c("cal_steady_4", "How do I guard this steady rhythm?"), c("cal_steady_5", "Is one habit quietly wearing thin?"),
            c("cal_steady_6", "Does quiet comfort hide an overdue call?"), c("cal_steady_7", "Which routine still earns its place?"),
            c("cal_steady_8", "Can I prepare tomorrow while air is clear?"), c("cal_steady_9", "Who appreciates steady presence right now?"),
            c("cal_steady_10", "Should I deepen craft or open new ground?"), c("cal_steady_11", "Are my standards drifting out of focus?"),
            c("cal_steady_12", "When will this calm window narrow again?"), c("cal_steady_13", "One quiet improvement worth keeping?"),
            c("cal_steady_14", "What small repair spares trouble later?"),
        ),
        CalibrationStateTag.LOW_ENERGY to listOf(
            c("cal_low_energy_0", "What can wait so I keep my strength?"), c("cal_low_energy_1", "Which smallest step covers the main duty?"),
            c("cal_low_energy_2", "Which commitment is fairer to decline now?"), c("cal_low_energy_3", "What drains more than it looks from afar?"),
            c("cal_low_energy_4", "How do I lower load without guilt?"), c("cal_low_energy_5", "Where is rest smarter than stubborn grit?"),
            c("cal_low_energy_6", "Can I postpone this talk until tomorrow?"), c("cal_low_energy_7", "Who can share a slice of this burden?"),
            c("cal_low_energy_8", "Is plain maintenance enough for one day?"), c("cal_low_energy_9", "Am I expecting full speed on empty?"),
            c("cal_low_energy_10", "Should I drop polish and keep it bare?"), c("cal_low_energy_11", "What single chore genuinely needs my hands?"),
            c("cal_low_energy_12", "Does quiet solitude restore clarity faster?"), c("cal_low_energy_13", "One kind limit to hold before evening?"),
            c("cal_low_energy_14", "Will tomorrow feel clearer after sleep?"),
        ),
        CalibrationStateTag.STUCK to listOf(
            c("cal_stuck_0", "Which simple move unblocks the stall?"), c("cal_stuck_1", "Which fixed rule have I never checked?"),
            c("cal_stuck_2", "What shifts if I try a rough version?"), c("cal_stuck_3", "Where am I looping instead of choosing?"),
            c("cal_stuck_4", "How do I break inertia in ten minutes?"), c("cal_stuck_5", "Can I cut the task in half and begin?"),
            c("cal_stuck_6", "Who sees the jam from outside clearly?"), c("cal_stuck_7", "Is waiting helping or feeding doubt?"),
            c("cal_stuck_8", "Should I swap tools or alter the angle?"), c("cal_stuck_9", "Does perfection hold the door shut here?"),
            c("cal_stuck_10", "What happens if I drop one side aim?"), c("cal_stuck_11", "Are two goals colliding in silence?"),
            c("cal_stuck_12", "One small experiment I can test safely?"), c("cal_stuck_13", "Will fresh air loosen this tight knot?"),
            c("cal_stuck_14", "Where did I pause without naming why?"),
        ),
        CalibrationStateTag.ANXIOUS to listOf(
            c("cal_anxious_0", "Which plain fact steadies me right now?"), c("cal_anxious_1", "Which concrete risk calls for prep?"),
            c("cal_anxious_2", "Where am I straining past my reach?"), c("cal_anxious_3", "What brings clear sight within an hour?"),
            c("cal_anxious_4", "How do I separate rumor from evidence?"), c("cal_anxious_5", "Can I defer big calls until calm returns?"),
            c("cal_anxious_6", "Is this threat present or imagined ahead?"), c("cal_anxious_7", "Should I pause incoming noise for a while?"),
            c("cal_anxious_8", "Does talking plainly reduce the tight spin?"), c("cal_anxious_9", "Who offers grounded perspective on this?"),
            c("cal_anxious_10", "What worst case can I calmly prepare for?"), c("cal_anxious_11", "Are my worries rooted in one missing answer?"),
            c("cal_anxious_12", "One steady anchor to lean on this evening?"), c("cal_anxious_13", "Will checking facts quiet the guessing?"),
            c("cal_anxious_14", "Which control habit actually raises tension?"),
        ),
        CalibrationStateTag.CONFLICT to listOf(
            c("cal_conflict_0", "What must be said, and what held back?"), c("cal_conflict_1", "What principle stays worth defending here?"),
            c("cal_conflict_2", "Where do facts split from expectations?"), c("cal_conflict_3", "How do I state a limit without heat?"),
            c("cal_conflict_4", "Which hurt sits under this sharp dispute?"), c("cal_conflict_5", "Can I hear their point before replying?"),
            c("cal_conflict_6", "Is winning worth the lasting bitter mark?"), c("cal_conflict_7", "Should this exchange wait for cooler air?"),
            c("cal_conflict_8", "Does pride keep the argument alive now?"), c("cal_conflict_9", "Who owns which share of this friction?"),
            c("cal_conflict_10", "What common ground still sits untouched?"), c("cal_conflict_11", "Are we arguing over words or real terms?"),
            c("cal_conflict_12", "One plain phrase that resets the tone?"), c("cal_conflict_13", "Will silence speak clearer than rebuttal?"),
            c("cal_conflict_14", "Where did I cross a line without noting?"),
        ),
        CalibrationStateTag.UNCERTAIN to listOf(
            c("cal_uncertain_0", "Which detail needs checking first?"), c("cal_uncertain_1", "What missing fact permits a calm choice?"),
            c("cal_uncertain_2", "What clears up if I wait a full day?"), c("cal_uncertain_3", "Which question do I keep pushing aside?"),
            c("cal_uncertain_4", "How do I act safely while sight is dim?"), c("cal_uncertain_5", "Can I test a slice before committing?"),
            c("cal_uncertain_6", "Is more data needed or firmer nerve?"), c("cal_uncertain_7", "Should I narrow options down to two?"),
            c("cal_uncertain_8", "Does delay preserve freedom or close it?"), c("cal_uncertain_9", "Who holds the missing piece of context?"),
            c("cal_uncertain_10", "What assumption stays untested so far?"), c("cal_uncertain_11", "Are two fears wearing the same mask here?"),
            c("cal_uncertain_12", "One reversible move open right now?"), c("cal_uncertain_13", "Will writing terms plain expose the tilt?"),
            c("cal_uncertain_14", "Where do I actually know more than I admit?"),
        ),
    )

    val bioLow: Map<String, List<TarotQuestionChipItem>> = mapOf(
        "phys" to listOf(
            c("bio_lo_phys_0", "How do I pace effort on low stamina?"), c("bio_lo_phys_1", "Which task moves so I avoid burnout?"),
            c("bio_lo_phys_2", "Where is a real pause smarter than grit?"), c("bio_lo_phys_3", "What genuinely needs my hands now?"),
            c("bio_lo_phys_4", "Which errand can leave the schedule?"), c("bio_lo_phys_5", "Can I shorten this outing without harm?"),
            c("bio_lo_phys_6", "Is light work enough until rest catches up?"), c("bio_lo_phys_7", "Should heavy lifting shift to next week?"),
            c("bio_lo_phys_8", "Does early rest spare two slow days?"), c("bio_lo_phys_9", "Who can cover one routine step for me?"),
            c("bio_lo_phys_10", "What habit quietly taxes my frame?"), c("bio_lo_phys_11", "Are late hours stealing steady focus?"),
            c("bio_lo_phys_12", "One plain boundary around effort today?"), c("bio_lo_phys_13", "Will gentle motion serve better than rest?"),
            c("bio_lo_phys_14", "Where am I pushing out of pure pride?"),
        ),
        "emo" to listOf(
            c("bio_lo_emo_0", "Where should I keep my calm steady?"), c("bio_lo_emo_1", "Which talk belongs on a calmer day?"),
            c("bio_lo_emo_2", "What dispute is not worth my nerves?"), c("bio_lo_emo_3", "Where can I ease pressure on both sides?"),
            c("bio_lo_emo_4", "How do I answer sharpness without sting?"), c("bio_lo_emo_5", "Can I step outside the room for air?"),
            c("bio_lo_emo_6", "Is silence kinder than a tired reply?"), c("bio_lo_emo_7", "Should delicate topics wait until rested?"),
            c("bio_lo_emo_8", "Does solitude help settle raw edges?"), c("bio_lo_emo_9", "Who respects a quiet pace right now?"),
            c("bio_lo_emo_10", "What small comfort asks no apology?"), c("bio_lo_emo_11", "Are minor slights looking louder than real?"),
            c("bio_lo_emo_12", "One honest line to pause an argument?"), c("bio_lo_emo_13", "Will patience cool what feels urgent now?"),
            c("bio_lo_emo_14", "Which expectation can soften for a day?"),
        ),
        "intel" to listOf(
            c("bio_lo_intel_0", "Which call waits for a clearer head?"), c("bio_lo_intel_1", "Which figures deserve a second pass?"),
            c("bio_lo_intel_2", "Where does routine beat inventing anew?"), c("bio_lo_intel_3", "Which extra chore leaves the list now?"),
            c("bio_lo_intel_4", "How do I cut decisions down to basics?"), c("bio_lo_intel_5", "Can I keep plans simple until morning?"),
            c("bio_lo_intel_6", "Is mental fog warning me to slow down?"), c("bio_lo_intel_7", "Should dense reading wait one full day?"),
            c("bio_lo_intel_8", "Does writing notes down reduce scatter?"), c("bio_lo_intel_9", "Who can double-check this tricky detail?"),
            c("bio_lo_intel_10", "What half-formed claim stays unverified?"), c("bio_lo_intel_11", "Are constant switches eroding attention?"),
            c("bio_lo_intel_12", "One tidy job suited to a slow mind?"), c("bio_lo_intel_13", "Will a brief walk clear lingering haze?"),
            c("bio_lo_intel_14", "Where do I pretend focus stays sharp?"),
        ),
    )

    val bioHigh: Map<String, List<TarotQuestionChipItem>> = mapOf(
        "phys" to listOf(
            c("bio_hi_phys_0", "Which real task earns this stamina?"), c("bio_hi_phys_1", "What old chore closes in one clean push?"),
            c("bio_hi_phys_2", "Where does direct work pay off fast?"), c("bio_hi_phys_3", "How do I spare strength from trivia?"),
            c("bio_hi_phys_4", "Which repair has waited far too long?"), c("bio_hi_phys_5", "Can I finish heavy chores before noon?"),
            c("bio_hi_phys_6", "Is there room to start something lasting?"), c("bio_hi_phys_7", "Should I tackle the steepest step first?"),
            c("bio_hi_phys_8", "Does brisk pacing beat slow tinkering?"), c("bio_hi_phys_9", "Who benefits from steady help right now?"),
            c("bio_hi_phys_10", "What physical goal deserves clean focus?"), c("bio_hi_phys_11", "Are quick wins hiding the real job?"),
            c("bio_hi_phys_12", "One bold stretch to take while strong?"), c("bio_hi_phys_13", "Will disciplined pace avoid evening crash?"),
            c("bio_hi_phys_14", "Where does stamina carry others forward?"),
        ),
        "emo" to listOf(
            c("bio_hi_emo_0", "Who merits an honest talk while open?"), c("bio_hi_emo_1", "Where does plain truth beat politeness?"),
            c("bio_hi_emo_2", "Which tense topic feels easier to face?"), c("bio_hi_emo_3", "Who needs to hear my clear stance now?"),
            c("bio_hi_emo_4", "How do I turn warmth into fair action?"), c("bio_hi_emo_5", "Can I repair a strained bond plainly?"),
            c("bio_hi_emo_6", "Is direct praise overdue for someone?"), c("bio_hi_emo_7", "Should I listen deeper before speaking?"),
            c("bio_hi_emo_8", "Does candor clear lingering awkward air?"), c("bio_hi_emo_9", "What shared moment strengthens trust now?"),
            c("bio_hi_emo_10", "Which unspoken gratitude deserves words?"), c("bio_hi_emo_11", "Are polite habits blocking real closeness?"),
            c("bio_hi_emo_12", "One brave question to ask with calm?"), c("bio_hi_emo_13", "Will openness invite honesty back?"),
            c("bio_hi_emo_14", "Where can steady care ease old friction?"),
        ),
        "intel" to listOf(
            c("bio_hi_intel_0", "Which idea deserves clear rigor now?"), c("bio_hi_intel_1", "Which plan hides a quiet weak joint?"),
            c("bio_hi_intel_2", "What dense piece yields to sharp focus?"), c("bio_hi_intel_3", "What needs cold math over guesswork?"),
            c("bio_hi_intel_4", "How do I simplify a tangled proposal?"), c("bio_hi_intel_5", "Can I solve the core puzzle before dusk?"),
            c("bio_hi_intel_6", "Is a sharper method ready to replace old?"), c("bio_hi_intel_7", "Should I challenge my own first thesis?"),
            c("bio_hi_intel_8", "Does plain writing expose weak logic?"), c("bio_hi_intel_9", "Who sharpens my thinking in dialogue?"),
            c("bio_hi_intel_10", "What pattern repeats across recent notes?"), c("bio_hi_intel_11", "Are clever details masking simple truth?"),
            c("bio_hi_intel_12", "One thorny choice to settle cleanly now?"), c("bio_hi_intel_13", "Will quiet study beat another meeting?"),
            c("bio_hi_intel_14", "Where does precision save future effort?"),
        ),
    )

    val lunarWave: Map<TarotLunarWave, List<TarotQuestionChipItem>> = mapOf(
        TarotLunarWave.NEW_SEEDING to listOf(
            c("wave_new_0", "What intention fits the new cycle?"), c("wave_new_1", "What deserves plain words at the start?"),
            c("wave_new_2", "Which plan holds through coming weeks?"), c("wave_new_3", "What old habit clears room for new?"),
            c("wave_new_4", "Which first mark sets an honest course?"), c("wave_new_5", "How do I keep this seed small and live?"),
            c("wave_new_6", "Can I begin without chasing instant proof?"), c("wave_new_7", "Is one promise enough for this cycle?"),
            c("wave_new_8", "Should I hold this aim quiet for a week?"), c("wave_new_9", "Does a blank page invite bolder framing?"),
            c("wave_new_10", "Who walks with me into this fresh turn?"), c("wave_new_11", "Are borrowed goals crowding out my own?"),
            c("wave_new_12", "One clean rule to start this month right?"), c("wave_new_13", "Will smaller steps keep this alive?"),
            c("wave_new_14", "Where does curiosity ask for a trial?"),
        ),
        TarotLunarWave.WAXING_BUILDING to listOf(
            c("wave_wax_0", "Which effort should grow with the Moon?"), c("wave_wax_1", "Where does craft beat speeding up?"),
            c("wave_wax_2", "What steady push shifts things this week?"), c("wave_wax_3", "What keeps this work from gaining stride?"),
            c("wave_wax_4", "Which part calls for firmer follow-up?"), c("wave_wax_5", "How do I keep growth solid, not brittle?"),
            c("wave_wax_6", "Can I trim side tasks while pace rises?"), c("wave_wax_7", "Is the early shape holding under load?"),
            c("wave_wax_8", "Should I mark one firm milestone now?"), c("wave_wax_9", "Does steady repetition build trust here?"),
            c("wave_wax_10", "Who adds useful weight to this build?"), c("wave_wax_11", "Are fresh ideas distracting from finish?"),
            c("wave_wax_12", "One concrete addition worth making next?"), c("wave_wax_13", "Will patience keep seams tight as it grows?"),
            c("wave_wax_14", "Where does momentum reward focus now?"),
        ),
        TarotLunarWave.FULL_ILLUMINATION to listOf(
            c("wave_full_0", "What has finally come into plain view?"), c("wave_full_1", "Which result stands ripe to be named?"),
            c("wave_full_2", "Where is truth simpler than guesswork?"), c("wave_full_3", "What asks to be said without softening?"),
            c("wave_full_4", "Which call can hide no longer in waiting?"), c("wave_full_5", "How do I meet full glare with composure?"),
            c("wave_full_6", "Can I acknowledge what actually succeeded?"), c("wave_full_7", "Is tension peaking because facts arrived?"),
            c("wave_full_8", "Should I speak plainly while light holds?"), c("wave_full_9", "Does bright light reveal one hairline crack?"),
            c("wave_full_10", "Who deserves straight news right now?"), c("wave_full_11", "Are loud feelings clouding clear proof?"),
            c("wave_full_12", "One stark fact impossible to sidestep?"), c("wave_full_13", "Will honesty cool drama once spoken?"),
            c("wave_full_14", "Where has effort already reached harvest?"),
        ),
        TarotLunarWave.WANING_RELEASE to listOf(
            c("wave_wane_0", "What stands ready to close right now?"), c("wave_wane_1", "Which loose thread wraps without regret?"),
            c("wave_wane_2", "Where do I feed what ran its course?"), c("wave_wane_3", "What lesson stays from this stretch?"),
            c("wave_wane_4", "What can I put down to free my hands?"), c("wave_wane_5", "How do I end this cleanly, not bitterly?"),
            c("wave_wane_6", "Can I clear clutter before the turn ends?"), c("wave_wane_7", "Is clinging outlasting its real worth?"),
            c("wave_wane_8", "Should I close accounts with quiet grace?"), c("wave_wane_9", "Does slowing down help finish properly?"),
            c("wave_wane_10", "Who needs a plain goodbye or closure?"), c("wave_wane_11", "Are old rules still riding empty habit?"),
            c("wave_wane_12", "One weight easy to drop before dusk?"), c("wave_wane_13", "Will clearing space invite honest rest?"),
            c("wave_wane_14", "Where does thinning out restore clarity?"),
        ),
    )

    val spread: Map<TarotSpreadKind, List<TarotQuestionChipItem>> = mapOf(
        TarotSpreadKind.MOMENT_PULSE to listOf(
            c("spr_moment_0", "What actually needs my attention now?"), c("spr_moment_1", "Which small detail am I overlooking?"),
            c("spr_moment_2", "What is the real crux of this moment?"), c("spr_moment_3", "What needs no immediate reaction here?"),
            c("spr_moment_4", "Which clue sets the tone for today?"), c("spr_moment_5", "How do I meet this hour squarely?"),
            c("spr_moment_6", "Can I pause long enough to see plainly?"), c("spr_moment_7", "Is urgency real or borrowed noise?"),
            c("spr_moment_8", "Should I act once or observe closer?"), c("spr_moment_9", "Does my mood skew what stands before me?"),
            c("spr_moment_10", "Who influences the pulse of this hour?"), c("spr_moment_11", "Are old worries echoing into fresh facts?"),
            c("spr_moment_12", "One plain gesture that fits the room?"), c("spr_moment_13", "Will slowing speech sharpen the outcome?"),
            c("spr_moment_14", "Where does calm attention pay most now?"),
        ),
        TarotSpreadKind.FORK_IN_PATH to listOf(
            c("spr_fork_0", "What is the cost of each path?"), c("spr_fork_1", "Which criterion truly governs this choice?"),
            c("spr_fork_2", "What do I gain and lose on option A?"), c("spr_fork_3", "Which option leaves less room for regret?"),
            c("spr_fork_4", "Which road holds firmer a month out?"), c("spr_fork_5", "How do I weigh comfort against growth?"),
            c("spr_fork_6", "Can I test option B in a small way?"), c("spr_fork_7", "Is hesitation disguising a clear lean?"),
            c("spr_fork_8", "Should I choose reversibly or firmly?"), c("spr_fork_9", "Does either track bend my core values?"),
            c("spr_fork_10", "Who feels the ripples of this turn?"), c("spr_fork_11", "Are both roads hiding the same demand?"),
            c("spr_fork_12", "One detail tipping the scales cleanly?"), c("spr_fork_13", "Will delaying narrow my real freedom?"),
            c("spr_fork_14", "Where does courage align with sense?"),
        ),
        TarotSpreadKind.POINT_OF_CLARITY to listOf(
            c("spr_clarity_0", "What keeps me from seeing this plainly?"), c("spr_clarity_1", "Which first step works cleanly today?"),
            c("spr_clarity_2", "Which assumption stalls this decision?"), c("spr_clarity_3", "What part stays genuinely in my hands?"),
            c("spr_clarity_4", "Which stale premise can I drop now?"), c("spr_clarity_5", "How do I test the core fact fast?"),
            c("spr_clarity_6", "Can I state the issue in one sentence?"), c("spr_clarity_7", "Is doubt guarding a simple honest no?"),
            c("spr_clarity_8", "Should I strip away outside opinions?"), c("spr_clarity_9", "Does silence make the choice sharper?"),
            c("spr_clarity_10", "Who holds clear view without a stake?"), c("spr_clarity_11", "Are extra details hiding the center?"),
            c("spr_clarity_12", "One plain check that settles guessing?"), c("spr_clarity_13", "Will naming the fear shrink its grip?"),
            c("spr_clarity_14", "Where do words disagree with conduct?"),
        ),
        TarotSpreadKind.DIALOGUE_BOUNDARIES to listOf(
            c("spr_dialogue_0", "Where does my fair boundary sit?"), c("spr_dialogue_1", "What is the other person saying plainly?"),
            c("spr_dialogue_2", "What unspoken point belongs in open air?"), c("spr_dialogue_3", "Where do I carry someone else's load?"),
            c("spr_dialogue_4", "Which terms keep this exchange workable?"), c("spr_dialogue_5", "How do I speak firmly without coldness?"),
            c("spr_dialogue_6", "Can I state my need without hedging?"), c("spr_dialogue_7", "Is silence keeping peace or building debt?"),
            c("spr_dialogue_8", "Should we agree on limits before warmth?"), c("spr_dialogue_9", "Does respect flow evenly both ways?"),
            c("spr_dialogue_10", "Who expects mind-reading over words?"), c("spr_dialogue_11", "Are old slights steering today's tone?"),
            c("spr_dialogue_12", "One clear request fair to ask aloud?"), c("spr_dialogue_13", "Will pausing reply keep dignity intact?"),
            c("spr_dialogue_14", "Where can kindness stay beside firmness?"),
        ),
        TarotSpreadKind.LUNAR_THRESHOLD to listOf(
            c("spr_threshold_0", "What belongs in the coming phase?"), c("spr_threshold_1", "Where should I avoid rushing results?"),
            c("spr_threshold_2", "What takeaway seals the finished stretch?"), c("spr_threshold_3", "What ripens outside my daily hurry?"),
            c("spr_threshold_4", "Which habit eases this turn cleanly?"), c("spr_threshold_5", "How do I cross the hinge without noise?"),
            c("spr_threshold_6", "Can I mark an ending before beginning?"), c("spr_threshold_7", "Is impatience blurring the quiet shift?"),
            c("spr_threshold_8", "Should I lighten load across this edge?"), c("spr_threshold_9", "Does the new cycle ask a slower beat?"),
            c("spr_threshold_10", "Who stays steady through this change?"), c("spr_threshold_11", "Are old rhythms resisting honest closure?"),
            c("spr_threshold_12", "One marker to carry past the threshold?"), c("spr_threshold_13", "Will stillness show what turns next?"),
            c("spr_threshold_14", "Where does timing ask plain restraint?"),
        ),
        TarotSpreadKind.SMALL_CROSS to listOf(
            c("spr_cross_0", "What support helps clear the main block?"), c("spr_cross_1", "Where does this lead if unchanged?"),
            c("spr_cross_2", "What helps here, and what cuts against?"), c("spr_cross_3", "Which turn shifts the whole balance?"),
            c("spr_cross_4", "What hard limit cannot be overlooked?"), c("spr_cross_5", "How do I steady the center before acting?"),
            c("spr_cross_6", "Can the friction reveal a hidden aid?"), c("spr_cross_7", "Is the real block inside or outside?"),
            c("spr_cross_8", "Should I brace support or cut drag first?"), c("spr_cross_9", "Does this course reflect my true aim?"),
            c("spr_cross_10", "Who stands beside me in this knot?"), c("spr_cross_11", "Are core and outcome pulling opposite?"),
            c("spr_cross_12", "One sober step that bends the arc?"), c("spr_cross_13", "Will facing the crack spare larger loss?"),
            c("spr_cross_14", "Where does honest sight change the end?"),
        ),
    )
}
