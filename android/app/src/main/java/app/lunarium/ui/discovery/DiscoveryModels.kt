package app.lunarium.ui.discovery

import app.lunarium.data.UserProfileState
import app.lunarium.ui.SettingsInitialSection
import app.lunarium.ui.components.SecretsDiscoveryState
import app.lunarium.ui.i18n.AppLanguage

internal enum class DiscoveryTipId {
    BIRTH_DATE_BENEFIT,
    WIDGETS,
    NOTIFICATIONS,
    PERSONAL_PROFILE,
    MOON_SCRUB,
    SPUTNIK_SIGHTING,
    OBSERVATORY_HALLS,
    LUNAR_BREATHING,
    TAROT_SANCTUARY,
    LUNAR_JOURNAL,
    CALENDAR_RESONANCE,
    SECRETS_GUIDE,
}

internal enum class DiscoveryTarget {
    SETTINGS_PERSONAL,
    SETTINGS_WIDGETS,
    SETTINGS_NOTIFICATIONS,
    SKY_SCRUB,
    OBSERVATORY,
    MY_MOON,
    CALENDAR,
    SECRETS,
}

internal fun DiscoveryTarget.toSettingsInitialSection(): SettingsInitialSection = when (this) {
    DiscoveryTarget.SETTINGS_PERSONAL -> SettingsInitialSection.PERSONAL
    DiscoveryTarget.SETTINGS_WIDGETS -> SettingsInitialSection.WIDGETS
    DiscoveryTarget.SETTINGS_NOTIFICATIONS -> SettingsInitialSection.NOTIFICATIONS
    else -> SettingsInitialSection.NONE
}

internal data class DiscoveryTip(
    val id: DiscoveryTipId,
    val target: DiscoveryTarget,
    val bodyRu: String,
    val bodyEn: String,
) {
    fun body(lang: AppLanguage): String = if (lang == AppLanguage.RU) bodyRu else bodyEn
}

internal object DiscoveryCardStrings {
    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "Знаете ли вы, что…" else "Did you know…"

