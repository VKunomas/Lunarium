package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.TarotElementalDignity
import app.lunarium.domain.astronomy.TarotSpreadDynamics
import app.lunarium.domain.astronomy.TarotTrajectoryArc
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySpeechForm.ANTI_ADVICE as ANTI
import app.lunarium.domain.copy.CopySpeechForm.CONCRETE_IMAGE as IMG
import app.lunarium.domain.copy.CopySpeechForm.CONTRAST as CTR
import app.lunarium.domain.copy.CopySpeechForm.MICRO_ACTION as ACT
import app.lunarium.domain.copy.CopySpeechForm.OBSERVATION as OBS
import app.lunarium.domain.copy.CopySpeechForm.QUESTION as QST
import app.lunarium.domain.copy.CopyTags
import app.lunarium.domain.copy.CopyValence
import app.lunarium.domain.copy.CopyValence.CALM_ONLY as CALM
import app.lunarium.domain.copy.CopyValence.CRISIS_ONLY as CRISIS
import app.lunarium.domain.copy.MetaphorDomain
import app.lunarium.domain.copy.MetaphorDomain.ARCHITECTURE as ARCH
import app.lunarium.domain.copy.MetaphorDomain.CRAFT
import app.lunarium.domain.copy.MetaphorDomain.LIGHT
import app.lunarium.domain.copy.MetaphorDomain.MUSIC
import app.lunarium.domain.copy.MetaphorDomain.NATURE
import app.lunarium.domain.copy.MetaphorDomain.ROAD
import app.lunarium.domain.copy.MetaphorDomain.WATER

/**
 * Literary whole-sentence RU pools (Part A): Elemental Dignities and Small Cross modifiability.
 * Trajectory pools live in [LunarTarotSynthesisPoolsRuC] and are re-exported here.
 * Tags: CALM_ONLY marks soothing images, CRISIS_ONLY marks lines written for crisis branches,
 * `sup = true` marks lines that lean on the support (second) card.
 */
internal object LunarTarotSynthesisPoolsRuA {
    private fun v(
        id: String,
        form: CopySpeechForm,
        text: String,
        m: MetaphorDomain = MetaphorDomain.NONE,
        va: CopyValence = CopyValence.ANY,
        sup: Boolean = false,
    ) = TarotCopyVariant(id, CopyTags(form = form, valence = va, metaphor = m, leansOnSupport = sup), text)

