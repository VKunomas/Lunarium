# K-03 — Native Calendar & Birthday Moon Parity, Clean v1.0 Web Files & APK Verification

## Live Handoff
- **Status:** `✓` done (14/14 JUnit tests green, offline clean build + R8 pure native APK **`1,190,189` bytes (`1.13 MiB`)** <= 8 MB, `aapt2`/`apksigner` `verify_apk.py` + `verify_k02_static.py` green)
- **Stop Point:** Phase 1 complete: implemented pure-JVM `LunarCalendarMath.kt` (165L) + `LunarCalendarAndBirthdayTest.kt` (86L), vector `MiniMoonCanvas.kt` (134L), `CalendarScreen.kt` (255L) with Monday-first grid & Moon preview jump, `MyMoonScreen.kt` (231L) with `DatePickerDialog` & all 8 RU/EN birthday lines, `LunariumCopy.kt` (191L) preserving all 13 RU/EN Moon facts, split `LunariumChrome.kt` (187L), removed all 11 legacy root web files + `syncWebAssets` + `assets/www/`, and updated `verify_apk.py`, `verify_k02_static.py`, `README.md`, and `.github/workflows/build-apk.yml`.
- **Next Concrete Step:** Ready for Phase 2 (`K-04` — Glance homescreen widgets: Today's Phase, Week Ahead & Full Moon Countdown).
- **Files in Flight:** None (K-03 closed cleanly; all 23 Kotlin/Java files `<= 275` lines).

---

## Goal
Complete Phase 1 (Foundation 2.0) by porting the v1.0 Monthly Lunar Calendar and Birthday Moon natively into Jetpack Compose tabs 2 and 3 with deterministic JVM unit tests, removing the superseded v1.0 root web files and `syncWebAssets` task from `main` (preserved on `archive/v1-web` and `v1.0.0`), and verifying the pure native R8 release APK (`<= 8 MB`) locally and in CI config.

## Scope & Acceptance Criteria
1. **Pure JVM Calendar & Birthday Math (`domain/astronomy/LunarCalendarMath.kt` + `LunarCalendarAndBirthdayTest.kt`):**
   - Monday-first month grid builder (`buildMonthGrid`) evaluating each day at local `12:00:00` noon, attaching `QuarterMark` from `MoonCalculator.quarterMarksForMonth`, and flagging Today.
   - Strict non-lenient birthdate parser/validator (`1900..2100`, supporting `dd-MM-yyyy` and `yyyy-MM-dd`) + local noon `MoonInfo` evaluation and day-offset helper for jumping to the Moon sky tab.
   - JUnit 4 tests verifying Monday-first weekday offsets, leap-year calendar validation, quarter markers, and noon `MoonInfo` parity.
2. **Native Monthly Phase Calendar (`ui/moon/MiniMoonCanvas.kt`, `ui/screens/CalendarScreen.kt`):**
   - Vector `MiniMoonCanvas` porting `moon.js` stylized mini-Moon (dark disk, radial lit gradient, exact waxing/waning crescent/gibbous terminator arc, 8 maria ellipses, 4 micro-craters, subtle periodic random day pop).
   - Month navigation (`‹`, capitalized Month YYYY, `›`, «Текущий» / "Current" reset), Monday-first `Пн..Вс` / `Mon..Sun` grid, quarter indicator dots + 4-quarter legend, Today & Selected highlights, inline selected-day detail banner, and one-tap preview jump to Tab 1 (`Moon`).
3. **Native Birthday Moon on My Moon Tab (`ui/screens/MyMoonScreen.kt`, `ui/moon/MoonDiskCanvas.kt`):**
   - Add `interactive: Boolean = true` and `animateIdle: Boolean = true` to `MoonDiskCanvas` for crisp static Birthday Moon rendering.
   - Auto-formatted date text input (`dd-mm-yyyy` RU / `yyyy-mm-dd` EN) + native `DatePickerDialog` (`1900..2100`) + «Показать» / "Show" button, persisted in `SharedPreferences("lunarium_prefs")`.
   - Result card with static spherical photo Moon disk, formatted date, phase title, illumination % & lunar age, and all 8 RU/EN personal reflection lines from v1.0 (`LunariumCopy.kt`), plus all 13 v1.0 Moon Facts preserved in `PlaceholderTabs.kt` (`MoonWorldPlaceholderTab`).
4. **Clean v1.0 Web Files & Pure Native APK / CI Checks:**
   - Remove the 11 root v1.0 web files (`index.html`, `style.css`, `mobile.css`, `app.js`, `calendar.js`, `moon.js`, `mooncalc.js`, `sky.js`, `mobile.js`, `moon-full.jpg`, `moon-full.webp`) from `main` and remove `syncWebAssets` from `android/app/build.gradle`.
   - Update `scripts/verify_apk.py` to assert pure native APK structure (`AndroidManifest.xml`, `classes.dex`, `resources.arsc`, `res/` `.webp` moon texture, zero `assets/www/`, `<= 8 MB`, allowed permissions, signature) and update `scripts/verify_k02_static.py` + `.github/workflows/build-apk.yml`.
   - Every `.kt` and `.java` file `<= 300` lines (green band); local offline `testDebugUnitTest`, `assembleRelease`, and `verify_apk.py` green.
