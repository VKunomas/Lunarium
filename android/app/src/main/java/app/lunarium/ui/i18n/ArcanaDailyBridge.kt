package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySpeechForm.ANTI_ADVICE
import app.lunarium.domain.copy.CopySpeechForm.CONCRETE_IMAGE
import app.lunarium.domain.copy.CopySpeechForm.CONTRAST
import app.lunarium.domain.copy.CopySpeechForm.MICRO_ACTION
import app.lunarium.domain.copy.CopySpeechForm.OBSERVATION
import app.lunarium.domain.copy.CopySpeechForm.QUESTION
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.LifeAxis.BODY_RHYTHM
import app.lunarium.domain.copy.LifeAxis.BONDS_WARMTH
import app.lunarium.domain.copy.LifeAxis.BOUNDARIES_SILENCE
import app.lunarium.domain.copy.LifeAxis.ORDER_CLOSURE
import app.lunarium.domain.copy.LifeAxis.PERSPECTIVE_TIME
import app.lunarium.domain.copy.LifeAxis.WORK_FOCUS
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.domain.copy.ToneRegister.FOCUSED
import app.lunarium.domain.copy.ToneRegister.PRECISE
import app.lunarium.domain.copy.ToneRegister.WARM

data class ArcanaBridgeSelection(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

/**
 * Short Mystic-mode bridge for the Arcana of the day (`CopySurface.ARCANA_BRIDGE`). Returns `null`
 * unless [perceptionMode] is MYSTIC and [arcanaIndex] is a Major Arcana (0..21), so Science and
 * Rhythm never see Arcana copy. These lines are written fresh: they never repeat the Tarot
 * Sanctuary profile text or its daily Moon refraction. Crisis cards (XIII, XV, XVI) stay plain.
 */
fun selectBridge(
    arcanaIndex: Int?,
    perceptionMode: PerceptionMode,
    context: DailyPersonalContext,
    lang: AppLanguage,
    recentIds: Set<String> = emptySet(),
    avoidForms: Set<CopySpeechForm> = emptySet(),
    learning: CopyLearningProfile? = null,
): ArcanaBridgeSelection? {
    if (!LensManifest.forMode(perceptionMode).allowArcanaBridge || arcanaIndex == null || arcanaIndex !in 0..21) return null
    val candidates = arcanaBridgeLines(lang).filter { it.cluster == arcanaIndex }
    val crisis = arcanaIndex in CRISIS_ARCANA || context.dailyArcanaIsCrisis
    val seed = CopySeed.surfaceSeed(
        context.personSeed, CopySurface.ARCANA_BRIDGE, context.localEpochDay, arcanaIndex.toLong(),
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
            isCrisisContext = crisis,
        ),
    ]
    return ArcanaBridgeSelection(pick.id, pick.text, pick.form, pick.axis, pick.tone)
}

private val CRISIS_ARCANA = setOf(13, 15, 16)

/** Two tagged variants per Major Arcana; `cluster` carries the Arcana index. */
internal fun arcanaBridgeLines(lang: AppLanguage): List<TaggedCopyLine> =
    if (lang == AppLanguage.RU) RU_BRIDGE_LINES else EN_BRIDGE_LINES

private class Meta(val axis: LifeAxis, val tone: ToneRegister, val a: CopySpeechForm, val b: CopySpeechForm)

private val META = listOf(
    Meta(PERSPECTIVE_TIME, WARM, OBSERVATION, MICRO_ACTION),
    Meta(WORK_FOCUS, FOCUSED, CONCRETE_IMAGE, MICRO_ACTION),
    Meta(BOUNDARIES_SILENCE, PRECISE, OBSERVATION, ANTI_ADVICE),
    Meta(BONDS_WARMTH, WARM, CONCRETE_IMAGE, QUESTION),
    Meta(ORDER_CLOSURE, PRECISE, CONTRAST, MICRO_ACTION),
    Meta(PERSPECTIVE_TIME, PRECISE, OBSERVATION, QUESTION),
    Meta(BONDS_WARMTH, WARM, CONTRAST, OBSERVATION),
    Meta(WORK_FOCUS, FOCUSED, CONCRETE_IMAGE, MICRO_ACTION),
    Meta(BODY_RHYTHM, WARM, OBSERVATION, ANTI_ADVICE),
    Meta(BOUNDARIES_SILENCE, PRECISE, OBSERVATION, MICRO_ACTION),
    Meta(PERSPECTIVE_TIME, FOCUSED, OBSERVATION, QUESTION),
    Meta(ORDER_CLOSURE, PRECISE, OBSERVATION, MICRO_ACTION),
    Meta(PERSPECTIVE_TIME, WARM, CONTRAST, ANTI_ADVICE),
    Meta(ORDER_CLOSURE, PRECISE, OBSERVATION, MICRO_ACTION),
    Meta(BODY_RHYTHM, WARM, CONCRETE_IMAGE, MICRO_ACTION),
    Meta(BOUNDARIES_SILENCE, PRECISE, OBSERVATION, QUESTION),
    Meta(ORDER_CLOSURE, FOCUSED, OBSERVATION, ANTI_ADVICE),
    Meta(BODY_RHYTHM, WARM, CONCRETE_IMAGE, MICRO_ACTION),
    Meta(BOUNDARIES_SILENCE, PRECISE, OBSERVATION, ANTI_ADVICE),
    Meta(BONDS_WARMTH, WARM, OBSERVATION, MICRO_ACTION),
    Meta(ORDER_CLOSURE, FOCUSED, OBSERVATION, QUESTION),
    Meta(ORDER_CLOSURE, WARM, CONCRETE_IMAGE, MICRO_ACTION),
)

