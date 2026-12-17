package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.TarotCardMeta
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics

internal object LunarTarotSpreadCopyRu {
    fun voiceFramingLead(voice: GuidanceVoice, gender: ProfileGender, isTurned: Boolean): String = when (voice) {
        GuidanceVoice.PRECISE -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Точный фокус: обращённая грань указывает, где вы сдерживаете собственный импульс."
            isTurned && gender == ProfileGender.MALE -> "Точный фокус: обращённая грань подсвечивает скрытое трение внутри привычного шага."
            isTurned -> "Точный фокус: обращённая грань переводит энергию карты во внутреннюю проверку."
            gender == ProfileGender.FEMALE -> "Точный фокус: прямая линия карты опирается на вашу наблюдательность и ясность границ."
            gender == ProfileGender.MALE -> "Точный фокус: прямая линия карты задаёт трезвый ориентир без лишнего шума."
            else -> "Точный фокус: ключевой вектор дня без прикрас."
        }
        GuidanceVoice.WARM -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Тёплое напоминание: обращённая грань не спорит с вами, а бережно зовёт замедлиться."
            isTurned && gender == ProfileGender.MALE -> "Тёплое напоминание: обращённая грань просит снять лишнее давление и свериться с собой."
            isTurned -> "Тёплое напоминание: обращённая грань приглашает к спокойному внутреннему диалогу."
            gender == ProfileGender.FEMALE -> "Тёплое напоминание: сегодня можно опираться на мягкую силу и чуткость к себе."
            gender == ProfileGender.MALE -> "Тёплое напоминание: дайте себе спокойный темп и опору на живой смысл дня."
            else -> "Тёплое напоминание: карта поддерживает бережный и ясный шаг."
        }
        GuidanceVoice.FOCUSED -> when {
            isTurned && gender == ProfileGender.FEMALE -> "Собранный вектор: обращённая грань просит закрыть утечку внимания до активных шагов."
            isTurned && gender == ProfileGender.MALE -> "Собранный вектор: обращённая грань требует убрать лишнее трение и сузить задачу."
            isTurned -> "Собранный вектор: обращённая грань указывает на внутренний узел, который важно развязать первым."
            gender == ProfileGender.FEMALE -> "Собранный вектор: ваша ясность и точный ритм сразу переводят смысл карты в дело."
            gender == ProfileGender.MALE -> "Собранный вектор: переводите смысл карты в один измеримый шаг прямо сейчас."
            else -> "Собранный вектор: главный фокус момента собран в одном действии."
        }
    }

    fun underTodaysMoon(refraction: TarotRefractionResult): String {
        val waveRu = when (refraction.lunarWave) {
            TarotLunarWave.NEW_SEEDING -> "Волна посева"
            TarotLunarWave.WAXING_BUILDING -> "Волна роста"
            TarotLunarWave.FULL_ILLUMINATION -> "Пик полнолунного света"
            TarotLunarWave.WANING_RELEASE -> "Волна очищения и отпускания"
        }
        val affinityCue = if (refraction.waveMatchesAffinity) {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "архетип и лунная волна идут в одном ключе"
                TarotReadingStyle.CLASSICAL -> "традиционная символика карты естественно звучит в унисон с фазой"
            }
        } else {
            when (refraction.readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> "карта вносит полезный психологический противовес фону цикла"
                TarotReadingStyle.CLASSICAL -> "символ карты выступает тонким контрапунктом к текущей фазе"
            }
        }
        val resonanceCue = when {
            refraction.resonancePercent >= 70 -> "высокий резонанс ${refraction.resonancePercent}%"
            refraction.resonancePercent >= 40 -> "умеренный резонанс ${refraction.resonancePercent}%"
            else -> "тихий фоновый отклик ${refraction.resonancePercent}%"
        }
        val voiceAction = when (refraction.voice) {
            GuidanceVoice.PRECISE -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "проверьте, где вы устали соответствовать чужим ожиданиям" else "доверяйте точному различению нюансов"
                ProfileGender.MALE -> if (refraction.isTurned) "отделите реальную задачу от внутреннего сопротивления" else "опирайтесь на проверяемые факты и ясный порядок"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "сверьте внутренний мотив перед решением" else "держите прямой фокус на сути"
            }
            GuidanceVoice.WARM -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "подарите себе мягкую паузу без самокритики" else "идите в комфортном и тёплом темпе"
                ProfileGender.MALE -> if (refraction.isTurned) "сбавьте внутренний нажим и дайте мыслям улечься" else "берегите ровное дыхание в диалогах и делах"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "выберите щадящий режим без спешки" else "двигайтесь бережно и последовательно"
            }
            GuidanceVoice.FOCUSED -> when (refraction.gender) {
                ProfileGender.FEMALE -> if (refraction.isTurned) "уберите лишний шум и оставьте одну приоритетную опору" else "направьте ресурс в ключевой шаг дня"
                ProfileGender.MALE -> if (refraction.isTurned) "сократите распыление и закройте один зависший узел" else "зафиксируйте главный результат в ближайшем окне"
                ProfileGender.UNSPECIFIED -> if (refraction.isTurned) "сначала расчистите фокус, затем действуйте" else "выберите один точный шаг и доведите его до точки"
            }
        }
        return "$waveRu · ${refraction.lunarDay}-й лунный день ($resonanceCue): $affinityCue — $voiceAction."
    }

    fun stateOverlay(
        calibration: LunarCalibrationSnapshot,
        card: TarotCardMeta,
        voice: GuidanceVoice,
        gender: ProfileGender,
        isTurned: Boolean,
    ): String {
        val elemRu = when (card.element) {
            TarotElement.FIRE -> "стихия Огня"
            TarotElement.WATER -> "стихия Воды"
            TarotElement.AIR -> "стихия Воздуха"
            TarotElement.EARTH -> "стихия Земли"
        }
        val stateCore = when (calibration.stateTag) {
            CalibrationStateTag.ENERGIZED -> "на подъёме $elemRu легко превращает запал в дело, если не распылиться на лишнее"
            CalibrationStateTag.STEADY -> "в ровном состоянии $elemRu закрепляет устойчивость без скачков"
            CalibrationStateTag.LOW_ENERGY -> "при нехватке сил $elemRu просит микрошагов и бережной экономии ресурса"
            CalibrationStateTag.STUCK -> "в застое и откладывании $elemRu предлагает снять перфекционизм и сдвинуть один черновой фрагмент"
            CalibrationStateTag.ANXIOUS -> "при тревожном шуме $elemRu возвращает опору в ясные границы и дыхание"
            CalibrationStateTag.CONFLICT -> "в зоне конфликта и обиды $elemRu помогает отделить личную боль от сути разговора"
            CalibrationStateTag.UNCERTAIN -> "в тумане неопределённости $elemRu даёт один проверяемый ориентир на ближайший шаг"
        }
        val lensTail = when (voice) {
            GuidanceVoice.PRECISE -> if (isTurned) "Обращённый ракурс подчёркивает внутренний тормоз" else "Прямой ракурс даёт чистую точку опоры"
            GuidanceVoice.WARM -> if (isTurned) "Обращённый разворот приглашает к доброте к себе" else "Прямая грань мягко поддерживает ваш темп"
            GuidanceVoice.FOCUSED -> if (isTurned) "Обращённый вектор требует сначала снять помеху" else "Прямой вектор переводит настрой в действие"
        }
        val genderCue = when (gender) {
            ProfileGender.FEMALE -> if (isTurned) " — берегите свою чувствительность" else " — опирайтесь на внутреннее согласие"
            ProfileGender.MALE -> if (isTurned) " — не давите на задачу силой" else " — держите ясный курс"
            ProfileGender.UNSPECIFIED -> ""
        }
        return "$stateCore. $lensTail$genderCue."
    }

    fun spreadSynthesis(reading: TarotSpreadReading, gender: ProfileGender): String {
        val cardPairs = reading.cards.joinToString(", ") { drawn ->
            val title = LunarTarotCopy.arcana(drawn.arcanaIndex, AppLanguage.RU).title
            val slot = LunarTarotCopy.slotLabel(drawn.slotKey, AppLanguage.RU)
            val turnMark = if (drawn.isTurned) " (обр.)" else ""
            "$slot — $title$turnMark"
        }
        val patternLine = when (reading.pattern) {
            TarotSpreadPattern.SINGLE_ANCHOR -> "Одна карта держит фокус без лишнего шума"
            TarotSpreadPattern.ELEMENTAL_HARMONY -> "Все карты принадлежат одной стихии — поток складывается цельно"
            TarotSpreadPattern.CREATIVE_TENSION -> "Стихии спорят между собой, приглашая соединить разные стороны задачи"
            TarotSpreadPattern.INWARD_REFLECTION -> "Преобладают обращённые грани — главный сдвиг зреет внутри"
            TarotSpreadPattern.LUNAR_CONVERGENCE -> "Расклад резонирует с текущей лунной волной и усиливает её ритм"
        }
        val styleNote = when (reading.readingStyle) {
            TarotReadingStyle.ARCHETYPAL -> "Через призму психологии образы показывают ваш текущий способ выбора"
            TarotReadingStyle.CLASSICAL -> "В классическом прочтении символы связывают замысел с порядком времени"
        }
        val voiceTail = when (reading.voice) {
            GuidanceVoice.PRECISE -> "Вывод: проверьте факты и уберите лишнее."
            GuidanceVoice.WARM -> "Вывод: выберите бережный, живой шаг без самопринуждения."
            GuidanceVoice.FOCUSED -> "Вывод: соберите решение в один конкретный поступок."
        }
        val stateNote = reading.calibrationState?.let {
            val st = LunarTarotCopy.calibrationStateShortLabel(it, AppLanguage.RU).lowercase()
            " С учётом состояния «$st» не форсируйте темп."
        }.orEmpty()
        val genderNote = when (gender) {
            ProfileGender.FEMALE -> " Прислушайтесь к тому, где в раскладе откликается внутренняя уверенность."
            ProfileGender.MALE -> " Проверьте, какой из шагов в раскладе даёт самую прочную опору."
            ProfileGender.UNSPECIFIED -> ""
        }
        val elemRu = LunarTarotCopy.elementLabel(reading.dominantElement, AppLanguage.RU).lowercase()
        val waveRu = LunarTarotCopy.lunarWaveLabel(reading.lunarWave, AppLanguage.RU).lowercase()
        return "В раскладе ($waveRu, стихия $elemRu): $cardPairs. $patternLine. $styleNote.$stateNote$genderNote $voiceTail"
    }

    fun synodicInsight(analytics: TarotSynodicAnalytics, voice: GuidanceVoice): String {
        if (analytics.totalEntries == 0) {
            return when (voice) {
                GuidanceVoice.PRECISE -> "В этом лунном цикле пока нет сохранённых карт — первая фиксация задаст базовую линию наблюдений."
                GuidanceVoice.WARM -> "Зеркало текущего цикла ещё чистое: сохраните первый Аркан дня, чтобы увидеть свой ритм."
                GuidanceVoice.FOCUSED -> "Записей за цикл пока 0 — добавьте первую карту дня или расклад для трекинга."
            }
        }
        val topText = if (analytics.topArcana.isNotEmpty()) {
            analytics.topArcana.joinToString(", ") { (idx, cnt) ->
                "${LunarTarotCopy.arcana(idx, AppLanguage.RU).title} ($cnt×)"
            }
        } else "без повторов"
        val elemText = analytics.dominantElement?.let {
            LunarTarotCopy.elementLabel(it, AppLanguage.RU).lowercase()
        } ?: "смешанная"
        val stateLink = analytics.stateTopArcana.entries.firstOrNull()?.let { (st, idx) ->
            " При состоянии «${LunarTarotCopy.calibrationStateShortLabel(st, AppLanguage.RU)}» чаще выпадает «${LunarTarotCopy.arcana(idx, AppLanguage.RU).title}»."
        }.orEmpty()
        val split = "рост ${analytics.waxingCount} / убывание ${analytics.waningCount}"
        val resLine = "отклик ${analytics.resonatedCount} «срезонировало», ${analytics.differentCount} «иначе» из ${analytics.totalEntries}"
        return when (voice) {
            GuidanceVoice.PRECISE -> "Цикл (${analytics.totalEntries} зап., $split): частые арканы — $topText; ведущая стихия — $elemText; $resLine.$stateLink"
            GuidanceVoice.WARM -> "Ваш узор цикла ($split): рядом чаще всего звучали $topText в стихии $elemText ($resLine).$stateLink"
            GuidanceVoice.FOCUSED -> "Сводка цикла ($split): топ-арканы $topText, фокус стихии — $elemText, $resLine.$stateLink"
        }
    }
}
