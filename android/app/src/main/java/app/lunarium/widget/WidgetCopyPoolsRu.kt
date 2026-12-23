package app.lunarium.widget

import app.lunarium.domain.copy.CopySpeechForm as F
import app.lunarium.domain.copy.CycleTrigger as Tr
import app.lunarium.domain.copy.EnergyPolarity as P
import app.lunarium.domain.copy.LifeAxis as A
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister as T
import app.lunarium.widget.WidgetPersonalCopyPools.line as w

/**
 * Curated RU widget pools: strictly formal "вы", zero clichés, zero Arcana names in Rhythm/Science,
 * zero abbreviations/percentages in personal lines, zero time-of-day locks, whole phrases only.
 */
internal object WidgetCopyPoolsRu {
    private fun obs(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.OBSERVATION, a, t, tr, p, compact = c)
    private fun que(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.QUESTION, a, t, tr, p, compact = c)
    private fun act(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.MICRO_ACTION, a, t, tr, p, compact = c)
    private fun ant(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.ANTI_ADVICE, a, t, tr, p, compact = c)
    private fun img(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.CONCRETE_IMAGE, a, t, tr, p, compact = c)
    private fun ctr(id: String, tx: String, a: A, t: T, tr: Tr = Tr.SKY_PHASE, p: P = P.STEADY, c: Boolean = true) = w(id, tx, F.CONTRAST, a, t, tr, p, compact = c)

