package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopySpeechForm as F
import app.lunarium.domain.copy.CopyTags
import app.lunarium.domain.copy.CopyValence as V
import app.lunarium.domain.copy.MetaphorDomain as M

/**
 * Tagged EN synthesis pools (Part A): Elemental Dignities and Small Cross trajectories.
 * Delegates 3-card trajectories and modifiability to [LunarTarotSynthesisPoolsEnC].
 */
internal object LunarTarotSynthesisPoolsEnA {
    private fun v(
        id: String,
        form: F,
        text: String,
        valence: V = V.ANY,
        metaphor: M = M.NONE,
        leansOnSupport: Boolean = false,
    ) = TarotCopyVariant(id, CopyTags(form = form, valence = valence, metaphor = metaphor, leansOnSupport = leansOnSupport), text)

    private fun cleanAxis(raw: String): String {
        val inner = raw.trim()
            .removePrefix("By element (").removePrefix("by element (")
            .removeSuffix(")")
            .removePrefix("By element").removePrefix("by element")
            .trim()
            .replace(" vs ", " and ")
        return if (inner.equals("axis of the spread", ignoreCase = true) || inner.isEmpty()) "this axis" else inner
    }

    fun dignityCross(d: TarotSpreadDynamics): List<TarotCopyVariant> {
        val l = LunarTarotCopy.elementLabel(d.leftElement, AppLanguage.EN)
        val r = LunarTarotCopy.elementLabel(d.rightElement, AppLanguage.EN)
        return when (d.dignity) {
            TarotElementalDignity.SAME_ELEMENT -> listOf(
                v("dc_same_1", F.OBSERVATION, "Support and challenge both draw from $l: help and hindrance share one root."),
                v("dc_same_2", F.CONCRETE_IMAGE, "Both arms drink from the same stream of $l, so measure sets the balance.", metaphor = M.WATER),
                v("dc_same_3", F.ANTI_ADVICE, "Do not smother $l outright; the same trait holds your grip.", leansOnSupport = true),
                v("dc_same_4", F.MICRO_ACTION, "Write two short notes on $l: what carries weight and what trips you."),
                v("dc_same_5", F.CONTRAST, "Excess $l turns strength into stubbornness faster than outside pushback."),
                v("dc_same_6", F.QUESTION, "Where does your leaning toward $l help, and where does it overreach?"),
                v("dc_same_7", F.CONCRETE_IMAGE, "Two bells struck in $l double the volume without adding range.", metaphor = M.MUSIC),
                v("dc_same_8", F.OBSERVATION, "One element owns both arms, making proportion the real contest."),
            )
            TarotElementalDignity.FRIENDLY_ACTIVE -> listOf(
                v("dc_fact_1", F.OBSERVATION, "$l and $r feed each other, pushing events faster with friction included."),
                v("dc_fact_2", F.CONCRETE_IMAGE, "Together $l and $r act like furnace draft: aim it or it burns bare.", metaphor = M.LIGHT),
                v("dc_fact_3", F.ANTI_ADVICE, "Stop throwing extra heat into $l and $r; the pace runs hot already."),
                v("dc_fact_4", F.MICRO_ACTION, "Aim both $l and $r at one clear task and drop side errands."),
                v("dc_fact_5", F.CONTRAST, "Speed brings reach here, yet unchecked heat eats through patience fast."),
                v("dc_fact_6", F.QUESTION, "Which boundary keeps $l and $r working without scorching the room?"),
                v("dc_fact_7", F.CONCRETE_IMAGE, "Stiff breeze across embers turns a steady spark into a rush.", metaphor = M.LIGHT),
                v("dc_fact_8", F.OBSERVATION, "Active allies in $l and $r shorten delays and magnify missteps alike."),
            )
            TarotElementalDignity.FRIENDLY_RECEPTIVE -> listOf(
                v("dc_frec_1", F.OBSERVATION, "$l and $r back patience, plain detail, and holding ground."),
                v("dc_frec_2", F.CONCRETE_IMAGE, "Paired together, $l and $r work like ballast: slow turn, sure keel.", valence = V.CALM_ONLY, metaphor = M.WATER),
                v("dc_frec_3", F.ANTI_ADVICE, "Avoid shaking $l and $r for fast drama; haste splits the joint.", metaphor = M.CRAFT),
                v("dc_frec_4", F.MICRO_ACTION, "Use the quiet weight of $l and $r to finish one overdue chore."),
                v("dc_frec_5", F.CONTRAST, "Fast wins flatter pride, while $l and $r hold firmer over weeks."),
                v("dc_frec_6", F.QUESTION, "What overdue detail settles cleanly when you slow down for it?"),
                v("dc_frec_7", F.CONCRETE_IMAGE, "Deep roots in cool soil hold better than fast shoots in sand.", valence = V.CALM_ONLY, metaphor = M.NATURE),
                v("dc_frec_8", F.OBSERVATION, "Quiet strength in $l and $r favors finishing over starting anew."),
            )
            TarotElementalDignity.CONTRARY_FIRE_WATER -> listOf(
                v("dc_cfw_1", F.OBSERVATION, "$l and $r pull opposite ways across the cross: heat clashes with feeling."),
                v("dc_cfw_2", F.CONCRETE_IMAGE, "Where $l meets $r, steam rises thick and hides the real footing.", metaphor = M.WATER),
                v("dc_cfw_3", F.ANTI_ADVICE, "Cool your tone first instead of forcing $l straight through $r."),
                v("dc_cfw_4", F.MICRO_ACTION, "Separate fact from sting between $l and $r on two clean lines."),
                v("dc_cfw_5", F.CONTRAST, "Urgency drives one arm while tenderness slows the other down."),
                v("dc_cfw_6", F.QUESTION, "What stays clear once the steam between $l and $r thins out?"),
                v("dc_cfw_7", F.CONCRETE_IMAGE, "Boiling liquid spills fastest when a lid gets slammed down hard.", metaphor = M.WATER),
                v("dc_cfw_8", F.OBSERVATION, "Friction between $l and $r demands honest pacing, never silence."),
            )
            TarotElementalDignity.CONTRARY_AIR_EARTH -> listOf(
                v("dc_cae_1", F.OBSERVATION, "$l and $r stand opposed across the arms: concept splits from ground."),
                v("dc_cae_2", F.CONCRETE_IMAGE, "Between $l and $r, the clean sketch argues with rough stone.", metaphor = M.ARCHITECTURE),
                v("dc_cae_3", F.ANTI_ADVICE, "Drop pure debate over $l and $r and put one real sample on the table."),
                v("dc_cae_4", F.MICRO_ACTION, "Test $l against $r on one small patch before promising more."),
                v("dc_cae_5", F.CONTRAST, "Talk runs ahead smoothly; hard matter answers only to proof."),
                v("dc_cae_6", F.QUESTION, "Which grand claim collapses the moment it touches solid fact?"),
                v("dc_cae_7", F.CONCRETE_IMAGE, "Paper maps stay dry while boots still sink in wet clay.", metaphor = M.ROAD),
                v("dc_cae_8", F.OBSERVATION, "Theory and ground in $l and $r sharpen each other once both speak."),
            )
            TarotElementalDignity.NEUTRAL_FIRE_EARTH -> listOf(
                v("dc_nfe_1", F.OBSERVATION, "$l and $r work side by side once drive accepts plain borders."),
                v("dc_nfe_2", F.CONCRETE_IMAGE, "Pair $l with $r like heat and kiln: shape holds the spark steady.", metaphor = M.CRAFT),
                v("dc_nfe_3", F.ANTI_ADVICE, "Avoid pitting impulse against order; give $l and $r one shared aim."),
                v("dc_nfe_4", F.MICRO_ACTION, "Anchor the push of $l and $r with one date and a sober check."),
                v("dc_nfe_5", F.CONTRAST, "Alone, impulse scatters and caution stalls; together they build."),
                v("dc_nfe_6", F.QUESTION, "What firm limit keeps drive productive without choking it?"),
                v("dc_nfe_7", F.CONCRETE_IMAGE, "Coals warm a house longest inside a solid iron grate.", metaphor = M.ARCHITECTURE),
                v("dc_nfe_8", F.OBSERVATION, "Neither ally nor foe, $l and $r settle through plain work."),
            )
            TarotElementalDignity.NEUTRAL_WATER_AIR -> listOf(
                v("dc_nwa_1", F.OBSERVATION, "$l and $r divide the labor cleanly: feeling reads while thought checks."),
                v("dc_nwa_2", F.CONCRETE_IMAGE, "Between $l and $r, surface ripples move while depth holds still.", valence = V.CALM_ONLY, metaphor = M.WATER),
                v("dc_nwa_3", F.ANTI_ADVICE, "Keep logic from erasing feeling in $l and $r, or hunch posing as proof."),
                v("dc_nwa_4", F.MICRO_ACTION, "Write two plain lines: what you sense and what stands verified."),
                v("dc_nwa_5", F.CONTRAST, "Reason sorts facts, yet mood catches what flat prose skips."),
                v("dc_nwa_6", F.QUESTION, "Where do your honest reaction and plain facts still disagree?"),
                v("dc_nwa_7", F.CONCRETE_IMAGE, "Clear sky over dark water reveals both cloud and stone below.", valence = V.CALM_ONLY, metaphor = M.WATER),
                v("dc_nwa_8", F.OBSERVATION, "$l and $r answer different parts of the same question."),
            )
        }
    }