/** Texts are ordered Arcana 0..21, variant a then b. */
private fun build(texts: List<String>): List<TaggedCopyLine> {
    require(texts.size == META.size * 2) { "Expected ${META.size * 2} bridge lines, got ${texts.size}" }
    return texts.mapIndexed { i, text ->
        val arcana = i / 2
        val meta = META[arcana]
        val first = i % 2 == 0
        TaggedCopyLine(
            id = "ab_" + arcana.toString().padStart(2, '0') + if (first) "_a" else "_b",
            text = text,
            form = if (first) meta.a else meta.b,
            axis = meta.axis,
            tone = meta.tone,
            cluster = arcana,
        )
    }
}

private val EN_BRIDGE_LINES = build(
    listOf(
        "The Fool arrives with one coat and no map. Today, an unplanned turn may be the better route.",
        "Leave one hour unscheduled and see where your attention goes first.",
        "Tools laid out on one table: the day favors whoever picks up the first one.",
        "Choose the task you have described most often and begin its first rough version.",
        "Something in this day is speaking quietly. It will not repeat itself for louder company.",
        "Do not fill the pause. Let the silence finish its sentence before you add yours.",
        "Ripe fruit, a warm kitchen, an unhurried table. Today rewards what has been given time.",
        "Who or what in your day has gone without tending for longer than you meant?",
        "A loose arrangement tires everyone; one clear rule tires no one. Name yours today.",
        "Write down who owns what, and by when. Five lines are enough.",
        "An old method has outlasted fashions for a reason. Borrow from it before reinventing.",
        "Which inherited habit would you choose again today, knowing what you know now?",
        "A half-given yes costs more than a plain no. Today asks which one you mean.",
        "A choice you have circled is ready. Both doors are real; only one is yours.",
        "Two horses, one direction. The day holds if you stop pulling against your own pace.",
        "Cancel one side errand. The saved hour belongs to the main road.",
        "Strength today is a lowered voice and an unhurried hand, not a firmer grip.",
        "Do not win this one by force. Steady patience reaches what a raised voice bounces off.",
        "Twenty minutes alone, phone face down, will tell you what the day is really asking.",
        "Before you share a decision, take it for a short walk alone.",
        "The odds are shifting under you today. Keep your plans light enough to rearrange.",
        "Which familiar scene is replaying because its ending has never changed?",
        "Facts weigh the same whether or not they are welcome. Keep the scale in plain view.",
        "Put the actual numbers or dates in front of you before deciding how you feel.",
        "Push harder and the problem becomes a wall; tilt your head and it is a doorway again.",
        "Do not rush to resolve what is only suspended. Some questions loosen when you stop pulling.",
        "Something has ended. Say so plainly; pretending it still runs costs more.",
        "Close one thing that is already over: cancel it, archive it, say the final sentence.",
        "Pour from one cup to the other, slowly, nothing spilled. Let the day's pace look like that.",
        "Match effort to energy this afternoon: one hard task, one easy one, a real break between.",
        "One habit holds more than it gives. Today is a fair day to read its actual price.",
        "What do you call a need that is really a leash?",
        "A shaky structure may give way today. Unwelcome, and still useful: you will see what held.",
        "Do not patch a crack you can already see. Check the foundation before the paint.",
        "Cool air after a long night. The day feels lighter if you let it stay small and quiet.",
        "Drink water, open a window, and give a tired mind one modest, honest task.",
        "A half-lit day: shapes look larger than they are. Verify before you conclude.",
        "Do not argue with a shadow. Wait for morning, or switch on a lamp and look.",
        "A plain day with nothing hidden in it. Take the simple things at face value.",
        "Say the warm thing out loud today. It needs no preface.",
        "An old chapter asks to be read once, honestly, and then shelved.",
        "What answer have you drafted in your head and never sent?",
        "The last stitch pulled through, the thread knotted, the cloth lifted to the light. Finish.",
        "Mark one thing complete today, by name, before you reach for the next.",
    ),
)

