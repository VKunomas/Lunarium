package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.widget.WidgetPersonalCopyPools
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * K-10m D-13 readability length budgets (RU & EN, 360dp + 1.15-1.2x fontScale) across
 * ALL 3 Glance widgets and ALL 7 app sections, preventing mid-word `…` truncation.
 */
class ReadabilityBudgetD13Test {
    private fun checkMax(tag: String, value: String, maxLen: Int, violations: MutableList<String>) {
        if (value.length > maxLen) {
            violations += "TOO_LONG [$tag] (${value.length} > $maxLen): \"$value\""
        }
    }

    private fun checkNoBakedEllipsis(tag: String, value: String, violations: MutableList<String>) {
        if (value.contains("...") || value.contains("…")) {
            violations += "BAKED_ELLIPSIS [$tag]: \"$value\""
        }
    }

    @Test
    fun allThreeGlanceWidgetsStayWithinD13Budgets_ruAndEn() {
        val violations = mutableListOf<String>()
        for (lang in AppLanguage.entries) {
            val wb = WidgetPersonalCopyPools.forLang(lang)
            val s = stringsFor(lang)
            val a = astroCopyFor(lang)

            // Widget 1: Today Phase (personal + science pools + quarters)
            listOf(
                "hl" to wb.headlines, "mhl" to wb.mysticHeadlines, "rhl" to wb.returnHeadlines,
                "chl" to wb.criticalHeadlines, "phl" to wb.peakHeadlines, "shl" to wb.scienceHeadlines,
            ).forEach { (name, pool) ->
                pool.forEach {
                    checkMax("$lang.widget.today.$name/${it.id}", it.text, 15, violations)
                    checkNoBakedEllipsis("$lang.widget.today.$name/${it.id}", it.text, violations)
                }
            }
            listOf(
                "cb" to wb.compactBodies, "scb" to wb.scienceCompact,
                "r0" to wb.return0Bodies, "r1" to wb.return1Bodies,
                "r2" to wb.return2Bodies, "crb" to wb.criticalBodies, "pkb" to wb.peakBodies,
            ).forEach { (name, pool) ->
                pool.forEach {
                    checkMax("$lang.widget.today.$name/${it.id}", it.text, 36, violations)
                    checkNoBakedEllipsis("$lang.widget.today.$name/${it.id}", it.text, violations)
                }
            }
            listOf(
                "eb" to wb.expandedBodies, "seb" to wb.scienceExpanded,
            ).forEach { (name, pool) ->
                pool.forEach {
                    // Expanded TodayPhaseWidget renders body with maxLines = 3 at 11.5sp
                    checkMax("$lang.widget.today.$name/${it.id}", it.text, 96, violations)
                    checkNoBakedEllipsis("$lang.widget.today.$name/${it.id}", it.text, violations)
                }
            }
            s.quarters.forEachIndexed { i, q ->
                checkMax("$lang.widget.today.quarter/$i", q, 18, violations)
                checkNoBakedEllipsis("$lang.widget.today.quarter/$i", q, violations)
            }
            LunarTarotCopy.allArcana(lang).forEachIndexed { i, arc ->
                val badge = "${arc.romanNumeral} ${arc.title}"
                checkMax("$lang.widget.today.arcanaBadge/$i", badge, 26, violations)
                checkNoBakedEllipsis("$lang.widget.today.arcanaBadge/$i", badge, violations)
            }

            // Widget 2: Week Ahead
            s.weekdays.forEachIndexed { i, wd ->
                checkMax("$lang.widget.week.weekday/$i", wd, 4, violations)
                checkNoBakedEllipsis("$lang.widget.week.weekday/$i", wd, violations)
            }

            // Widget 3: Full Moon Countdown / Sky Radar
            listOf(
                a.lunarEclipse, a.solarEclipse, a.supermoonBadge, a.micromoonBadge, a.blueMoonBadge,
                s.phases[0], s.phases[4],
            ).forEachIndexed { i, title ->
                checkMax("$lang.widget.countdown.event/$i", title, 22, violations)
                checkNoBakedEllipsis("$lang.widget.countdown.event/$i", title, violations)
            }
        }
        assertEquals(
            "Widget D-13 budget violations (${violations.size}):\n" + violations.take(40).joinToString("\n"),
            0,
            violations.size,
        )
    }

