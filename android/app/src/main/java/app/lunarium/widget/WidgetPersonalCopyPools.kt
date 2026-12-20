package app.lunarium.widget

/**
 * Curated headline and companion copy pools for [WidgetPersonalCopy].
 * Every headline (RU & EN, all channels/tiers/events) is <= 15 chars to prevent ellipsis at 12-13sp.
 * Russian copy is strictly formal ("вы"), zero clichés, and zero "%" duplication.
 */
internal object WidgetPersonalCopyPools {

    // Rare-event headlines (<= 15 chars, distinct from everyday pools)
    val RU_RETURN_TODAY = "Возврат Луны"
    val EN_RETURN_TODAY = "Lunar Return"
    val RU_RETURN_1D = "Завтра возврат"
    val EN_RETURN_1D = "Return in 1 Day"
    val RU_RETURN_2D = "Возврат: 2 дня"
    val EN_RETURN_2D = "Return: 2 Days"

    val RU_CRITICAL_HEADLINES = listOf(
        "Смена тона", "Поворот ритма", "Тонкий порог", "Хрупкий баланс", "Мягкий сдвиг", "Чуткий порог",
    )
    val EN_CRITICAL_HEADLINES = listOf(
        "Tone Shift", "Rhythm Turn", "Soft Threshold", "Fragile Balance", "Gentle Pivot", "Quiet Crossover",
    )

    val RU_PEAK_HEADLINES = listOf(
        "Пик цикла", "Сильная волна", "Высокий прилив", "Лунная опора", "Вершина цикла", "Полный отклик",
    )
    val EN_PEAK_HEADLINES = listOf(
        "Peak of Cycle", "Strong Tide", "High Resonance", "Lunar Lift", "Cycle Crest", "Full Echo",
    )

    val RU_MYSTIC_RETURN_TODAY = "Возврат и знак"
    val EN_MYSTIC_RETURN_TODAY = "Return Sign"
    val RU_MYSTIC_RETURN_1D = "Аркан возврата"
    val EN_MYSTIC_RETURN_1D = "Sign of Return"
    val RU_MYSTIC_RETURN_2D = "Зов возврата"
    val EN_MYSTIC_RETURN_2D = "Return Calls"

    val RU_MYSTIC_CRITICAL_HEADLINES = listOf(
        "Поворот знака", "Переход аркана", "Зыбкий рубеж", "Хрупкий знак", "Сдвиг теней", "Шёпот поворота",
    )
    val EN_MYSTIC_CRITICAL_HEADLINES = listOf(
        "Sign Turns", "Arcana Shift", "Thin Threshold", "Subtle Omen", "Shadow Pivot", "Turning Whisper",
    )

    val RU_MYSTIC_PEAK_HEADLINES = listOf(
        "Зенит Луны", "Расцвет фазы", "Сильный знак", "Дар вашей Луны", "Высокий знак", "Яркий отголосок",
    )
    val EN_MYSTIC_PEAK_HEADLINES = listOf(
        "Lunar Zenith", "Phase in Light", "Strong Omen", "Moon's Gift", "High Sign", "Bright Echo",
    )

    // Phase-relation leads woven into everyday companion lines (birthPhase vs todayPhase)
    val RU_PHASE_CONJUNCTION = listOf("Родная фаза", "В своей фазе")
    val RU_PHASE_NEAR = listOf("Рядом с возвратом", "Отголосок фазы")
    val RU_PHASE_SQUARE = listOf("Четверть цикла", "Смена четверти")
    val RU_PHASE_TRINE = listOf("Созвучие фаз", "Мягкий аспект")
    val RU_PHASE_OPPOSITION = listOf("Зеркало фазы", "Противофаза")
    val RU_PHASE_TOWARD = listOf("К вашей фазе", "Путь к возврату")
    val RU_PHASE_AWAY = listOf("После возврата", "Спад от пика")

    val EN_PHASE_CONJUNCTION = listOf("Birth phase", "Natal match")
    val EN_PHASE_NEAR = listOf("Near your phase", "Phase echo")
    val EN_PHASE_SQUARE = listOf("Quarter angle", "Dynamic shift")
    val EN_PHASE_TRINE = listOf("Harmonic arc", "Easy angle")
    val EN_PHASE_OPPOSITION = listOf("Birth mirror", "Opposite phase")
    val EN_PHASE_TOWARD = listOf("Toward birth", "Closing gap")
    val EN_PHASE_AWAY = listOf("Past birth", "Easing arc")

    // Mystic active-channel bridges (linked directly with the daily Arcana)
    val RU_MYSTIC_CHANNEL = listOf(
        listOf("сила тела", "телесный ритм", "шаг тела"),
        listOf("чуткость чувств", "голос сердца", "тон души"),
        listOf("ясность ума", "луч мысли", "взгляд разума"),
    )
    val EN_MYSTIC_CHANNEL = listOf(
        listOf("body's tide", "steady body", "body pace"),
        listOf("heart's tide", "calm heart", "mood tone"),
        listOf("mind's lens", "clear mind", "sharp wit"),
    )