    fun dignityThreeCard(d: TarotSpreadDynamics, axisLabel: String): List<TarotCopyVariant> {
        val l = LunarTarotCopy.elementLabel(d.leftElement, AppLanguage.EN)
        val r = LunarTarotCopy.elementLabel(d.rightElement, AppLanguage.EN)
        val ax = cleanAxis(axisLabel)
        return when (d.dignity) {
            TarotElementalDignity.SAME_ELEMENT -> listOf(
                v("d3_same_1", F.OBSERVATION, "Across $ax, both cards share $l, pooling weight into one note."),
                v("d3_same_2", F.CONCRETE_IMAGE, "Two notes of $l ring in unison and thicken the mood on $ax.", metaphor = M.MUSIC),
                v("d3_same_3", F.ANTI_ADVICE, "Avoid doubling down on $l past the point of plain use."),
                v("d3_same_4", F.MICRO_ACTION, "Check where excess $l starts wearing down the real task."),
                v("d3_same_5", F.CONTRAST, "One color across $ax sharpens focus yet narrows blind spots."),
                v("d3_same_6", F.QUESTION, "Which counterweight is missing while $l crowds $ax?"),
                v("d3_same_7", F.CONCRETE_IMAGE, "One strong tide fills the whole channel along $ax.", metaphor = M.WATER),
                v("d3_same_8", F.OBSERVATION, "Unchecked $l tilts both sides the same way here."),
            )
            TarotElementalDignity.FRIENDLY_ACTIVE -> listOf(
                v("d3_fact_1", F.OBSERVATION, "Along $ax, $l and $r feed each other and speed up events."),
                v("d3_fact_2", F.CONCRETE_IMAGE, "Pairing $l and $r catches fast wind and shifts the scene.", metaphor = M.NATURE),
                v("d3_fact_3", F.ANTI_ADVICE, "Keep a firm grip on the wheel as $l and $r gather speed.", metaphor = M.ROAD),
                v("d3_fact_4", F.MICRO_ACTION, "Put the key move first while $l and $r still pull forward."),
                v("d3_fact_5", F.CONTRAST, "Momentum clears hesitation on $ax, though haste invites slips."),
                v("d3_fact_6", F.QUESTION, "What keeps this rush aimed squarely along $ax?"),
                v("d3_fact_7", F.CONCRETE_IMAGE, "Dry brush and spark move fast once they meet on open ground.", metaphor = M.LIGHT),
                v("d3_fact_8", F.OBSERVATION, "$l and $r reward decisive pacing over endless debating."),
            )
            TarotElementalDignity.FRIENDLY_RECEPTIVE -> listOf(
                v("d3_frec_1", F.OBSERVATION, "On $ax, $l and $r hold steady ground for lasting gains."),
                v("d3_frec_2", F.CONCRETE_IMAGE, "Masonry of $l and $r locks tight and calms needless sway.", valence = V.CALM_ONLY, metaphor = M.ARCHITECTURE),
                v("d3_frec_3", F.ANTI_ADVICE, "Leave this calm pace intact on $ax instead of chasing noise.", valence = V.CALM_ONLY),
                v("d3_frec_4", F.MICRO_ACTION, "Reinforce what already sits firm between $l and $r."),
                v("d3_frec_5", F.CONTRAST, "Nothing dazzles along $ax, yet the footing stays reliable.", valence = V.CALM_ONLY),
                v("d3_frec_6", F.QUESTION, "What deserves patient tending rather than a sharp turn here?"),
                v("d3_frec_7", F.CONCRETE_IMAGE, "Calm keel and deep water carry cargo without spilling.", valence = V.CALM_ONLY, metaphor = M.WATER),
                v("d3_frec_8", F.OBSERVATION, "Steady weight in $l and $r favors quiet endurance."),
            )
            TarotElementalDignity.CONTRARY_FIRE_WATER -> listOf(
                v("d3_cfw_1", F.OBSERVATION, "On $ax, $l and $r oppose directly, pulling tone apart."),
                v("d3_cfw_2", F.CONCRETE_IMAGE, "Heat and tide meet across $ax and raise blinding steam.", metaphor = M.WATER),
                v("d3_cfw_3", F.ANTI_ADVICE, "Stop forcing speed across $ax; rushing only stokes the clash."),
                v("d3_cfw_4", F.MICRO_ACTION, "Let the clash between $l and $r cool overnight before acting."),
                v("d3_cfw_5", F.CONTRAST, "One side burns to settle now; the other needs room to feel."),
                v("d3_cfw_6", F.QUESTION, "Which sentence lowers heat without hiding the real issue?"),
                v("d3_cfw_7", F.CONCRETE_IMAGE, "Two waves striking head-on throw spray yet go nowhere.", metaphor = M.WATER),
                v("d3_cfw_8", F.OBSERVATION, "Unresolved tension between $l and $r colors the whole reading."),
            )
            TarotElementalDignity.CONTRARY_AIR_EARTH -> listOf(
                v("d3_cae_1", F.OBSERVATION, "Along $ax, $l and $r pull apart: idea clashes with fact."),
                v("d3_cae_2", F.CONCRETE_IMAGE, "The tidy map argues with the actual road across $ax.", metaphor = M.ROAD),
                v("d3_cae_3", F.ANTI_ADVICE, "Avoid trusting clean talk on $ax without plain proof."),
                v("d3_cae_4", F.MICRO_ACTION, "Settle $l against $r with one brief real-world trial."),
                v("d3_cae_5", F.CONTRAST, "Neat theories sound effortless; hard ground tests every claim."),
                v("d3_cae_6", F.QUESTION, "Where does your plan ignore plain physical limits on $ax?"),
                v("d3_cae_7", F.CONCRETE_IMAGE, "Thin chalk lines wash away first when rain hits stone.", metaphor = M.ARCHITECTURE),
                v("d3_cae_8", F.OBSERVATION, "Proof closes the gap between $l and $r faster than argument."),
            )
            TarotElementalDignity.NEUTRAL_FIRE_EARTH -> listOf(
                v("d3_nfe_1", F.OBSERVATION, "Across $ax, $l and $r pair sharp drive with plain labor."),
                v("d3_nfe_2", F.CONCRETE_IMAGE, "Fire sits inside a stone hearth along $ax, steady and useful.", metaphor = M.ARCHITECTURE),
                v("d3_nfe_3", F.ANTI_ADVICE, "Expect neither magic nor feud from $l and $r; effort decides."),
                v("d3_nfe_4", F.MICRO_ACTION, "Turn the push of $l and $r into one dated step."),
                v("d3_nfe_5", F.CONTRAST, "Impulse without limits scatters; limits without spark go cold."),
                v("d3_nfe_6", F.QUESTION, "What plain structure puts this drive to work along $ax?"),
                v("d3_nfe_7", F.CONCRETE_IMAGE, "Steady bellows and thick iron turn heat into craft.", metaphor = M.CRAFT),
                v("d3_nfe_8", F.OBSERVATION, "Practical balance carries $l and $r cleanly on $ax."),
            )
            TarotElementalDignity.NEUTRAL_WATER_AIR -> listOf(
                v("d3_nwa_1", F.OBSERVATION, "Along $ax, $l and $r let plain feeling test crisp logic."),
                v("d3_nwa_2", F.CONCRETE_IMAGE, "$l and $r form two banks; you choose where the bridge rests.", metaphor = M.WATER),
                v("d3_nwa_3", F.ANTI_ADVICE, "Never bury an honest gut cue under clever reasons on $ax."),
                v("d3_nwa_4", F.MICRO_ACTION, "Weigh live reaction beside plain facts across $ax."),
                v("d3_nwa_5", F.CONTRAST, "Feeling reads the room; reason checks the bill."),
                v("d3_nwa_6", F.QUESTION, "What stays true when emotion and thought both speak plainly?"),
                v("d3_nwa_7", F.CONCRETE_IMAGE, "A light breeze traces ripples without moving the deep bed.", valence = V.CALM_ONLY, metaphor = M.WATER),
                v("d3_nwa_8", F.OBSERVATION, "Both views along $ax deserve a fair hearing before choice."),
            )
        }
    }