    @Test
    fun allSevenScreensStayWithinD13Budgets_ruAndEn() {
        val violations = mutableListOf<String>()
        for (lang in AppLanguage.entries) {
            val s = stringsFor(lang)
            val e = exploreCopyFor(lang)
            val a = astroCopyFor(lang)
            val p = polishCopyFor(lang)
            val t = LunarTarotCopy.ui(lang)

            // 1. Sky (Небо)
            listOf(
                "tabMoon" to s.tabMoon, "todayPill" to s.todayPill,
                "illum" to s.illum, "age" to s.age,
            ).forEach { (k, v) ->
                checkMax("$lang.sky.$k", v, 18, violations)
                checkNoBakedEllipsis("$lang.sky.$k", v, violations)
            }
            // CalendarPhaseStatCell renders nextNew/nextFull at 9sp with maxLines = 2
            listOf("nextNew" to s.nextNew, "nextFull" to s.nextFull).forEach { (k, v) ->
                checkMax("$lang.sky.$k", v, 22, violations)
                checkNoBakedEllipsis("$lang.sky.$k", v, violations)
            }
            s.phases.forEachIndexed { i, ph ->
                checkMax("$lang.sky.phase/$i", ph, 20, violations)
                checkNoBakedEllipsis("$lang.sky.phase/$i", ph, violations)
            }

            // 2. Calendar (Календарь)
            listOf(
                "tabCalendar" to s.tabCalendar, "calendarTitle" to s.calendarTitle,
                "currentMonth" to s.currentMonth, "viewOnMoon" to s.viewOnMoon,
                "skyEventsTitle" to a.skyEventsTitle,
            ).forEach { (k, v) ->
                checkMax("$lang.calendar.$k", v, 24, violations)
                checkNoBakedEllipsis("$lang.calendar.$k", v, violations)
            }

            // 3. Atlas / Moon World (Атлас)
            listOf(
                "tabWorld" to s.tabWorld, "worldTitle" to s.worldTitle,
                "mapTitle" to e.mapTitle, "tabToday" to e.tabToday,
                "tabCraters" to e.tabCraters, "tabMaria" to e.tabMaria,
                "craterLabel" to e.craterLabel, "mareLabel" to e.mareLabel,
            ).forEach { (k, v) ->
                checkMax("$lang.atlas.$k", v, 22, violations)
                checkNoBakedEllipsis("$lang.atlas.$k", v, violations)
            }

            // 4. My Moon (Моя Луна)
            listOf(
                "tabMyMoon" to s.tabMyMoon, "myMoonTitle" to s.myMoonTitle,
                "insightsTitle" to p.insightsTitle, "nextLunarBday" to p.nextLunarBdayLabel,
                "cyclesLived" to p.cyclesLivedLabel, "similarity" to p.similarityLabel,
            ).forEach { (k, v) ->
                checkMax("$lang.mymoon.$k", v, 26, violations)
                checkNoBakedEllipsis("$lang.mymoon.$k", v, violations)
            }
            IntradayLunarWindow.entries.forEach { w ->
                val wt = MyMoonK10gCopy.windowTitle(w, lang)
                checkMax("$lang.mymoon.window/$w", wt, 22, violations)
                checkNoBakedEllipsis("$lang.mymoon.window/$w", wt, violations)
            }
            CalibrationStateTag.entries.forEach { st ->
                val lbl = MyMoonK10gCopy.stateLabel(st, lang)
                checkMax("$lang.mymoon.calState/$st", lbl, 24, violations)
                checkNoBakedEllipsis("$lang.mymoon.calState/$st", lbl, violations)
            }
            CalibrationAimTag.entries.forEach { aim ->
                val lbl = MyMoonK10gCopy.aimLabel(aim, lang)
                checkMax("$lang.mymoon.calAim/$aim", lbl, 24, violations)
                checkNoBakedEllipsis("$lang.mymoon.calAim/$aim", lbl, violations)
            }
            CalibrationHorizon.entries.forEach { h ->
                val lbl = MyMoonK10gCopy.horizonLabel(h, lang)
                checkMax("$lang.mymoon.calHorizon/$h", lbl, 22, violations)
                checkNoBakedEllipsis("$lang.mymoon.calHorizon/$h", lbl, violations)
            }

            // 5. Planetarium (Планетарий: Telescope HUD & Moon Dance)
            listOf(
                "danceTitle" to e.danceTitle, "libration" to e.librationLabel,
                "size" to e.sizeLabel, "pause" to e.pauseLabel, "play" to e.playLabel,
                "compass" to a.skyCompassLabel, "constellations" to a.skyConstellationsLabel,
            ).forEach { (k, v) ->
                checkMax("$lang.planetarium.$k", v, 24, violations)
                checkNoBakedEllipsis("$lang.planetarium.$k", v, violations)
            }

            // 6. Settings (Настройки — incl. 3 starting voice titles & 1-line previews!)
            listOf(
                "settingsTitle" to s.settingsTitle, "langLabel" to s.langLabel,
                "hapticsLabel" to s.hapticsLabel, "voiceSectionTitle" to MyMoonK10gCopy.voiceSectionTitle(lang),
                "profileSection" to a.profileSectionTitle, "cityLabel" to a.cityLabel,
                "pickCity" to a.pickCityLabel, "changeCity" to a.changeCityLabel,
            ).forEach { (k, v) ->
                checkMax("$lang.settings.$k", v, 26, violations)
                checkNoBakedEllipsis("$lang.settings.$k", v, violations)
            }
            GuidanceVoice.entries.forEach { v ->
                val title = MyMoonK10gCopy.voiceTitle(v, lang)
                val preview = MyMoonK10gCopy.voicePreview(v, lang)
                checkMax("$lang.settings.voiceTitle/$v", title, 18, violations)
                checkMax("$lang.settings.voicePreview/$v", preview, 72, violations)
                checkNoBakedEllipsis("$lang.settings.voiceTitle/$v", title, violations)
                checkNoBakedEllipsis("$lang.settings.voicePreview/$v", preview, violations)
            }
            PerceptionMode.entries.forEach { m ->
                val lbl = perceptionModeLabel(m, lang)
                checkMax("$lang.settings.mode/$m", lbl, 20, violations)
                checkNoBakedEllipsis("$lang.settings.mode/$m", lbl, violations)
            }

            // 7. Tarot (Таро — tabs, spreads, practitioner labels, question chips)
            listOf(
                "sanctuaryTitle" to t.sanctuaryTitle, "tabDaily" to t.tabDaily,
                "tabSpreads" to t.tabSpreads, "tabMirror" to t.tabMirror, "tabDeck" to t.tabDeck,
                "pickOwn" to LunarTarotPractitionerCopy.pickOwnCardShort(lang),
                "returnDaily" to LunarTarotPractitionerCopy.returnDailyCardShort(lang),
                "redraw" to LunarTarotPractitionerCopy.redrawAction(lang),
                "editCards" to LunarTarotPractitionerCopy.editPhysicalCardsAction(lang),
                "filterSpreads" to LunarTarotPractitionerCopy.filterSpreadsLabel(lang),
                "filterDaily" to LunarTarotPractitionerCopy.filterDailyLabel(lang),
                "backToDeck" to LunarTarotPractitionerCopy.backToDeckAction(lang),
            ).forEach { (k, v) ->
                checkMax("$lang.tarot.$k", v, 22, violations)
                checkNoBakedEllipsis("$lang.tarot.$k", v, violations)
            }
            TarotSpreadKind.entries.forEach { kind ->
                val meta = LunarTarotCopy.spreadMeta(kind, lang)
                checkMax("$lang.tarot.spreadTitle/$kind", meta.title, 28, violations)
                checkNoBakedEllipsis("$lang.tarot.spreadTitle/$kind", meta.title, violations)
            }
            if (lang == AppLanguage.RU) {
                LunarTarotQuestionChipPoolsRu.calibration.values.flatten().forEach {
                    checkMax("RU.tarot.chip/${it.key}", it.text, 44, violations)
                    checkNoBakedEllipsis("RU.tarot.chip/${it.key}", it.text, violations)
                }
            }
        }
        assertEquals(
            "Screen D-13 budget violations (${violations.size}):\n" + violations.take(40).joinToString("\n"),
            0,
            violations.size,
        )
        println("READABILITY_D13_OK all_widgets=3 all_screens=7 langs=2 violations=0")
    }
}