    /** Small Cross: `$l` is the Support card element, `$r` is the Obstacle card element. */
    fun dignityCross(d: TarotSpreadDynamics): List<TarotCopyVariant> {
        val l = LunarTarotCopy.elementLabel(d.leftElement, AppLanguage.RU)
        val r = LunarTarotCopy.elementLabel(d.rightElement, AppLanguage.RU)
        return when (d.dignity) {
            TarotElementalDignity.SAME_ELEMENT -> listOf(
                v("dc_same_1", OBS, "Помощь и препятствие принадлежат одной стихии — $l: сила и сбой растут из одного корня."),
                v("dc_same_2", IMG, "Один и тот же нож режет хлеб и ранит руку: дело не в лезвии, а в руке.", m = CRAFT),
                v("dc_same_3", ANTI, "Гасить свою стихию целиком незачем: в ней же лежит и рабочий ресурс."),
                v("dc_same_4", ACT, "Разделите лист надвое: где эта черта помогает, а где уже мешает."),
                v("dc_same_5", CTR, "Сегодня эта черта выручает, а завтра подводит: решает мера, а не сама стихия."),
                v("dc_same_6", QST, "Где ваша сильная сторона перешла меру и начала работать против вас?"),
                v("dc_same_7", ANTI, "Не отвечайте на перекос ещё большим нажимом той же силы."),
                v("dc_same_8", OBS, "Сбой здесь не снаружи, а внутри одной привычки, и это упрощает работу."),
            )
            TarotElementalDignity.FRIENDLY_ACTIVE -> listOf(
                v("dc_fact_1", OBS, "$l и $r подгоняют друг друга: дело идёт быстрее, но и помеха разгорается так же быстро."),
                v("dc_fact_2", IMG, "Ветер раздувает огонь: тяга хорошая, пока в печи есть заслонка.", m = CRAFT),
                v("dc_fact_3", ANTI, "Подливать жара в спор сейчас лишнее: темп и так выше обычного."),
                v("dc_fact_4", ACT, "Направьте этот напор на одну задачу и отрежьте боковые ветки."),
                v("dc_fact_5", CTR, "Скорость здесь союзник в начале и противник в деталях."),
                v("dc_fact_6", QST, "Что из сделанного в спешке придётся переделывать через неделю?"),
                v("dc_fact_7", ANTI, "Не принимайте азарт за готовность: проверьте хотя бы одну мелочь."),
                v("dc_fact_8", IMG, "Попутный ветер ровный: можно ставить парус и не грести впустую.", m = WATER, va = CALM),
            )
            TarotElementalDignity.FRIENDLY_RECEPTIVE -> listOf(
                v("dc_frec_1", OBS, "$l и $r держат почву: здесь выигрывает выдержка, а не рывок."),
                v("dc_frec_2", IMG, "Связка похожа на тихую гавань: перемены идут медленно, и волной ничего не сносит.", m = WATER, va = CALM),
                v("dc_frec_3", ANTI, "Дёргать процесс ради скорого отклика не стоит: спешка собьёт уклад."),
                v("dc_frec_4", ACT, "Закройте один давний хвост тихо, без лишних объявлений."),
                v("dc_frec_5", CTR, "Медленно не значит слабо: устойчивость работает тише, но дольше."),
                v("dc_frec_6", QST, "Где вы торопите то, что созревает в своём темпе?"),
                v("dc_frec_7", IMG, "Вода уходит в землю не сразу, но доходит до корней.", m = NATURE, va = CALM),
                v("dc_frec_8", OBS, "Опасность этой пары — вязкость: терпение легко переходит в застой."),
            )
            TarotElementalDignity.CONTRARY_FIRE_WATER -> listOf(
                v("dc_cfw_1", OBS, "Огонь и Вода спорят: напор бьётся о живые чувства, и у каждой стороны своя правда."),
                v("dc_cfw_2", IMG, "Где жар встречает воду, встаёт пар, и за ним не видно дороги.", m = WATER),
                v("dc_cfw_3", ANTI, "Не жмите сильнее: сначала остудите тон, потом решайте."),
                v("dc_cfw_4", ACT, "Разведите разговор на два шага: сперва факт, затем чувство."),
                v("dc_cfw_5", CTR, "Чем сильнее давить, тем гуще туман: здесь выигрывает пауза, а не натиск."),
                v("dc_cfw_6", QST, "Что в этом споре факт, а что обида, которая просит быть услышанной?"),
                v("dc_cfw_7", ANTI, "Решать сгоряча сейчас значит выбирать вслепую."),
                v("dc_cfw_8", OBS, "У двух карт разный нрав: пока одна не уступит, дело стоит."),
            )
            TarotElementalDignity.CONTRARY_AIR_EARTH -> listOf(
                v("dc_cae_1", OBS, "Между замыслом и почвой зазор: план спорит с практикой."),
                v("dc_cae_2", IMG, "Чертёж ровный, а земля под ним неровная: фундамент придётся подгонять.", m = ARCH),
                v("dc_cae_3", ANTI, "Спорить теориями бесполезно: покажите пример на малом участке."),
                v("dc_cae_4", ACT, "Сведите спор к пробе: один день, один участок, один результат."),
                v("dc_cae_5", CTR, "Воздух предлагает идеи, Земля требует доказательств; правы обе, но по очереди."),
                v("dc_cae_6", QST, "Какая часть плана ещё ни разу не проверялась на деле?"),
                v("dc_cae_7", ANTI, "Не верьте гладкой схеме, пока её не потрогали руками."),
                v("dc_cae_8", OBS, "Трение здесь полезно: оно показывает, где замысел оторвался от земли."),
            )
            TarotElementalDignity.NEUTRAL_FIRE_EARTH -> listOf(
                v("dc_nfe_1", OBS, "Огонь и Земля не враждуют, но и не помогают друг другу сами: порыву нужна рамка."),
                v("dc_nfe_2", IMG, "Жар и форма для литья: без формы металл растечётся, без жара не потечёт вовсе.", m = CRAFT),
                v("dc_nfe_3", ANTI, "Противопоставлять пыл и расчёт незачем: дайте им общий план."),
                v("dc_nfe_4", ACT, "Закрепите порыв коротким сроком и понятным первым результатом."),
                v("dc_nfe_5", CTR, "Пыл даёт начало, расчёт доводит до конца; по отдельности они дело не закроют."),
                v("dc_nfe_6", QST, "Какой срок и какая точка сдачи превратят запал в результат?"),
                v("dc_nfe_7", ANTI, "Не ждите от этой пары ни чуда, ни вражды: всё решает обычный труд."),
                v("dc_nfe_8", OBS, "$l и $r разгоняются медленно, зато редко ломаются."),
            )
            TarotElementalDignity.NEUTRAL_WATER_AIR -> listOf(
                v("dc_nwa_1", OBS, "Вода и Воздух делят роли: чувство замечает, ум проверяет."),
                v("dc_nwa_2", IMG, "Ветер над водой: рябь на поверхности видна, а глубина остаётся на месте.", m = WATER),
                v("dc_nwa_3", ANTI, "Подменять отклик логикой так же опасно, как выдавать догадку за факт."),
                v("dc_nwa_4", ACT, "Запишите две строки: что чувствуете и что доказано."),
                v("dc_nwa_5", CTR, "Ощущение говорит раньше довода, но довод дольше держит решение."),
                v("dc_nwa_6", QST, "Какое ощущение сегодня просит проверки, а не веры на слово?"),
                v("dc_nwa_7", ANTI, "Спорить с собственным ощущением бессмысленно: просто проверьте его."),
                v("dc_nwa_8", OBS, "$l и $r не мешают друг другу, но и не толкают: движение задаёте вы."),
            )
        }
    }