    val RU_MYSTIC_TIER_TAIL = listOf(
        listOf("подъём", "светло", "опора", "открыто"),
        listOf("рост", "прилив", "ход вверх", "зов"),
        listOf("ровно", "баланс", "мера", "тихо"),
        listOf("пауза", "отдых", "тишина", "тень"),
    )
    val EN_MYSTIC_TIER_TAIL = listOf(
        listOf("rising high", "wide open", "clear lift", "strong"),
        listOf("building", "gathering", "soft climb", "waking"),
        listOf("steady", "balanced", "measured", "even"),
        listOf("pause", "quiet rest", "stillness", "soft ebb"),
    )

    // Everyday headlines: [channel 0..2][tier 0..3], 8 distinct items each (<= 15 chars, globally unique per lang)
    val RU_HEADLINES = listOf(
        listOf( // BODY
            listOf("Ресурс тела", "Бодрый ход", "Живой тонус", "Крепкий шаг", "Прилив сил", "Уверенный шаг", "Лёгкий размах", "Тепло в теле"),
            listOf("Подъём тонуса", "Силы растут", "Плавный разгон", "Набор сил", "Свежий шаг", "Бодрый ритм", "Свежий запас", "Мягкий старт"),
            listOf("Ровная сила", "Спокойный темп", "Рабочий запас", "Тихая опора", "Ровная мера", "Устойчивый шаг", "Размеренный ход", "Ровное дыхание"),
            listOf("Бережный темп", "Время отдыха", "Лёгкий режим", "Тихий привал", "Мягкий выдох", "Отдых тела", "Пора отдыха", "Беречь силы"),
        ),
        listOf( // EMOTION
            listOf("Чуткий фон", "Тёплый отклик", "Ясное чувство", "Гармония дня", "Живое тепло", "Открытый тон", "Ладный настрой", "Доброе эхо"),
            listOf("Мягкий подъём", "Ровный настрой", "Светлая волна", "Теплее внутри", "Живой интерес", "Тихая радость", "Ближе к людям", "Тонкий подъём"),
            listOf("Тихий баланс", "Ровное чувство", "Чуткий покой", "Светлый штиль", "Спокойный тон", "Доброе слово", "Ясная мягкость", "Гладь чувств"),
            listOf("Тихая глубина", "Мягкая пауза", "Покой для души", "Тихий настрой", "Отдых чувств", "Тихий час", "Меньше шума", "Глубокий штиль"),
        ),
        listOf( // MIND
            listOf("Ясный ум", "Точный расчёт", "Чистая логика", "Зоркий взгляд", "Светлая мысль", "Собранный ум", "Точный прицел", "Прямой курс"),
            listOf("Рост ясности", "Порядок мыслей", "Собранный темп", "Свежий фокус", "Нить рассудка", "Ясная мысль", "Плавный анализ", "Вектор дня"),
            listOf("Точный взгляд", "Порядок в деле", "Ровный фокус", "Спокойный ум", "Чёткий план", "Разбор деталей", "Тихая точность", "Верный ритм"),
            listOf("Время тишины", "Тихий обзор", "Пауза для ума", "Без перегруза", "Ясный выдох", "Лёгкие задачи", "Пересмотр дел", "Тихая логика"),
        ),
    )

