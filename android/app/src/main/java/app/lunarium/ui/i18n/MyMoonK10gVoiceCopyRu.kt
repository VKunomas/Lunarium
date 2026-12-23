package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gVoiceCopyRu {
    fun voiceTitle(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "Созерцательный"
        GuidanceVoice.WARM -> "Тёплый друг"
        GuidanceVoice.FOCUSED -> "Коротко по делу"
    }

    fun voiceDescription(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE ->
            "Спокойный, вдумчивый взгляд — тонкие связи между Луной, ритмом и моментом."
        GuidanceVoice.WARM ->
            "Мягкий и живой тон поддержки — без спешки и давления, как спокойный разговор рядом."
        GuidanceVoice.FOCUSED ->
            "Ясно и коротко — главное на сегодня и один понятный шаг без лишних слов."
    }

    fun voicePreview(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "«Свет прибывает медленно — и в этой тишине виднее главное.»"
        GuidanceVoice.WARM -> "«У вас сегодня ровный день — побудьте в своём темпе.»"
        GuidanceVoice.FOCUSED -> "«Главное на сегодня — один спокойный шаг. Остальное подождёт.»"
    }

    fun windowTitle(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Утренний ориентир"
        IntradayLunarWindow.MIDDAY_CHECKIN -> "Дневная сверка"
        IntradayLunarWindow.EVENING_SHIFT -> "Вечерний переход"
        IntradayLunarWindow.NIGHT_ECHO -> "Ночное эхо"
    }

    fun windowWidgetLine(window: IntradayLunarWindow): String = windowTitle(window)

    @Suppress("UNUSED_PARAMETER")
    fun heroHook(
        window: IntradayLunarWindow,
        voice: GuidanceVoice,
        gender: ProfileGender,
        phaseIndex: Int,
    ): String {
        val phaseCue = phaseToneRu(phaseIndex)
        return when (voice) {
            GuidanceVoice.PRECISE -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Утренний ориентир: соразмерьте сегодняшние силы с планами, прежде чем входить в дневной ритм."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная сверка: полминуты тишины покажут, стоит ли чуть сбавить шаг."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Вечерний переход: самое время отделить завершённое от того, что спокойно ждёт утра."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночное эхо: день завершён, оставьте в мыслях только то, что приносит покой."
            }
            GuidanceVoice.WARM -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Мягкое утро: начните с одного посильного шага, не требуя от себя всего сразу."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная передышка: прислушайтесь, легко ли вам дышится в таком ритме, и чуть отпустите спешку."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue К вечеру ритм замедляется: поблагодарите себя за сделанное и выдохните."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночная пауза: отпустите тревожные мысли и подарите себе тихое завершение дня."
            }
            GuidanceVoice.FOCUSED -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Утренний ориентир: выберите одно главное дело на ближайшие два часа и уберите всё лишнее."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная сверка: посмотрите, какое дело сейчас важнее всего, и направьте внимание туда."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Вечерний переход: доведите последнее дело дня и оставьте вечер для спокойного отдыха."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночное эхо: отметьте одну главную мысль дня и закройте экран."
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender): String = when (voice) {
        GuidanceVoice.PRECISE -> "Минута спокойного дыхания с тактильным ритмом: отпустите лишнее напряжение и соберите мысли."
        GuidanceVoice.WARM -> "Тихая минута заботы о себе — просто дышите в такт мягкому отклику в ладони."
        GuidanceVoice.FOCUSED -> "Четыре цикла дыхания, чтобы отсечь шум и вернуть чёткий ритм."
    }

    fun eveningEchoPromptText(prompt: EveningEchoVoicePrompt): String {
        val stateTail = if (prompt.calibrationState != null) " Сверьте это ощущение со своей дневной настройкой." else ""
        val base = when (prompt.voice) {
            GuidanceVoice.PRECISE -> "В какой момент дня ваш внутренний ритм совпал с происходящим точнее всего?"
            GuidanceVoice.WARM -> "Какая деталь этого дня подарила вам чувство тепла или спокойного выдоха?"
            GuidanceVoice.FOCUSED -> "Назовите один итог дня и одно дело, которое спокойно отпускаете на сегодня."
        }
        return "$base$stateTail"
    }

    fun dailyImpulseText(
        voice: GuidanceVoice,
        window: IntradayLunarWindow,
        phaseIndex: Int,
        pureAstronomy: Boolean,
        gender: ProfileGender,
    ): String {
        if (pureAstronomy) {
            return when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "${phaseToneRu(phaseIndex)} Спокойное начало утра: выберите главную задачу дня и взгляните на освещённость Луны."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "${phaseToneRu(phaseIndex)} Середина дня: короткий перерыв без экрана помогает сохранить свежесть и ясность мыслей."
                IntradayLunarWindow.EVENING_SHIFT -> "${phaseToneRu(phaseIndex)} Вечерний переход: снижайте зрительную нагрузку и выходите взглянуть на лунный диск."
                IntradayLunarWindow.NIGHT_ECHO -> "${phaseToneRu(phaseIndex)} Поздний вечер: завершите дела, приглушите свет и дайте себе время спокойно отдохнуть перед сном."
            }
        }
        return heroHook(window, voice, gender, phaseIndex)
    }

    private fun phaseToneRu(phaseIndex: Int): String = when (phaseIndex.mod(8)) {
        0 -> "Новолуние открывает чистый лист."
        1 -> "Растущий серп поддерживает первые шаги."
        2 -> "Первая четверть проверяет намерение делом."
        3 -> "Растущая Луна прибавляет сил начатым делам."
        4 -> "Полнолуние высвечивает главное без полутонов."
        5 -> "Убывающая Луна помогает отсеять лишнее."
        6 -> "Последняя четверть возвращает к внутренним границам."
        else -> "Убывающий серп зовёт к тишине и покою."
    }
}
