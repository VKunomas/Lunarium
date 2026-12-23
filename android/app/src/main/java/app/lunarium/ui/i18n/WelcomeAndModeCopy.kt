package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.copy.RussianMorphology

data class WelcomeAndModeStrings(
    val welcomeTitle: String,
    val beat1Subtitle: String,
    val beat1PrimaryCta: String,
    val skipCta: String,
    val beat2Title: String,
    val wheelsLabel: String,
    val manualLabel: String,
    val dayPlaceholder: String,
    val monthPlaceholder: String,
    val yearPlaceholder: String,
    val invalidDateHint: String,
    val trustWhisper: String,
    val beat2PrimaryCta: String,
    val perceptionSectionTitle: String,
    val perceptionSectionSubtitle: String,
    val replayTitle: String,
    val replaySubtitle: String,
    val monthsShort: List<String>,
    val dayColCd: String,
    val monthColCd: String,
    val yearColCd: String,
)

private val RU_WELCOME_MODE_STRINGS = WelcomeAndModeStrings(
    welcomeTitle = "Лунариум",
    beat1Subtitle = "Живая\u00A0Луна, Небесный\u00A0купол и\u00A0календарь.\nЛичный ритм\u00A0—\nбез аккаунтов и\u00A0лишнего шума.",
    beat1PrimaryCta = "Узнать свою Луну",
    skipCta = "Пропустить",
    beat2Title = "Луна в день вашего рождения",
    wheelsLabel = "Диски",
    manualLabel = "Цифры",
    dayPlaceholder = "дд",
    monthPlaceholder = "мм",
    yearPlaceholder = "гггг",
    invalidDateHint = "Введите существующую дату начиная с 1920 года",
    trustWhisper = "Полностью офлайн · ваше личное пространство\nВсе данные хранятся только на\u00A0вашем устройстве",
    beat2PrimaryCta = "Открыть мою Луну",
    perceptionSectionTitle = "Диалог с Луной",
    perceptionSectionSubtitle = "Тон и глубина общения —\nфактами,\u00A0ритмом\u00A0или\u00A0образом",
    replayTitle = "Показать приветствие снова",
    replaySubtitle = "Ещё раз открыть экран знакомства и даты рождения",
    monthsShort = listOf("Янв", "Фев", "Мар", "Апр", "Май", "Июн", "Июл", "Авг", "Сен", "Окт", "Ноя", "Дек"),
    dayColCd = "День рождения",
    monthColCd = "Месяц рождения",
    yearColCd = "Год рождения",
)

private val EN_WELCOME_MODE_STRINGS = WelcomeAndModeStrings(
    welcomeTitle = "Lunarium",
    beat1Subtitle = "Living\u00A0Moon, Sky\u00A0Dome, and\u00A0lunar\u00A0calendar.\nYour personal\u00A0rhythm\u00A0—\nno accounts, no\u00A0noise.",
    beat1PrimaryCta = "Personalize My Cosmos",
    skipCta = "Skip",
    beat2Title = "The Moon on Your Birthday",
    wheelsLabel = "Dials",
    manualLabel = "Digits",
    dayPlaceholder = "dd",
    monthPlaceholder = "mm",
    yearPlaceholder = "yyyy",
    invalidDateHint = "Enter a valid date from 1920",
    trustWhisper = "100%\u00A0offline · your private space\nData stays strictly on\u00A0this\u00A0device",
    beat2PrimaryCta = "Open My Cosmos",
    perceptionSectionTitle = "Lunar Dialogue",
    perceptionSectionSubtitle = "Tone and depth —\nfacts,\u00A0rhythm,\u00A0or\u00A0imagery",
    replayTitle = "Show welcome again",
    replaySubtitle = "Replay the birth-Moon welcome screen",
    monthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
    dayColCd = "Birth day",
    monthColCd = "Birth month",
    yearColCd = "Birth year",
)

fun welcomeAndModeCopyFor(lang: AppLanguage): WelcomeAndModeStrings =
    if (lang == AppLanguage.RU) RU_WELCOME_MODE_STRINGS else EN_WELCOME_MODE_STRINGS

fun perceptionModeLabel(mode: PerceptionMode, lang: AppLanguage): String =
    if (lang == AppLanguage.RU) {
        when (mode) {
            PerceptionMode.SCIENCE -> "Наука"
            PerceptionMode.RHYTHM -> "Пульс"
            PerceptionMode.MYSTIC -> "Мистика"
        }
    } else {
        when (mode) {
            PerceptionMode.SCIENCE -> "Science"
            PerceptionMode.RHYTHM -> "Pulse"
            PerceptionMode.MYSTIC -> "Mystic"
        }
    }

fun perceptionModeDescription(mode: PerceptionMode, lang: AppLanguage): String =
    if (lang == AppLanguage.RU) {
        when (mode) {
            PerceptionMode.SCIENCE ->
                "Только факты, оптика и точное движение небесных тел — чистый астрономический инструмент без личных трактовок."
            PerceptionMode.RHYTHM ->
                "Живой диалог между небом и вашим внутренним циклом — спокойные ориентиры о созвучии дня, энергии и самочувствии."
            PerceptionMode.MYSTIC ->
                "Глубокий символический разговор — особое сияние Луны, образы Таро, древние мифы и тонкие знаки дня."
        }
    } else {
        when (mode) {
            PerceptionMode.SCIENCE ->
                "Just facts, optics, and precise celestial motion — a pure astronomical instrument with no personal readings."
            PerceptionMode.RHYTHM ->
                "A living dialogue between the sky and your inner cycle — calm cues on daily alignment, energy, and well-being."
            PerceptionMode.MYSTIC ->
                "A deep symbolic conversation — a special lunar glow, Tarot imagery, ancient myths, and subtle daily signs."
        }
    }

fun birthLunarDayRevealLabel(lunarDay: Int, lang: AppLanguage): String =
    if (lang == AppLanguage.RU) RussianMorphology.lunarDayLabelRu(lunarDay) else "Lunar day $lunarDay"
