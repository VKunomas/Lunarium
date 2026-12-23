package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister

/** Selected daily theme line plus taxonomy tags for exposure logging and learning attribution. */
data class ThemeSelection(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

/**
 * Selects a phase-exact daily theme (`phaseIndex` 0..7) through the shared copy core.
 * Phase 0 (New Moon, 0% illumination) strictly reflects dark sky / reset and never peak light.
 */
fun selectTheme(
    phaseIndex: Int,
    context: DailyPersonalContext,
    lang: AppLanguage,
    recentIds: Set<String> = emptySet(),
    avoidForms: Set<CopySpeechForm> = emptySet(),
    learning: CopyLearningProfile? = null,
    recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
    recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
    total14d: Int = 0,
): ThemeSelection {
    val normPhase = ((phaseIndex % 8) + 8) % 8
    val candidates = MyMoonThemesPools.linesFor(lang, normPhase)
    val seed = CopySeed.surfaceSeed(
        context.personSeed,
        CopySurface.THEMES,
        context.localEpochDay,
        normPhase.toLong(),
    )
    val pick = candidates[
        CopySelector.selectWeighted(
            candidates = candidates,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = seed,
            position = context.localEpochDay.toLong().coerceAtLeast(0L),
            recentIds = recentIds,
            avoidForms = avoidForms,
            axisOf = { it.axis },
            toneOf = { it.tone },
            learning = learning,
            recentForms14d = recentForms14d,
            recentAxes14d = recentAxes14d,
            total14d = total14d,
            isCrisisContext = context.dailyArcanaIsCrisis,
        ),
    ]
    return ThemeSelection(pick.id, pick.text, pick.form, pick.axis, pick.tone)
}

/**
 * Phase-exact daily theme pools: 8 astronomical phases x 12 tagged lines per language (96 RU + 96 EN).
 * Every phase covers all 6 [CopySpeechForm] and all 6 [LifeAxis]; IDs match between RU and EN.
 */
internal object MyMoonThemesPools {
    const val PHASE_COUNT = 8
    const val PER_PHASE = 12

    fun linesFor(lang: AppLanguage, phaseIndex: Int): List<TaggedCopyLine> {
        val norm = ((phaseIndex % PHASE_COUNT) + PHASE_COUNT) % PHASE_COUNT
        val all = if (lang == AppLanguage.RU) RU else EN
        return all.subList(norm * PER_PHASE, (norm + 1) * PER_PHASE)
    }

    fun allLines(lang: AppLanguage): List<TaggedCopyLine> = if (lang == AppLanguage.RU) RU else EN

    private fun build(texts: List<String>): List<TaggedCopyLine> {
        require(texts.size == PHASE_COUNT * PER_PHASE) { "Expected 96 theme lines, got ${texts.size}" }
        return texts.mapIndexed { i, text ->
            val phase = i / PER_PHASE
            val slot = i % PER_PHASE
            TaggedCopyLine(
                id = "th_p${phase}_" + slot.toString().padStart(2, '0'),
                text = text,
                form = CopySpeechForm.entries[slot % CopySpeechForm.entries.size],
                axis = LifeAxis.entries[slot / 2],
                tone = ToneRegister.entries[(phase + slot) % ToneRegister.entries.size],
                cluster = phase,
            )
        }
    }

    private val RU = build(
        listOf(
            "Новолуние прячет диск в темноте: шум лишних планов сегодня отступает.",
            "Какой один замысел стоит вынашивать в тишине до первого лунного серпа?",
            "Запишите короткий ориентир на новый цикл и отложите лишние обещания.",
            "Не требуйте от себя готовых ответов в тёмную фазу без света на диске.",
            "Тёмное небо над горизонтом напоминает чистый лист без единого наброска.",
            "Не итог, а закладка: сегодня ценится тихое начало вместо громкого старта.",
            "В отсутствие лунного света внимание охотнее замечает простые сигналы тела.",
            "Какая пауза перед новым циклом поможет телу набрать спокойный запас?",
            "Сбавьте вечерний темп на полчаса и лягте ближе к естественной темноте.",
            "Не заполняйте новолуние гонкой задач и поздними спорами.",
            "Выключенная лампа в пустой комнате: тишина здесь не пустота, а отдых.",
            "Новый круг начинается не со скачка, а с честной точки отсчёта.",
            "Тонкий растущий серп появляется невысоко после заката — ровно как первый пробный шаг.",
            "Какая маленькая проба сегодня покажет, стоит ли идти дальше?",
            "Сделайте черновой набросок одного дела, пока свет на диске только прибывает.",
            "Не раздувайте свежую идею до большого плана раньше времени.",
            "Узкая серебряная дуга на вечернем небе держит направление без яркого блеска.",
            "Сначала скромный контур, потом масштаб: серп не спешит стать диском.",
            "Растущая кромка света хорошо сочетается с бережным набором рабочего ритма.",
            "Кому сегодня приятно передать короткое слово поддержки без повода?",
            "Проверьте, хватает ли в расписании места для воды, света и короткой прогулки.",
            "Не обещайте больше, чем помещается в реальный запас сил этой недели.",
            "Первая тропинка по росе видна лишь на несколько шагов вперёд.",
            "Ранняя фаза любит живую пробу вместо долгого ожидания идеального момента.",
            "Первая четверть делит диск ровно пополам: время сверять намерение с делом.",
            "Какой выбор уже созрел настолько, чтобы перейти от сомнений к шагу?",
            "Закрепите одно рабочее решение сегодня и назовите его ближайший срок.",
            "Не кружите вокруг варианта, который давно показал свою слабую сторону.",
            "Половина освещённой сферы стоит высоко к закату: свет и тень спорят на равных.",
            "Меньше колебаний, больше ясной меры: четверть просит прямой опоры.",
            "Половина пути к пику видна чётко — лишние обязательства сразу бросаются в глаза.",
            "Где в ваших границах пора провести ровную и спокойную черту?",
            "Сократите список дел на сегодня до трёх пунктов, которые точно закроете.",
            "Не подменяйте решительность спешкой и ненужной резкостью в разговоре.",
            "Мост через узкий ручей выдерживает ровный шаг, а не бег вразвалку.",
            "Точная половина диска: упорство сейчас полезнее громких обещаний.",
            "Прибывающая Луна открывает больше половины диска — детали становятся заметнее.",
            "Что стоит доработать сегодня, чтобы не спотыкаться на мелочах позже?",
            "Отшлифуйте одну важную заготовку вместо запуска трёх новых веток.",
            "Не перегружайте вечер правками, если основная форма уже сложилась.",
            "Свет на диске почти сошёлся к краю: шероховатости легко разглядеть заранее.",
            "Доработка вместо суеты: фаза вознаграждает терпеливое выравнивание.",
            "Энергии прибывает ровно настолько, чтобы удержать длинный, но ровный фокус.",
            "Какая старая привычка мешает спокойно принять помощь от близких?",
            "Запишите главную мысль дня в две строки, чтобы не потерять её к утру.",
            "Не доказывайте правоту силой, когда спокойный факт уже лежит на столе.",
            "Почти полная чаша: доливайте ровно столько, чтобы не расплескать край.",
            "Растущий свет помогает довести форму до ясности без лишнего рывка.",
            "Полнолуние открывает диск целиком: сегодня хорошо видно, что реально работает.",
            "Что в ваших текущих делах вышло на свет и больше не требует догадок?",
            "Назовите один результат месяца, которым вы довольны без оговорок.",
            "Не прячьте усталость за повышенной активностью под ярким полным диском.",
            "Широкий свет напротив Солнца снимает тени и показывает контуры такими, как они есть.",
            "Не время для тихой маскировки: в полнолуние лучше прямота, чем полутона.",
            "Высокая освещённость обостряет отклик, поэтому ценится короткая пауза перед словом.",
            "С кем сегодня важнее выслушать до конца, чем давать быстрый совет?",
            "Проведите вечер без лишнего экрана и дайте глазам спокойный полумрак.",
            "Не принимайте резких решений на самой вершине эмоциональной волны.",
            "Фонарь над ровной площадью: видно далеко, но греть всё сразу не нужно.",
            "Ясный обзор полезен, когда рядом есть бережный ритм отдыха.",
            "После полнолуния свет начинает отступать — наступает время спокойного разбора.",
            "Какой вывод из прошлых дней стоит оставить себе на следующий месяц?",
            "Поделитесь одной работающей находкой с тем, кому она сейчас пригодится.",
            "Не гоните новые проекты в день, когда фаза зовёт собрать урожай.",
            "Свет ещё широк, но край уже мягко темнеет: порыв уступает месту ясности.",
            "Меньше разгона, больше точной сортировки — убывание бережёт ваши силы.",
            "При постепенном спаде света легче отличать важное от случайного шума.",
            "Кому вы давно хотели сказать простое спасибо за тихую опору?",
            "Освободите полку, папку или черновик от всего, что уже отслужило срок.",
            "Не держитесь за лишние обещания лишь потому, что когда-то их дали.",
            "Длинные вечерние тени укладывают день по полочкам без лишней спешки.",
            "Убывающий свет щедрее на мудрый разбор, чем на новый разбег.",
            "Последняя четверть снова делит диск пополам — уже на пути к тишине.",
            "От какого незавершённого спора станет легче, если закрыть его сегодня?",
            "Выберите один хвост недели и доведите его до аккуратной точки.",
            "Не начинайте ремонт системы, пока не вынесено всё отжившее.",
            "Половина диска в предутреннем небе напоминает открытое окно перед рассветом.",
            "Не прибавление, а расчистка: четверть освобождает место для следующего круга.",
            "Убывающая половина света помогает отсечь лишнее без сожаления.",
            "Где сегодня хватит короткого «нет» вместо длинных оправданий?",
            "Уберите уведомления на час и разберите одну накопившуюся задачу.",
            "Не возвращайтесь к старым упрёкам, когда им уже вышло время.",
            "Половина страницы исписана, половина чиста — самое место для краткого итога.",
            "Сила последней четверти в умении вовремя закрыть дверь без хлопка.",
            "Убывающий серп еле виден перед рассветом: время бережного восстановления.",
            "Что стоит отпустить до конца цикла, чтобы не нести этот груз дальше?",
            "Закройте мелкие дела и подарите себе спокойный ранний вечер.",
            "Не выжимайте из тела пиковую скорость на самом краю тёмной фазы.",
            "Тонкая серебряная нить над востоком гаснет перед самим восходом.",
            "Не рывок перед финишем, а мягкий выдох перед новой страницей.",
            "Угасающий свет возвращает внимание внутрь — к сну, тишине и простому порядку.",
            "Какой тихий ритуал помогает вам завершать месяц без усталости?",
            "Выпейте тёплой воды, проветрите комнату и отложите тяжёлые разговоры на потом.",
            "Не оценивайте свои силы по дню, созданному для отдыха и тишины.",
            "Тёплый плед и выключенный звонок: в стареющем серпе ценится покой.",
            "Конец лунного круга нужен не для подвига, а для чистой земли под новый шаг.",
        ),
    )

    private val EN = build(
        listOf(
            "New Moon hides the disk in darkness: noisy plans step back today.",
            "Which single intention is worth holding quietly until the first sliver appears?",
            "Write one plain note for the new cycle and leave extra promises aside.",
            "Do not demand finished answers on a dark-sky night with zero disk light.",
            "A moonless horizon looks like a clean sheet before the first pencil line.",
            "Not a verdict, a seedbed: quiet beginnings beat loud launches today.",
            "With moonlight absent, attention catches ordinary body cues more easily.",
            "What pause before the next cycle would give your body steady headroom?",
            "Ease your evening pace half an hour earlier and match the dark sky.",
            "Do not pack New Moon with rushed errands or late-night arguments.",
            "A lamp switched off in a quiet room: darkness here means rest, not lack.",
            "The new round starts with an honest baseline, not a dramatic leap.",
            "A thin waxing crescent shows low after sunset, just like a first small trial.",
            "Which tiny test today will show whether an idea deserves more time?",
            "Draft the roughest version of one task while disk light is still slender.",
            "Do not inflate a fresh spark into a giant roadmap before testing it.",
            "A narrow silver arc above dusk holds a clear line without harsh glare.",
            "First the outline, then the scale: a crescent never jumps straight to full.",
            "The growing edge of light pairs well with an unhurried rebuild of momentum.",
            "Who would welcome a brief, unprompted line of warmth today?",
            "Check whether your schedule leaves space for water, daylight, and a walk.",
            "Do not promise more output than this week can honestly hold.",
            "A first path through morning dew only shows a few steps ahead.",
            "Early light rewards a live attempt over waiting for spotless conditions.",
            "First Quarter splits the disk in half: time to test intent against action.",
            "Which choice is ripe enough to move from circling to one plain step?",
            "Commit to one work decision today and give it a realistic deadline.",
            "Do not keep orbiting an option that already showed its weak joint.",
            "Half a lit sphere stands high at dusk: light and shadow carry equal weight.",
            "Less hesitation, clearer measure: First Quarter asks for solid footing.",
            "Halfway up the cycle, extra obligations stand out against the main line.",
            "Where in your boundaries is it time to draw one calm, straight edge?",
            "Trim today's list to three items you can genuinely finish.",
            "Do not confuse urgency with sharpness or clipped tone in conversation.",
            "A plank across a narrow creek holds a steady step, not a sloppy sprint.",
            "An even half-disk favors steady follow-through over loud promises.",
            "Waxing Gibbous lights more than half the disk, bringing details into view.",
            "What small snag can you smooth today before it slows next week?",
            "Polish one solid draft instead of opening three unrelated tracks.",
            "Do not pile late revisions onto work whose main shape already holds.",
            "Light nearly reaches the rim: rough seams are easier to catch early.",
            "Refinement beats rushing when the growing disk rewards patient alignment.",
            "Energy rises just enough to sustain one long, calm stretch of focus.",
            "Which old habit makes it hard to accept plain help from people close to you?",
            "Capture the day's core note in two lines so morning does not blur it.",
            "Do not push an argument when a simple fact already rests on the table.",
            "A cup almost filled: pour slowly enough to keep the rim dry.",
            "Swelling light helps clarify the shape without forcing an early sprint.",
            "Full Moon opens the whole disk: what actually works stands in plain sight.",
            "What in your current plans just turned unmistakably clear without guessing?",
            "Name one outcome from this month that you can own cleanly.",
            "Do not mask tiredness behind extra hustle on a bright full-disk night.",
            "Full illumination opposite the Sun shrinks shadows and shows exact edges.",
            "Not a night for hiding: plain speech fits better than vague hints.",
            "High illumination sharpens reactions, making a short breath before speaking pay off.",
            "Who needs you to listen all the way through before offering advice?",
            "Spend the evening away from harsh screens and let your eyes rest dim.",
            "Do not make permanent choices at the crest of a loud emotional wave.",
            "A floodlight over an open square: you see far without heating every corner.",
            "Clear visibility works best alongside a calm boundary around rest.",
            "Past Full Moon, light begins to recede — a natural cue for sober review.",
            "Which lesson from recent weeks deserves a seat in next month's plan?",
            "Share one practical finding with someone who can use it right away.",
            "Do not launch sprawling new ventures on a day built for gathering results.",
            "The disk is still wide, yet one edge softens: momentum yields to sorting.",
            "Less acceleration, sharper curation — waning light protects your reserves.",
            "As light eases back, useful signals separate cleanly from passing noise.",
            "Who have you been meaning to thank for steady, quiet support?",
            "Clear one shelf, folder, or draft of material that already did its job.",
            "Do not keep outdated commitments alive out of sheer momentum.",
            "Longer afternoon shadows organize the day without demanding speed.",
            "Waning illumination favors honest editing over another full sprint.",
            "Last Quarter halves the disk again, this time leaning toward quiet closure.",
            "Which unfinished thread would feel lighter if you closed it cleanly today?",
            "Pick one lingering task from the week and carry it to a neat finish.",
            "Do not redesign the whole house before hauling out what no longer fits.",
            "A half-disk in the dawn sky feels like an open window before work begins.",
            "Not expansion, clearing: Last Quarter makes room for the next turn.",
            "The waning half-disk makes trimming excess feel direct rather than harsh.",
            "Where would one plain no save you an evening of polite exhaustion?",
            "Silence alerts for an hour and settle one overdue piece of upkeep.",
            "Do not reopen settled grievances whose season has already passed.",
            "Half a page filled, half still blank — the right moment for a short summary.",
            "Last Quarter's strength is closing a door firmly without slamming it.",
            "Waning Crescent lingers faintly before dawn, inviting steady recovery.",
            "What deserves to be set down before the cycle resets to dark?",
            "Wrap small loose ends and protect an unhurried, early evening.",
            "Do not squeeze peak output out of a body built to recover near dark sky.",
            "A slim pre-dawn thread fades out cleanly as sunrise takes over.",
            "Not a sprint at the finish line, just a calm exhale before the next page.",
            "Fading light turns attention inward toward sleep, quiet, and simple order.",
            "Which small habit helps you end a month without carrying fatigue forward?",
            "Drink warm water, air out the room, and postpone heavy talks for later.",
            "Do not judge your whole capacity by a quiet phase made for restoration.",
            "A warm blanket and muted ringtone: the aging crescent values real calm.",
            "The end of the lunar round exists for clear ground, not heroics.",
        ),
    )
}
