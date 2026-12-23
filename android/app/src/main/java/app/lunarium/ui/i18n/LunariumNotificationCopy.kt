package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.copy.RussianMorphology

data class LunariumNotificationCopy(
    val sectionTitle: String,
    val masterLabel: String,
    val masterSubtitle: String,
    val fullMoonLabel: String,
    val newMoonLabel: String,
    val eclipseLabel: String,
    val leadLabel: String,
    val leadChips: List<Pair<Int, String>>,
    val customChipLabel: String,
    val customHoursUnit: String,
    val customDaysUnit: String,
    val customApplyLabel: String,
    val nextPrefix: String,
    val remindersOff: String,
    val permissionHint: String,
    val channelName: String,
    val channelDesc: String,
    val fullMoonNotifTitle: String,
    val newMoonNotifTitle: String,
    val eclipseNotifTitle: String,
    val peakAtPrefix: String,
    val peakNowSuffix: String,
    val lunarReturnLabel: String = "",
    val dailyPersonalLabel: String = "",
    val lunarReturnNotifTitle: String = "",
    val dailyPersonalNotifTitle: String = "",
    val dailyPersonalPureAstroBody: String = "",
    val dailyPersonalSymbolicBody: String = "",
    val secondImpulseLabel: String = "",
    val secondImpulseNotifTitle: String = "",
) {
    fun categoryLabel(category: LunarReminderCategory): String = when (category) {
        LunarReminderCategory.FULL_MOON -> fullMoonLabel
        LunarReminderCategory.NEW_MOON -> newMoonLabel
        LunarReminderCategory.LUNAR_ECLIPSE -> eclipseLabel
        LunarReminderCategory.LUNAR_RETURN -> lunarReturnLabel
        LunarReminderCategory.DAILY_PERSONAL -> dailyPersonalLabel
        LunarReminderCategory.DAILY_IMPULSE_SECOND -> secondImpulseLabel
    }

    fun notificationTitle(category: LunarReminderCategory): String = when (category) {
        LunarReminderCategory.FULL_MOON -> fullMoonNotifTitle
        LunarReminderCategory.NEW_MOON -> newMoonNotifTitle
        LunarReminderCategory.LUNAR_ECLIPSE -> eclipseNotifTitle
        LunarReminderCategory.LUNAR_RETURN -> lunarReturnNotifTitle
        LunarReminderCategory.DAILY_PERSONAL -> dailyPersonalNotifTitle
        LunarReminderCategory.DAILY_IMPULSE_SECOND -> secondImpulseNotifTitle
    }

    fun formatLead(leadHours: Int, lang: AppLanguage): String = when {
        lang == AppLanguage.RU && (leadHours <= 24 || leadHours % 24 == 0) -> RussianMorphology.formatLeadUiRu(leadHours)
        lang == AppLanguage.RU -> "за ${leadHours / 24} дн. ${leadHours % 24} ч"
        leadHours <= 0 -> peakNowSuffix
        leadHours % 24 == 0 -> "${leadHours / 24}d before"
        leadHours > 24 -> "${leadHours / 24}d ${leadHours % 24}h before"
        else -> "${leadHours}h before"
    }

    fun formatCountdownLead(leadHours: Int, lang: AppLanguage): String = when {
        lang == AppLanguage.RU && (leadHours <= 24 || leadHours % 24 == 0) -> RussianMorphology.formatEventCountdownRu(leadHours)
        lang == AppLanguage.RU -> "через ${leadHours / 24} дн. ${leadHours % 24} ч"
        leadHours <= 0 -> "right now"
        leadHours % 24 == 0 -> if (leadHours / 24 == 1) "in 1 day" else "in ${leadHours / 24}d"
        leadHours > 24 -> "in ${leadHours / 24}d ${leadHours % 24}h"
        else -> "in ${leadHours}h"
    }

    fun notificationBody(
        category: LunarReminderCategory,
        eventEpochMillis: Long,
        leadHours: Int,
        lang: AppLanguage,
        pureAstronomy: Boolean = false,
    ): String {
        if (category == LunarReminderCategory.DAILY_PERSONAL ||
            category == LunarReminderCategory.DAILY_IMPULSE_SECOND
        ) {
            return if (pureAstronomy) dailyPersonalPureAstroBody else dailyPersonalSymbolicBody
        }
        val whenText = formatDateTime(eventEpochMillis, lang)
        val leadText = formatCountdownLead(leadHours, lang)
        return when (category) {
            LunarReminderCategory.FULL_MOON -> if (lang == AppLanguage.RU) {
                "Полнолуние наступит $leadText — точный пик освещённости диска: $whenText."
            } else {
                "Full Moon arrives $leadText — peak illumination is at $whenText."
            }
            LunarReminderCategory.NEW_MOON -> if (lang == AppLanguage.RU) {
                "Новолуние наступит $leadText — начало нового цикла: $whenText."
            } else {
                "New Moon arrives $leadText — a new cycle begins at $whenText."
            }
            LunarReminderCategory.LUNAR_ECLIPSE -> if (lang == AppLanguage.RU) {
                "Лунное затмение ожидается $leadText — наибольшая фаза: $whenText."
            } else {
                "A lunar eclipse unfolds $leadText — calculated maximum is $whenText."
            }
            LunarReminderCategory.LUNAR_RETURN -> if (lang == AppLanguage.RU) {
                "Луна возвращается в фазу вашего рождения $leadText — точный момент: $whenText."
            } else {
                "The Moon returns to your birth phase $leadText — exact moment $whenText."
            }
            LunarReminderCategory.DAILY_PERSONAL,
            LunarReminderCategory.DAILY_IMPULSE_SECOND,
            -> if (pureAstronomy) dailyPersonalPureAstroBody else dailyPersonalSymbolicBody
        }
    }
}