    /**
     * Three-card spreads: `$l`/`$r` are the first two cards. [axisLabel] only selects how the
     * pair is named (two paths, two sides, or the first two cards); it is never printed verbatim.
     */
    fun dignityThreeCard(d: TarotSpreadDynamics, axisLabel: String): List<TarotCopyVariant> {
        val l = LunarTarotCopy.elementLabel(d.leftElement, AppLanguage.RU)
        val r = LunarTarotCopy.elementLabel(d.rightElement, AppLanguage.RU)
        val pairCap = when {
            axisLabel.contains("Путь А") -> "Оба пути"
            axisLabel.contains("сторона") -> "Обе стороны"
            else -> "Две первые карты"
        }
        return when (d.dignity) {
            TarotElementalDignity.SAME_ELEMENT -> listOf(
                v("d3_same_1", OBS, "$pairCap стоят в одной стихии — $l: силы сходятся в один поток."),
                v("d3_same_2", IMG, "Две ноты одного лада звучат в унисон: тон плотный, но без оттенков.", m = MUSIC),
                v("d3_same_3", ANTI, "Удваивать нажим одной стихии не стоит: перебор здесь ближе, чем кажется."),
                v("d3_same_4", ACT, "Найдите, где эта стихия перегибает, и уберите оттуда одно усилие."),
                v("d3_same_5", CTR, "Единство даёт силу, но лишает выбора: всё окрашено в один цвет."),
                v("d3_same_6", QST, "Куда утекает лишняя сила, если её некому уравновесить?"),
                v("d3_same_7", ANTI, "Не принимайте согласие двух карт за гарантию: это один голос, повторённый дважды."),
                v("d3_same_8", IMG, "Река без порогов течёт быстро и ровно, пока русло не сузится.", m = WATER, va = CALM),
            )
            TarotElementalDignity.FRIENDLY_ACTIVE -> listOf(
                v("d3_fact_1", OBS, "$l и $r подталкивают друг друга: замысел ускоряется сам."),
                v("d3_fact_2", IMG, "Попутный ветер в парусах: сцена меняется быстро и легко.", m = WATER, va = CALM),
                v("d3_fact_3", ANTI, "Бросать руль на разгоне опасно: детали сейчас видны хуже всего."),
                v("d3_fact_4", ACT, "Выберите одно направление и отдайте ему весь напор этой пары."),
                v("d3_fact_5", CTR, "Тяги хватает, тормозов почти нет — в этом и подарок, и риск."),
                v("d3_fact_6", QST, "Какой главный шаг стоит сделать, пока тяга ещё свежа?"),
                v("d3_fact_7", ANTI, "Не путайте скорость с направлением: быстро ещё не значит туда."),
                v("d3_fact_8", IMG, "Сухая трава вспыхивает от искры: удобно для старта, опасно для всего поля.", m = NATURE),
            )
            TarotElementalDignity.FRIENDLY_RECEPTIVE -> listOf(
                v("d3_frec_1", OBS, "$l и $r родственны: перемены здесь идут медленно и вглубь."),
                v("d3_frec_2", IMG, "Кладка схвачена раствором: качка гасится, стены держат.", m = ARCH, va = CALM),
                v("d3_frec_3", ANTI, "Ломать устойчивый темп ради резкого эффекта нет смысла."),
                v("d3_frec_4", ACT, "Закрепите одну вещь, которая уже работает, и не трогайте остальное."),
                v("d3_frec_5", CTR, "Мягкость этой пары и держит, и вязнет: устойчивость легко переходит в застой."),
                v("d3_frec_6", QST, "Что уже сложилось и требует закрепления, а не переделки?"),
                v("d3_frec_7", ANTI, "Пока вода впитывается, не перекапывайте землю: ответ придёт снизу.", m = NATURE),
                v("d3_frec_8", IMG, "Глина держит форму, только если её не торопить.", m = CRAFT),
            )
            TarotElementalDignity.CONTRARY_FIRE_WATER -> listOf(
                v("d3_cfw_1", OBS, "Огонь и Вода тянут линию в разные стороны: лёгкого согласия здесь нет."),
                v("d3_cfw_2", IMG, "Столкновение жара и воды даёт резкий пар, за которым ничего не разглядеть.", m = WATER),
                v("d3_cfw_3", ANTI, "Не решайте всё сгоряча: накал проходит, а сказанное остаётся."),
                v("d3_cfw_4", ACT, "Дайте накалу спасть до утра и вернитесь к вопросу с одним фактом."),
                v("d3_cfw_5", CTR, "Одна карта зовёт действовать, другая прочувствовать; правы обе, но не одновременно."),
                v("d3_cfw_6", QST, "Какое решение хочется принять сгоряча — и выдержит ли оно утро?"),
                v("d3_cfw_7", ANTI, "Гасить чувство доводами бесполезно: пар от этого только гуще."),
                v("d3_cfw_8", OBS, "$pairCap говорят на разных языках, и переводчиком здесь служит время."),
            )
            TarotElementalDignity.CONTRARY_AIR_EARTH -> listOf(
                v("d3_cae_1", OBS, "Воздух и Земля делят расклад: замысел на одной стороне, факты на другой."),
                v("d3_cae_2", IMG, "План на бумаге спорит с дорогой: верить стоит тому, что под ногами.", m = ROAD),
                v("d3_cae_3", ANTI, "Верить словам без проверки сейчас рано."),
                v("d3_cae_4", ACT, "Проверьте разногласие коротким тестом: один день, одна мерка."),
                v("d3_cae_5", CTR, "Слова здесь быстрее дел, а дела весомее слов."),
                v("d3_cae_6", QST, "Что из обещанного уже подтверждено поступком?"),
                v("d3_cae_7", ANTI, "Спор в теории ничего не решит: дайте слово делу."),
                v("d3_cae_8", OBS, "$pairCap расходятся не в целях, а в способе: идея против практики."),
            )
            TarotElementalDignity.NEUTRAL_FIRE_EARTH -> listOf(
                v("d3_nfe_1", OBS, "Огонь и Земля не мешают друг другу: напор встречает простой расчёт."),
                v("d3_nfe_2", IMG, "Мотор на прочной раме: шума мало, ход надёжный.", m = CRAFT, va = CALM),
                v("d3_nfe_3", ANTI, "Ждать вдохновения не нужно: здесь работает расписание."),
                v("d3_nfe_4", ACT, "Переведите порыв в шаг, который можно проверить к вечеру."),
                v("d3_nfe_5", CTR, "Блеска в этой паре мало, надёжности много."),
                v("d3_nfe_6", QST, "Какой измеримый шаг на один день вырастет из этого порыва?"),
                v("d3_nfe_7", IMG, "Горячий металл куют на наковальне: жару нужна твёрдая основа.", m = CRAFT),
                v("d3_nfe_8", OBS, "$pairCap дополняют друг друга, если им дать общую цель."),
            )
            TarotElementalDignity.NEUTRAL_WATER_AIR -> listOf(
                v("d3_nwa_1", OBS, "Вода и Воздух уравновешивают друг друга: отклик и трезвый довод."),
                v("d3_nwa_2", IMG, "Два берега и река между ними: мост придётся строить вам.", m = ARCH),
                v("d3_nwa_3", ANTI, "Не выдавайте догадку за факт, даже если она звучит уверенно."),
                v("d3_nwa_4", ACT, "Сверьте живую реакцию со списком фактов и отметьте, где они расходятся."),
                v("d3_nwa_5", CTR, "Чувство подсказывает куда, довод подсказывает как; врозь они сбиваются."),
                v("d3_nwa_6", QST, "Где вы прячете чувство за доводами — или доводы за чувством?"),
                v("d3_nwa_7", OBS, "$pairCap не спорят, но и сами не держатся вместе: нужен общий знаменатель."),
                v("d3_nwa_8", IMG, "Облако отражается в озере: картинка ясна, пока ветер не тронет воду.", m = WATER, va = CALM),
            )
        }
    }

