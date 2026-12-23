package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.LunarReminderCategory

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
        leadHours <= 0 -> peakNowSuffix
        leadHours % 24 == 0 -> {
            val days = leadHours / 24
            if (lang == AppLanguage.RU) "за $days дн." else "${days}d before"
        }
        leadHours > 24 -> {
            val days = leadHours / 24
            val rem = leadHours % 24
            if (lang == AppLanguage.RU) "за $days дн. $rem ч" else "${days}d ${rem}h before"
        }
        else -> if (lang == AppLanguage.RU) "за $leadHours ч" else "${leadHours}h before"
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
        val leadText = formatLead(leadHours, lang)
        return when (category) {
            LunarReminderCategory.FULL_MOON -> if (lang == AppLanguage.RU) {
                "Полнолуние наступит $leadText — точный пик освещённости диска $whenText."
            } else {
                "Full Moon arrives $leadText — peak illumination is at $whenText."
            }
            LunarReminderCategory.NEW_MOON -> if (lang == AppLanguage.RU) {
                "Новолуние наступит $leadText — начало нового цикла $whenText."
            } else {
                "New Moon arrives $leadText — a new cycle begins at $whenText."
            }
            LunarReminderCategory.LUNAR_ECLIPSE -> if (lang == AppLanguage.RU) {
                "Лунное затмение пройдёт $leadText — расчётный максимум $whenText."
            } else {
                "A lunar eclipse unfolds $leadText — calculated maximum is $whenText."
            }
            LunarReminderCategory.LUNAR_RETURN -> if (lang == AppLanguage.RU) {
                "Луна возвращается в фазу вашего рождения $leadText — точный момент $whenText."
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
    sectionTitle = "УВЕДОМЛЕНИЯ (ОФЛАЙН)",
    masterLabel = "Лунные события",
    masterSubtitle = "Полнолуния, новолуния и затмения",
    fullMoonLabel = "Полнолуние",
    newMoonLabel = "Новолуние",
    eclipseLabel = "Лунное затмение",
    leadLabel = "Когда напоминать",
    leadChips = listOf(0 to "В момент события", 12 to "За 12 часов", 24 to "За сутки"),
    customChipLabel = "Задать",
    customHoursUnit = "ч",
    customDaysUnit = "дн.",
    customApplyLabel = "OK",
    nextPrefix = "Следующее:",
    remindersOff = "Напоминания выключены",
    permissionHint = "Разрешите уведомления в системе, чтобы включить напоминания.",
    channelName = "Лунные события",
    channelDesc = "Офлайн-напоминания о полнолунии, новолунии и лунных затмениях",
    fullMoonNotifTitle = "Полнолуние",
    newMoonNotifTitle = "Новолуние",
    eclipseNotifTitle = "Лунное затмение",
    peakAtPrefix = "пик",
    peakNowSuffix = "в момент события",
    lunarReturnLabel = "Лунный возврат",
    dailyPersonalLabel = "Личная сводка дня",
    lunarReturnNotifTitle = "Ваш лунный возврат",
    dailyPersonalNotifTitle = "Моя Луна сегодня",
    dailyPersonalPureAstroBody = "Готова астрономическая сводка дня: фаза, освещённость и лунные сутки.",
    dailyPersonalSymbolicBody = "Ваш лунный ритм дня и личная сводка уже готовы в «Моей Луне».",
    secondImpulseLabel = "Второй импульс дня",
    secondImpulseNotifTitle = "Лунный импульс",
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
    customApplyLabel = "OK",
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