    // Everyday cues interleaved across 4 human registers (obs -> evocative -> soft verb -> reflection, <= 31 chars each)
    val RU_BODIES = listOf(
        listOf( // BODY
            listOf("шаг сегодня даётся легко", "хороший день для смелых дел", "направьте силы в главное", "запас бодрости держится ровно",
                "тело само держит рабочий темп", "приятно двигаться без надрыва", "займитесь тем, что по душе", "усталость сегодня отступает"),
            listOf("силы прибывают мягко и ровно", "день не просит лишней спешки", "набирайте ход постепенно", "тонус тихо возвращается в тело",
                "движение даётся всё свободнее", "лучший ритм сейчас — неспешный", "дайте телу мягкую разминку", "бодрость копится без усилий"),
            listOf("ровный день, спешка ни к чему", "дела идут тише, но надёжнее", "держите спокойный ритм дня", "запас сил сейчас устойчив",
                "нагрузка ложится без рывков", "спокойный ход без лишних споров", "сберегите ресурс на важные дела", "мера сегодня важнее скорости"),
            listOf("спокойный день для отдыха", "тихий час лечит лучше всего", "выберите щадящую рутину", "пауза сегодня работает впрок",
                "силы бережно копят глубину", "никуда не нужно торопиться", "отложите тяжёлые нагрузки", "отдых сегодня укрепит завтра"),
        ),
        listOf( // EMOTION
            listOf("тон разговора открыт и тёпел", "в простых словах много уюта", "скажите то, что давно греет", "близкие легко ловят настрой",
                "доверие складывается само", "светлый день для живых встреч", "тёплое время для самых близких", "внутри спокойно и светло"),
            listOf("настрой понемногу светлеет", "тихая теплота ближе обычного", "подарите себе мягкий разговор", "сердце слышит тоньше обычного",
                "лишнее волнение уходит в тень", "тихий выбор сейчас точнее", "откройтесь доброму слову", "добрый фон набирает тепло"),
            listOf("спокойный фон без перегруза", "мягкость сегодня сильнее спора", "говорите прямо и без нажима", "равновесие держится легко",
                "настрой ровный, тон честный", "хороший час для тишины вдвоём", "заметьте уют в простых вещах", "на душе спокойно и ладно"),
            listOf("меньше шума — ровнее настрой", "время без лишних объяснений", "сделайте паузу перед спором", "тишина сегодня бережёт силы",
                "чувствам сейчас нужна тишина", "трудные темы легко подождут", "побудьте дольше в своём круге", "спокойствие вернётся само"),
        ),
        listOf( // MIND
            listOf("мысли ложатся ровно и чётко", "нужное решение уже на ладони", "разберите главную задачу дня", "взгляд на планы сегодня ясный",
                "фокус чистый, без лишнего шума", "сложное кажется проще обычного", "наметьте следующий ясный шаг", "логика ведёт точно и спокойно"),
            listOf("в мыслях появляется порядок", "идеи собираются сами собой", "набросайте лёгкий план дня", "собранность тихо возвращается",
                "голова работает мягко и ясно", "тихая пауза проясняет детали", "запишите короткую заметку", "ясность растёт шаг за шагом"),
            listOf("день хорош для точных деталей", "порядок в мелочах успокаивает", "сверьте открытые пункты дня", "внимание держится без спешки",
                "последовательный шаг надёжнее", "ровный разбор лучше рывков", "закройте пару давних мелочей", "ясная рутина приносит покой"),
            listOf("крупный выбор может подождать", "простота сегодня лучше расчёта", "разгрузите список на сегодня", "тишина освежает ход мыслей",
                "день подходит для лёгких дел", "мыслям сейчас не нужна спешка", "дайте голове короткую передышку", "выводы сами станут точнее"),
        ),
    )

    val RU_MYSTIC_HEADLINES = listOf(
        listOf("Тихий свет фазы", "Лунный прилив", "Отклик Луны", "Живой знак", "Тёплый луч", "Зов прилива", "Светлый знак", "Полный свет"),
        listOf("Рост волны", "Тонкий знак", "Свежий зов", "Нить фазы", "Молодой свет", "Знак роста", "Тихий прилив", "Пробуждение"),
        listOf("Тихий знак", "Ровный свет", "Свет и тень", "Мягкий тон", "Гладь воды", "Знак меры", "Ровный круг", "Тихий луч"),
        listOf("Лунная тишь", "Тень фазы", "Тихая вода", "Покой Луны", "Тихий берег", "Дальний свет", "Знак покоя", "Свет в тени"),
    )

    val EN_HEADLINES = listOf(
        listOf( // BODY
            listOf("Body Reserve", "Vital Stride", "Steady Tone", "Strong Pace", "Active Lift", "Crisp Energy", "Warm Stamina", "Easy Power"),
            listOf("Rising Energy", "Stamina Builds", "Smooth Start", "Steady Climb", "Fresh Reserve", "Light Momentum", "Gentle Surge", "Waking Tone"),
            listOf("Even Stamina", "Calm Energy", "Moderate Pace", "Workable Flow", "Steady Ground", "Balanced Load", "Measured Step", "Calm Breath"),
            listOf("Low-Gear Day", "Gentle Rest", "Restful Pace", "Body Pause", "Easy Recovery", "Soft Exhale", "Save Reserve", "Light Routine"),
        ),
        listOf( // EMOTION
            listOf("Attuned Mood", "Clear Feeling", "Warm Rapport", "Calm Harmony", "Open Heart", "Kind Tone", "True Warmth", "Bright Bond"),
            listOf("Gentle Lift", "Even Mood", "Clearer Tone", "Calm Wave", "Warmer Tide", "Soft Joy", "Kind Shift", "Lighter Air"),
            listOf("Composed Mood", "Quiet Balance", "Steady Heart", "Calm Ground", "Soft Stillness", "Honest Tone", "Gentle Grace", "Smooth Sea"),
            listOf("Quiet Depth", "Soft Pause", "Room to Feel", "Hushed Mood", "Restful Heart", "Calm Evening", "Less Noise", "Still Waters"),
        ),
        listOf( // MIND
            listOf("Clear Mind", "Measured Eye", "Sharp Focus", "Clean Logic", "Bright Plan", "Crisp View", "Direct Aim", "Lucid Hour"),
            listOf("Rising Clarity", "Ordered Mind", "Fresh Focus", "Calm Analysis", "Mind Wakes", "Clearer Lens", "Clean Sketch", "True Vector"),
            listOf("Steady View", "Tidy Focus", "Even Mind", "Composed Plan", "Detail Check", "Orderly Step", "Quiet Proof", "Calm Review"),
            listOf("Room to Think", "Mental Pause", "Soft Reset", "Light Tasks", "Quiet Study", "Easy Glance", "Clear Space", "Simple Aim"),
        ),
    )

