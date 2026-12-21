package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.DailyVerdictTone
import app.lunarium.domain.astronomy.LensVerdictComputation
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens

data class VerdictThreePartCopy(
    val waveTitle: String,
    val waveBody: String,
    val blindSpotTitle: String,
    val blindSpotBody: String,
    val doTitle: String,
    val doBody: String,
    val dontTitle: String,
    val dontBody: String,
)

object MyMoonK10cVerdictCopy {
    fun buildVerdictThreePart(
        lang: AppLanguage,
        gender: ProfileGender,
        comp: LensVerdictComputation,
        pureAstronomy: Boolean,
    ): VerdictThreePartCopy = when (lang) {
        AppLanguage.RU -> buildRuVerdict(gender, comp, pureAstronomy)
        AppLanguage.EN -> buildEnVerdict(comp, pureAstronomy)
    }

    fun dialogueChipsFor(lang: AppLanguage, lens: VerdictFocusLens): List<String> = when (lang) {
        AppLanguage.RU -> when (lens) {
            VerdictFocusLens.GENERAL -> listOf("Главный акцент", "Общая картина", "Точка опоры", "Где осторожнее")
            VerdictFocusLens.WORK -> listOf("Главный приоритет", "Общая картина", "Шансы на успех", "Риск не сделать")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Тёплый разговор", "Личные границы", "Точка сближения", "Чего избежать")
            VerdictFocusLens.ENERGY -> listOf("Восстановить силы", "Пик активности", "Где взять ресурс", "Что утомляет")
        }
        AppLanguage.EN -> when (lens) {
            VerdictFocusLens.GENERAL -> listOf("Main priority", "Big picture", "Window of luck", "Where to pause")
            VerdictFocusLens.WORK -> listOf("Key priority", "Big picture", "Odds of success", "Risk of delay")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Warm talk", "Clear boundaries", "Shared ground", "What to avoid")
            VerdictFocusLens.ENERGY -> listOf("Restore stamina", "Peak window", "Energy boost", "What drains it")
        }
    }

    fun dailyIntrigueLine(lang: AppLanguage, gender: ProfileGender, index: Int): String {
        val idx = ((index % 6) + 6) % 6
        if (lang == AppLanguage.EN) {
            return listOf(
                "One quiet conversation today carries more weight than a noisy schedule.",
                "Your lunar rhythm favors finishing one lingering thread before starting three new ones.",
                "Notice what feels effortless this morning — that is where today's tide runs strongest.",
                "A small shift in pacing unlocks clarity you could not force yesterday.",
                "Protect an unhurried hour today; the best idea arrives when you stop rushing.",
                "Today's phase rewards honest simplicity over elaborate plans.",
            )[idx]
        }
        return when (idx) {
            0 -> "Сегодня ваш фокус особенно точен в одном главном шаге — лишний шум не собьёт с пути."
            1 -> "Лунный ритм мягко подсказывает, где легко завершить старый узел без лишнего усилия."
            2 -> "То, что утром даётся легко и без нажима, сегодня приведёт к лучшему результату."
            3 -> "Одно спокойное решение днём сбережёт силы на всю оставшуюся неделю."
            4 -> "Прислушайтесь к первой тихой идее — в ней больше опоры, чем в спешке."
            else -> "Сегодняшняя фаза любит честную простоту: меньше суеты, больше ясного присутствия."
        }
    }

    fun tarotMysticDetail(lang: AppLanguage, gender: ProfileGender, arcanaIndex: Int): String {
        val idx = ((arcanaIndex % 22) + 22) % 22
        return if (lang == AppLanguage.EN) EN_ARCANA_MYSTIC[idx] else RU_ARCANA_MYSTIC[idx]
    }