    fun trajectoryCross(arc: TarotTrajectoryArc): List<TarotCopyVariant> = when (arc) {
        TarotTrajectoryArc.CRISIS_TO_RENEWAL -> listOf(
            v("tc_cr_1", F.OBSERVATION, "Core to outcome cuts straight through real rupture into renewal."),
            v("tc_cr_2", F.CONCRETE_IMAGE, "The old frame clears down to bare ground before anything rises.", metaphor = M.ARCHITECTURE),
            v("tc_cr_3", F.ANTI_ADVICE, "Stop patching cracked walls when the floor plan has expired.", metaphor = M.ARCHITECTURE),
            v("tc_cr_4", F.MICRO_ACTION, "Name what breaks cleanly and keep what lives, not the shell."),
            v("tc_cr_5", F.CONTRAST, "Pain comes ahead of relief here; honesty shortens the drag."),
            v("tc_cr_6", F.QUESTION, "Which dead habit are you still carrying past the break?"),
            v("tc_cr_7", F.CONCRETE_IMAGE, "Burned grass clears ash so fresh green gets plain sun.", metaphor = M.NATURE),
            v("tc_cr_8", F.OBSERVATION, "Renewal arrives only after an honest ending takes place."),
        )
        TarotTrajectoryArc.DEPTH_TO_CLARITY -> listOf(
            v("tc_dc_1", F.OBSERVATION, "The arc lifts from quiet depth into clear sight and plain action."),
            v("tc_dc_2", F.CONCRETE_IMAGE, "Low fog thins by the fourth card, showing the real shoreline.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("tc_dc_3", F.ANTI_ADVICE, "Avoid forcing a verdict early; the edge still takes shape."),
            v("tc_dc_4", F.MICRO_ACTION, "Write one emerging truth and test it with a plain question."),
            v("tc_dc_5", F.CONTRAST, "What hides in the core stands out sharp by the outcome."),
            v("tc_dc_6", F.QUESTION, "Which faint signal keeps returning when noise drops away?"),
            v("tc_dc_7", F.CONCRETE_IMAGE, "A candle held steady soon maps the corners of a dark room.", metaphor = M.LIGHT),
            v("tc_dc_8", F.OBSERVATION, "Patience turns haze into footing across these four cards."),
        )
        TarotTrajectoryArc.IMPULSE_TO_FORM -> listOf(
            v("tc_if_1", F.OBSERVATION, "The opening spark settles into clear shape and workable limits."),
            v("tc_if_2", F.CONCRETE_IMAGE, "Wet clay on the wheel firms into clean walls by the close.", metaphor = M.CRAFT),
            v("tc_if_3", F.ANTI_ADVICE, "Hold off on swapping plans mid-turn; finish the first version."),
            v("tc_if_4", F.MICRO_ACTION, "Pin the idea down to two firm dates and one visible piece."),
            v("tc_if_5", F.CONTRAST, "Starting burns fast; shaping asks for steady, cooler hands."),
            v("tc_if_6", F.QUESTION, "What extra promise can drop so the core holds clean?"),
            v("tc_if_7", F.CONCRETE_IMAGE, "A rough timber squares up true only under patient planes.", metaphor = M.CRAFT),
            v("tc_if_8", F.OBSERVATION, "Form gives the first urge somewhere solid to stand."),
        )
        TarotTrajectoryArc.STEADY_CONSOLIDATION -> listOf(
            v("tc_sc_1", F.OBSERVATION, "Core to outcome holds steady consolidation with no sharp break."),
            v("tc_sc_2", F.CONCRETE_IMAGE, "Bricks lie level along the line, each course backing the next.", valence = V.CALM_ONLY, metaphor = M.ARCHITECTURE),
            v("tc_sc_3", F.ANTI_ADVICE, "Refrain from inventing drama where plain persistence works."),
            v("tc_sc_4", F.MICRO_ACTION, "Keep the working habit intact and skip needless additions."),
            v("tc_sc_5", F.CONTRAST, "Quiet stretches feel dull, yet they lock lasting ground.", valence = V.CALM_ONLY),
            v("tc_sc_6", F.QUESTION, "Where does repeating one solid step beat chasing novelty?"),
            v("tc_sc_7", F.CONCRETE_IMAGE, "A calm track wears even and carries heavy freight safely.", valence = V.CALM_ONLY, metaphor = M.ROAD),
            v("tc_sc_8", F.OBSERVATION, "Consistency carries the whole weight from center to end."),
        )
        TarotTrajectoryArc.INTO_STILLNESS -> listOf(
            v("tc_is_1", F.OBSERVATION, "The arc turns toward stillness: timing backs a pause, not a push."),
            v("tc_is_2", F.CONCRETE_IMAGE, "Current slackens into a quiet pool before turning course.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("tc_is_3", F.ANTI_ADVICE, "Stop pounding a shut gate; effort burns nerve for nothing."),
            v("tc_is_4", F.MICRO_ACTION, "Set the final move aside and take a sober stock-take."),
            v("tc_is_5", F.CONTRAST, "Silence feels stalled, yet it spares costly mistimed swings."),
            v("tc_is_6", F.QUESTION, "What grows clearer if you leave the door shut one week?"),
            v("tc_is_7", F.CONCRETE_IMAGE, "Dust settles fastest when nobody sweeps the floor.", metaphor = M.ARCHITECTURE),
            v("tc_is_8", F.OBSERVATION, "Rest serves better than force while this stretch slows down."),
        )
        TarotTrajectoryArc.DEEP_INCUBATION -> listOf(
            v("tc_di_1", F.OBSERVATION, "Both anchors stay hidden: the shift ripens out of sight."),
            v("tc_di_2", F.CONCRETE_IMAGE, "The seed sits underground; digging it up stalls all growth.", metaphor = M.NATURE),
            v("tc_di_3", F.ANTI_ADVICE, "Avoid demanding outer proof while real work runs inside."),
            v("tc_di_4", F.MICRO_ACTION, "Mark a date to look again and drop constant checking."),
            v("tc_di_5", F.CONTRAST, "Outer stillness hides real motion beneath the crust."),
            v("tc_di_6", F.QUESTION, "Which quiet certainty needs time instead of daylight talk?"),
            v("tc_di_7", F.CONCRETE_IMAGE, "Winter bulbs wait in dark soil before any stalk appears.", metaphor = M.NATURE),
            v("tc_di_8", F.OBSERVATION, "Unseen ripening defines both ends of this reading."),
        )
        TarotTrajectoryArc.INTO_TRIAL -> listOf(
            v("tc_it_1", F.OBSERVATION, "This arc runs straight into a hard test; habits will bend.", valence = V.CRISIS_ONLY),
            v("tc_it_2", F.CONCRETE_IMAGE, "A narrow pass and sharp headwind wait ahead; shed dead weight.", metaphor = M.ROAD),
            v("tc_it_3", F.ANTI_ADVICE, "Stop hiding in routine while the test is already closing in.", valence = V.CRISIS_ONLY),
            v("tc_it_4", F.MICRO_ACTION, "Test the weak link today while errors still cost less."),
            v("tc_it_5", F.CONTRAST, "Ease belongs behind you; clear nerves carry you through."),
            v("tc_it_6", F.QUESTION, "What extra baggage must leave before pressure peaks?"),
            v("tc_it_7", F.CONCRETE_IMAGE, "Storm gusts find every loose shutter on the first night.", valence = V.CRISIS_ONLY, metaphor = M.ARCHITECTURE),
            v("tc_it_8", F.OBSERVATION, "This road asks for honesty and trim gear, never wishful calm."),
        )
        TarotTrajectoryArc.PROLONGED_RUPTURE -> listOf(
            v("tc_pr_1", F.OBSERVATION, "Core and outcome both sit on a fault line: strain ran long.", valence = V.CRISIS_ONLY),
            v("tc_pr_2", F.CONCRETE_IMAGE, "The crack cuts deep now; surface tape cannot hold load.", valence = V.CRISIS_ONLY, metaphor = M.ARCHITECTURE),
            v("tc_pr_3", F.ANTI_ADVICE, "Drop the wish that this storm clears without changing terms."),
            v("tc_pr_4", F.MICRO_ACTION, "State the real cost of staying put and cut one failing tie."),
            v("tc_pr_5", F.CONTRAST, "Soft waiting keeps peace on the surface while deepening loss."),
            v("tc_pr_6", F.QUESTION, "Which rule must break today so the slide stops widening?"),
            v("tc_pr_7", F.CONCRETE_IMAGE, "Iron rusts clean through once left out in steady rain.", valence = V.CRISIS_ONLY, metaphor = M.WATER),
            v("tc_pr_8", F.OBSERVATION, "Nothing softens this fracture except a deliberate reset."),
        )
        TarotTrajectoryArc.OPEN_MOMENTUM -> listOf(
            v("tc_om_1", F.OBSERVATION, "Core and outcome stay fluid, leaving the ending truly open."),
            v("tc_om_2", F.CONCRETE_IMAGE, "The sail holds live wind while the tiller stays in hand.", metaphor = M.WATER),
            v("tc_om_3", F.ANTI_ADVICE, "Keep from handing over steering while the turn remains free.", metaphor = M.ROAD),
            v("tc_om_4", F.MICRO_ACTION, "Make one small trial move today and read the plain answer."),
            v("tc_om_5", F.CONTRAST, "Freedom gives space to steer, yet delay drifts into default."),
            v("tc_om_6", F.QUESTION, "Which small step reveals the true direction fastest?"),
            v("tc_om_7", F.CONCRETE_IMAGE, "Open water rewards a steady eye over blind speed.", valence = V.CALM_ONLY, metaphor = M.WATER),
            v("tc_om_8", F.OBSERVATION, "Your next plain act weighs more than any omen here."),
        )
    }

    fun trajectoryThreeCard(arc: TarotTrajectoryArc): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsEnC.trajectoryThreeCard(arc)

    fun modifiabilityCross(d: TarotSpreadDynamics): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsEnC.modifiabilityCross(d)
}
