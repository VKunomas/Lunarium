package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.BiorhythmChannel

data class BiorhythmSynthesisText(val lead: String, val detail: String)

/**
 * Bilingual RU/EN copy for the biorhythm detail sheet and synthesis cards.
 * Written gender-neutrally in native Russian first.
 */
object MyMoonBiorhythmCopy {
    fun channelMeaning(channel: BiorhythmChannel, signedPct: Int, lang: AppLanguage): String {
        val tier = if (signedPct >= 35) 0 else if (signedPct >= -30) 1 else 2
        val table = if (lang == AppLanguage.RU) RU_CHANNEL_MEANINGS else EN_CHANNEL_MEANINGS
        return table.getValue(channel)[tier]
    }

    fun synthesisText(
        dominantChannel: BiorhythmChannel,
        lowChannel: BiorhythmChannel,
        pSigned: Int,
        eSigned: Int,
        iSigned: Int,
        avgSigned: Int,
        lang: AppLanguage,
    ): BiorhythmSynthesisText {
        val fmt = MyMoonK10gCopy::formatSignedPercent
        if (lang != AppLanguage.RU) {
            return when {
                avgSigned >= 35 -> BiorhythmSynthesisText(
                    lead = "All three waves run positive (${fmt(avgSigned)})",
                    detail = "Stamina, mood, and clarity reinforce one another today.",
                )
                avgSigned <= -30 -> BiorhythmSynthesisText(
                    lead = "Restorative phase (${fmt(avgSigned)})",
                    detail = "Favor unhurried pacing and leave quiet pauses between tasks.",
                )
                else -> {
                    val lead = when (dominantChannel) {
                        BiorhythmChannel.PHYSICAL -> "Today's anchor — physical tone (${fmt(pSigned)})"
                        BiorhythmChannel.EMOTIONAL -> "Today's anchor — emotional attunement (${fmt(eSigned)})"
                        BiorhythmChannel.INTELLECTUAL -> "Today's anchor — mental clarity (${fmt(iSigned)})"
                    }
                    val guard = when (lowChannel) {
                        BiorhythmChannel.PHYSICAL -> "heavy physical strain"
                        BiorhythmChannel.EMOTIONAL -> "emotional friction"
                        BiorhythmChannel.INTELLECTUAL -> "mental multitasking"
                    }
                    BiorhythmSynthesisText(
                        lead = lead,
                        detail = "Lean on this rhythm while leaving extra margin around $guard.",
                    )
                }
            }
        }
        return when {
            avgSigned >= 35 -> BiorhythmSynthesisText(
                lead = "Все три волны в плюсе (${fmt(avgSigned)})",
                detail = "Сегодня ритмы особенно слажены — энергия, чувства и ясность мысли усиливают друг друга.",
            )
            avgSigned <= -30 -> BiorhythmSynthesisText(
                lead = "Ритмы в восстановительной фазе (${fmt(avgSigned)})",
                detail = "Держите мягкий темп и оставьте больше воздуха между делами.",
            )
            else -> {
                val lead = when (dominantChannel) {
                    BiorhythmChannel.PHYSICAL -> "Опора дня — физический тонус (${fmt(pSigned)})"
                    BiorhythmChannel.EMOTIONAL -> "Опора дня — эмоциональная чуткость (${fmt(eSigned)})"
                    BiorhythmChannel.INTELLECTUAL -> "Опора дня — ясный ум (${fmt(iSigned)})"
                }
                val guard = when (lowChannel) {
                    BiorhythmChannel.PHYSICAL -> "тяжёлых нагрузок"
                    BiorhythmChannel.EMOTIONAL -> "острых разговоров и суеты"
                    BiorhythmChannel.INTELLECTUAL -> "утомительных мелких решений"
                }
                BiorhythmSynthesisText(
                    lead = lead,
                    detail = "Опирайтесь на эту сильную сторону дня и поберегите себя от $guard.",
                )
            }
        }
    }

    private val RU_CHANNEL_MEANINGS = mapOf(
        BiorhythmChannel.PHYSICAL to listOf(
            "Подъём сил и выносливости — тело охотно откликается на движение и активные дела.",
            "Ровное, спокойное состояние около середины цикла — двигайтесь без спешки и делайте короткие передышки.",
            "Время для восстановления — высыпайтесь, пейте тёплую воду и выбирайте мягкую разминку вместо больших нагрузок.",
        ),
        BiorhythmChannel.EMOTIONAL to listOf(
            "Тёплый душевный подъём — хорошее время для искренних разговоров, близости и творчества.",
            "Спокойное, ровное настроение — сегодня легко сохранять внутреннее равновесие без резких перепадов.",
            "Время душевной тишины — поберегите себя и отложите непростые разговоры до более лёгкого дня.",
        ),
        BiorhythmChannel.INTELLECTUAL to listOf(
            "Высокая ясность ума — время для сложных расчётов, текстов и вдумчивых решений.",
            "Устойчивая концентрация — хорошо идут планомерные дела без спешки.",
            "Фаза тихого отдыха для ума — опирайтесь на короткие списки и не перегружайте вечер.",
        ),
    )

    private val EN_CHANNEL_MEANINGS = mapOf(
        BiorhythmChannel.PHYSICAL to listOf(
            "Positive stamina and bodily momentum — ideal for movement and demanding tasks.",
            "Balanced physical baseline near zero — keep a steady rhythm with brief breaks.",
            "Restorative negative phase — prioritize sleep, hydration, and light mobility.",
        ),
        BiorhythmChannel.EMOTIONAL to listOf(
            "Warm emotional attunement and intuition — great for sincere talks and creativity.",
            "Even mood tone near neutral — steady grounding without sharp swings.",
            "Restorative emotional trough — protect quiet boundaries and avoid heated debates.",
        ),
        BiorhythmChannel.INTELLECTUAL to listOf(
            "Sharp focus and analytical clarity — tackle planning, learning, and decisions.",
            "Steady mental pace — reliable progress on structured tasks without rushing.",
            "Mental recovery phase — lean on checklists and avoid dense decisions late.",
        ),
    )
}
