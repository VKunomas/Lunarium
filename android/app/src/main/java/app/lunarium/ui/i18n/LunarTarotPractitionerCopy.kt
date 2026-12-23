package app.lunarium.ui.i18n

/**
 * Shared RU/EN practitioner copy and D-13-safe compact labels for Tarot Hall.
 * Kept separate from `LunarTarotCopy.kt` to preserve file-size limits.
 */
object LunarTarotPractitionerCopy {
    private fun pick(lang: AppLanguage, ru: String, en: String): String =
        if (lang == AppLanguage.RU) ru else en

    private fun daysWordRu(days: Int): String {
        val abs = if (days < 0) -days else days
        val mod100 = abs % 100
        if (mod100 in 11..14) return "дней"
        return when (abs % 10) {
            1 -> "день"
            2, 3, 4 -> "дня"
            else -> "дней"
        }
    }

    private fun daysWordEn(days: Int): String = if (days == 1 || days == -1) "day" else "days"

    // Deck source switcher & physical deck flow
    fun deckDigitalLabel(lang: AppLanguage): String =
        pick(lang, "В приложении", "In-app deck")

    fun deckPhysicalLabel(lang: AppLanguage): String =
        pick(lang, "Своя колода", "My deck")

    fun physicalDeckBadge(lang: AppLanguage): String =
        pick(lang, "Своя колода", "Own deck")

    fun physicalDeckHint(lang: AppLanguage): String =
        pick(
            lang,
            "Отметьте выпавшие Старшие Арканы и их положение",
            "Mark the drawn Major Arcana and orientation",
        )

    fun slotPickerPrompt(slotLabel: String, lang: AppLanguage): String =
        pick(lang, "Карта для позиции «$slotLabel»", "Card for \"$slotLabel\"")

    fun selectArcanaTitle(lang: AppLanguage): String =
        pick(lang, "Выбор Аркана", "Choose Arcana")

    fun uprightShort(lang: AppLanguage): String =
        pick(lang, "Прямая", "Upright")

    fun turnedShort(lang: AppLanguage): String =
        pick(lang, "Перевёрнута", "Reversed")

    fun alreadyPickedBadge(lang: AppLanguage): String =
        pick(lang, "В раскладе", "In spread")

    fun buildSpreadAction(lang: AppLanguage): String =
        pick(lang, "Показать расклад", "Read spread")

    fun clearSelectionAction(lang: AppLanguage): String =
        pick(lang, "Сбросить", "Clear")

    fun slotEmptyLabel(lang: AppLanguage): String =
        pick(lang, "Выбрать карту", "Pick card")

    fun changeCardAction(lang: AppLanguage): String =
        pick(lang, "Заменить", "Change")

    // Manual 180-degree card flip on spread table
    fun flipCardAction(lang: AppLanguage): String =
        pick(lang, "Развернуть 180°", "Flip 180°")

    fun flipCardShort(lang: AppLanguage): String =
        pick(lang, "180°", "180°")

    fun flipCardContentDesc(cardTitle: String, isTurned: Boolean, lang: AppLanguage): String =
        if (isTurned) {
            pick(lang, "Повернуть «$cardTitle» прямо", "Turn \"$cardTitle\" upright")
        } else {
            pick(lang, "Развернуть «$cardTitle» на 180°", "Flip \"$cardTitle\" 180°")
        }

    fun flipCardHint(lang: AppLanguage): String =
        pick(
            lang,
            "Нажмите 180° на карте, чтобы сменить её положение",
            "Tap 180° on a card to flip its orientation",
        )

    // Retrospective outcome & quiet 14-day prompt
    fun outcomeFieldTitle(lang: AppLanguage): String =
        pick(lang, "Как развернулось на самом деле", "How it actually unfolded")

    fun outcomePlaceholder(lang: AppLanguage): String =
        pick(lang, "Запишите короткий итог событий", "Write a short note on what happened")

    fun outcomeSaveAction(lang: AppLanguage): String =
        pick(lang, "Сохранить итог", "Save outcome")

    fun outcomeSavedLabel(lang: AppLanguage): String =
        pick(lang, "Итог записан", "Outcome saved")

    fun outcomeEditAction(lang: AppLanguage): String =
        pick(lang, "Дополнить итог", "Edit outcome")

    fun retrospectiveBannerTitle(lang: AppLanguage): String =
        pick(lang, "Итог спустя время", "Time to look back")

    fun retrospectiveBannerBody(spreadTitle: String, ageDays: Int, lang: AppLanguage): String =
        pick(
            lang,
            "Расклад «$spreadTitle» был $ageDays ${daysWordRu(ageDays)} назад. Отметьте, что сбылось.",
            "\"$spreadTitle\" was $ageDays ${daysWordEn(ageDays)} ago. Note how it unfolded.",
        )

    fun retrospectiveOpenAction(lang: AppLanguage): String =
        pick(lang, "Записать итог", "Note outcome")

    fun retrospectiveDismissAction(lang: AppLanguage): String =
        pick(lang, "Не сейчас", "Later")

    // D-13 compact action labels (<= 16 chars)
    fun saveToMirrorShort(lang: AppLanguage): String =
        pick(lang, "В Зеркало", "To Mirror")

    fun shareShort(lang: AppLanguage): String =
        pick(lang, "Поделиться", "Share")

    fun saveCardShort(lang: AppLanguage): String =
        pick(lang, "В галерею", "Save PNG")

    fun newSpreadShort(lang: AppLanguage): String =
        pick(lang, "Новый", "New")

