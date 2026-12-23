package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.ProfileGender

internal object MyMoonK10gVoiceCopyRu {
    fun voiceTitle(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE -> "Точный"
        GuidanceVoice.WARM -> "Тёплый"
        GuidanceVoice.FOCUSED -> "Собранный"
    }

    fun voiceDescription(voice: GuidanceVoice): String = when (voice) {
        GuidanceVoice.PRECISE ->
            "Глубокий взгляд без лишних украшений. Показывает точные связи между ритмом Луны, вашими циклами и скрытыми мотивами момента."
        GuidanceVoice.WARM ->
            "Мягкий, дружественный тон без давления. Помогает выдохнуть, принять своё состояние под текущей Луной и выбрать посильный шаг."
        GuidanceVoice.FOCUSED ->
            "Ясный ритм для решений и дел. Отсекает лишний шум, опирается на сильное окно лунного дня и переводит смысл в конкретное действие."
    }

    fun windowTitle(window: IntradayLunarWindow): String = when (window) {
        IntradayLunarWindow.MORNING_VECTOR -> "Утренний вектор"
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
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Утренний срез: сверьте реальный ресурс с планом дня, прежде чем включаться в суету."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная сверка: короткая пауза на тридцать секунд покажет, нужно ли скорректировать темп."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Вечерний переход: самое время отделить завершённое от того, что спокойно ждёт утра."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночное эхо: день завершён, оставьте в мыслях только то, что приносит покой."
            }
            GuidanceVoice.WARM -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Мягкое утро: начните с одного посильного шага, не требуя от себя всего сразу."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная передышка: проверьте, комфортно ли вам в текущем темпе, и чуть смягчите нажим."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue К вечеру ритм замедляется: поблагодарите себя за сделанное и выдохните."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночная пауза: отпустите тревожные мысли и подарите себе тихое завершение дня."
            }
            GuidanceVoice.FOCUSED -> when (window) {
                IntradayLunarWindow.MORNING_VECTOR -> "$phaseCue Утренний вектор: выберите ключевой фокус на ближайшие два часа и уберите всё лишнее."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "$phaseCue Дневная сверка: отметьте, что сейчас даёт максимальный эффект, и направьте силы туда."
                IntradayLunarWindow.EVENING_SHIFT -> "$phaseCue Вечерний переход: завершите последний цикл дня и освободите вечер для восстановления."
                IntradayLunarWindow.NIGHT_ECHO -> "$phaseCue Ночное эхо: отметьте одну главную мысль дня и закройте экран."
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun breathingCardInvitation(voice: GuidanceVoice, gender: ProfileGender): String = when (voice) {
        GuidanceVoice.PRECISE -> "Минутный тактильный цикл: снимите фоновое напряжение и верните точность внимания."
        GuidanceVoice.WARM -> "Тихая минута заботы о себе — следуйте за мягким тактильным импульсом."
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
                IntradayLunarWindow.MORNING_VECTOR -> "${phaseToneRu(phaseIndex)} Хорошее окно для старта: выберите один приоритет и проверьте освещённость Луны."
                IntradayLunarWindow.MIDDAY_CHECKIN -> "${phaseToneRu(phaseIndex)} Дневная точка контроля: короткая пауза помогает удержать ровный когнитивный ритм."
                IntradayLunarWindow.EVENING_SHIFT -> "${phaseToneRu(phaseIndex)} Вечерний переход: снижайте зрительную нагрузку и выходите взглянуть на лунный диск."
                IntradayLunarWindow.NIGHT_ECHO -> "${phaseToneRu(phaseIndex)} Ночное окно: завершите дела и оставьте нервной системе время на восстановление."
            }
        }
        return heroHook(window, voice, gender, phaseIndex)
    }

    private fun phaseToneRu(phaseIndex: Int): String = when (phaseIndex.mod(8)) {
        0 -> "Новолуние задаёт чистый лист."
        1 -> "Растущий серп поддерживает первые шаги."
        2 -> "Первая четверть проверяет намерение делом."
        3 -> "Растущая Луна усиливает накопленный импульс."
        4 -> "Полнолуние высвечивает главное без полутонов."
        5 -> "Убывающая Луна помогает отсеять лишнее."
        6 -> "Последняя четверть возвращает к внутренним границам."
        else -> "Старый серп зовёт к тишине и завершению."
    }
}