private val RU_NOTIFICATION_COPY = LunariumNotificationCopy(
    sectionTitle = "УВЕДОМЛЕНИЯ БЕЗ СЕТИ",
    masterLabel = "Лунные события",
    masterSubtitle = "Полнолуния, новолуния и затмения",
    fullMoonLabel = "Полнолуние",
    newMoonLabel = "Новолуние",
    eclipseLabel = "Лунное затмение",
    leadLabel = "Когда напоминать",
    leadChips = listOf(0 to "В момент события", 12 to "За 12 часов", 24 to "За сутки"),
    customChipLabel = "Своё время",
    customHoursUnit = "ч",
    customDaysUnit = "дн.",
    customApplyLabel = "Готово",
    nextPrefix = "Следующее:",
    remindersOff = "Напоминания выключены",
    permissionHint = "Разрешите уведомления в настройках телефона, чтобы напоминания приходили вовремя.",
    channelName = "Лунные события",
    channelDesc = "Спокойные напоминания о полнолунии, новолунии и лунных затмениях без доступа к сети",
    fullMoonNotifTitle = "Полнолуние",
    newMoonNotifTitle = "Новолуние",
    eclipseNotifTitle = "Лунное затмение",
    peakAtPrefix = "пик",
    peakNowSuffix = "в момент события",
    lunarReturnLabel = "Лунный возврат",
    dailyPersonalLabel = "Личный ритм дня",
    lunarReturnNotifTitle = "Ваш лунный возврат",
    dailyPersonalNotifTitle = "Моя Луна сегодня",
    dailyPersonalPureAstroBody = "Небо сегодня: свежие данные о фазе, освещённости диска и лунных сутках.",
    dailyPersonalSymbolicBody = "Тихий ориентир на сегодня и ваш лунный ритм уже ждут в «Моей Луне».",
    secondImpulseLabel = "Вечерний отклик",
    secondImpulseNotifTitle = "Вечерний отклик",
)

private val EN_NOTIFICATION_COPY = LunariumNotificationCopy(
    sectionTitle = "OFFLINE NOTIFICATIONS",
    masterLabel = "Lunar events",
    masterSubtitle = "Full Moons, New Moons & eclipses",
    fullMoonLabel = "Full Moon",
    newMoonLabel = "New Moon",
    eclipseLabel = "Lunar Eclipse",
    leadLabel = "When to remind",
    leadChips = listOf(0 to "At the moment", 12 to "12 hours before", 24 to "1 day before"),
    customChipLabel = "Custom",
    customHoursUnit = "h",
    customDaysUnit = "d",
    customApplyLabel = "Готово",
    nextPrefix = "Next:",
    remindersOff = "Reminders are off",
    permissionHint = "Allow notification permission in system settings to enable alerts.",
    channelName = "Lunar events",
    channelDesc = "Offline reminders for Full Moon, New Moon, and lunar eclipses",
    fullMoonNotifTitle = "Full Moon",
    newMoonNotifTitle = "New Moon",
    eclipseNotifTitle = "Lunar Eclipse",
    peakAtPrefix = "peak",
    peakNowSuffix = "at the moment",
    lunarReturnLabel = "Lunar Return",
    dailyPersonalLabel = "Daily personal brief",
    lunarReturnNotifTitle = "Your Lunar Return",
    dailyPersonalNotifTitle = "My Moon Today",
    dailyPersonalPureAstroBody = "Today's astronomy summary is ready: lunar phase, illumination, and lunar day.",
    dailyPersonalSymbolicBody = "Your daily lunar rhythm and personal brief are ready in My Moon.",
    secondImpulseLabel = "Second daily impulse",
    secondImpulseNotifTitle = "Lunar Impulse",
)

fun notificationCopyFor(lang: AppLanguage): LunariumNotificationCopy = when (lang) {
    AppLanguage.RU -> RU_NOTIFICATION_COPY
    AppLanguage.EN -> EN_NOTIFICATION_COPY
}
