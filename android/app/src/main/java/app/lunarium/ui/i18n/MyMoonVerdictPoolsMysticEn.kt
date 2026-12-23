package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister

/**
 * US-English contemplative pools for MYSTIC mode Verdict waves (`WAVES_MYSTIC`).
 * Strictly free of office, chat, tab, email, meeting, and digital-productivity jargon.
 * IDs match [MyMoonVerdictPoolsMysticRu] so anti-repeat logs survive language switches.
 */
internal object MyMoonVerdictPoolsMysticEn {
    private fun build(prefix: String, texts: List<String>): List<TaggedCopyLine> =
        texts.mapIndexed { i, text ->
            val axis = LifeAxis.entries[i / 9]
            val form = CopySpeechForm.entries[i % CopySpeechForm.entries.size]
            val tone = ToneRegister.entries[(i / 9 + i % 3) % ToneRegister.entries.size]
            TaggedCopyLine(
                id = "${prefix}_" + i.toString().padStart(2, '0'),
                text = text,
                form = form,
                axis = axis,
                tone = tone,
            )
        }

    val WAVES_MYSTIC: List<TaggedCopyLine> = build(
        "vm_w",
        listOf(
            // WORK_FOCUS
            "Today invites one honest endeavor worth offering your whole heart.",
            "Where does your clearest, quietest devotion want to rest today?",
            "Gather your focus around a single intention and grant it a calm first hour.",
            "Leave side trails untrodden while the main path still rises through the mist.",
            "A single candle in a quiet room lights exactly what your hands are shaping.",
            "Depth yields richer fruit than the noisy wish to touch everything at once.",
            "A craft reveals its shape when you return to it evenly and without haste.",
            "What feeds your effort more deeply: inner resonance or another person's rush?",
            "Choose one simple gesture to begin the living form of this day.",
            // BODY_RHYTHM
            "The body senses shifting light before the mind and hints at the right measure.",
            "When did you last slow down before weariness asked for a pause?",
            "Step out into open air for ten minutes and feel the living cool of the day.",
            "Guard tonight's stillness: deep sleep restores strength better than sheer grit.",
            "Even breath falls into step with the day like a gentle tide touching shore.",
            "Rather than straining to the edge, today rewards a kind, measured pace.",
            "Morning warmth flows best into steady, unhurried movement.",
            "What does your breath ask for right now: quiet, water, or open sky?",
            "Release the tension in your shoulders and give yourself three long exhales.",
            // BONDS_WARMTH
            "A gentle, truthful word finds warm ground easily today.",
            "Whose presence would you gladly thank today without any special occasion?",
            "Offer one warm sentence to someone close that has lingered unspoken.",
            "Hear the plain meaning of words without searching them for hidden shadows.",
            "Two warm cups by an open window draw hearts closer than long promises.",
            "Plain sincerity warms a room faster than carefully polished speeches.",
            "Quiet pauses and unhurried presence speak loudest in conversation today.",
            "Where among those you love is a simple, quiet thank-you overdue?",
            "Listen all the way through, letting silence gently bridge both voices.",
            // BOUNDARIES_SILENCE
            "Inner peace holds effortlessly when tended early and without sharpness.",
            "Which quiet corner of this day belongs solely to your breath and thoughts?",
            "Gift yourself half an hour of pure stillness to hear your own voice clearly.",
            "A calm, brief no is complete — long excuses only scatter your warmth.",
            "A softly closed door preserves the glow of the hearth inside.",
            "Listening to the world and spending all your strength on it are different things.",
            "Passing noise dims your sight quickly unless you keep a quiet shore.",
            "What pulls at your calm today without bringing any warmth in return?",
            "Save the evening for dim light, stillness, and unhurried thoughts.",
            // ORDER_CLOSURE
            "Unfinished trifles trail behind the day like loose threads from last week.",
            "Which old thread is ready to be softly set down before dusk arrives?",
            "Tend one small corner of your home so the air feels lighter around you.",
            "Honor what is already begun before calling in a brand-new endeavor.",
            "A clear sill and open light restore quiet order to the whole room.",
            "A peaceful ending tonight outweighs a loud and hurried beginning.",
            "Order blooms from one gentle gesture rather than a sudden storm.",
            "Which small promise to yourself can be kept quietly right now?",
            "Return one waiting object to its proper place and let the space breathe.",
            // PERSPECTIVE_TIME
            "Across the long turn of the Moon, steady patience outweighs a rare surge.",
            "How will today's choice feel after two quiet weeks have passed?",
            "Measure your hopes gently against the time and strength truly at hand.",
            "One cloudy dawn never decides the whole weave of a month.",
            "A winding path up the ridge holds breath steadier than a steep leap.",
            "A wider horizon lifts the weight of the hour and restores true scale.",
            "What feels pressing at dusk often softens and clears by first light.",
            "Which decision deserves a night of sleep before greeting a fresh gaze?",
            "Hold the main image of this day in one quiet line and let cares rest.",
        ),
    )
}