    fun cta(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "Попробовать" else "Try it"

    fun closeContentDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "Закрыть подсказку" else "Dismiss tip"
}

internal val DISCOVERY_TIPS: List<DiscoveryTip> = listOf(
    DiscoveryTip(
        id = DiscoveryTipId.BIRTH_DATE_BENEFIT,
        target = DiscoveryTarget.SETTINGS_PERSONAL,
        bodyRu = "По дате рождения Лунариум рассчитает ваш личный лунный возврат, ритм дня и фазу появления на свет. Всё хранится только на вашем телефоне.",
        bodyEn = "With your birth date, Lunarium calculates your personal lunar return, daily rhythm, and birth phase. Everything stays strictly on your device.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.WIDGETS,
        target = DiscoveryTarget.SETTINGS_WIDGETS,
        bodyRu = "Текущую фазу, неделю вперёд и отсчёт до полнолуния можно вынести на главный экран. Виджеты работают спокойно и полностью офлайн.",
        bodyEn = "Today’s phase, the week ahead, and the full moon countdown can live on your home screen. Widgets stay calm and completely offline.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.NOTIFICATIONS,
        target = DiscoveryTarget.SETTINGS_NOTIFICATIONS,
        bodyRu = "Лунариум умеет тихо напоминать о полнолунии, новолунии и личных лунных днях. Частоту и время можно выбрать без лишнего шума.",
        bodyEn = "Lunarium can gently remind you of full moons, new moons, and personal lunar days. Choose timing and frequency without any noise.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.PERSONAL_PROFILE,
        target = DiscoveryTarget.SETTINGS_PERSONAL,
        bodyRu = "В настройках можно указать имя, город для точного неба и выбрать тёплый или сдержанный голос подсказок. Это сделает обращения по-настоящему вашими.",
        bodyEn = "In Settings you can add your name, select a city for an accurate sky, and pick the guidance voice. It makes every note feel quietly personal.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.MOON_SCRUB,
        target = DiscoveryTarget.SKY_SCRUB,
        bodyRu = "Луну на главном экране можно мягко провести пальцем вправо или влево, чтобы пролистать фазы во времени. Двойное касание бережно вернёт к сегодняшней ночи.",
        bodyEn = "You can gently drag the Moon sideways to glide through past and future phases. A double tap softly returns to tonight.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.SPUTNIK_SIGHTING,
        target = DiscoveryTarget.SKY_SCRUB,
        bodyRu = "Иногда по ночному небу проходит огонёк Спутника-1 или тихая комета. Если коснуться гостя в полёте, он ответит мягкой волной света.",
        bodyEn = "Now and then Sputnik-1 or a quiet comet glides across the night sky. Tap a passing guest and it answers with a soft ripple of light.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.OBSERVATORY_HALLS,
        target = DiscoveryTarget.OBSERVATORY,
        bodyRu = "За иконкой Обсерватории скрыты карта неба, живой телескоп с кратерами и танец фаз. Все залы работают без сети и доступны в любой момент.",
        bodyEn = "Behind the Observatory icon wait the sky atlas, a live crater telescope, and the Moon’s dance. Every hall works offline whenever you wish.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.LUNAR_BREATHING,
        target = DiscoveryTarget.MY_MOON,
        bodyRu = "В разделе «Моя Луна» есть спокойная практика «Лунное дыхание» с мягкой вибрацией и светом. Она помогает выровнять ритм за пару минут.",
        bodyEn = "Inside My Moon, Lunar Breathing pairs calm pacing with subtle light and haptics. A couple of minutes can gently settle your rhythm.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.TAROT_SANCTUARY,
        target = DiscoveryTarget.MY_MOON,
        bodyRu = "В тихом зале Таро можно открыть карту дня с золотой гравюрой и рассмотреть детали под лупой. Все толкования бережно собраны внутри приложения.",
        bodyEn = "The quiet Tarot sanctuary lets you draw a daily engraved card and inspect its details up close. Every reflection lives right inside the app.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.LUNAR_JOURNAL,
        target = DiscoveryTarget.MY_MOON,
        bodyRu = "Короткие заметки в «Лунном дневнике» сохраняются рядом с фазой и лунным днём. Со временем легко заметить, как ваш ритм откликается на цикл.",
        bodyEn = "Short entries in the Lunar Journal stay linked to each phase and lunar day. Over time, patterns in your own rhythm quietly emerge.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.CALENDAR_RESONANCE,
        target = DiscoveryTarget.CALENDAR,
        bodyRu = "Календарь подсвечивает не только полнолуния и новолуния, но и дни личного созвучия. Коснитесь любой даты, чтобы рассмотреть её Луну.",
        bodyEn = "The Calendar highlights not only full and new moons, but also days of personal resonance. Tap any date to inspect its Moon.",
    ),
    DiscoveryTip(
        id = DiscoveryTipId.SECRETS_GUIDE,
        target = DiscoveryTarget.SECRETS,
        bodyRu = "В «Секретах Лунариума» собраны скрытые жесты, редкие гости неба и отмеченные вами находки. Заглядывайте туда, когда захочется изучить больше.",
        bodyEn = "Lunarium Secrets gathers hidden gestures, rare sky guests, and every discovery you unlock. Visit whenever you feel curious to explore more.",
    ),
)

internal fun discoveryTipById(id: DiscoveryTipId): DiscoveryTip =
    DISCOVERY_TIPS.first { it.id == id }

internal fun computeMasteredDiscoveryIds(
    secretsState: SecretsDiscoveryState,
    profile: UserProfileState,
    notificationsEnabled: Boolean = false,
    widgetsInstalled: Boolean = secretsState.widgetsMastered,
): Set<DiscoveryTipId> {
    val mastered = mutableSetOf<DiscoveryTipId>()
    if (!profile.birthYmd.isNullOrBlank()) mastered.add(DiscoveryTipId.BIRTH_DATE_BENEFIT)
    if (widgetsInstalled || secretsState.widgetsMastered) mastered.add(DiscoveryTipId.WIDGETS)
    if (notificationsEnabled) mastered.add(DiscoveryTipId.NOTIFICATIONS)
    if (profile.name.isNotBlank() && !profile.cityId.isNullOrBlank()) mastered.add(DiscoveryTipId.PERSONAL_PROFILE)
    if (secretsState.scrubMastered) mastered.add(DiscoveryTipId.MOON_SCRUB)
    if (secretsState.sputnikSignalMastered || secretsState.guestsMastered) mastered.add(DiscoveryTipId.SPUTNIK_SIGHTING)
    if (secretsState.observatoryMastered) mastered.add(DiscoveryTipId.OBSERVATORY_HALLS)
    if (secretsState.birthFlightMastered && secretsState.deepNightMastered && secretsState.scrubMastered) {
        mastered.add(DiscoveryTipId.SECRETS_GUIDE)
    }
    return mastered
}