    // Everyday EN cues interleaved across 4 human registers (obs -> evocative -> soft verb -> reflection, <= 32 chars each)
    val EN_BODIES = listOf(
        listOf( // BODY
            listOf("effort feels light all day", "a bright stride for real work", "channel strength into one aim", "steady stamina holds its ground",
                "body keeps an easy rhythm", "good evening for unhurried air", "pick movement that feels good", "fatigue sits far off today"),
            listOf("vitality gathers softly now", "mornings ask no extra rush", "ease into an active tempo", "quiet tone returns to the body",
                "movement feels freer by evening", "unhurried pace fits best today", "give the body a gentle stretch", "reserves refill without strain"),
            listOf("calm day, no need to hurry", "steady beats fast every time", "keep tempo even through dusk", "energy stays quietly reliable",
                "workload lands without jolts", "nothing left to prove tonight", "save a little spark for dusk", "measure beats raw speed today"),
            listOf("quiet day made for real rest", "soft evening heals the fastest", "favor gentle routine today", "a small pause pays back later",
                "strength deepens in stillness", "nowhere urgent asks for haste", "let heavy tasks wait tomorrow", "good sleep lifts the morning"),
        ),
        listOf( // EMOTION
            listOf("tone stays warm and open", "simple words carry real warmth", "share what has felt true", "loved ones read the warmth fast",
                "trust builds all on its own", "kind light for real company", "spend dusk with steady friends", "quiet ease stays close within"),
            listOf("mood brightens bit by bit", "gentle warmth feels closer now", "offer a calm, honest chat", "feelings read a shade clearer",
                "background noise fades softly", "where it pulls quieter fits", "leave room for a kind word", "warmer air settles in quietly"),
            listOf("calm backdrop, low friction", "softness outlasts any debate", "speak plainly without pressure", "balance holds on its own",
                "steady mood and honest tone", "good evening for quiet company", "notice warmth in small things", "peaceful ground sits close by"),
            listOf("less noise keeps mood steadier", "an evening for zero explaining", "pause before hard debates", "quiet space guards your calm",
                "feelings ask for softer hours", "heavy topics wait comfortably", "keep the evening circle small", "stillness settles back gently"),
        ),
        listOf( // MIND
            listOf("thoughts fall neatly in line", "the right answer sits close by", "tackle the one task that counts", "plans look clear from here",
                "clean focus, very little noise", "complex pieces read simpler", "sketch the next clear step", "logic feels calm and steady"),
            listOf("order quietly returns today", "ideas gather with zero force", "jot a light plan for today", "sharpness slips back gently",
                "mind runs clear and unhurried", "quiet mornings clear small fog", "note down one passing thought", "clarity grows step by step"),
            listOf("good hour for careful details", "small order brings real calm", "check open loops at leisure", "attention holds without rush",
                "steady sequence beats rushing", "calm review beats sudden leaps", "close two small lingering items", "tidy routine keeps work light"),
            listOf("big choices wait comfortably", "simplicity beats heavy math", "trim the shortlist for today", "silence refreshes every thought",
                "light tasks fit the hour best", "no need to chase an answer", "take a brief quiet breather", "conclusions sharpen on their own"),
        ),
    )

    val EN_MYSTIC_HEADLINES = listOf(
        listOf("Phase Glow", "Lunar Tide", "Moon's Echo", "Living Sign", "Bright Ray", "Tide Calls", "Open Omen", "Clear Glow"),
        listOf("Wave Rises", "Subtle Sign", "Fresh Call", "Phase Thread", "New Light", "Rising Mark", "Soft Surge", "Quiet Spark"),
        listOf("Quiet Sign", "Even Light", "Half Shadow", "Dusk Tone", "Still Glass", "Sign of Ease", "Even Circle", "Pale Beam"),
        listOf("Lunar Hush", "Shadow Arc", "Still Water", "Moon Rest", "Quiet Shore", "Distant Ray", "Dream Sign", "Soft Shade"),
    )
}