    private val headlines: List<TaggedCopyLine> = listOf(
        // 54 everyday headlines (<= 15 chars, 9 per axis, 9 per form)
        obs("ruh01", "Ясный курс", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), obs("ruh02", "Ровный тонус", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        obs("ruh03", "Тёплый отклик", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), obs("ruh04", "Тихий рубеж", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("ruh05", "Чёткий порядок", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("ruh06", "Дальний фокус", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        obs("ruh07", "Рабочий темп", A.WORK_FOCUS, T.FOCUSED, Tr.PHYSICAL, P.RISE), obs("ruh08", "Мягкий запас", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        obs("ruh09", "Открытый тон", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("ruh10", "Что важнее?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY),
        que("ruh11", "Где опора?", A.ORDER_CLOSURE, T.FOCUSED, Tr.PHYSICAL, P.STEADY), que("ruh12", "Куда шаг?", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE),
        que("ruh13", "Что закрыть?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), que("ruh14", "Хватит паузы?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        que("ruh15", "Кто рядом?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("ruh16", "Нужен ли спор?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        que("ruh17", "Что лишнее?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), que("ruh18", "Каков горизонт?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        act("ruh19", "Один приоритет", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("ruh20", "Пауза дыхания", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        act("ruh21", "Тёплая весть", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), act("ruh22", "Час тишины", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        act("ruh23", "Свести список", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("ruh24", "Шаг назад", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        act("ruh25", "Точный штрих", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("ruh26", "Лёгкий разгон", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        act("ruh27", "Прямое слово", A.BONDS_WARMTH, T.PRECISE, Tr.EMOTIONAL, P.STEADY), ant("ruh28", "Без спешки", A.BOUNDARIES_SILENCE, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("ruh29", "Без перегруза", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("ruh30", "Без рывков", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.PHYSICAL, P.STEADY),
        ant("ruh31", "Не всё сразу", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("ruh32", "Меньше шума", A.BODY_RHYTHM, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        ant("ruh33", "Без нажима", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ant("ruh34", "Без оправданий", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        ant("ruh35", "Не копить хвост", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ant("ruh36", "Не торопить", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("ruh37", "Чистый лист", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), img("ruh38", "Тихая гладь", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        img("ruh39", "Живое тепло", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), img("ruh40", "Ровный берег", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        img("ruh41", "Собранный ряд", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("ruh42", "Высокий склон", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        img("ruh43", "Тонкая нить", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("ruh44", "Свежий воздух", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("ruh45", "Доброе эхо", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ctr("ruh46", "Суть и шум", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY),
        ctr("ruh47", "Шаг и пауза", A.ORDER_CLOSURE, T.FOCUSED, Tr.PHYSICAL, P.STEADY), ctr("ruh48", "Глубже и тише", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ctr("ruh49", "Точность и темп", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("ruh50", "Бодрость и мера", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ctr("ruh51", "Мягко и прямо", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), ctr("ruh52", "Ближе и дальше", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        ctr("ruh53", "Конец и старт", A.ORDER_CLOSURE, T.PRECISE, Tr.SKY_PHASE, P.STEADY), ctr("ruh54", "Ритм и запас", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.PHYSICAL, P.RISE),
    )

    private val mysticHeadlines: List<TaggedCopyLine> = listOf(
        obs("rumh01", "Тихий свет", A.PERSPECTIVE_TIME, T.WARM), obs("rumh02", "Знак фазы", A.WORK_FOCUS, T.PRECISE),
        obs("rumh03", "Тонкий луч", A.BODY_RHYTHM, T.WARM), que("rumh04", "Какой отклик?", A.BONDS_WARMTH, T.WARM),
        que("rumh05", "Где предел?", A.BOUNDARIES_SILENCE, T.PRECISE), que("rumh06", "Что зреет?", A.ORDER_CLOSURE, T.FOCUSED),
        act("rumh07", "Зов прилива", A.BODY_RHYTHM, T.WARM), act("rumh08", "Нить арки", A.WORK_FOCUS, T.FOCUSED),
        act("rumh09", "Тихий жест", A.BONDS_WARMTH, T.WARM), ant("rumh10", "Тень без страха", A.BOUNDARIES_SILENCE, T.PRECISE),
        ant("rumh11", "Без гаданий", A.ORDER_CLOSURE, T.PRECISE), ant("rumh12", "Не гнать волну", A.PERSPECTIVE_TIME, T.WARM),
        img("rumh13", "Зеркало вод", A.BONDS_WARMTH, T.WARM), img("rumh14", "Дальний берег", A.PERSPECTIVE_TIME, T.PRECISE),
        img("rumh15", "Живой отголосок", A.BODY_RHYTHM, T.WARM), ctr("rumh16", "Свет и тень", A.BOUNDARIES_SILENCE, T.PRECISE),
        ctr("rumh17", "Прилив и тишь", A.ORDER_CLOSURE, T.FOCUSED), ctr("rumh18", "Образ и суть", A.WORK_FOCUS, T.FOCUSED),
    )

    private val returnHeadlines: List<TaggedCopyLine> = listOf(
        obs("rurh01", "Возврат фазы", A.PERSPECTIVE_TIME, T.PRECISE), obs("rurh02", "Новый виток", A.WORK_FOCUS, T.FOCUSED),
        que("rurh03", "С чего начать?", A.ORDER_CLOSURE, T.FOCUSED), que("rurh04", "Что взять?", A.BONDS_WARMTH, T.WARM),
        act("rurh05", "Встретить цикл", A.BODY_RHYTHM, T.WARM), act("rurh06", "Сбросить лишнее", A.BOUNDARIES_SILENCE, T.PRECISE),
        ant("rurh07", "Тихий старт", A.BODY_RHYTHM, T.WARM), ant("rurh08", "Без резких мер", A.BOUNDARIES_SILENCE, T.PRECISE),
        img("rurh09", "Точка отсчёта", A.PERSPECTIVE_TIME, T.PRECISE), img("rurh10", "Чистый круг", A.ORDER_CLOSURE, T.FOCUSED),
        ctr("rurh11", "Итог и зачин", A.WORK_FOCUS, T.PRECISE), ctr("rurh12", "Смена и опора", A.BONDS_WARMTH, T.WARM),
    )

    private val criticalHeadlines: List<TaggedCopyLine> = listOf(
        obs("ruch01", "Смена тона", A.BODY_RHYTHM, T.WARM), obs("ruch02", "Поворот ритма", A.WORK_FOCUS, T.PRECISE),
        que("ruch03", "Где равновесие?", A.BOUNDARIES_SILENCE, T.PRECISE), que("ruch04", "Стоит ли гнать?", A.ORDER_CLOSURE, T.FOCUSED),
        act("ruch05", "Смягчить шаг", A.BODY_RHYTHM, T.WARM), act("ruch06", "Выдержать паузу", A.PERSPECTIVE_TIME, T.PRECISE),
        ant("ruch07", "Без резкости", A.BONDS_WARMTH, T.WARM), ant("ruch08", "Без крайностей", A.BOUNDARIES_SILENCE, T.FOCUSED),
        img("ruch09", "Тонкий порог", A.PERSPECTIVE_TIME, T.WARM), img("ruch10", "Линия излома", A.WORK_FOCUS, T.PRECISE),
        ctr("ruch11", "Сдвиг и покой", A.BONDS_WARMTH, T.WARM), ctr("ruch12", "Между волнами", A.ORDER_CLOSURE, T.FOCUSED),
    )

    private val peakHeadlines: List<TaggedCopyLine> = listOf(
        obs("ruph01", "Пик цикла", A.WORK_FOCUS, T.FOCUSED, p = P.RISE), obs("ruph02", "Высокий прилив", A.BODY_RHYTHM, T.WARM, p = P.RISE),
        que("ruph03", "Куда направить?", A.WORK_FOCUS, T.PRECISE, p = P.RISE), que("ruph04", "Что главное?", A.ORDER_CLOSURE, T.FOCUSED, p = P.RISE),
        act("ruph05", "Собрать импульс", A.BODY_RHYTHM, T.FOCUSED, p = P.RISE), act("ruph06", "Сказать прямо", A.BONDS_WARMTH, T.WARM, p = P.RISE),
        ant("ruph07", "Не распыляться", A.BOUNDARIES_SILENCE, T.PRECISE, p = P.RISE), ant("ruph08", "Без суеты", A.PERSPECTIVE_TIME, T.WARM, p = P.RISE),
        img("ruph09", "Полный отклик", A.BONDS_WARMTH, T.WARM, p = P.RISE), img("ruph10", "Ясная вершина", A.PERSPECTIVE_TIME, T.PRECISE, p = P.RISE),
        ctr("ruph11", "Подъём и мера", A.ORDER_CLOSURE, T.FOCUSED, p = P.RISE), ctr("ruph12", "Размах и фокус", A.BOUNDARIES_SILENCE, T.FOCUSED, p = P.RISE),
    )

    private val compactBodies: List<TaggedCopyLine> = listOf(
        // 72 compact self-contained everyday phrases (<= 36 chars, 12 per axis, 12 per form)
        obs("rucb01", "Мысли ложатся ровно и чётко", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), obs("rucb02", "Запас бодрости держится ровно", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        obs("rucb03", "Тон разговора открыт и тёпел", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), obs("rucb04", "Личное пространство бережёт покой", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("rucb05", "Порядок в мелочах успокаивает", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("rucb06", "Общая картина видна яснее обычного", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        obs("rucb07", "Сложные детали читаются проще", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), obs("rucb08", "Тонус мягко возвращается в тело", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        obs("rucb09", "Близкие тонко считывают ваш настрой", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), obs("rucb10", "Тишина сегодня работает на ясность", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        obs("rucb11", "Давние мелочи сходятся без усилий", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), obs("rucb12", "Темп дня складывается без рывков", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        que("rucb13", "Какая одна задача сдвинет день?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), que("rucb14", "Какой темп сейчас бережёт ресурс?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        que("rucb15", "Кому сейчас нужно тёплое слово?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), que("rucb16", "Где сегодня стоит провести черту?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        que("rucb17", "Какой пункт пора спокойно закрыть?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), que("rucb18", "Что останется важным через месяц?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        que("rucb19", "Где внимание уходит на лишний шум?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RESTORE), que("rucb20", "Нужна ли телу короткая разминка?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        que("rucb21", "Где мягкость скажет больше спора?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), que("rucb22", "От какого звонка можно отказаться?", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.RESTORE),
        que("rucb23", "Что давно пора вычеркнуть совсем?", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), que("rucb24", "Куда сейчас движется этот цикл?", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE),
        act("rucb25", "Разберите один главный пункт плана", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("rucb26", "Дайте телу ровный щадящий ритм", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        act("rucb27", "Ответьте близким прямо и тепло", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), act("rucb28", "Оставьте себе полчаса чистой тишины", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        act("rucb29", "Закройте пару давних мелких дел", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), act("rucb30", "Сверьте планы с реальным запасом", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        act("rucb31", "Наметьте один ясный следующий шаг", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), act("rucb32", "Пройдитесь неспешно свежим воздухом", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        act("rucb33", "Скажите то, что давно хотели тепло", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), act("rucb34", "Поставьте мягкую границу в диалоге", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        act("rucb35", "Уберите лишнее из списка на день", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), act("rucb36", "Запишите короткий итог текущей фазы", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        ant("rucb37", "Не берите на себя чужую спешку", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE), ant("rucb38", "Тяжёлые нагрузки лучше перенести", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("rucb39", "Лишние объяснения сегодня ни к чему", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE), ant("rucb40", "Не соглашайтесь из вежливости сразу", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY),
        ant("rucb41", "Не держите все задачи в голове", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), ant("rucb42", "Крупный выбор спокойно подождёт", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("rucb43", "Второстепенное не требует рывков", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ant("rucb44", "Скорость сегодня уступает выдержке", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ant("rucb45", "Не ищите подвох в простых словах", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ant("rucb46", "Чужие ожидания не задают ваш курс", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE),
        ant("rucb47", "Не копите незакрытые обещания", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ant("rucb48", "Выводы не стоит подгонять раньше", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        img("rucb49", "Ясный след на ровном полотне дел", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE), img("rucb50", "Дыхание выравнивает внутренний ход", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY),
        img("rucb51", "Тёплая беседа без лишних рамок", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), img("rucb52", "Спокойный берег среди шума дня", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        img("rucb53", "Вещи и дела встают по местам", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("rucb54", "Дальняя линия видна сквозь дымку", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        img("rucb55", "Точный штрих вместо длинной речи", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), img("rucb56", "Лёгкий шаг без тяжёлого груза", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("rucb57", "Ровное тепло держится весь день", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), img("rucb58", "Дверь к суете прикрыта мягко", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE),
        img("rucb59", "Чистый стол возвращает ясность", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), img("rucb60", "Новый поворот цикла уже близко", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY),
        ctr("rucb61", "Меньше шума, выше точность шага", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("rucb62", "Ровный ход надёжнее резкого рывка", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY),
        ctr("rucb63", "Мягкий тон убедительнее нажима", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY), ctr("rucb64", "Короткое «нет» экономит долгий день", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE),
        ctr("rucb65", "Одна точка важнее пяти черновиков", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY), ctr("rucb66", "Пауза сейчас точнее быстрого шага", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ctr("rucb67", "Простой план крепче сложной схемы", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY), ctr("rucb68", "Бережность сегодня — запас завтра", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ctr("rucb69", "Ближе к своим, дальше от шума", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE), ctr("rucb70", "Граница хранит уважение и тепло", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY),
        ctr("rucb71", "Закрыть старое проще, чем тянуть", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("rucb72", "Ритм важнее громких обещаний", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.SKY_PHASE, P.STEADY),
    )

    private val expandedBodies: List<TaggedCopyLine> = listOf(
        // 36 expanded 2-row literary phrases (<= 110 chars, 6 per axis, 6 per form)
        obs("rueb01", "Внимание держится без лишнего напряжения — сложные задачи поддаются спокойному разбору.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RISE, c = false),
        obs("rueb02", "Физический запас распределяется ровно: нагрузка переносится легко, если сохранять меру.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY, c = false),
        obs("rueb03", "Эмоциональный фон тёплый и честный: простые разговоры приносят больше опоры, чем споры.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        obs("rueb04", "Тихие границы сегодня особенно уместны: спокойная дистанция помогает сохранить ясность.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        obs("rueb05", "Накопившиеся мелочи складываются в ровный порядок, освобождая внимание для главного дела.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        obs("rueb06", "Дистанция от мелких дел помогает увидеть, какие планы действительно стоят вашего времени.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY, c = false),
        que("rueb07", "Какая одна задача принесёт настоящее облегчение, если довести её до конца без отвлечений?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        que("rueb08", "Где тело просит не подвигов и ускорения, а простого равномерного движения и воздуха?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE, c = false),
        que("rueb09", "С кем сейчас приятно говорить без спешки и желания немедленно всё исправить или доказать?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.STEADY, c = false),
        que("rueb10", "Какое лишнее обещание забирает больше внимания, чем приносит пользы на этой неделе?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        que("rueb11", "Что из отложенных мелочей уже готово закрыться в пятнадцать минут спокойной работы?", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        que("rueb12", "Если посмотреть на текущий месяц со стороны, куда логичнее всего направить внимание?", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE, c = false),
        act("rueb13", "Выделите один приоритет и дайте ему чистый отрезок времени без уведомлений и переключений.", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        act("rueb14", "Поддержите тонус спокойной прогулкой и ровным режимом питья вместо лишнего ускорения.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE, c = false),
        act("rueb15", "Напишите короткое тёплое сообщение тому, с кем давно хотелось просто оставаться на связи.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        act("rueb16", "Оставьте в графике защищённый час тишины и спокойно перенесите необязательные созвоны.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RESTORE, c = false),
        act("rueb17", "Закройте три давние заметки или письма — порядок в малом сразу возвращает лёгкость в делах.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        act("rueb18", "Сверьте ближайшие шаги с тем, как менялся ваш ресурс за последние две недели цикла.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY, c = false),
        ant("rueb19", "Не распыляйтесь на чужие срочные задачи: сегодня точность важнее видимой занятости.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE, c = false),
        ant("rueb20", "Не проверяйте запас выносливости на прочность — мягкий режим сохранит устойчивый темп.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE, c = false),
        ant("rueb21", "Спор ради правоты сейчас только утомит; пауза перед ответом сохранит доверие и покой.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE, c = false),
        ant("rueb22", "Не спешите оправдывать отказ длинными доводами — вежливой границы вполне достаточно.", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.EMOTIONAL, P.STEADY, c = false),
        ant("rueb23", "Не начинайте новый крупный проект, пока старые незавершённые пункты тянут внимание назад.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.STEADY, c = false),
        ant("rueb24", "Не торопите окончательные выводы о переменах: фаза ещё раскрывается, время работает на вас.", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RESTORE, c = false),
        img("rueb25", "Хороший рабочий отрезок похож на чистый чертёж: только нужные линии и ничего случайного.", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.STEADY, c = false),
        img("rueb26", "Устойчивый ресурс напоминает ровное течение: без громких порогов, но уверенно двигает вперёд.", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.STEADY, c = false),
        img("rueb27", "Искренний разговор без суеты согревает тише и глубже, чем десяток формальных обменов.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        img("rueb28", "Ясная граница работает как тихая гавань: внутри остаётся порядок, а лишний шум стихает.", A.BOUNDARIES_SILENCE, T.WARM, Tr.EMOTIONAL, P.RESTORE, c = false),
        img("rueb29", "Собранный порядок напоминает аккуратную полку: нужная мысль находится сразу, без поисков.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        img("rueb30", "Общая дуга цикла похожа на широкую дорогу с холмами: подъём и передышка сменяют друг друга.", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE, c = false),
        ctr("rueb31", "Громкая занятость создаёт усталость, а спокойный расчёт даёт ощутимый результат к финалу.", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        ctr("rueb32", "Рывок тратит запас сразу, тогда как бережный ритм поддерживает ясный тонус весь период.", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.STEADY, c = false),
        ctr("rueb33", "Мягкость в словах не ослабляет позицию — она убирает защиту и делает диалог честнее.", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE, c = false),
        ctr("rueb34", "Чем проще и спокойнее личная граница, тем меньше трения остаётся в повседневном общении.", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.STEADY, c = false),
        ctr("rueb35", "Закрыть один хвост оказывается полезнее, чем дописать ещё пять пунктов к длинному плану.", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE, c = false),
        ctr("rueb36", "Пауза на переходе выглядит остановкой, но именно она задаёт точность следующего шага.", A.PERSPECTIVE_TIME, T.FOCUSED, Tr.SKY_PHASE, P.RESTORE, c = false),
    )

    private val return0Bodies: List<TaggedCopyLine> = listOf(
        obs("rur0_01", "Цикл обновился, запас ровен", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RISE), obs("rur0_02", "Фаза рождения совпала с днём", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE),
        que("rur0_03", "Какой курс начать сегодня?", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RISE), que("rur0_04", "Что взять в новый виток?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY),
        act("rur0_05", "Наметьте один чистый ориентир", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.RISE), act("rur0_06", "Встретьте цикл без лишнего шума", A.BOUNDARIES_SILENCE, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("rur0_07", "Новый цикл не требует спешки", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE), ant("rur0_08", "Не тащите старые споры дальше", A.BONDS_WARMTH, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        img("rur0_09", "Линия круга снова замкнулась", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE), img("rur0_10", "Чистая страница личного цикла", A.ORDER_CLOSURE, T.WARM, Tr.SKY_PHASE, P.RISE),
        ctr("rur0_11", "Итог позади, ориентир впереди", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RISE), ctr("rur0_12", "Старое стихло, новое назревает", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val return1Bodies: List<TaggedCopyLine> = listOf(
        obs("rur1_01", "Завтра начинается новый виток", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY), obs("rur1_02", "За день до возврата тише фон", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        que("rur1_03", "Что завершить до завтра?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), que("rur1_04", "Что оставить в текущем цикле?", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        act("rur1_05", "Сведите итоги за день до смены", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), act("rur1_06", "Поберегите запас перед возвратом", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("rur1_07", "За день до старта не спешите", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("rur1_08", "Не начинайте лишних споров", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("rur1_09", "Последняя страница перед витком", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY), img("rur1_10", "Затишье за сутки до обновления", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        ctr("rur1_11", "Завтра старт, сегодня выдох", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.RESTORE), ctr("rur1_12", "Меньше новых дел, больше ясности", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val return2Bodies: List<TaggedCopyLine> = listOf(
        obs("rur2_01", "До возврата фазы два дня", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.STEADY), obs("rur2_02", "Через 2 дня цикл обновится", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.STEADY),
        que("rur2_03", "Какие хвосты закрыть за 2 дня?", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), que("rur2_04", "Что взять в ближайший виток?", A.WORK_FOCUS, T.PRECISE, Tr.SKY_PHASE, P.STEADY),
        act("rur2_05", "Начните мягко сводить дела", A.ORDER_CLOSURE, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), act("rur2_06", "Два дня до витка — ровный темп", A.BODY_RHYTHM, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        ant("rur2_07", "Не перегружайтесь перед сменой", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("rur2_08", "Спор подождёт до нового витка", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.RESTORE),
        img("rur2_09", "За два дня виден край круга", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.STEADY), img("rur2_10", "Лёгкий спуск перед новым ростом", A.BODY_RHYTHM, T.PRECISE, Tr.SKY_PHASE, P.RESTORE),
        ctr("rur2_11", "Сейчас итоги, через 2 дня старт", A.WORK_FOCUS, T.FOCUSED, Tr.SKY_PHASE, P.STEADY), ctr("rur2_12", "Меньше шума, ближе новый цикл", A.BONDS_WARMTH, T.WARM, Tr.SKY_PHASE, P.STEADY),
    )

    private val criticalBodies: List<TaggedCopyLine> = listOf(
        obs("rucr01", "Ритм пересекает нулевую черту", A.BODY_RHYTHM, T.PRECISE, Tr.PHYSICAL, P.RESTORE), obs("rucr02", "Настроение ищет точку опоры", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        que("rucr03", "Где сегодня стоит сбавить темп?", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RESTORE), que("rucr04", "Какое решение спокойно подождёт?", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE),
        act("rucr05", "Перепроверьте детали без спешки", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RESTORE), act("rucr06", "Берегите запас, выберите мягкий ход", A.BOUNDARIES_SILENCE, T.WARM, Tr.PHYSICAL, P.RESTORE),
        ant("rucr07", "На переходе не форсируйте события", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RESTORE), ant("rucr08", "Острые споры лучше отложить", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RESTORE),
        img("rucr09", "Поворот волны требует равновесия", A.PERSPECTIVE_TIME, T.WARM, Tr.EMOTIONAL, P.RESTORE), img("rucr10", "Хрупкий мост между двумя темпами", A.WORK_FOCUS, T.PRECISE, Tr.INTELLECTUAL, P.RESTORE),
        ctr("rucr11", "Между спадом и ростом важна пауза", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.PHYSICAL, P.RESTORE), ctr("rucr12", "Ровнее шаг — мягче переход", A.ORDER_CLOSURE, T.FOCUSED, Tr.EMOTIONAL, P.RESTORE),
    )

    private val peakBodies: List<TaggedCopyLine> = listOf(
        obs("rupk01", "Резонанс фаз на высокой точке", A.PERSPECTIVE_TIME, T.PRECISE, Tr.SKY_PHASE, P.RISE), obs("rupk02", "Подъём держит темп без надрыва", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        que("rupk03", "В какое дело направить максимум?", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), que("rupk04", "С кем разделить этот яркий шаг?", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE),
        act("rupk05", "Используйте подъём для главного", A.WORK_FOCUS, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), act("rupk06", "Закройте ключевую задачу периода", A.ORDER_CLOSURE, T.PRECISE, Tr.INTELLECTUAL, P.RISE),
        ant("rupk07", "Высокий тон не любит распыления", A.BOUNDARIES_SILENCE, T.PRECISE, Tr.EMOTIONAL, P.RISE), ant("rupk08", "Даже на пике берегите ровность", A.BODY_RHYTHM, T.WARM, Tr.PHYSICAL, P.RISE),
        img("rupk09", "Высокая волна несёт легко и ровно", A.PERSPECTIVE_TIME, T.WARM, Tr.SKY_PHASE, P.RISE), img("rupk10", "Чистый горизонт на гребне цикла", A.ORDER_CLOSURE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE),
        ctr("rupk11", "Больше импульса, меньше лишних тем", A.BOUNDARIES_SILENCE, T.FOCUSED, Tr.INTELLECTUAL, P.RISE), ctr("rupk12", "Яркий отклик при спокойном голосе", A.BONDS_WARMTH, T.WARM, Tr.EMOTIONAL, P.RISE),
    )

    private val scienceHeadlines: List<TaggedCopyLine> = listOf(
        obs("rush01", "Фаза и свет", A.PERSPECTIVE_TIME, T.PRECISE), obs("rush02", "Угол фазы", A.WORK_FOCUS, T.PRECISE),
        obs("rush03", "Ход орбиты", A.BODY_RHYTHM, T.PRECISE), obs("rush04", "Линия тени", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rush05", "Геометрия дня", A.ORDER_CLOSURE, T.PRECISE), obs("rush06", "Элонгация диска", A.BONDS_WARMTH, T.PRECISE),
        img("rush07", "Терминатор", A.WORK_FOCUS, T.PRECISE), img("rush08", "Орбитальный шаг", A.PERSPECTIVE_TIME, T.PRECISE),
        ctr("rush09", "Свет и тень", A.BOUNDARIES_SILENCE, T.PRECISE), ctr("rush10", "Апогей, перигей", A.BODY_RHYTHM, T.PRECISE),
        obs("rush11", "Синодика", A.ORDER_CLOSURE, T.PRECISE), obs("rush12", "Свечение диска", A.BONDS_WARMTH, T.PRECISE),
    )

    private val scienceCompact: List<TaggedCopyLine> = listOf(
        // 36 strictly astronomical observations (<= 36 chars, zero personal/tarot/biorhythm terms)
        obs("rusc01", "Орбита сдвигает диск на 13° в сутки", A.PERSPECTIVE_TIME, T.PRECISE), obs("rusc02", "Синодический месяц: 29,53 суток", A.ORDER_CLOSURE, T.PRECISE),
        obs("rusc03", "Угол фазы меняется на 12° за сутки", A.WORK_FOCUS, T.PRECISE), obs("rusc04", "Тёмную часть освещает пепельный свет", A.BONDS_WARMTH, T.PRECISE),
        obs("rusc05", "Плоскость орбиты наклонена на 5,1°", A.BOUNDARIES_SILENCE, T.PRECISE), obs("rusc06", "Ось вращения даёт видимую либрацию", A.BODY_RHYTHM, T.PRECISE),
        obs("rusc07", "Терминатор тянет рельеф кратеров", A.WORK_FOCUS, T.PRECISE), obs("rusc08", "Свет идёт от диска около 1,28 сек", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("rusc09", "Сидерический оборот: 27,32 суток", A.ORDER_CLOSURE, T.PRECISE), obs("rusc10", "Элонгация задаёт форму серпа", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rusc11", "Приливная фиксация прячет оборот", A.BODY_RHYTHM, T.PRECISE), obs("rusc12", "Моря покрывают треть ближней стороны", A.BONDS_WARMTH, T.PRECISE),
        obs("rusc13", "Низкое освещение удлиняет тени", A.WORK_FOCUS, T.PRECISE), obs("rusc14", "Средняя дистанция: 384 400 км", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("rusc15", "В перигее диск заметнее крупнее", A.BODY_RHYTHM, T.PRECISE), obs("rusc16", "В апогее орбитальный ход медленнее", A.ORDER_CLOSURE, T.PRECISE),
        obs("rusc17", "Свет отражают реголит и базальт", A.BONDS_WARMTH, T.PRECISE), obs("rusc18", "Без атмосферы тени остаются резкими", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rusc19", "Угловой диаметр около 0,5 градуса", A.WORK_FOCUS, T.PRECISE), obs("rusc20", "Движение идёт на восток по звёздам", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("rusc21", "Скорость по орбите около 1 км/с", A.BODY_RHYTHM, T.PRECISE), obs("rusc22", "Узлы орбиты задают сезон затмений", A.ORDER_CLOSURE, T.PRECISE),
        obs("rusc23", "Половина сферы всегда на свету", A.BONDS_WARMTH, T.PRECISE), obs("rusc24", "Доля освещённости зависит от угла", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rusc25", "Драконический месяц: 27,21 суток", A.ORDER_CLOSURE, T.PRECISE), obs("rusc26", "Аномалистический цикл: 27,55 суток", A.PERSPECTIVE_TIME, T.PRECISE),
        obs("rusc27", "У терминатора контраст максимален", A.WORK_FOCUS, T.PRECISE), obs("rusc28", "Отражённый свет несёт малый спектр", A.BONDS_WARMTH, T.PRECISE),
        obs("rusc29", "Края диска смещаются либрацией", A.BODY_RHYTHM, T.PRECISE), obs("rusc30", "Восход сдвигается примерно на 50 мин", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rusc31", "Фаза определяется геометрией тел", A.WORK_FOCUS, T.PRECISE), obs("rusc32", "Перепад температур более 250°", A.BODY_RHYTHM, T.PRECISE),
        obs("rusc33", "Среднее альбедо около 0,12", A.BONDS_WARMTH, T.PRECISE), obs("rusc34", "Материки светлее базальтовых морей", A.BOUNDARIES_SILENCE, T.PRECISE),
        obs("rusc35", "Линия узлов медленно смещается", A.ORDER_CLOSURE, T.PRECISE), obs("rusc36", "Орбита имеет лёгкий эксцентриситет", A.PERSPECTIVE_TIME, T.PRECISE),
    )

    private val scienceExpanded: List<TaggedCopyLine> = listOf(
        obs("ruse01", "Граница дня и ночи (терминатор) подсвечивает кратеры под низким углом и усиливает видимый рельеф.", A.WORK_FOCUS, T.PRECISE, c = false),
        obs("ruse02", "За каждые сутки орбитальное движение смещает диск на восток примерно на 13,2 градуса среди звёзд.", A.PERSPECTIVE_TIME, T.PRECISE, c = false),
        obs("ruse03", "Средний синодический цикл составляет 29,53 суток — это интервал между одинаковыми фазами.", A.ORDER_CLOSURE, T.PRECISE, c = false),
        obs("ruse04", "Пепельный свет на тёмной стороне возникает из-за отражения солнечных лучей от земной поверхности.", A.BONDS_WARMTH, T.PRECISE, c = false),
        obs("ruse05", "Наклон орбиты на 5,1 градуса к эклиптике объясняет, почему затмения случаются не каждый месяц.", A.BOUNDARIES_SILENCE, T.PRECISE, c = false),
        obs("ruse06", "Небольшой эксцентриситет орбиты меняет расстояние от 356 до 407 тысяч километров за один оборот.", A.BODY_RHYTHM, T.PRECISE, c = false),
        obs("ruse07", "Приливная фиксация синхронизирует вращение, но оптическая либрация открывает до 59% поверхности.", A.BODY_RHYTHM, T.PRECISE, c = false),
        obs("ruse08", "Отражённому свету требуется около 1,28 секунды, чтобы пересечь дистанцию до наблюдателя.", A.PERSPECTIVE_TIME, T.PRECISE, c = false),
        obs("ruse09", "Отсутствие плотной атмосферы делает тени на поверхности предельно чёткими даже на малых склонах.", A.BOUNDARIES_SILENCE, T.PRECISE, c = false),
        obs("ruse10", "Базальтовые моря темнее высокогорных материков, поэтому видимый контраст меняется по фазе.", A.BONDS_WARMTH, T.PRECISE, c = false),
        obs("ruse11", "Сидерический оборот (27,32 суток) короче синодического, поскольку система движется вокруг центра.", A.ORDER_CLOSURE, T.PRECISE, c = false),
        obs("ruse12", "Из-за суточного смещения восход и кульминация наступают примерно на 50 минут позже каждый день.", A.WORK_FOCUS, T.PRECISE, c = false),
    )

    val bundle = WidgetCopyBundle(
        headlines = headlines, mysticHeadlines = mysticHeadlines,
        returnHeadlines = returnHeadlines, criticalHeadlines = criticalHeadlines, peakHeadlines = peakHeadlines,
        compactBodies = compactBodies, expandedBodies = expandedBodies,
        return0Bodies = return0Bodies, return1Bodies = return1Bodies, return2Bodies = return2Bodies,
        criticalBodies = criticalBodies, peakBodies = peakBodies,
        scienceHeadlines = scienceHeadlines, scienceCompact = scienceCompact, scienceExpanded = scienceExpanded,
    )
}
