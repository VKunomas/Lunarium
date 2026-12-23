package app.lunarium.widget

import app.lunarium.domain.copy.CopySpeechForm as F
import app.lunarium.domain.copy.CycleTrigger as Tr
import app.lunarium.domain.copy.EnergyPolarity as P
import app.lunarium.domain.copy.LifeAxis as A
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister as T
import app.lunarium.widget.WidgetPersonalCopyPools.line as w

/**
 * Curated US-English widget pools: zero British spellings, zero clichés, zero Arcana names in
 * Rhythm/Science, zero abbreviations/percentages in personal copy, zero time-of-day locks.
 */
internal object WidgetCopyPoolsEn {
    private fun obs(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.OBSERVATION, a, t, tr, p, compact = c)
    private fun que(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.QUESTION, a, t, tr, p, compact = c)
    private fun act(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.MICRO_ACTION, a, t, tr, p, compact = c)
    private fun ant(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.ANTI_ADVICE, a, t, tr, p, compact = c)
    private fun img(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.CONCRETE_IMAGE, a, t, tr, p, compact = c)
    private fun ctr(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.CONTRAST, a, t, tr, p, compact = c)

    private val headlines: List<TaggedCopyLine> = listOf(
        // 54 everyday headlines (<= 15 chars, 9 per axis, 9 per form)
        obs("enh01", "Clear Course", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), obs("enh02", "Even Tone", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        obs("enh03", "Warm Rapport", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), obs("enh04", "Quiet Margin", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("enh05", "Tidy Order", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("enh06", "Long View", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        obs("enh07", "Steady Pace", A.WORK_FOCUS, T.FOCUSED, Tr.PHYSICAL, P.RISE), obs("enh08", "Calm Reserve", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        obs("enh09", "Open Tone", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("enh10", "What Counts?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY),
        que("enh11", "What Grounds?", A.ORDER_CLOSURE, T.FOCUSED, Tr.PHYSICAL, P.STEADY), que("enh12", "Which Way?", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE),
        que("enh13", "What Finishes?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), que("enh14", "Time to Pause?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        que("enh15", "Who Feels Near?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("enh16", "Worth Debating?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        que("enh17", "What Is Extra?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), que("enh18", "How Wide?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        act("enh19", "One Priority", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("enh20", "Easy Breath", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        act("enh21", "Kind Note", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), act("enh22", "Quiet Hour", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        act("enh23", "Trim the List", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("enh24", "Step Back", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        act("enh25", "Crisp Edit", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("enh26", "Light Warmup", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        act("enh27", "Plain Words", A.BONDS_WARMTH, T.PRECISE, Tr.EMOTIONAL, P.STEADY), ant("enh28", "Zero Rush", A.BOUNDARIES_SILENCE, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("enh29", "No Overload", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("enh30", "No Jolts", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.PHYSICAL, P.STEADY),
        ant("enh31", "Not All at Once", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("enh32", "Less Noise", A.BODY_RHYTHM, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        ant("enh33", "No Pressure", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ant("enh34", "No Excuses", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        ant("enh35", "Skip Backlog", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ant("enh36", "Do Not Force", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("enh37", "Clean Slate", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), img("enh38", "Still Water", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        img("enh39", "True Warmth", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), img("enh40", "Level Shore", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        img("enh41", "Neat Row", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("enh42", "High Ridge", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        img("enh43", "Fine Thread", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("enh44", "Fresh Air", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("enh45", "Gentle Echo", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ctr("enh46", "Signal vs Noise", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY),
        ctr("enh47", "Step and Pause", A.ORDER_CLOSURE, T.FOCUSED, Tr.PHYSICAL, P.STEADY), ctr("enh48", "Deep and Calm", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ctr("enh49", "Aim and Pace", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("enh50", "Lift and Poise", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ctr("enh51", "Soft and Plain", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), ctr("enh52", "Near and Far", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        ctr("enh53", "End and Reset", A.ORDER_CLOSURE, T.PRECISE, Tr.SKY_PHASE, P.STEADY), ctr("enh54", "Pace and Margin", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.PHYSICAL, P.RISE),
    )

    private val mysticHeadlines: List<TaggedCopyLine> = listOf(
        obs("enmh01", "Soft Light", A.PERSPECTIVE_TIME, T.WARM), obs("enmh02", "Phase Sign", A.WORK_FOCUS, T.PRECISE),
        obs("enmh03", "Pale Beam", A.BODY_RHYTHM, T.WARM), que("enmh04", "What Answers?", A.BONDS_WARMTH, T.WARM),
        que("enmh05", "Where Is Edge?", A.BOUNDARIES_SILENCE, T.PRECISE), que("enmh06", "What Ripens?", A.ORDER_CLOSURE, T.FOCUSED),
        act("enmh07", "Follow the Tide", A.BODY_RHYTHM, T.WARM), act("enmh08", "Hold the Thread", A.WORK_FOCUS, T.FOCUSED),
        act("enmh09", "Quiet Gesture", A.BONDS_WARMTH, T.WARM), ant("enmh10", "Unfazed Shadow", A.BOUNDARIES_SILENCE, T.PRECISE),
        ant("enmh11", "Skip Guessing", A.ORDER_CLOSURE, T.PRECISE), ant("enmh12", "Do Not Chase", A.PERSPECTIVE_TIME, T.WARM),
        img("enmh13", "Glass Tide", A.BONDS_WARMTH, T.WARM), img("enmh14", "Distant Shore", A.PERSPECTIVE_TIME, T.PRECISE),
        img("enmh15", "Living Echo", A.BODY_RHYTHM, T.WARM), ctr("enmh16", "Light and Shade", A.BOUNDARIES_SILENCE, T.PRECISE),
        ctr("enmh17", "Tide and Hush", A.ORDER_CLOSURE, T.FOCUSED), ctr("enmh18", "Form and Core", A.WORK_FOCUS, T.FOCUSED),
    )

    private val returnHeadlines: List<TaggedCopyLine> = listOf(
        obs("enrh01", "Cycle Return", A.PERSPECTIVE_TIME, T.PRECISE), obs("enrh02", "New Turn", A.WORK_FOCUS, T.FOCUSED),
        que("enrh03", "Where to Begin?", A.ORDER_CLOSURE, T.FOCUSED), que("enrh04", "What to Carry?", A.BONDS_WARMTH, T.WARM),
        act("enrh05", "Meet the Reset", A.BODY_RHYTHM, T.WARM), act("enrh06", "Drop Excess", A.BOUNDARIES_SILENCE, T.PRECISE),
        ant("enrh07", "Calm Reset", A.BODY_RHYTHM, T.WARM), ant("enrh08", "No Sharp Leaps", A.BOUNDARIES_SILENCE, T.PRECISE),
        img("enrh09", "Zero Point", A.PERSPECTIVE_TIME, T.PRECISE), img("enrh10", "Fresh Circle", A.ORDER_CLOSURE, T.FOCUSED),
        ctr("enrh11", "End and Start", A.WORK_FOCUS, T.PRECISE), ctr("enrh12", "Shift and Base", A.BONDS_WARMTH, T.WARM),
    )

    private val criticalHeadlines: List<TaggedCopyLine> = listOf(
        obs("ench01", "Tone Shift", A.BODY_RHYTHM, T.WARM), obs("ench02", "Rhythm Turn", A.WORK_FOCUS, T.PRECISE),
        que("ench03", "Where Is Level?", A.BOUNDARIES_SILENCE, T.PRECISE), que("ench04", "Need to Push?", A.ORDER_CLOSURE, T.FOCUSED),
        act("ench05", "Ease the Step", A.BODY_RHYTHM, T.WARM), act("ench06", "Hold a Pause", A.PERSPECTIVE_TIME, T.PRECISE),
        ant("ench07", "No Harsh Edge", A.BONDS_WARMTH, T.WARM), ant("ench08", "Skip Extremes", A.BOUNDARIES_SILENCE, T.FOCUSED),
        img("ench09", "Thin Threshold", A.PERSPECTIVE_TIME, T.WARM), img("ench10", "Crossing Line", A.WORK_FOCUS, T.PRECISE),
        ctr("ench11", "Shift and Calm", A.BONDS_WARMTH, T.WARM), ctr("ench12", "Between Waves", A.ORDER_CLOSURE, T.FOCUSED),
    )

    private val peakHeadlines: List<TaggedCopyLine> = listOf(
        obs("enph01", "Cycle Crest", A.WORK_FOCUS, T.FOCUSED, p = P.RISE), obs("enph02", "High Tide", A.BODY_RHYTHM, T.WARM, p = P.RISE),
        que("enph03", "Where to Aim?", A.WORK_FOCUS, T.PRECISE, p = P.RISE), que("enph04", "What Matters?", A.ORDER_CLOSURE, T.FOCUSED, p = P.RISE),
        act("enph05", "Direct Momentum", A.BODY_RHYTHM, T.FOCUSED, p = P.RISE), act("enph06", "Speak Clearly", A.BONDS_WARMTH, T.WARM, p = P.RISE),
        ant("enph07", "Stay Narrow", A.BOUNDARIES_SILENCE, T.PRECISE, p = P.RISE), ant("enph08", "Zero Frenzy", A.PERSPECTIVE_TIME, T.WARM, p = P.RISE),
        img("enph09", "Full Echo", A.BONDS_WARMTH, T.WARM, p = P.RISE), img("enph10", "Clear Crest", A.PERSPECTIVE_TIME, T.PRECISE, p = P.RISE),
        ctr("enph11", "Lift and Poise", A.ORDER_CLOSURE, T.FOCUSED, p = P.RISE), ctr("enph12", "Reach and Focus", A.BOUNDARIES_SILENCE, T.FOCUSED, p = P.RISE),
    )

    private val compactBodies: List<TaggedCopyLine> = listOf(
        // 72 compact self-contained everyday phrases (<= 36 chars, 12 per axis, 12 per form)
        obs("encb01", "Thoughts fall neatly into line", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), obs("encb02", "Steady stamina holds its ground", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        obs("encb03", "Tone in dialogue feels warm", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), obs("encb04", "Quiet space protects calm focus", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("encb05", "Small order brings steady relief", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("encb06", "The wide arc reads clearer today", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        obs("encb07", "Complex details feel lighter now", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), obs("encb08", "Vitality gathers without strain", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        obs("encb09", "Close ties read honesty quickly", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), obs("encb10", "Silence sharpens every decision", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("encb11", "Old loose ends align easily", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("encb12", "Daily tempo flows without jolts", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        que("encb13", "Which single task moves the day?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), que("encb14", "What pace keeps reserves intact?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        que("encb15", "Who would welcome a warm line?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), que("encb16", "Where does a clear line help?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        que("encb17", "Which open loop closes cleanly?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), que("encb18", "What still matters next month?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        que("encb19", "Where does noise steal attention?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RESTORE), que("encb20", "Would a brief stretch help now?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        que("encb21", "Where does grace beat debate?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("encb22", "Which task can wait a full day?", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.RESTORE),
        que("encb23", "What item belongs off the list?", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), que("encb24", "Where is this arc quietly going?", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE),
        act("encb25", "Finish one decisive item first", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("encb26", "Keep a gentle, even physical pace", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        act("encb27", "Send a brief, honest warm reply", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), act("encb28", "Claim thirty minutes of silence", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        act("encb29", "Close two lingering small items", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("encb30", "Match plans to actual reserves", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        act("encb31", "Sketch the next clean milestone", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), act("encb32", "Take an unhurried walk outside", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        act("encb33", "Voice appreciation without fanfare", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), act("encb34", "State one polite, firm limit", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        act("encb35", "Cut one extra item from today", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), act("encb36", "Log one calm note on this phase", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        ant("encb37", "Skip carrying borrowed urgency", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("encb38", "Heavy exertion can wait a day", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("encb39", "No need to over-explain choices", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE), ant("encb40", "Skip reflexive polite agreement", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        ant("encb41", "Stop holding errands in memory", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), ant("encb42", "Major decisions wait comfortably", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("encb43", "Minor tasks need zero rushing", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ant("encb44", "Speed yields to poise today", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ant("encb45", "Skip reading hidden barbs today", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ant("encb46", "Others' haste does not steer pace", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE),
        ant("encb47", "Avoid stacking unpaid promises", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ant("encb48", "Do not rush early conclusions", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        img("encb49", "Clean strokes on a quiet page", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), img("encb50", "Easy breath steadies the stride", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        img("encb51", "Warm words sit without armor", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), img("encb52", "A quiet harbor amid fast traffic", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        img("encb53", "Tools return neatly to place", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("encb54", "The ridge shows past light haze", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        img("encb55", "One sharp line beats a long note", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("encb56", "Light footing with zero baggage", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("encb57", "Even warmth lasts past the rush", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), img("encb58", "The door to static shuts softly", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        img("encb59", "Clear desk brings quick clarity", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), img("encb60", "A fresh turn sits near the bend", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        ctr("encb61", "Less static, sharper execution", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("encb62", "Even tempo outlasts a sprint", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ctr("encb63", "Calm tone persuades past volume", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ctr("encb64", "A brief no saves a long stretch", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE),
        ctr("encb65", "One finished piece beats five", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ctr("encb66", "A pause reads clearer than haste", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ctr("encb67", "Simple plans outlast dense maps", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), ctr("encb68", "Care today builds ease tomorrow", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ctr("encb69", "Closer ties, far less chatter", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), ctr("encb70", "Clear margins keep warmth intact", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        ctr("encb71", "Closing beats dragging old tasks", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("encb72", "Rhythm beats loud promises", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.SKY_PHASE, P.STEADY),
    )

    private val expandedBodies: List<TaggedCopyLine> = listOf(
        // 36 expanded 2-row literary phrases (<= 110 chars, 6 per axis, 6 per form)
        obs("eneb01", "Focus holds without strain — demanding work yields best to calm, sequential sorting.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE, c = false),
        obs("eneb02", "Physical reserves distribute evenly across the day when effort stays measured and unhurried.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY, c = false),
        obs("eneb03", "Emotional tone stays candid and warm: simple talks bring far more ease than debates.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        obs("eneb04", "Quiet boundaries fit well today; gentle distance keeps discernment crisp and composed.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        obs("eneb05", "Lingering details settle into tidy order, freeing real room for the central aim ahead.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        obs("eneb06", "Stepping back from small noise reveals which commitments truly deserve attention this cycle.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY, c = false),
        que("eneb07", "Which single piece of work brings real relief if carried cleanly to the finish line?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        que("eneb08", "Where does the body favor steady movement and fresh air rather than another burst of speed?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE, c = false),
        que("eneb09", "With whom feels easiest to speak plainly, without rushing to fix or defend every detail?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY, c = false),
        que("eneb10", "Which optional commitment quietly drains more focus than value over the coming stretch?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        que("eneb11", "Which deferred errand could close neatly inside fifteen quiet minutes of direct work?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        que("eneb12", "Viewed across the entire month, where does steady attention bring the cleanest return?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE, c = false),
        act("eneb13", "Choose one central priority and protect an uninterrupted block with notifications silenced.", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        act("eneb14", "Support stamina with an unhurried walk and steady hydration rather than extra pushing.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE, c = false),
        act("eneb15", "Send a concise, genuine note to someone worth staying quietly close with this week.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        act("eneb16", "Protect one quiet hour on the calendar and let optional conversations shift gracefully.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        act("eneb17", "Wrap three small loose notes or emails — order in tiny items immediately clears mental drag.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        act("eneb18", "Compare the week's plan against how energy actually moved over the past two weeks.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY, c = false),
        ant("eneb19", "Skip scattering focus on borrowed emergencies; precision outpaces busyness every time.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE, c = false),
        ant("eneb20", "Avoid testing stamina limits just to prove pace; a gentle gear preserves the whole week.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE, c = false),
        ant("eneb21", "Winning an argument rarely brings ease; a brief pause before replying guards trust best.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE, c = false),
        ant("eneb22", "Do not pad a clear decline with long excuses — a calm, concise boundary is enough.", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY, c = false),
        ant("eneb23", "Hold off on starting a sprawling new project while older loops still tug at attention.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        ant("eneb24", "Avoid forcing final verdicts on shifting plans; this arc still unfolds over coming days.", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE, c = false),
        img("eneb25", "Focused work looks like a crisp blueprint: only necessary lines, zero decorative clutter.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY, c = false),
        img("eneb26", "Reliable energy resembles a level river: few splashes, yet steady progress forward.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY, c = false),
        img("eneb27", "Candid conversation without urgency warms deeper than a dozen hurried check-ins.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        img("eneb28", "Clear limits act like a sheltered cove: order holds inside while noise drops away.", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE, c = false),
        img("eneb29", "Tidy structure resembles a well-kept desk: the needed thread waits in plain sight.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        img("eneb30", "A cycle travels like a rolling ridge line: ascent and rest alternate by design.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE, c = false),
        ctr("eneb31", "Loud busyness breeds fatigue, whereas quiet calculation produces tangible progress.", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        ctr("eneb32", "A sprint spends reserves fast, while a measured rhythm holds steady tone far longer.", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY, c = false),
        ctr("eneb33", "Softness in phrasing does not weaken resolve — it drops armor and clears dialogue.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        ctr("eneb34", "The calmer the personal boundary, the less friction shows up in everyday exchanges.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY, c = false),
        ctr("eneb35", "Closing one lingering task pays back more than adding five items to a long backlog.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        ctr("eneb36", "Pausing on a turn looks still, yet sets the exact line for what follows next.", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.SKY_PHASE, P.RESTORE, c = false),
    )

    private val return0Bodies: List<TaggedCopyLine> = listOf(
        obs("enr0_01", "The cycle resets with even reserve", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RISE), obs("enr0_02", "Birth phase aligns with today", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        que("enr0_03", "What course opens cleanly today?", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RISE), que("enr0_04", "What deserves this fresh turn?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY),
        act("enr0_05", "Set one crisp aim for the cycle", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.RISE), act("enr0_06", "Greet the reset with calm space", A.BOUNDARIES_SILENCE, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("enr0_07", "A new turn asks zero rushing", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE), ant("enr0_08", "Leave stale debates behind today", A.BONDS_WARMTH, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        img("enr0_09", "The circle closes cleanly today", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE), img("enr0_10", "A clean page opens this cycle", A.ORDER_CLOSURE, T.WARM, Tr.SKY_PHASE, P.RISE),
        ctr("enr0_11", "Past settles; fresh aim leads", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RISE), ctr("enr0_12", "Noise fades as a new arc begins", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val return1Bodies: List<TaggedCopyLine> = listOf(
        obs("enr1_01", "Cycle resets in 1 day", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY), obs("enr1_02", "One day to return, quieter tone", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        que("enr1_03", "What wraps up before tomorrow?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), que("enr1_04", "What stays behind in this arc?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        act("enr1_05", "Close loose threads before reset", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), act("enr1_06", "Guard reserve a day pre-reset", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("enr1_07", "No rush on the eve of return", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("enr1_08", "Skip fresh friction tomorrow-eve", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("enr1_09", "Final page before the fresh arc", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY), img("enr1_10", "Calm water one day pre-reset", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        ctr("enr1_11", "Exhale today; begin tomorrow", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RESTORE), ctr("enr1_12", "Fewer errands, clearer horizon", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val return2Bodies: List<TaggedCopyLine> = listOf(
        obs("enr2_01", "Cycle return sits 2 days away", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY), obs("enr2_02", "In 2 days a new arc opens", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.STEADY),
        que("enr2_03", "What closes in the next 2 days?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), que("enr2_04", "What carries into the new arc?", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        act("enr2_05", "Start tying off open items now", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), act("enr2_06", "Two days to reset — even pace", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("enr2_07", "Avoid overload before the turn", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("enr2_08", "Let debates wait 2 more days", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("enr2_09", "The circle edge appears ahead", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY), img("enr2_10", "Easy slope before fresh lift", A.BODY_RHYTHM, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        ctr("enr2_11", "Review today, reset in 2 days", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), ctr("enr2_12", "Less chatter as the arc nears", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val criticalBodies: List<TaggedCopyLine> = listOf(
        obs("encr01", "Cycle crosses its balance line", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.RESTORE), obs("encr02", "Feelings seek a steady center", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        que("encr03", "Where does a softer gear fit?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE), que("encr04", "Which choice can wait a day?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE),
        act("encr05", "Double-check details calmly", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RESTORE), act("encr06", "Guard stamina with light pace", A.BOUNDARIES_SILENCE, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("encr07", "Skip forcing turns on a pivot", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("encr08", "Sharp debates wait comfortably", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        img("encr09", "A shifting wave needs balance", A.PERSPECTIVE_TIME, T.WARM, Tr.EMOTIONAL, P.RESTORE), img("encr10", "A narrow bridge between gears", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE),
        ctr("encr11", "Between ebb and lift, pause", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.PHYSICAL, P.RESTORE), ctr("encr12", "Steadier step, gentler turn", A.ORDER_CLOSURE, T.FOCUSED, Tr.EMOTIONAL, P.RESTORE),
    )

    private val peakBodies: List<TaggedCopyLine> = listOf(
        obs("enpk01", "Phase resonance hits a high", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE), obs("enpk02", "Lift holds steady past strain", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        que("enpk03", "Where does peak aim pay most?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), que("enpk04", "Who shares this clear momentum?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE),
        act("enpk05", "Aim the crest at one main goal", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("enpk06", "Finish the central task today", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RISE),
        ant("enpk07", "High tide dislikes scattering", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE), ant("enpk08", "Even at peak, stay composed", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("enpk09", "A strong tide lifts smoothly", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE), img("enpk10", "Wide view at the cycle crest", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE),
        ctr("enpk11", "More lift, fewer side tracks", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("enpk12", "Bright reply with calm voice", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE),
    )

    private val scienceHeadlines: List<TaggedCopyLine> = listOf(
        obs("ensh01", "Phase & Light", A.PERSPECTIVE_TIME, T.PRECISE), obs("ensh02", "Phase Angle", A.WORK_FOCUS, T.PRECISE),
        obs("ensh03", "Orbital Track", A.BODY_RHYTHM, T.PRECISE), obs("ensh04", "Shadow Line", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensh05", "Sky Geometry", A.ORDER_CLOSURE, T.PRECISE), obs("ensh06", "Elongation", A.BONDS_WARMTH, T.PRECISE),
        img("ensh07", "Terminator", A.WORK_FOCUS, T.PRECISE), img("ensh08", "Orbital Step", A.PERSPECTIVE_TIME, T.PRECISE),
        ctr("ensh09", "Light & Shadow", A.BOUNDARIES_SILENCE, T.PRECISE), ctr("ensh10", "Perigee/Apogee", A.BODY_RHYTHM, T.PRECISE),
        obs("ensh11", "Synodic Arc", A.ORDER_CLOSURE, T.PRECISE), obs("ensh12", "Disk Albedo", A.BONDS_WARMTH, T.PRECISE),
    )

    private val scienceCompact: List<TaggedCopyLine> = listOf(
        // 36 strictly astronomical observations (<= 36 chars, zero personal/tarot/biorhythm terms)
        obs("ensc01", "Orbit shifts east by 13 deg daily", A.PERSPECTIVE_TIME, T.PRECISE), obs("ensc02", "Synodic cycle averages 29.53 days", A.ORDER_CLOSURE, T.PRECISE),
        obs("ensc03", "Phase angle turns 12 deg daily", A.WORK_FOCUS, T.PRECISE), obs("ensc04", "Earthshine dimly lights the dark", A.BONDS_WARMTH, T.PRECISE),
        obs("ensc05", "Orbit tilts 5.1 deg to ecliptic", A.BOUNDARIES_SILENCE, T.PRECISE), obs("ensc06", "Axial tilt yields visible libration", A.BODY_RHYTHM, T.PRECISE),
        obs("ensc07", "Terminator sharpens crater relief", A.WORK_FOCUS, T.PRECISE), obs("ensc08", "Reflected light takes 1.28 seconds", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("ensc09", "Sidereal orbit takes 27.32 days", A.ORDER_CLOSURE, T.PRECISE), obs("ensc10", "Elongation defines crescent width", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensc11", "Tidal locking hides the far side", A.BODY_RHYTHM, T.PRECISE), obs("ensc12", "Basalt maria cover one third", A.BONDS_WARMTH, T.PRECISE),
        obs("ensc13", "Low sunlight casts long shadows", A.WORK_FOCUS, T.PRECISE), obs("ensc14", "Mean distance is 384,400 km", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("ensc15", "Disk appears wider near perigee", A.BODY_RHYTHM, T.PRECISE), obs("ensc16", "Orbital speed slows near apogee", A.ORDER_CLOSURE, T.PRECISE),
        obs("ensc17", "Dusty regolith scatters sunlight", A.BONDS_WARMTH, T.PRECISE), obs("ensc18", "No air keeps shadow edges sharp", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensc19", "Angular width sits near 0.5 deg", A.WORK_FOCUS, T.PRECISE), obs("ensc20", "Apparent path drifts east nightly", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("ensc21", "Orbital velocity nears 1 km/s", A.BODY_RHYTHM, T.PRECISE), obs("ensc22", "Orbital nodes time eclipse seasons", A.ORDER_CLOSURE, T.PRECISE),
        obs("ensc23", "Half the sphere stays always lit", A.BONDS_WARMTH, T.PRECISE), obs("ensc24", "Lit fraction follows phase angle", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensc25", "Draconic period is 27.21 days", A.ORDER_CLOSURE, T.PRECISE), obs("ensc26", "Anomalistic cycle is 27.55 days", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("ensc27", "Crater walls peak along terminator", A.WORK_FOCUS, T.PRECISE), obs("ensc28", "Reflected flux dims sharply off-full", A.BONDS_WARMTH, T.PRECISE),
        obs("ensc29", "Libration shifts visible limb arcs", A.BODY_RHYTHM, T.PRECISE), obs("ensc30", "Rise lags roughly 50 min daily", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensc31", "Phase reflects orbital geometry", A.WORK_FOCUS, T.PRECISE), obs("ensc32", "Surface swing exceeds 250 deg C", A.BODY_RHYTHM, T.PRECISE),
        obs("ensc33", "Average surface albedo near 0.12", A.BONDS_WARMTH, T.PRECISE), obs("ensc34", "Highlands reflect brighter than seas", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("ensc35", "Line of nodes slowly precesses", A.ORDER_CLOSURE, T.PRECISE), obs("ensc36", "Orbit holds mild eccentricity", A.PERSPECTIVE_TIME, T.PRECISE),
    )

    private val scienceExpanded: List<TaggedCopyLine> = listOf(
        obs("ense01", "Low sunlight along the terminator grazes crater rims, sharpening visible surface relief.", A.WORK_FOCUS, T.PRECISE, c = false),
        obs("ense02", "Daily orbital motion shifts the lunar disk eastward about 13.2 degrees across the stars.", A.PERSPECTIVE_TIME, T.PRECISE, c = false),
        obs("ense03", "One synodic cycle averages 29.53 days — the interval between identical illuminated geometries.", A.ORDER_CLOSURE, T.PRECISE, c = false),
        obs("ense04", "Earthshine dimly lights the dark hemisphere with sunlight bounced off clouds and oceans.", A.BONDS_WARMTH, T.PRECISE, c = false),
        obs("ense05", "A 5.1-degree tilt to the ecliptic explains why eclipses occur only near orbital nodes.", A.BOUNDARIES_SILENCE, T.PRECISE, c = false),
        obs("ense06", "Orbital eccentricity swings distance from about 356,000 to 407,000 km over each orbit.", A.BODY_RHYTHM, T.PRECISE, c = false),
        obs("ense07", "Tidal locking syncs rotation, while optical libration reveals up to 59 percent over time.", A.BODY_RHYTHM, T.PRECISE, c = false),
        obs("ense08", "Reflected sunlight crosses the gap from lunar surface to observer in roughly 1.28 seconds.", A.PERSPECTIVE_TIME, T.PRECISE, c = false),
        obs("ense09", "Without a dense atmosphere, shadows cast by ridges and crater walls retain razor-sharp edges.", A.BOUNDARIES_SILENCE, T.PRECISE, c = false),
        obs("ense10", "Dark basalt maria absorb more sunlight than highlands, shifting contrast across each phase.", A.BONDS_WARMTH, T.PRECISE, c = false),
        obs("ense11", "The sidereal period (27.32 days) is shorter than synodic as Earth moves along its orbit.", A.ORDER_CLOSURE, T.PRECISE, c = false),
        obs("ense12", "Eastward orbital motion delays rise and transit by roughly fifty minutes each day.", A.WORK_FOCUS, T.PRECISE, c = false),
    )

    private val mysticCompactBodies: List<TaggedCopyLine> = listOf(
        obs("enmcb01", "An aim ripens in unhurried stillness", A.WORK_FOCUS, T.FOCUSED),
        obs("enmcb02", "The body answers the shifting light", A.BODY_RHYTHM, T.WARM),
        obs("enmcb03", "Quiet care warms without a word", A.BONDS_WARMTH, T.WARM),
        que("enmcb04", "What speaks once outer noise fades?", A.BOUNDARIES_SILENCE, T.PRECISE),
        que("enmcb05", "Which old thread asks to unwind?", A.ORDER_CLOSURE, T.FOCUSED),
        que("enmcb06", "Where does time flow in this turn?", A.PERSPECTIVE_TIME, T.PRECISE),
        act("enmcb07", "Give quiet care to one living aim", A.WORK_FOCUS, T.FOCUSED),
        act("enmcb08", "Drop the shoulders, exhale deeper", A.BODY_RHYTHM, T.WARM),
        act("enmcb09", "Thank those who bring quiet warmth", A.BONDS_WARMTH, T.WARM),
        ant("enmcb10", "Leave haste outside the quiet door", A.BOUNDARIES_SILENCE, T.PRECISE),
        ant("enmcb11", "Loosen old knots with a gentle hand", A.ORDER_CLOSURE, T.FOCUSED),
        ant("enmcb12", "Do not hurry what is still ripening", A.PERSPECTIVE_TIME, T.WARM),
        img("enmcb13", "A candle flame holds one clear beam", A.WORK_FOCUS, T.PRECISE),
        img("enmcb14", "A slow wave rests on a quiet shore", A.BODY_RHYTHM, T.WARM),
        img("enmcb15", "Two voices ring clear in stillness", A.BONDS_WARMTH, T.PRECISE),
        ctr("enmcb16", "Fewer words, deeper inner stillness", A.BOUNDARIES_SILENCE, T.FOCUSED),
        ctr("enmcb17", "Let go the old to keep what lives", A.ORDER_CLOSURE, T.PRECISE),
        ctr("enmcb18", "Haste rushes; depth never argues", A.PERSPECTIVE_TIME, T.FOCUSED),
    )

    private val mysticExpandedBodies: List<TaggedCopyLine> = listOf(
        obs("enmeb01", "In quiet attention the true shape shows: one living task outweighs ten quick starts.", A.WORK_FOCUS, T.FOCUSED, c = false),
        obs("enmeb02", "Even breath leads softer than effort: the body asks only for measured care today.", A.BODY_RHYTHM, T.WARM, c = false),
        que("enmeb03", "Who beside you needs quiet presence and warmth more than ready answers?", A.BONDS_WARMTH, T.WARM, c = false),
        que("enmeb04", "What outer noise belongs outside the door so your own voice rings clear again?", A.BOUNDARIES_SILENCE, T.PRECISE, c = false),
        act("enmeb05", "Untie one old knot without blame — the heart feels lighter and wider at once.", A.ORDER_CLOSURE, T.FOCUSED, c = false),
        act("enmeb06", "Pause a moment by the window and view today as part of a larger, quiet circle.", A.PERSPECTIVE_TIME, T.PRECISE, c = false),
        ant("enmeb07", "Leave side paths aside while the main road of the day appears calm and clear.", A.WORK_FOCUS, T.PRECISE, c = false),
        ant("enmeb08", "Guard living warmth from sharp gusts — a steady stride lasts much farther.", A.BODY_RHYTHM, T.WARM, c = false),
        img("enmeb09", "An honest word is like a hearth fire: it warms the room without any pressure.", A.BONDS_WARMTH, T.WARM, c = false),
        img("enmeb10", "Deep water keeps silence below even when light ripples cross its bright surface.", A.BOUNDARIES_SILENCE, T.FOCUSED, c = false),
        ctr("enmeb11", "Unfinished threads scatter sight, while a quiet close restores calm and clarity.", A.ORDER_CLOSURE, T.PRECISE, c = false),
        ctr("enmeb12", "Haste sees only the nearest bend, while patient eyes trace the whole path's arc.", A.PERSPECTIVE_TIME, T.FOCUSED, c = false),
    )

    val bundle = WidgetCopyBundle(
        headlines = headlines, mysticHeadlines = mysticHeadlines,
        returnHeadlines = returnHeadlines, criticalHeadlines = criticalHeadlines, peakHeadlines = peakHeadlines,
        compactBodies = compactBodies, expandedBodies = expandedBodies,
        mysticCompactBodies = mysticCompactBodies, mysticExpandedBodies = mysticExpandedBodies,
        return0Bodies = return0Bodies, return1Bodies = return1Bodies, return2Bodies = return2Bodies,
        criticalBodies = criticalBodies, peakBodies = peakBodies,
        scienceHeadlines = scienceHeadlines, scienceCompact = scienceCompact, scienceExpanded = scienceExpanded,
    )
}