    fun resonatedShort(lang: AppLanguage): String =
        pick(lang, "Откликнулось", "Resonated")

    fun shiftedShort(lang: AppLanguage): String =
        pick(lang, "Иначе", "Different")

    // Settings, 180° daily, own card & open-in-Mirror UX copy
    fun settingsTitle(lang: AppLanguage): String =
        pick(lang, "Настройки Таро", "Tarot settings")

    fun settingsActionDesc(lang: AppLanguage): String =
        pick(lang, "Настройки Таро", "Tarot settings")

    fun readingStyleSectionTitle(lang: AppLanguage): String =
        pick(lang, "Стиль чтения", "Reading style")

    fun turnedAspectSectionTitle(lang: AppLanguage): String =
        pick(lang, "Перевёрнутые карты", "Reversed cards")

    fun settingsDoneAction(lang: AppLanguage): String =
        pick(lang, "Готово", "Done")

    fun openInMirrorAction(lang: AppLanguage): String =
        pick(lang, "Открыть в Зеркале", "Open in Mirror")

    fun savedToMirrorBanner(lang: AppLanguage): String =
        pick(lang, "Сохранено в Зеркало · Открыть", "Saved to Mirror · Open")

    fun pickOwnCardShort(lang: AppLanguage): String =
        pick(lang, "Своя карта", "Own card")

    fun returnDailyCardShort(lang: AppLanguage): String =
        pick(lang, "Карта дня", "Daily card")

    fun ownDailyCardBadge(lang: AppLanguage): String =
        pick(lang, "Из своей колоды", "From your deck")

    fun dailyPaperDeckPrompt(lang: AppLanguage): String =
        pick(lang, "Из бумажной колоды?", "Pulled a paper card?")

    fun dailyPaperDeckPickAction(lang: AppLanguage): String =
        pick(lang, "Указать свою", "Pick yours")

    fun dailyPaperDeckChangeAction(lang: AppLanguage): String =
        pick(lang, "Сменить карту", "Change card")

    fun dailyOwnDeckChip(lang: AppLanguage): String =
        pick(lang, "Указать карту из своей колоды", "Pick from my physical deck")

    fun mirrorTabLabel(count: Int, lang: AppLanguage): String =
        if (count > 0) pick(lang, "Зеркало · $count", "Mirror · $count")
        else pick(lang, "Зеркало", "Mirror")

    // P0 practitioner polish: 2-step ritual, RWS canon, encyclopedia, filters & notes
    fun redrawAction(lang: AppLanguage): String = pick(lang, "Заново", "Redraw")
    fun editPhysicalCardsAction(lang: AppLanguage): String = pick(lang, "Изменить карты", "Edit cards")
    fun rwsCanonSubtitle(lang: AppLanguage): String =
        pick(lang, "Традиция Уэйта–Смит · 22 Старших Аркана", "Rider–Waite–Smith · 22 Major Arcana")
    fun physicalSeparateMajorCue(lang: AppLanguage): String = pick(
        lang,
        "Отделите 22 Старших Аркана из вашей колоды перед раскладом.",
        "Separate the 22 Major Arcana from your deck before drawing.",
    )
    fun reversedFocusTitle(lang: AppLanguage): String =
        pick(lang, "Перевёрнутое положение · внутренний фокус", "Reversed · Inward Focus")
    fun uprightMeaningTitle(lang: AppLanguage): String = pick(lang, "Прямое положение", "Upright meaning")
    fun symbolismRwsTitle(lang: AppLanguage): String = pick(lang, "Символика Уэйта–Смит", "Rider–Waite–Smith symbolism")
    fun mirrorFootprintTitle(lang: AppLanguage): String = pick(lang, "В вашем Зеркале", "In your Mirror")
    fun mirrorFootprintSummary(total: Int, upright: Int, reversed: Int, lastYmd: String?, lang: AppLanguage): String {
        val last = lastYmd?.takeIf { it.isNotBlank() }?.let { pick(lang, " · последняя: $it", " · last: $it") } ?: ""
        return pick(lang, "Выпадала: $total (прямых: $upright, перевёрнутых: $reversed)$last", "Logged: $total (upright: $upright, reversed: $reversed)$last")
    }
    fun mirrorFootprintEmpty(lang: AppLanguage): String =
        pick(lang, "Этот Аркан ещё не сохранялся в Зеркале.", "This Arcana has not been logged in your Mirror yet.")
    fun filterAllLabel(count: Int, lang: AppLanguage): String =
        if (count > 0) pick(lang, "Все · $count", "All · $count") else pick(lang, "Все", "All")
    fun filterSpreadsLabel(lang: AppLanguage): String = pick(lang, "Расклады", "Spreads")
    fun filterDailyLabel(lang: AppLanguage): String = pick(lang, "Сегодня", "Daily")
    fun deleteEntryAction(lang: AppLanguage): String = pick(lang, "Удалить", "Delete")
    fun deleteEntryConfirm(lang: AppLanguage): String = pick(lang, "Точно удалить?", "Confirm delete?")
    fun cancelAction(lang: AppLanguage): String = pick(lang, "Отмена", "Cancel")
    fun quickNoteTitle(lang: AppLanguage): String = pick(lang, "Заметка к раскладу", "Reading note")
    fun quickNotePlaceholder(lang: AppLanguage): String =
        pick(lang, "Короткая мысль, пока расклад свежий", "A quick thought while it feels fresh")
    fun backToDeckAction(lang: AppLanguage): String = pick(lang, "К колоде", "Back to deck")
}