    fun trajectoryCross(arc: TarotTrajectoryArc): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsRuC.trajectoryCross(arc)

    fun trajectoryThreeCard(arc: TarotTrajectoryArc): List<TarotCopyVariant> =
        LunarTarotSynthesisPoolsRuC.trajectoryThreeCard(arc)

    /** Crisis branches stay honest and still give one sober action; no forced «не приговор». */
    fun modifiabilityCross(d: TarotSpreadDynamics): List<TarotCopyVariant> = when {
        d.trajectory == TarotTrajectoryArc.INTO_TRIAL || d.trajectory == TarotTrajectoryArc.PROLONGED_RUPTURE -> listOf(
            v("mc_cr_1", OBS, "Последняя карта честно показывает цену бездействия, а не готовый финал."),
            v("mc_cr_2", IMG, "Трещина в плотине сама не затянется: чинить её придётся до паводка.", m = WATER),
            v("mc_cr_3", ANTI, "Не отмахивайтесь от последней карты: это предупреждение, а не страшилка."),
            v("mc_cr_4", ACT, "Укрепите то, что держит, и смените ход, который явно не работает.", sup = true),
            v("mc_cr_5", CTR, "Финал тяжёлый, но не запечатан: меру потерь ещё можно изменить, если начать сейчас.", va = CRISIS),
            v("mc_cr_6", QST, "Что ещё в ваших руках, если перелом уже начался?"),
            v("mc_cr_7", ANTI, "Ждать, что перелом рассосётся сам, нельзя: время работает против.", va = CRISIS),
            v("mc_cr_8", ACT, "Выберите одно действие, которое уменьшит ущерб уже на этой неделе."),
        )
        d.endTurned -> listOf(
            v("mc_et_1", OBS, "Перевёрнутая последняя карта говорит, что финал ещё подвижен."),
            v("mc_et_2", IMG, "Финал пока сырой слепок, и форму ещё можно поправить.", m = CRAFT),
            v("mc_et_3", ANTI, "Замирать перед этой картой рано, пока препятствие не снято."),
            v("mc_et_4", ACT, "Уберите главное препятствие и через неделю посмотрите на расклад заново."),
            v("mc_et_5", CTR, "Исход перевёрнут, а значит, не закреплён: то, что мешает сегодня, можно убрать завтра."),
            v("mc_et_6", QST, "Какая одна помеха, если её снять, развернёт последнюю карту?"),
            v("mc_et_7", ANTI, "Не читайте перевёрнутый исход как окончательный."),
            v("mc_et_8", OBS, "Перевёрнутый финал говорит о задержке или сбое, а не о закрытой двери."),
        )
        d.startTurned -> listOf(
            v("mc_st_1", OBS, "Пока суть перевёрнута, финал зависит от того, как распутается корень."),
            v("mc_st_2", IMG, "Последняя карта как тень перевёрнутой первой: сдвиньте источник, и тень сместится.", m = LIGHT),
            v("mc_st_3", ANTI, "Спешить с выводом вредно: финал перепишется, как только сдвинется начало."),
            v("mc_st_4", ACT, "Распутайте первую карту, и четвёртая перестроится вслед за ней."),
            v("mc_st_5", CTR, "Корень спрятан в начале, а отражается в конце."),
            v("mc_st_6", QST, "Что в исходной задаче сформулировано неверно?"),
            v("mc_st_7", ANTI, "Чинить последствия, оставив причину, значит ходить по кругу."),
            v("mc_st_8", OBS, "Корень вопроса ещё перевёрнут, поэтому и вывод пока нетвёрдый."),
        )
        else -> listOf(
            v("mc_sd_1", OBS, "Четвёртая карта показывает вероятный исход нынешнего курса, а не обязательный."),
            v("mc_sd_2", IMG, "Это стрелка компаса при нынешней скорости: смените курс, и сменится она.", m = ROAD),
            v("mc_sd_3", ANTI, "Бросать руль на полдороге рано: курс держится, пока его держат."),
            v("mc_sd_4", ACT, "Опирайтесь на вторую карту, чтобы закрепить этот сдвиг.", sup = true),
            v("mc_sd_5", CTR, "Финал читается ясно, но держится, только пока не меняется ход."),
            v("mc_sd_6", QST, "Что нужно сохранить, чтобы исход сбылся, а что лучше изменить?"),
            v("mc_sd_7", ANTI, "Не считайте этот исход гарантией: он лишь продолжение сегодняшних шагов."),
            v("mc_sd_8", IMG, "Дорога ведёт туда, куда смотрят ноги: если направление нравится, держите шаг.", m = ROAD, va = CALM),
        )
    }
}
