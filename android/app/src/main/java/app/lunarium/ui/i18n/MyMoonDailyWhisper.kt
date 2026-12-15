package app.lunarium.ui.i18n

object MyMoonDailyWhisper {
    private const val MS_PER_DAY = 86_400_000L

    private val RU_TIERS: List<List<String>> = listOf(
        listOf(
            "Сегодня на небе зеркальная тень вашей Луны — хороший день для тишины и смелых мечтаний.",
            "Луна сейчас в другом настроении, а значит, принесёт свежий взгляд на привычные дела.",
            "Необычный контраст фаз: позвольте себе сделать что-то не по расписанию.",
            "Далёкая фаза зовёт не спешить и оставить место приятным случайностям.",
        ),
        listOf(
            "Лёгкая искра новизны в воздухе — сегодня легко поменять угол зрения и улыбнуться.",
            "Небо слегка дразнит переменами: маленькая прогулка под звёздами всё расставит по местам.",
            "Фазы только присматриваются друг к другу — берите от дня только то, что радует.",
            "Хороший момент отпустить лишнюю суету и прислушаться к своим тихим идеям.",
        ),
        listOf(
            "Между вашей Луной и сегодняшней — мягкое равновесие, как тёплый разговор в сумерках.",
            "Половина пути к полному созвучию: доверьтесь спокойному ритму и не торопите события.",
            "День держит гармоничный баланс между делом и мечтой — хватит сил и на то, и на другое.",
            "Свет на небе делится пополам, подсказывая выбирать золотую середину.",
        ),
        listOf(
            "Небо сегодня на вашей волне — задуманное складывается удивительно гладко.",
            "Ваша лунная нота звучит особенно ясно: смело делитесь теплом с теми, кто рядом.",
            "Почти родной свет над горизонтом — интуиция сегодня подсказывает вернее любых карт.",
            "Приятное совпадение ритмов: маленькие знаки дня работают в вашу пользу.",
        ),
        listOf(
            "Ваша Луна почти один в один с сегодняшней — редкий день, когда можно загадать смелое желание.",
            "Чистое созвучие с небом: будьте внимательны к хорошим предчувствиям, они не случайны.",
            "Сегодня Луна светится почти так же, как в ваш день — ваш внутренний компас настроен идеально.",
            "Почти полное лунное эхо: звёзды мягко подмигивают вашим самым тёплым планам.",
        ),
    )

    private val EN_TIERS: List<List<String>> = listOf(
        listOf(
            "Tonight wears the mirror image of your birth Moon — a gentle day for quiet wonder.",
            "A contrasting phase overhead invites a fresh perspective on ordinary routines.",
            "Opposite lights bring playful surprises; leave a little room in your plans today.",
            "A distant phase whispers to slow down and let serendipity take the scenic route.",
        ),
        listOf(
            "A faint spark of novelty is in the air — easy to shift gears and smile at something small.",
            "The sky nudges toward gentle change; an unhurried evening walk will clear the mind.",
            "Your rhythms are nodding from afar — keep only what feels light and effortless today.",
            "A calm invitation to set busywork aside and follow a quiet curiosity.",
        ),
        listOf(
            "Halfway in tune with tonight's sky — a steady balance between action and daydreaming.",
            "Your birth Moon and tonight's phase meet in the middle like an easy dusk conversation.",
            "A poised lunar rhythm today: no need to rush what is already unfolding nicely.",
            "Light and shadow share the stage evenly, favouring thoughtful, unhurried choices.",
        ),
        listOf(
            "Tonight's Moon hums along on your wavelength — small plans click together smoothly.",
            "A familiar glow overhead sharpens your intuition more than any checklist could.",
            "Close lunar harmony today: a warm word or gesture travels farther than you expect.",
            "The sky leans kindly in your favour — notice the quiet green lights along the way.",
        ),
        listOf(
            "Tonight mirrors your birth Moon almost to the curve — a rare moment for a bold wish.",
            "Near-perfect lunar resonance: trust those bright hunches, they know the way.",
            "Your personal Moon and tonight's sky shine in unison — your inner compass is spot on.",
            "An unmistakable celestial echo overhead; the night quietly applauds your favourite plans.",
        ),
    )

    fun pickWhisper(
        lang: AppLanguage,
        similarityPercent: Int,
        todayEpochMillis: Long = System.currentTimeMillis(),
        birthNoonMillis: Long,
    ): String {
        val tier = (similarityPercent.coerceIn(0, 100) / 20).coerceIn(0, 4)
        val dayIndex = floorDiv(todayEpochMillis, MS_PER_DAY)
        val birthDay = floorDiv(birthNoonMillis, MS_PER_DAY)
        val idx = (((dayIndex + birthDay) % 4L + 4L) % 4L).toInt()
        val tiers = if (lang == AppLanguage.RU) RU_TIERS else EN_TIERS
        return tiers[tier][idx]
    }

    private fun floorDiv(a: Long, b: Long): Long {
        var q = a / b
        if ((a xor b) < 0L && q * b != a) q -= 1L
        return q
    }
}
