# K-04 — Glance Homescreen Widgets: Today's Phase, Week Ahead & Full Moon Countdown

## Live Handoff
- **Status:** `done` (`✓`)
- **Stop Point:** All 3 localized offline Glance homescreen widgets (`Today's Phase`, `Week Ahead`, `Full Moon Countdown`), pure JVM forecast math + unit tests, shaded Moon bitmap renderer, deep-link tab routing, and live language refresh implemented and verified offline.
- **Findings:** `androidx.glance:glance-appwidget:1.1.1` warmed into `.toolchain/gradle-home`; updated after owner phone review to `1x1` responsive Today/Countdown widgets, 1-row headerless Week Ahead with enlarged `84px`/`36dp` Moon disks, per-widget tap-to-cycle opacity (`100%/70%/35%/0%`), and `Lunarium.apk` naming (`2,043,329` bytes / `1.95 MiB` after Phase 2 polish, well under `8.00 MiB`).
- **Next Concrete Step:** Closed; proceeding to `K-05` (offline `AlarmManager` notification hub & strict Variant B opt-in update check).
- **Files in Flight:** None (ready for phase closure).

---

## Goal
Deliver three native, 100% offline Jetpack Glance homescreen widgets (**Today's Phase**, **Week Ahead**, and **Full Moon Countdown**) powered by Lunarium's pure JVM Meeus astronomy engine and spherical Moon lighting renderer, with full RU/EN localization, deep-link tab opening, and R8 release APK size well within the `<= 8 MB` budget.

## Scope & Acceptance Criteria

1. **Pure JVM Widget Forecast Engine (`domain/astronomy/WidgetForecastMath.kt`)**
   - Zero `android.*` and zero `java.time.*` imports (API 24 compatible, deterministic `TimeZone` + `Calendar`).
   - Compute `TodayWidgetModel` (current `MoonInfo`, illumination, lunar age, waxing/waning state, nearest upcoming quarter & timestamp).
   - Compute `WeekAheadWidgetModel` (7 consecutive local days starting today at local noon with `MoonInfo`, Monday-first weekday index `1..7`, day-of-month, and exact `MoonQuarter` badge if a quarter event falls on that local calendar day).
   - Compute `FullMoonCountdownModel` (`isFullWindow` near exact peak, target Full Moon epoch millis, remaining days/hours/minutes, current illumination/phase, and following Full Moon fallback).
   - Deterministic JUnit 4 tests in `WidgetForecastMathTest.kt` covering known 2025–2027 lunations, timezone boundaries, 7-day quarter alignment, and Full Moon peak rollover.

2. **Offline Moon Bitmap Renderer & Localized Copy (`widget/`)**
   - `WidgetMoonRenderer.kt` reuses `MoonLighting.createSphereGeometry` + `MoonLighting.renderCompositeDisk` against `R.drawable.moon_full` to render crisp shaded Moon disks (`160x160` hero disk for Today/Countdown and `48x48` disks for the 7-day strip) on transparent backgrounds, structured cleanly for future K-08 procedural styles / custom photos.
   - `WidgetStrings.kt` reads `"lang"` from `"lunarium_prefs"` (RU/EN parity with in-app setting) and formats localized phase titles, weekday abbreviations, illumination, age, and countdown strings.

3. **Three Glance AppWidgets, Receivers & Provider XMLs**
   - **Today's Phase (`TodayPhaseWidget` / `TodayPhaseWidgetReceiver` / `res/xml/widget_today_phase.xml`)**: shaded Moon disk, localized phase name, illumination `%`, lunar age, next quarter indicator; tap opens `MainActivity` on `MOON` tab.
   - **Week Ahead (`WeekAheadWidget` / `WeekAheadWidgetReceiver` / `res/xml/widget_week_ahead.xml`)**: 7-day horizontal strip with weekday, date, shaded `48x48` Moon disk, and quarter highlight marker; tap opens `MainActivity` directly on `CALENDAR` tab (`open_tab=CALENDAR`).
   - **Full Moon Countdown (`FullMoonCountdownWidget` / `FullMoonCountdownWidgetReceiver` / `res/xml/widget_full_moon_countdown.xml`)**: shaded Moon disk, days/hours countdown to exact Full Moon instant (or peak celebration banner within the Full Moon window), localized local date/time of peak, and current illumination; tap opens `MainActivity` on `MOON` tab.
   - Provide a clean RemoteViews `android:initialLayout` (`res/layout/widget_initial_loading.xml`) and localized RU/EN widget picker names & descriptions (`values/strings.xml`, `values-ru/strings.xml`).
   - `LunariumWidgetUpdater.updateAll(context)` refreshes all three Glance widgets immediately when the user switches RU/EN language in-app.

4. **Build, Static Discipline & APK Diet (`<= 8 MB`)**
   - Warm up `androidx.glance:glance-appwidget:1.1.1` into `.toolchain/gradle-home` once so `./scripts/gradle_local.sh --offline testDebugUnitTest assembleRelease` runs reproducibly offline inside the sandbox.
   - Every `.kt` file remains `<= 300` lines (`verify_k02_static.py` green).
   - Release R8 APK passes `scripts/verify_apk.py` (`<= 8,388,608` bytes, valid v1/v2 signature, zero sensitive permissions).