    fun journalReflectionPrompt(
        lang: AppLanguage,
        gender: ProfileGender,
        phaseIndex: Int,
        lens: VerdictFocusLens,
    ): String {
        val phase = ((phaseIndex % 8) + 8) % 8
        if (lang == AppLanguage.EN) {
            val lensCue = when (lens) {
                VerdictFocusLens.GENERAL -> "What single moment shaped the tone of your day?"
                VerdictFocusLens.WORK -> "Where did your focus feel sharpest, and what deserves less effort?"
                VerdictFocusLens.RELATIONSHIPS -> "Who brought warmth today, and where did you need quieter space?"
                VerdictFocusLens.ENERGY -> "What restored your stamina today, and what quietly drained it?"
            }
            val phaseCue = if (phase == 0 || phase == 7) "As the cycle resets, what intention feels honest?"
            else if (phase == 4) "Under full illumination, what became unmistakably clear?"
            else "What small shift do you notice under tonight's Moon?"
            return "$lensCue $phaseCue"
        }
        return when (lens) {
            VerdictFocusLens.GENERAL -> "Что сегодня отозвалось сильнее всего — и какую мысль хочется оставить на память?"
            VerdictFocusLens.WORK -> "В какой задаче удалось удержать фокус лучше всего, а что можно спокойно отложить?"
            VerdictFocusLens.RELATIONSHIPS -> "Рядом с кем сегодня стало теплее, и где удалось бережно сохранить свои границы?"
            VerdictFocusLens.ENERGY -> if (phase == 4) {
                "При ярком свете Луны что наполнило вас силой, а что забрало лишнее?"
            } else {
                "От чего тело сегодня оживало, а где усталость накопилась быстрее обычного?"
            }
        }
    }

    fun patternEnergySummary(lang: AppLanguage, gender: ProfileGender, phaseName: String, sharePercent: Int): String =
        if (lang == AppLanguage.EN) {
            "Highest energy & inspiration clustered under $phaseName ($sharePercent% of peak entries)."
        } else {
            "Чаще всего подъём и вдохновение приходили в фазу «$phaseName» ($sharePercent%)."
        }

    fun patternCalmSummary(lang: AppLanguage, gender: ProfileGender, phaseName: String, sharePercent: Int): String =
        if (lang == AppLanguage.EN) {
            "Calmest & most reflective days aligned with $phaseName ($sharePercent% of calm entries)."
        } else {
            "Самое ровное и спокойное состояние приходило в фазу «$phaseName» ($sharePercent%)."
        }

    fun dailyPushBody(
        lang: AppLanguage,
        gender: ProfileGender,
        comp: LensVerdictComputation,
        pureAstronomy: Boolean,
    ): String {
        val part = buildVerdictThreePart(lang, gender, comp, pureAstronomy)
        return "${comp.scorePercent}% · ${part.waveBody}"
    }