private val RU_BRIDGE_LINES = build(
    listOf(
        "Шут выходит в путь налегке и без карты. Случайный поворот сегодня может вывести куда вернее расчёта.",
        "Оставьте один час без расписания и посмотрите, куда первым уйдёт внимание.",
        "Всё нужное уже лежит на столе — день поддержит того, кто просто возьмётся за дело.",
        "Выберите замысел, о котором говорили чаще всего, и сделайте сегодня первый набросок.",
        "Главное в этом дне звучит вполголоса — в суете и шуме его легко не расслышать.",
        "Не заполняйте паузу. Пусть тишина закончит свою фразу раньше вашей.",
        "Спелый плод, тёплая кухня, неспешная беседа. Сегодня приносит плоды всё, чему дали время созреть.",
        "Кому или чему в последнее время доставалось меньше вашей заботы, чем хотелось бы?",
        "Расплывчатый уговор утомляет всех; одно ясное правило не утомляет никого. Назовите своё.",
        "Запишите, кто за что отвечает и к какому сроку. Пяти строк достаточно.",
        "Проверенный подход пережил переменчивую моду не зря. Опирайтесь на опыт, прежде чем искать новый путь.",
        "Какую давнюю семейную привычку или правило вы бы с теплом оставили в своей жизни и сегодня?",
        "Неуверенное «да» отнимает больше сил, чем честное «нет». Сегодня важно выбрать то, к чему лежит душа.",
        "Выбор, вокруг которого вы ходите, созрел. Обе двери настоящие, но ваша — одна.",
        "Два коня в одной упряжке. День сложится собранно, если не спорить с собственным ритмом.",
        "Отмените одно второстепенное поручение. Сэкономленный час принадлежит главной дороге.",
        "Настоящая сила сегодня — в спокойном голосе и мягком жесте, а не в жёсткой хватке.",
        "Давлением здесь ничего не решить: спокойное терпение бережно достучится туда, где резкость бессильна.",
        "Побудьте двадцать минут в тишине, убрав телефон, — и сразу станет слышно, чего просит этот день.",
        "Прежде чем озвучивать важное решение, побудьте с ним наедине хотя бы во время короткой прогулки.",
        "Обстоятельства сегодня переменчивы. Не расписывайте день слишком плотно — оставьте простор для манёвра.",
        "Какая знакомая сцена разыгрывается снова, потому что финал в ней ни разу не менялся?",
        "Факты весят одинаково, приятны они или нет. Держите весы на виду.",
        "Положите перед глазами точные цифры и сроки, прежде чем поддаваться тревоге или делать выводы.",
        "От лишнего нажима преграда становится стеной, но стоит взглянуть под другим углом — и откроется выход.",
        "То, что пока повисло в воздухе, лучше не торопить: тугой узел распутывается легче, когда его не дёргают.",
        "Что-то уже подошло к концу. Признать это честно куда легче, чем по инерции тянуть прошлое дальше.",
        "Закройте одно уже завершённое дело: отмените, уберите в архив, произнесите последнюю фразу.",
        "Из чаши в чашу, медленно, ни капли мимо. Пусть темп дня выглядит так же.",
        "Распределите силы на вторую половину дня: одно трудное дело, одно лёгкое и настоящий перерыв.",
        "Одна привычка забирает больше, чем даёт. Сегодня подходящий день, чтобы увидеть её настоящую цену.",
        "Какая привычка притворяется вашей опорой, хотя на самом деле давно держит вас на привязи?",
        "То, что держалось на честном слове, сегодня может рассыпаться — зато сразу станет видно надёжную опору.",
        "Заметив трещину, лучше проверить саму опору, а не спешить закрашивать поверхность.",
        "Свежий воздух после долгой ночи. День пройдёт легко, если остаться в тишине и не требовать от себя многого.",
        "Выпейте воды, откройте окно и дайте уставшему уму одно скромное, честное дело.",
        "День в полутонах: контуры кажутся больше, чем они есть. Проверяйте, прежде чем делать вывод.",
        "Не спорьте с тенью. Дождитесь утра или включите лампу и посмотрите сами.",
        "Простой день, в котором ничего не спрятано. Принимайте простое таким, какое оно есть.",
        "Скажите тёплое слово вслух. Предисловие ему не нужно.",
        "Старую главу стоит прочесть один раз, честно, и поставить на полку.",
        "Какой ответ вы составили в уме, но так и не отправили?",
        "Последний стежок, узелок на нити, полотно поднято к свету. Пришло время спокойно завершить начатое.",
        "Скажите себе вслух, какое важное дело вы сегодня довели до конца, и лишь потом переходите к новому.",
    ),
)
