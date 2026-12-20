package app.lunarium.ui.i18n

enum class ModalHelpTopic {
    SETTINGS,
    CITY_PICKER,
    FULL_MOON_SHOWCASE,
    MYTH_READER,
    CALENDAR_DAY_PREVIEW,
    SECRETS_PANEL,
    LUNAR_PASSPORT,
    COMPATIBILITY,
    JOURNAL,
    LOVED_ONE_FORECAST,
    BREATHING,
    BIORHYTHMS,
    CALIBRATION,
    TAROT_SANCTUARY,
    STAR_DOME,
    TELESCOPE,
    MOON_DANCE,
}

data class ModalHelpSpec(
    val title: String,
    val body: String,
    val okLabel: String,
)

object LunariumModalHelpCopy {
    fun helpContentDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "Справка" else "Help"

    fun closeContentDescription(lang: AppLanguage): String =
        if (lang == AppLanguage.RU) "Закрыть" else "Close"

    fun telescopeStabilizerCaption(isRu: Boolean): String =
        if (isRu) "Стабилизация оптики — убирает атмосферную рябь и мерцание"
        else "Stabilize optics — calms atmospheric ripple and twinkling"

    fun spec(topic: ModalHelpTopic, lang: AppLanguage): ModalHelpSpec {
        val isRu = lang == AppLanguage.RU
        val ok = if (isRu) "Понятно" else "Got it"
        val (title, body) = when (topic) {
            ModalHelpTopic.SETTINGS -> if (isRu) {
                "Настройки" to
                    "Здесь вы задаёте ваш город, дату рождения, интонацию советов, язык и уведомления. Все личные данные остаются только на вашем устройстве."
            } else {
                "Settings" to
                    "Set your city, birth date, guidance tone, language, and lunar alerts here. All personal details stay privately on your device."
            }

            ModalHelpTopic.CITY_PICKER -> if (isRu) {
                "Выбор города" to
                    "Ваш город уточняет время восхода, захода, золотого часа и положение небесного купола. Выберите ближайший город из списка или воспользуйтесь поиском."
            } else {
                "Pick City" to
                    "Your city refines moonrise, moonset, golden hour, and the sky dome above you. Choose a nearby city from the list or filter by name."
            }

            ModalHelpTopic.FULL_MOON_SHOWCASE -> if (isRu) {
                "Ближайшее полнолуние" to
                    "Здесь открывается имя, образ и точный отсчёт до ближайшего полнолуния. Нажмите на напоминание внизу, чтобы заранее настроить уведомление."
            } else {
                "Next Full Moon" to
                    "Explore the name, look, and live countdown to the coming full moon. Tap the reminder button below to schedule an alert ahead of time."
            }

            ModalHelpTopic.MYTH_READER -> if (isRu) {
                "Лунные мифы" to
                    "В этом зале собраны легенды и небесные предания разных культур о Луне. Переключайте главы на верхней ленте, чтобы читать истории одну за другой."
            } else {
                "Lunar Myths" to
                    "Read lunar legends and sky lore gathered from traditions around the world. Switch chapters along the top strip to move between stories."
            }

            ModalHelpTopic.CALENDAR_DAY_PREVIEW -> if (isRu) {
                "Лунный день" to
                    "Карточка показывает фазу, освещённость, лунный день и ключевые события выбранной даты. Перелистывайте соседние дни стрелками, чтобы проследить шаг фазы."
            } else {
                "Lunar Day" to
                    "See the phase, illumination, lunar day, and key sky timings for your chosen date. Step through neighboring days with the arrows to watch the phase shift."
            }

            ModalHelpTopic.SECRETS_PANEL -> if (isRu) {
                "Секреты Лунариума" to
                    "Здесь собраны тихие подсказки, скрытые жесты и небесные пасхалки обсерватории. Попробуйте эти касания на главном небе, чтобы оживить сцену."
            } else {
                "Secrets of Lunarium" to
                    "Discover quiet observatory hints, hidden gestures, and celestial Easter eggs. Try them on the main sky scene to awaken subtle reactions."
            }

            ModalHelpTopic.LUNAR_PASSPORT -> if (isRu) {
                "Лунный паспорт" to
                    "Паспорт хранит ваш лунный архетип, фазу и день рождения под небом того дня. Включите или скройте дату рождения и поделитесь картой в одном касании."
            } else {
                "Lunar Passport" to
                    "Your passport captures the lunar phase, day, and archetype of your birth sky. Toggle whether your birth date appears before sharing your card."
            }

            ModalHelpTopic.COMPATIBILITY -> if (isRu) {
                "Совместимость" to
                    "Зал сравнивает ваш лунный ритм с лунным профилем близкого человека по фазе, освещённости и биоритмам. Выберите вторую дату рождения, чтобы увидеть ваш общий рисунок."
            } else {
                "Compatibility" to
                    "Compare your lunar rhythm with another person across phase resonance, illumination, and biorhythms. Pick a second birth date to reveal how your cycles align."
            }

            ModalHelpTopic.JOURNAL -> if (isRu) {
                "Лунный дневник" to
                    "Личный дневник помогает замечать, как разные фазы Луны откликаются в вашем настроении и снах. Создайте запись с настроением, а при желании добавьте цитату дня."
            } else {
                "Lunar Journal" to
                    "Keep quiet notes on how each lunar phase echoes in your mood, energy, and dreams. Tap to add an entry, tag your mood, or carry in today's verdict quote."
            }

            ModalHelpTopic.LOVED_ONE_FORECAST -> if (isRu) {
                "Прогноз для близкого" to
                    "Зал рассчитывает дневной лунный прогноз и карту дня для выбранного вами человека. Укажите имя и дату рождения, чтобы сохранить или отправить красивую карточку."
            } else {
                "Loved One Forecast" to
                    "Generate a personal daily lunar outlook and verdict card for someone close to you. Enter their name and birth date to save or share the forecast."
            }

            ModalHelpTopic.BREATHING -> if (isRu) {
                "Лунное дыхание" to
                    "Дыхательная студия подбирает спокойный ритм вдоха, паузы и выдоха под фазу дня. Выберите практику, запустите сессию и следите за сиянием кольца."
            } else {
                "Lunar Breathing" to
                    "Follow a gentle inhale, hold, and exhale cadence attuned to today's phase. Choose a practice, tap start, and breathe with the glowing ring."
            }

            ModalHelpTopic.BIORHYTHMS -> if (isRu) {
                "Биоритмы" to
                    "График отображает физический, эмоциональный и интеллектуальный циклы вокруг сегодняшнего дня. Отмечайте пересечения нулевой линии, где энергия требует бережного внимания."
            } else {
                "Biorhythms" to
                    "Track your physical, emotional, and intellectual waves across a 15-day window centered on today. Watch for zero-line crossings where rhythms shift and call for care."
            }

            ModalHelpTopic.CALIBRATION -> if (isRu) {
                "Калибровка" to
                    "Короткая настройка помогает точнее отразить ваше самочувствие и главный фокус дня в подсказках. Отметьте состояние и намерение, чтобы обновить дневной отклик."
            } else {
                "Calibration" to
                    "A quick check-in tailors daily lunar guidance to how you feel and where your focus lies. Pick your current state and aim to refresh today's reflection."
            }

            ModalHelpTopic.TAROT_SANCTUARY -> if (isRu) {
                "Лунное Таро" to
                    "Здесь собраны карта дня, тематические расклады, ваше Зеркало и вся колода Старших Арканов. Переключайте вкладки вверху и настраивайте стиль толкования под ваш запрос."
            } else {
                "Lunar Tarot" to
                    "Explore your Card of the Day, guided spreads, personal Mirror log, and the full Major Arcana deck. Switch tabs along the top and adjust the reading style anytime."
            }

            ModalHelpTopic.STAR_DOME -> if (isRu) {
                "Небесный купол" to
                    "Купол показывает живое ночное небо над вашим городом с Луной, созвездиями и видимыми событиями. Проведите по небу, сжимайте или разводите пальцы для зума и включайте компас внизу. Чтобы вернуть широкий обзор, опустите телефон вниз в режиме компаса (автоматически) или дважды нажмите по небу."
            } else {
                "Sky Dome" to
                    "Explore the live night sky above your city with the Moon, constellations, and visible sky events. Drag to pan, pinch to zoom, or toggle the compass along the bottom bar. To return to the wide view, lower your phone in Compass mode (automatic reset) or double-tap the sky."
            }

            ModalHelpTopic.TELESCOPE -> if (isRu) {
                "Телескоп" to
                    "Оптика приближает моря, кратеры и горы, освещённые в выбранный вечер. На большом увеличении заметны колебания земной атмосферы — лёгкая рябь поверхности и цветное мерцание ярких звёзд. Нажмите кнопку «Стабилизация оптики», чтобы сделать изображение неподвижным."
            } else {
                "Telescope" to
                    "Inspect the lunar seas, craters, and peaks illuminated on your chosen night. High magnification brings relief closer while magnifying Earth's atmospheric fluctuations — subtle surface ripple and chromatic twinkling of bright stars. Tap “Stabilize optics” to steady the view."
            }

            ModalHelpTopic.MOON_DANCE -> if (isRu) {
                "Танец Луны" to
                    "Наблюдайте в реальном масштабе, как за месяц меняются фаза, видимый размер и лёгкое покачивание либрации Луны. Используйте паузу, замедление 0.5× и ползунок внизу, чтобы рассмотреть любой миг."
            } else {
                "Moon Dance" to
                    "Watch a full lunar month unfold as phase, apparent size, and gentle libration tilt shift together. Use pause, 0.5× speed, or the lower scrubber to linger on any moment."
            }
        }
        return ModalHelpSpec(title = title, body = body, okLabel = ok)
    }
}
