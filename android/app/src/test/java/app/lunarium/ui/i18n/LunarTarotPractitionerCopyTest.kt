package app.lunarium.ui.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotPractitionerCopyTest {
    private fun allStrings(lang: AppLanguage): Map<String, String> = linkedMapOf(
        "deckDigitalLabel" to LunarTarotPractitionerCopy.deckDigitalLabel(lang),
        "deckPhysicalLabel" to LunarTarotPractitionerCopy.deckPhysicalLabel(lang),
        "physicalDeckBadge" to LunarTarotPractitionerCopy.physicalDeckBadge(lang),
        "physicalDeckHint" to LunarTarotPractitionerCopy.physicalDeckHint(lang),
        "slotPickerPrompt" to LunarTarotPractitionerCopy.slotPickerPrompt("Суть", lang),
        "selectArcanaTitle" to LunarTarotPractitionerCopy.selectArcanaTitle(lang),
        "uprightShort" to LunarTarotPractitionerCopy.uprightShort(lang),
        "turnedShort" to LunarTarotPractitionerCopy.turnedShort(lang),
        "alreadyPickedBadge" to LunarTarotPractitionerCopy.alreadyPickedBadge(lang),
        "buildSpreadAction" to LunarTarotPractitionerCopy.buildSpreadAction(lang),
        "clearSelectionAction" to LunarTarotPractitionerCopy.clearSelectionAction(lang),
        "slotEmptyLabel" to LunarTarotPractitionerCopy.slotEmptyLabel(lang),
        "changeCardAction" to LunarTarotPractitionerCopy.changeCardAction(lang),
        "flipCardAction" to LunarTarotPractitionerCopy.flipCardAction(lang),
        "flipCardShort" to LunarTarotPractitionerCopy.flipCardShort(lang),
        "flipCardContentDescUpright" to LunarTarotPractitionerCopy.flipCardContentDesc("Маг", false, lang),
        "flipCardContentDescTurned" to LunarTarotPractitionerCopy.flipCardContentDesc("Маг", true, lang),
        "flipCardHint" to LunarTarotPractitionerCopy.flipCardHint(lang),
        "outcomeFieldTitle" to LunarTarotPractitionerCopy.outcomeFieldTitle(lang),
        "outcomePlaceholder" to LunarTarotPractitionerCopy.outcomePlaceholder(lang),
        "outcomeSaveAction" to LunarTarotPractitionerCopy.outcomeSaveAction(lang),
        "outcomeSavedLabel" to LunarTarotPractitionerCopy.outcomeSavedLabel(lang),
        "outcomeEditAction" to LunarTarotPractitionerCopy.outcomeEditAction(lang),
        "retrospectiveBannerTitle" to LunarTarotPractitionerCopy.retrospectiveBannerTitle(lang),
        "retrospectiveBannerBody" to LunarTarotPractitionerCopy.retrospectiveBannerBody("Малый крест", 14, lang),
        "retrospectiveOpenAction" to LunarTarotPractitionerCopy.retrospectiveOpenAction(lang),
        "retrospectiveDismissAction" to LunarTarotPractitionerCopy.retrospectiveDismissAction(lang),
        "saveToMirrorShort" to LunarTarotPractitionerCopy.saveToMirrorShort(lang),
        "shareShort" to LunarTarotPractitionerCopy.shareShort(lang),
        "saveCardShort" to LunarTarotPractitionerCopy.saveCardShort(lang),
        "newSpreadShort" to LunarTarotPractitionerCopy.newSpreadShort(lang),
        "resonatedShort" to LunarTarotPractitionerCopy.resonatedShort(lang),
        "shiftedShort" to LunarTarotPractitionerCopy.shiftedShort(lang),
        "settingsTitle" to LunarTarotPractitionerCopy.settingsTitle(lang),
        "settingsActionDesc" to LunarTarotPractitionerCopy.settingsActionDesc(lang),
        "readingStyleSectionTitle" to LunarTarotPractitionerCopy.readingStyleSectionTitle(lang),
        "turnedAspectSectionTitle" to LunarTarotPractitionerCopy.turnedAspectSectionTitle(lang),
        "settingsDoneAction" to LunarTarotPractitionerCopy.settingsDoneAction(lang),
        "openInMirrorAction" to LunarTarotPractitionerCopy.openInMirrorAction(lang),
        "savedToMirrorBanner" to LunarTarotPractitionerCopy.savedToMirrorBanner(lang),
        "pickOwnCardShort" to LunarTarotPractitionerCopy.pickOwnCardShort(lang),
        "returnDailyCardShort" to LunarTarotPractitionerCopy.returnDailyCardShort(lang),
        "ownDailyCardBadge" to LunarTarotPractitionerCopy.ownDailyCardBadge(lang),
        "mirrorTabLabelEmpty" to LunarTarotPractitionerCopy.mirrorTabLabel(0, lang),
        "mirrorTabLabelCount" to LunarTarotPractitionerCopy.mirrorTabLabel(3, lang),
        "redrawAction" to LunarTarotPractitionerCopy.redrawAction(lang),
        "editPhysicalCardsAction" to LunarTarotPractitionerCopy.editPhysicalCardsAction(lang),
        "rwsCanonSubtitle" to LunarTarotPractitionerCopy.rwsCanonSubtitle(lang),
        "physicalSeparateMajorCue" to LunarTarotPractitionerCopy.physicalSeparateMajorCue(lang),
        "reversedFocusTitle" to LunarTarotPractitionerCopy.reversedFocusTitle(lang),
        "uprightMeaningTitle" to LunarTarotPractitionerCopy.uprightMeaningTitle(lang),
        "symbolismRwsTitle" to LunarTarotPractitionerCopy.symbolismRwsTitle(lang),
        "mirrorFootprintTitle" to LunarTarotPractitionerCopy.mirrorFootprintTitle(lang),
        "mirrorFootprintSummaryWithDate" to LunarTarotPractitionerCopy.mirrorFootprintSummary(4, 3, 1, "2026-06-20", lang),
        "mirrorFootprintSummaryNoDate" to LunarTarotPractitionerCopy.mirrorFootprintSummary(2, 1, 1, null, lang),
        "mirrorFootprintEmpty" to LunarTarotPractitionerCopy.mirrorFootprintEmpty(lang),
        "filterAllLabelEmpty" to LunarTarotPractitionerCopy.filterAllLabel(0, lang),
        "filterAllLabelCount" to LunarTarotPractitionerCopy.filterAllLabel(5, lang),
        "filterSpreadsLabel" to LunarTarotPractitionerCopy.filterSpreadsLabel(lang),
        "filterDailyLabel" to LunarTarotPractitionerCopy.filterDailyLabel(lang),
        "deleteEntryAction" to LunarTarotPractitionerCopy.deleteEntryAction(lang),
        "deleteEntryConfirm" to LunarTarotPractitionerCopy.deleteEntryConfirm(lang),
        "cancelAction" to LunarTarotPractitionerCopy.cancelAction(lang),
        "quickNoteTitle" to LunarTarotPractitionerCopy.quickNoteTitle(lang),
        "quickNotePlaceholder" to LunarTarotPractitionerCopy.quickNotePlaceholder(lang),
        "backToDeckAction" to LunarTarotPractitionerCopy.backToDeckAction(lang),
    )

    private fun compactLabels(lang: AppLanguage): Map<String, String> = linkedMapOf(
        "deckDigitalLabel" to LunarTarotPractitionerCopy.deckDigitalLabel(lang),
        "deckPhysicalLabel" to LunarTarotPractitionerCopy.deckPhysicalLabel(lang),
        "physicalDeckBadge" to LunarTarotPractitionerCopy.physicalDeckBadge(lang),
        "selectArcanaTitle" to LunarTarotPractitionerCopy.selectArcanaTitle(lang),
        "uprightShort" to LunarTarotPractitionerCopy.uprightShort(lang),
        "turnedShort" to LunarTarotPractitionerCopy.turnedShort(lang),
        "alreadyPickedBadge" to LunarTarotPractitionerCopy.alreadyPickedBadge(lang),
        "buildSpreadAction" to LunarTarotPractitionerCopy.buildSpreadAction(lang),
        "clearSelectionAction" to LunarTarotPractitionerCopy.clearSelectionAction(lang),
        "slotEmptyLabel" to LunarTarotPractitionerCopy.slotEmptyLabel(lang),
        "changeCardAction" to LunarTarotPractitionerCopy.changeCardAction(lang),
        "flipCardAction" to LunarTarotPractitionerCopy.flipCardAction(lang),
        "flipCardShort" to LunarTarotPractitionerCopy.flipCardShort(lang),
        "outcomeSaveAction" to LunarTarotPractitionerCopy.outcomeSaveAction(lang),
        "outcomeSavedLabel" to LunarTarotPractitionerCopy.outcomeSavedLabel(lang),
        "outcomeEditAction" to LunarTarotPractitionerCopy.outcomeEditAction(lang),
        "retrospectiveOpenAction" to LunarTarotPractitionerCopy.retrospectiveOpenAction(lang),
        "retrospectiveDismissAction" to LunarTarotPractitionerCopy.retrospectiveDismissAction(lang),
        "saveToMirrorShort" to LunarTarotPractitionerCopy.saveToMirrorShort(lang),
        "shareShort" to LunarTarotPractitionerCopy.shareShort(lang),
        "saveCardShort" to LunarTarotPractitionerCopy.saveCardShort(lang),
        "newSpreadShort" to LunarTarotPractitionerCopy.newSpreadShort(lang),
        "resonatedShort" to LunarTarotPractitionerCopy.resonatedShort(lang),
        "shiftedShort" to LunarTarotPractitionerCopy.shiftedShort(lang),
        "settingsTitle" to LunarTarotPractitionerCopy.settingsTitle(lang),
        "readingStyleSectionTitle" to LunarTarotPractitionerCopy.readingStyleSectionTitle(lang),
        "settingsDoneAction" to LunarTarotPractitionerCopy.settingsDoneAction(lang),
        "pickOwnCardShort" to LunarTarotPractitionerCopy.pickOwnCardShort(lang),
        "returnDailyCardShort" to LunarTarotPractitionerCopy.returnDailyCardShort(lang),
        "ownDailyCardBadge" to LunarTarotPractitionerCopy.ownDailyCardBadge(lang),
        "mirrorTabLabelEmpty" to LunarTarotPractitionerCopy.mirrorTabLabel(0, lang),
        "mirrorTabLabelCount" to LunarTarotPractitionerCopy.mirrorTabLabel(3, lang),
        "redrawAction" to LunarTarotPractitionerCopy.redrawAction(lang),
        "editPhysicalCardsAction" to LunarTarotPractitionerCopy.editPhysicalCardsAction(lang),
        "filterAllLabelEmpty" to LunarTarotPractitionerCopy.filterAllLabel(0, lang),
        "filterAllLabelCount" to LunarTarotPractitionerCopy.filterAllLabel(5, lang),
        "filterSpreadsLabel" to LunarTarotPractitionerCopy.filterSpreadsLabel(lang),
        "filterDailyLabel" to LunarTarotPractitionerCopy.filterDailyLabel(lang),
        "deleteEntryAction" to LunarTarotPractitionerCopy.deleteEntryAction(lang),
        "deleteEntryConfirm" to LunarTarotPractitionerCopy.deleteEntryConfirm(lang),
        "cancelAction" to LunarTarotPractitionerCopy.cancelAction(lang),
        "backToDeckAction" to LunarTarotPractitionerCopy.backToDeckAction(lang),
    )

    @Test
    fun allStringsAreNonBlankAndContainNoEllipsisInRuAndEn() {
        for (lang in AppLanguage.entries) {
            val entries = allStrings(lang)
            for ((key, value) in entries) {
                assertTrue("Blank string for $key ($lang)", value.isNotBlank())
                assertEquals("Leading/trailing whitespace in $key ($lang): '$value'", value.trim(), value)
                assertFalse("Unicode ellipsis in $key ($lang): $value", value.contains("…"))
                assertFalse("ASCII ellipsis in $key ($lang): $value", value.contains("..."))
            }
        }
    }

    @Test
    fun compactLabelsRespectD13CharBudgets() {
        for (lang in AppLanguage.entries) {
            for ((key, value) in compactLabels(lang)) {
                assertTrue(
                    "Compact label $key ($lang) exceeds 16 chars (${value.length}): '$value'",
                    value.length <= 16,
                )
                assertFalse("Newline in compact label $key ($lang): '$value'", value.contains('\n'))
            }
        }
    }

    @Test
    fun retrospectivePluralizationAndInterpolationWorkInRuAndEn() {
        val ru14 = LunarTarotPractitionerCopy.retrospectiveBannerBody("Малый крест", 14, AppLanguage.RU)
        val ru21 = LunarTarotPractitionerCopy.retrospectiveBannerBody("Малый крест", 21, AppLanguage.RU)
        val ru22 = LunarTarotPractitionerCopy.retrospectiveBannerBody("Малый крест", 22, AppLanguage.RU)
        assertTrue(ru14.contains("14 дней") && ru14.contains("Малый крест"))
        assertTrue(ru21.contains("21 день"))
        assertTrue(ru22.contains("22 дня"))

        val en1 = LunarTarotPractitionerCopy.retrospectiveBannerBody("Small Cross", 1, AppLanguage.EN)
        val en14 = LunarTarotPractitionerCopy.retrospectiveBannerBody("Small Cross", 14, AppLanguage.EN)
        assertTrue(en1.contains("1 day ago") && en1.contains("Small Cross"))
        assertTrue(en14.contains("14 days ago"))
    }

    @Test
    fun mirrorTabLabelIncludesPositiveCountOnly() {
        assertEquals("Зеркало", LunarTarotPractitionerCopy.mirrorTabLabel(0, AppLanguage.RU))
        assertEquals("Зеркало", LunarTarotPractitionerCopy.mirrorTabLabel(-2, AppLanguage.RU))
        assertEquals("Зеркало · 5", LunarTarotPractitionerCopy.mirrorTabLabel(5, AppLanguage.RU))
        assertEquals("Mirror", LunarTarotPractitionerCopy.mirrorTabLabel(0, AppLanguage.EN))
        assertEquals("Mirror · 5", LunarTarotPractitionerCopy.mirrorTabLabel(5, AppLanguage.EN))
    }

    @Test
    fun disambiguatedActionsFilterLabelsAndFootprintWorkInRuAndEn() {
        assertEquals("В Зеркало", LunarTarotPractitionerCopy.saveToMirrorShort(AppLanguage.RU))
        assertEquals("To Mirror", LunarTarotPractitionerCopy.saveToMirrorShort(AppLanguage.EN))
        assertEquals("В галерею", LunarTarotPractitionerCopy.saveCardShort(AppLanguage.RU))
        assertEquals("Save PNG", LunarTarotPractitionerCopy.saveCardShort(AppLanguage.EN))
        assertEquals("Все", LunarTarotPractitionerCopy.filterAllLabel(0, AppLanguage.RU))
        assertEquals("Все · 7", LunarTarotPractitionerCopy.filterAllLabel(7, AppLanguage.RU))
        assertEquals("All", LunarTarotPractitionerCopy.filterAllLabel(0, AppLanguage.EN))
        assertEquals("All · 7", LunarTarotPractitionerCopy.filterAllLabel(7, AppLanguage.EN))
        val ruWithDate = LunarTarotPractitionerCopy.mirrorFootprintSummary(4, 3, 1, "2026-06-20", AppLanguage.RU)
        val enNoDate = LunarTarotPractitionerCopy.mirrorFootprintSummary(2, 1, 1, null, AppLanguage.EN)
        assertTrue(ruWithDate.contains("4") && ruWithDate.contains("3") && ruWithDate.contains("1") && ruWithDate.contains("2026-06-20"))
        assertTrue(enNoDate.contains("2") && enNoDate.contains("1") && !enNoDate.contains("last:"))
    }
}