    private fun buildRuVerdict(gender: ProfileGender, comp: LensVerdictComputation, pureAstronomy: Boolean): VerdictThreePartCopy {
        val toneHint = when (comp.tone) {
            DailyVerdictTone.RADIANT_FLOW -> "Вы в ясном потоке"
            DailyVerdictTone.FOCUSED_MOMENTUM -> "Тонус собранный"
            DailyVerdictTone.BALANCED_HARMONY -> "Темп ровный и устойчивый"
            DailyVerdictTone.GENTLE_REFLECTION -> "Берегите ресурс"
        }
        if (pureAstronomy) {
            val w = when (comp.lens) {
                VerdictFocusLens.GENERAL -> listOf("Умеренный фазовый резонанс и индекс циклов 23/28/33 дн.", "Согласованная динамика освещённости и суточных кривых.", "Стабильный профиль трёх циклов относительно фазы рождения.", "Щадящий режим: циклы проходят через переходную отметку.")
                VerdictFocusLens.WORK -> listOf("Интеллектуальный 33-дневный цикл задаёт рабочий ориентир.", "Фазовое окно подходит для планомерной аналитики.", "Устойчивая концентрация без резких перепадов кривой.", "Сложные расчёты лучше разбивать на короткие блоки.")
                VerdictFocusLens.RELATIONSHIPS -> listOf("28-дневный эмоциональный цикл определяет чувствительность дня.", "Ровная амплитуда отклика и умеренный фазовый угол.", "Спокойное взаимодействие при минимальной нагрузке на ритм.", "Переходные точки цикла требуют запаса времени в диалоге.")
                VerdictFocusLens.ENERGY -> listOf("23-дневный физический цикл и текущие лунные сутки задают тонус.", "Выраженный запас выносливости при равномерной нагрузке.", "Умеренный энергетический профиль с плавным спадом к вечеру.", "Низкая фаза 23-дневной волны — оптимальна мягкая разминка.")
            }[comp.waveIndex % 4]
            val blind = listOf("Недооценка усталости на переходном участке кривой.", "Плотный график без коротких пауз на восстановление.", "Резкая смена темпа при несогласованных биоритмах.", "Перегрузка второстепенными задачами в часы спада.")[comp.blindSpotIndex % 4]
            val doStr = listOf("Один понятный приоритет и сверку с самочувствием.", "Ключевую нагрузку в первой половине дня.", "Короткие 15-минутные буферы между блоками дел.", "Ровный режим сна и водного баланса.")[comp.doIndex % 4]
            val dontStr = listOf("Форсирование темпа сверх фактического запаса сил.", "Поспешные решения в момент спада цикла.", "Дробление внимания на десяток мелких переключений.", "Откладывание отдыха до глубокой ночи.")[comp.dontIndex % 4]
            return VerdictThreePartCopy("Настрой дня", "$toneHint: $w", "Слепая зона дня", blind, "✓ Лучше поддержать", doStr, "✕ Стоит отложить", dontStr)
        }
        val wave = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("$toneHint: день мягко собирает разрозненные планы в одну линию.", "$toneHint: сейчас легко увидеть главное и отпустить лишнюю суету.", "$toneHint: интуиция и трезвый расчёт идут в одном шаге.", "$toneHint: спокойный темп принесёт больше, чем рывок на износ.")
            VerdictFocusLens.WORK -> listOf("$toneHint: ясная голова поможет закрыть сложную задачу с первого подхода.", "$toneHint: время навести порядок в приоритетах и договориться по сути.", "$toneHint: вы легко сдвинете дело, которое долго ждало структуры.", "$toneHint: точечные шаги в делах сегодня эффективнее длинных марафонов.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("$toneHint: искренний тон сблизит быстрее любых сложных объяснений.", "$toneHint: близкие особенно чутко слышат спокойное тепло без давления.", "$toneHint: хороший день, чтобы поблагодарить или мягко прояснить важное.", "$toneHint: тихая поддержка и внимание к паузам укрепят доверие.")
            VerdictFocusLens.ENERGY -> listOf("$toneHint: тело охотно откликнется на живое движение и свежий воздух.", "$toneHint: распределяйте силы волнами — с коротким выдохом после пика.", "$toneHint: утренний запас тепла лучше направить в самое важное дело.", "$toneHint: мягкая забота о теле сегодня вернёт ясность быстрее кофе.")
        }[comp.waveIndex % 4]
        val blind = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Попытка успеть всё сразу крадёт вкус момента.", "Завышенные ожидания от чужой скорости.", "Привычка сомневаться в уже принятом решении.", "Лишний информационный шум к вечеру.")
            VerdictFocusLens.WORK -> listOf("Перфекционизм в деталях, которые не влияют на итог.", "Согласие на чужие срочные просьбы в ущерб своим.", "Потеря фокуса из-за частых уведомлений.", "Спор ради спора вместо поиска рабочего выхода.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Додумывание интонаций вместо прямого вопроса.", "Старая обида, проснувшаяся на пустом месте.", "Желание всё сгладить ценой своих границ.", "Слова на эмоциях, когда лучше выдержать паузу.")
            VerdictFocusLens.ENERGY -> listOf("Игнорирование первых сигналов усталости.", "Поздний экран или тяжёлая нагрузка на ночь.", "Попытка разогнаться стимуляторами вместо паузы.", "Накопленное напряжение в плечах и дыхании.")
        }[comp.blindSpotIndex % 4]
        val doLine = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Спокойный фокус на одной главной опоре дня.", "Небольшую паузу — 20 минут тишины без экрана.", "Внимание к маленьким совпадениям и добрым знакам.", "Спокойный вечерний ритуал дыхания перед сном.")
            VerdictFocusLens.WORK -> listOf("Ключевую задачу, которая откроет дорогу остальным.", "Короткую письменную фиксацию главных договорённостей.", "Пятиминутные перерывы каждые полтора часа работы.", "Закрытие одного давнего рабочего вопроса до вечера.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Тёплое слово близким без особого повода.", "Спокойное умение выслушать до конца перед советом.", "Бережное и заранее озвученное обозначение планов.", "Время для живого разговора без лишней спешки.")
            VerdictFocusLens.ENERGY -> listOf("Короткую прогулку при естественном дневном свете.", "Тёплую воду и пару глубоких, плавных выдохов.", "Чередование нагрузки с осознанным расслаблением.", "Чуть более ранний и спокойный отход ко сну.")
        }[comp.doIndex % 4]
        val dontLine = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Попытку вести сразу три дела одновременно.", "Обесценивание своего спокойного и ровного прогресса.", "Привычку брать на себя чужую суету и тревогу.", "Затягивание дня бесконечным списком мелких правок.")
            VerdictFocusLens.WORK -> listOf("Частое переключение между задачами каждые десять минут.", "Жёсткие обещания по срокам в часы накопленной усталости.", "Отправку важных цифр без второй проверки.", "Долгие споры в переписке вместо короткого созвона.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Ожидание, что близкие догадаются обо всём без слов.", "Возвращение разговора к давно закрытым упрёкам.", "Резкие ответы в моменты накопившейся усталости.", "Закрытость в молчании вместо бережной честной фразы.")
            VerdictFocusLens.ENERGY -> listOf("Пропуск обеда ради лишнего часа рабочих дел.", "Проверку себя на прочность поздней интенсивной нагрузкой.", "Долгое сидение в одной позе без мягкой разминки.", "Откладывание отдыха до состояния полного истощения.")
        }[comp.dontIndex % 4]
        return VerdictThreePartCopy("Настрой дня", wave, "Слепая зона дня", blind, "✓ Лучше поддержать", doLine, "✕ Стоит отложить", dontLine)
    }

    private fun buildEnVerdict(comp: LensVerdictComputation, pureAstronomy: Boolean): VerdictThreePartCopy {
        val toneLead = when (comp.tone) {
            DailyVerdictTone.RADIANT_FLOW -> "Clear flow"
            DailyVerdictTone.FOCUSED_MOMENTUM -> "Focused momentum"
            DailyVerdictTone.BALANCED_HARMONY -> "Balanced pace"
            DailyVerdictTone.GENTLE_REFLECTION -> "Gentle pacing"
        }
        if (pureAstronomy) {
            val wave = when (comp.lens) {
                VerdictFocusLens.GENERAL -> "Phase alignment and 23/28/33-day composite suggest a steady rhythm."
                VerdictFocusLens.WORK -> "Intellectual 33-day curve anchors structured, analytical tasks."
                VerdictFocusLens.RELATIONSHIPS -> "Emotional 28-day cycle shapes interpersonal sensitivity today."
                VerdictFocusLens.ENERGY -> "Physical 23-day cycle and lunar day govern baseline stamina."
            }
            val blind = listOf("Overbooking during cycle transitions.", "Skipping short recovery pauses.", "Forcing pace against a low cycle.", "Fragmenting attention late in the day.")[comp.blindSpotIndex % 4]
            val doStr = listOf("Anchoring on one clear priority.", "Scheduling heavy focus earlier.", "Keeping 15-minute buffers.", "Protecting regular sleep timing.")[comp.doIndex % 4]
            val dontStr = listOf("Forcing peak output on low stamina.", "Making rushed decisions in troughs.", "Multitasking minor chores.", "Late-night screen fatigue.")[comp.dontIndex % 4]
            return VerdictThreePartCopy("Tone of the Day", "$toneLead: $wave", "Blind Spot", blind, "✓ Worth supporting", doStr, "✕ Better to postpone", dontStr)
        }
        val wave = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("$toneLead: scattered threads settle naturally into one clear direction.", "$toneLead: clarity comes from doing less with fuller presence.", "$toneLead: intuition and practical judgement move in step.", "$toneLead: calm consistency outperforms forced speed.")
            VerdictFocusLens.WORK -> listOf("$toneLead: sharp focus lets you finish a demanding piece cleanly.", "$toneLead: ideal timing to simplify priorities and align expectations.", "$toneLead: steady structure turns lingering plans into movement.", "$toneLead: concise milestones beat marathon sessions today.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("$toneLead: warmth and directness build trust without extra effort.", "$toneLead: people close to you respond best to unhurried listening.", "$toneLead: a thoughtful check-in clears subtle tension early.", "$toneLead: gentle boundaries keep closeness light and honest.")
            VerdictFocusLens.ENERGY -> listOf("$toneLead: your body welcomes fresh air and rhythmic movement.", "$toneLead: pace output in waves with short breaths between sprints.", "$toneLead: channel morning warmth into one meaningful block.", "$toneLead: restorative stillness refills focus faster than caffeine.")
        }[comp.waveIndex % 4]
        val blind = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Trying to solve everything before noon.", "Comparing your pace to someone else's rush.", "Second-guessing a sound choice.", "Evening noise crowding out quiet clarity.")
            VerdictFocusLens.WORK -> listOf("Polishing trivial details instead of shipping.", "Absorbing other people's urgency.", "Constant context switching.", "Debating instead of testing a small step.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Guessing tone instead of asking plainly.", "Replaying old friction.", "Over-accommodating at your own expense.", "Speaking sharply before catching a breath.")
            VerdictFocusLens.ENERGY -> listOf("Ignoring early signs of fatigue.", "Heavy stimulation close to bedtime.", "Pushing past a natural dip.", "Holding tension in shoulders and jaw.")
        }[comp.blindSpotIndex % 4]
        val doLine = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Focusing on one anchor task until it feels complete.", "Taking 20 quiet minutes offline to reset.", "Noticing small openings and helpful timing.", "Closing the evening with a calm breathing pause.")
            VerdictFocusLens.WORK -> listOf("Starting with the bottleneck task that unlocks the rest.", "Putting key agreements briefly in writing.", "Taking a short pause every 90 minutes.", "Clearing one lingering loose end before evening.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Sharing a warm word of appreciation unprompted.", "Listening fully before offering advice.", "Sharing your plans clearly ahead of time.", "Saving space for unhurried, genuine presence.")
            VerdictFocusLens.ENERGY -> listOf("Stepping outside for brief natural daylight.", "Drinking water and lengthening your exhale.", "Alternating steady effort with real rest.", "Winding down slightly earlier tonight.")
        }[comp.doIndex % 4]
        val dontLine = when (comp.lens) {
            VerdictFocusLens.GENERAL -> listOf("Splitting attention across three fronts at once.", "Dismissing your own quiet, steady progress.", "Carrying someone else's rush or anxiety.", "Stretching the day past midnight with minor edits.")
            VerdictFocusLens.WORK -> listOf("Jumping between tasks every ten minutes.", "Committing to tight deadlines while already tired.", "Sending important numbers without a second check.", "Debating over text when a quick call helps.")
            VerdictFocusLens.RELATIONSHIPS -> listOf("Expecting loved ones to guess without words.", "Reopening settled grievances from the past.", "Replying in haste when energy is already low.", "Hiding behind silence instead of a gentle honest word.")
            VerdictFocusLens.ENERGY -> listOf("Skipping meals just to squeeze in extra work.", "Testing physical limits with late-night intensity.", "Staying seated for hours without shifting posture.", "Waiting for total exhaustion before resting.")
        }[comp.dontIndex % 4]
        return VerdictThreePartCopy("Tone of the Day", wave, "Blind Spot", blind, "✓ Worth supporting", doLine, "✕ Better to postpone", dontLine)
    }

    private fun g(gender: ProfileGender, male: String, female: String, neutral: String): String = when (gender) {
        ProfileGender.MALE -> male
        ProfileGender.FEMALE -> female
        ProfileGender.UNSPECIFIED -> neutral
    }

    private val RU_ARCANA_MYSTIC = listOf(
        "Белая роза у обрыва: не всё неведомое — ошибка.",
        "Над головой знак бесконечности; руки решают больше слов.",
        "За завесой с гранатами меж чёрной и белой колоннами дозревает тайное знание.",
        "Колосья пшеницы у живого ручья: щедрый урожай зреет там, где не торопят почву.",
        "Каменный трон на фоне суровых скал: спокойная власть слова сильнее суеты.",
        "Скрещённые ключи: важно отличить живой смысл от сухой привычки.",
        "За двоими — два дерева; нельзя взять плод и остаться в стороне.",
        "Чёрный и белый сфинксы ждут твёрдой воли без лишнего нажима.",
        "Белая одежда у пасти льва: достоинство сильнее вспышки гнева.",
        "Звезда в поднятом фонаре высвечивает лишь ближайший шаг — его сейчас и достаточно.",
        "На ободе сменяются лица; ось остаётся неподвижной.",
        "Обоюдоострый меч и медные весы не терпят самооправданий.",
        "Живое древо и спокойный нимб: добровольная уступка даёт прозрение, недоступное силе.",
        "Белая роза на чёрном знамени: отпадает всё отжившее, оставляя лишь неподдельное.",
        "Ровная струя меж двух золотых чаш: верное равновесие рождается без спешки.",
        "Свободные петли цепей у чёрного постамента: плен держится лишь на согласии оставаться.",
        "Удар молнии срывает золотую корону: рушится только то, что стояло на гордыне.",
        "Два кувшина у тихой воды под восемью звёздами: живой источник восполняется в тишине.",
        "Тропа меж двух башен мимо волка и пса: ночное чутьё ведёт там, где слеп рассудок.",
        "Подсолнухи за каменной стеной: в ясный полдень тени коротки и прятать нечего.",
        "Труба над раскрытыми водами зовёт оставить былую вину и выйти к новой жизни.",
        "Танец в сомкнутом лавровом венке: большой круг пройден до конца — можно выдохнуть.",
    )

    private val EN_ARCANA_MYSTIC = listOf(
        "White rose at the cliff: not every unknown step is a mistake.",
        "Infinity above the brow; skilled hands outvote clever talk.",
        "Behind the pomegranate veil waits an unspoken reason.",
        "Wheat and stream: living things answer warmth, not shouting.",
        "Stone throne in bare hills holds shape when talk turns chaotic.",
        "Crossed keys ask you to separate living sense from dry habit.",
        "Two trees stand behind them: no one picks a fruit while staying neutral.",
        "Black and white sphinxes wait for steady will, not brute push.",
        "White robe at the lion's jaw: poise outlasts a burst of anger.",
        "The six-pointed lantern lights one step ahead—walk by that much.",
        "Figures rise and fall on the rim while the axle stays still.",
        "Double-edged sword and brass scales leave no room for excuses.",
        "Living tree and golden halo: halting opens another angle.",
        "White rose on a black banner: first after an end comes bare ground.",
        "One slant stream between cups: rushing only clouds the blend.",
        "The chains hang loose—dread of lifting them keeps them on.",
        "Lightning knocks off the crown: it hurts, yet ends the pretending.",
        "Two jugs by the pool: hope never argues with night, it stays lit.",
        "Wolf, hound, and crayfish: not every shape in the dark is real.",
        "Sunflowers above the wall: under noon light shadows shrink short.",
        "The golden horn calls not to punish the past, but to wake.",
        "The laurel wreath has closed—seal the last edge and exhale.",
    )
}
