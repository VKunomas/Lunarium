package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics

internal object LunarTarotSpreadCopyEn {
    fun voiceFramingLead(voice: GuidanceVoice, gender: ProfileGender, isTurned: Boolean): String = when (voice) {
        GuidanceVoice.PRECISE -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Precise lens: the turned aspect flags where quiet self-restraint blurs your impulse."
            isTurned && gender == ProfileGender.MALE -> "Precise lens: the turned aspect surfaces hidden friction inside an otherwise familiar move."
            isTurned -> "Precise lens: the turned aspect directs this card's energy into an honest inward check."
            gender == ProfileGender.FEMALE -> "Precise lens: the upright line builds on sharp perception and clean boundaries."
            gender == ProfileGender.MALE -> "Precise lens: the upright line sets a clear, unvarnished baseline for today."
            else -> "Precise lens: the core vector of today's card without ornament."
        }
        GuidanceVoice.WARM -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Warm reminder: this turned aspect is not criticism—it gently invites you to slow down."
            isTurned && gender == ProfileGender.MALE -> "Warm reminder: this turned aspect asks you to ease internal pressure and check in."
            isTurned -> "Warm reminder: this turned aspect opens a quiet, compassionate inward dialogue."
            gender == ProfileGender.FEMALE -> "Warm reminder: today rewards unhurried poise and trusting your subtle awareness."
            gender == ProfileGender.MALE -> "Warm reminder: keep a steady pace and anchor your effort in what feels real."
            else -> "Warm reminder: the card supports one kind, grounded step today."
        }
        GuidanceVoice.FOCUSED -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Focused vector: clear attention leaks first before committing to outward momentum."
            isTurned && gender == ProfileGender.MALE -> "Focused vector: strip away background friction and narrow to one concrete block."
            isTurned -> "Focused vector: the turned aspect pinpoints the inner knot to untie before acting."
            gender == ProfileGender.FEMALE -> "Focused vector: clear intent turns this card's insight directly into calm action."
            gender == ProfileGender.MALE -> "Focused vector: translate this card's stance into one measurable step right now."
            else -> "Focused vector: distill the moment into one clear, deliberate move."
        }
    }

    fun underTodaysMoon(refraction: TarotRefractionResult): String {
        val waveEn = when (refraction.lunarWave) {
            TarotLunarWave.NEW_SEEDING -> "New Seeding wave"
            TarotLunarWave.WAXING_BUILDING -> "Waxing Building wave"
            TarotLunarWave.FULL_ILLUMINATION -> "Full Illumination peak"
            TarotLunarWave.WANING_RELEASE -> "Waning Release wave"
        }
        val affinityCue = if (refraction.waveMatchesAffinity) {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "the archetype and lunar wave reinforce one another"
                TarotReadingStyle.CLASSICAL -> "classical symbolism rings cleanly in phase with today's Moon"
            }
        } else {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "the card offers a clarifying psychological counterpoint to the cycle"
                TarotReadingStyle.CLASSICAL -> "the emblem adds a balancing counterweight to today's phase"
            }
        }
        val resonanceCue = when {
            refraction.resonancePercent >= 70 -> "high resonance ${refraction.resonancePercent}%"
            refraction.resonancePercent >= 40 -> "steady resonance ${refraction.resonancePercent}%"
            else -> "quiet background resonance ${refraction.resonancePercent}%"
        }
        val voiceAction = when (refraction.voice) {
            GuidanceVoice.PRECISE -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "spot where pleasing others clouds your own signal" else "trust crisp pattern recognition"
                ProfileGender.MALE -> if (refraction.isTurned) "separate the real task from silent hesitation" else "lean on verifiable facts and clean order"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "audit your underlying motive before moving" else "hold a direct line on essentials"
            }
            GuidanceVoice.WARM -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "give yourself breathing room without self-judgement" else "move at a warm, sustainable rhythm"
                ProfileGender.MALE -> if (refraction.isTurned) "lower internal pressure and let thoughts settle" else "keep steady warmth in work and conversation"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "choose a gentler pace with zero rush" else "step steadily with quiet care"
            }
            GuidanceVoice.FOCUSED -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "mute stray noise and protect one priority anchor" else "channel your clarity into today's decisive step"
                ProfileGender.MALE -> if (refraction.isTurned) "cut scatter and clear one stalled bottleneck" else "lock in one concrete outcome in this window"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "clear distractions first, then execute" else "commit to one clean move and finish it"
            }
        }
        return "$waveEn · Lunar day ${refraction.lunarDay} ($resonanceCue): $affinityCue — $voiceAction."
    }

    fun stateOverlay(
        calibration: LunarCalibrationSnapshot,
        card: TarotCardMeta,
        voice: GuidanceVoice,
        gender: ProfileGender,
        isTurned: Boolean,
    ): String {
        val elemEn = when (card.element) {
            TarotElement.FIRE -> "Fire"
            TarotElement.WATER -> "Water"
            TarotElement.AIR -> "Air"
            TarotElement.EARTH -> "Earth"
        }
        val stateCore = when (calibration.stateTag) {
            CalibrationStateTag.ENERGIZED -> "While energized, $elemEn channels drive into clean execution if you avoid scattering"
            CalibrationStateTag.STEADY -> "In a steady state, $elemEn deepens consistency without dramatic swings"
            CalibrationStateTag.LOW_ENERGY -> "With low energy, $elemEn calls for micro-steps and protecting reserves"
            CalibrationStateTag.STUCK -> "Through stuckness and procrastination, $elemEn invites dropping perfectionism for one rough draft"
            CalibrationStateTag.ANXIOUS -> "Amid anxious noise, $elemEn restores grounding through simple boundaries and breath"
            CalibrationStateTag.CONFLICT -> "Through conflict or hurt, $elemEn helps separate tender emotion from clear facts"
            CalibrationStateTag.UNCERTAIN -> "In uncertainty, $elemEn offers one testable anchor for your very next step"
        }
        val lensTail = when (voice) {
            GuidanceVoice.PRECISE -> if (isTurned) "The turned lens highlights where internal friction sits" else "The upright lens gives a clear baseline"
            GuidanceVoice.WARM -> if (isTurned) "The turned lens invites extra gentleness toward yourself" else "The upright lens steadies your natural pace"
            GuidanceVoice.FOCUSED -> if (isTurned) "The turned lens asks you to clear the blockage first" else "The upright lens converts mood into motion"
        }
        val genderCue = when (gender) {
            ProfileGender.FEMALE -> if (isTurned) "—protect your emotional bandwidth" else "—trust your calm discernment"
            ProfileGender.MALE -> if (isTurned) "—avoid forcing momentum" else "—hold a clean course"
            ProfileGender.UNSPECIFIED -> ""
        }
        return "$stateCore. $lensTail$genderCue."
    }

    fun spreadSynthesis(reading: TarotSpreadReading, gender: ProfileGender): String {
        val cardPairs = reading.cards.joinToString(", ") { drawn ->
            val title = LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.EN).title
            val slot = LunarTarotCopy.slotLabel(drawn.slotKey, AppLanguage.EN)
            val turnMark = if (drawn.isTurned) " (turned)" else ""
            "$slot: $title$turnMark"
        }
        val patternLine = when (reading.pattern) {
            TarotSpreadPattern.SINGLE_ANCHOR -> "A single anchor holds focus without noise"
            TarotSpreadPattern.ELEMENTAL_HARMONY -> "Every card shares one element, creating an unbroken current"
            TarotSpreadPattern.CREATIVE_TENSION -> "Contrasting elements invite you to bridge opposing pulls"
            TarotSpreadPattern.INWARD_REFLECTION -> "Turned cards lead here—the real shift is ripening beneath the surface"
            TarotSpreadPattern.LUNAR_CONVERGENCE -> "The spread aligns directly with today's lunar wave and amplifies its timing"
        }
        val styleNote = when (reading.readingStyle) {
            TarotReadingStyle.ARCHETYPAL -> "Through an archetypal lens, these cards mirror how you are currently choosing"
            TarotReadingStyle.CLASSICAL -> "In classical reading, the emblems link your intent with timing"
        }
        val voiceTail = when (reading.voice) {
            GuidanceVoice.PRECISE -> "Takeaway: verify the facts and trim anything non-essential."
            GuidanceVoice.WARM -> "Takeaway: choose one kind, unforced next step."
            GuidanceVoice.FOCUSED -> "Takeaway: condense this insight into one concrete action."
        }
        val stateNote = reading.calibrationState?.let {
            val st = LunarTarotCopy.calibrationStateShortLabel(it, AppLanguage.EN).lowercase()
            " Honouring your '$st' state, keep pacing deliberate."
        }.orEmpty()
        val genderNote = when (gender) {
            ProfileGender.FEMALE -> " Notice where quiet intuitive resonance feels clearest."
            ProfileGender.MALE -> " Ground the reading in the single step with clearest traction."
            ProfileGender.UNSPECIFIED -> ""
        }
        val elemEn = LunarTarotCopy.elementLabel(reading.dominantElement, AppLanguage.EN).lowercase()
        val waveEn = LunarTarotCopy.lunarWaveLabel(reading.lunarWave, AppLanguage.EN).lowercase()
        return "Across this spread ($waveEn, $elemEn): $cardPairs. $patternLine. $styleNote.$stateNote$genderNote $voiceTail"
    }

    fun synodicInsight(analytics: TarotSynodicAnalytics, voice: GuidanceVoice): String {
        if (analytics.totalEntries == 0) {
            return when (voice) {
                GuidanceVoice.PRECISE -> "No entries saved in this synodic cycle yet—your first saved card establishes the baseline."
                GuidanceVoice.WARM -> "Your cycle Mirror is still clear; save today's Daily Arcana to begin tracing your rhythm."
                GuidanceVoice.FOCUSED -> "0 cycle entries recorded—save a daily card or spread to start pattern tracking."
            }
        }
        val topText = if (analytics.topArcana.isNotEmpty()) {
            analytics.topArcana.joinToString(", ") { (idx, cnt) ->
                "${LunarTarotCopy.arcana(idx, AppLanguage.EN).title} (${cnt}×)"
            }
        } else "no repeats yet"
        val elemText = analytics.dominantElement?.let {
            LunarTarotCopy.elementLabel(it, AppLanguage.EN).lowercase()
        } ?: "balanced"
        val stateLink = analytics.stateTopArcana.entries.firstOrNull()?.let { (st, idx) ->
            " Under '${LunarTarotCopy.calibrationStateShortLabel(st, AppLanguage.EN)}', ${LunarTarotCopy.arcana(idx, AppLanguage.EN).title} appeared most."
        }.orEmpty()
        val split = "waxing ${analytics.waxingCount} / waning ${analytics.waningCount}"
        val resLine = "${analytics.resonatedCount} resonated, ${analytics.differentCount} showed up differently across ${analytics.totalEntries}"
        return when (voice) {
            GuidanceVoice.PRECISE -> "Cycle log (${analytics.totalEntries} entries, $split): recurring $topText; dominant element $elemText; $resLine.$stateLink"
            GuidanceVoice.WARM -> "Your cycle weave ($split): $topText returned most often in $elemText energy ($resLine).$stateLink"
            GuidanceVoice.FOCUSED -> "Cycle summary ($split): top arcana $topText, leading element $elemText, $resLine.$stateLink"
        }
    }
}
