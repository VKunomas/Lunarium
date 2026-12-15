# K-06 — Extended Astronomy & Offline Cities

## Live Handoff
- **Status:** `✓` Done (Wave 1 + Wave 2a + Wave 2b implemented and verified; awaiting owner `! коммит` or transition to K-07)
- **Stop Point:** Full K-06 scope + all 3 Glance widget upgrades + Personal Info block in Settings + earlier v1.0.4 polish & Sputnik-1 Option 1 passed all 4 verification checks (`76` files, max `295`L, `12` test suites / `55` tests PASS, release APK `2.21 MB` / `2,205,797` bytes `APK_OK`, `versionName "1.0.4"` unchanged).
- **Key Findings:** Offline 218-city catalog (`cities_v1.txt`, 14.1 KB) + pure-JVM astronomy modules keep APK at 2.21 MB (< 8 MB) with zero location permissions. Preserving `FullMoonCountdownWidgetReceiver` upgrades pinned 3rd widgets to "Sky Radar" in place seamlessly.
- **Next Concrete Step:** Owner review/device test of `Lunarium.apk`, optional `! коммит`, then Phase 3 next task **K-07** (interactive crater/sea map, "Visible Today in Binoculars" & "Moon Dance" time-lapse with libration).
- **Files in Flight:** Uncommitted working tree holds v1.0.4 polish + full K-06 (ready for owner `! коммит`).

---

## Scope (`_plan/ROADMAP.md` Phase 3)
1. **Supermoons, Micromoons, Blue Moons, Full Moon Names & Earth–Moon Distance:** Meeus Ch. 47 geocentric distance (km) & angular diameter, supermoon/micromoon classification, Blue Moon detection, and monthly Full Moon naming integration.
2. **Lunar & Solar Eclipses:** Meeus Ch. 54 full classification (lunar: total/partial/penumbral; solar: total/annular/hybrid/partial) with month and upcoming-year lookup.
3. **Meteor Showers:** Offline annual catalog of major showers (Quadrantids, Lyrids, Eta Aquariids, Delta Aquariids, Perseids, Orionids, Leonids, Geminids, Ursids) with active/peak dates, ZHR, radiant, and real moonlight-interference rating.
4. **Bright Planetary Conjunctions:** Pure-JVM Standish Keplerian positions for Venus, Mars, Jupiter, Saturn + lunar ecliptic position -> close Moon–planet conjunctions (`<= 7 deg`) with plain-language sky-finding hints.
5. **Offline City Picker & Horizon Times:** Curated ~200–250 world + RU/CIS city dataset (`res/raw/cities_v1.txt`, ~10–15 KB) with instant offline RU/EN search and iterative Moonrise / Moonset / Sunrise / Sunset + Golden Hour & Blue Hour calculations (zero location permissions).
6. **Homescreen Widgets Upgrade (approved by owner):**
   - **Week widget:** align 7-day strip to device locale's first day of week (Mon in RU/EU, Sun in US) with today highlighted in-place; lighten date numbers to match thin weekday typography.
   - **Today's Phase widget:** format dates naturally ("17 декабря" / "Dec 17", no year) and add 3-tier responsive layout (1x1 mini / 2-cell half-row with compact phase labels like "1/4" & lunar day only, dropping illumination & "Next" / full-row with all details).
   - **3rd widget ("Sky Radar" — Option 1, replacing Full Moon Countdown in-place):** preserve existing widget receiver compatibility while showing the nearest notable sky event (meteor shower peak, bright Moon–planet conjunction, lunar/solar eclipse, supermoon/Blue Moon, or nearest key phase + rise/set fallback).

## Planned Modular Layout (`<= 300`L Green Band)
- **Wave 1 — Pure Astronomy & City Core (zero `android.*` imports):**
  - `domain/astronomy/LunarDistanceAndEvents.kt` (~160L)
  - `domain/astronomy/EclipseCalculator.kt` (~190L)
  - `domain/astronomy/MeteorShowerCatalog.kt` (~150L)
  - `domain/astronomy/PlanetaryConjunctionMath.kt` (~220L)
  - `domain/astronomy/RiseSetSunMoonMath.kt` (~220L)
  - `domain/astronomy/OfflineCityMath.kt` + `res/raw/cities_v1.txt` (~10–15 KB)
  - Dedicated JVM unit tests for every module in `app/src/test/java/app/lunarium/domain/astronomy/`.
- **Wave 2 — Calm Dark-Glass UI & RU/EN Copy:**
  - `ui/i18n/LunariumAstroCopy.kt` (~200L)
  - `ui/components/MoonSkyStrip.kt` (~120L) & `ui/components/MoonAstronomySheet.kt` (~200L)
  - `ui/components/CalendarEventsStrip.kt` (~140L)
  - `ui/components/CityPickerDialog.kt` (~180L) + persisted city preference (`CityPrefs.kt`)
  - Minimal hook-up in `MoonTodayScreen.kt` (`<= 280`L), `CalendarScreen.kt` (`<= 285`L), and `SettingsDialog.kt` (`<= 300`L).

## Pending UX / Scope Forks for Owner
1. **Surface placement for Sky Events & Golden/Blue Hour:**
   - Option 1 (recommended): Compact summary chips on Moon & Calendar + calm dark-glass "Sky Events" sheet.
   - Option 2: Full stacked cards directly inside the scrollable Moon tab.
2. **Default city before manual pick:**
   - Option 1 (recommended): Unset initially with a 1-tap "Pick city" chip on Moon/Calendar and in Settings (zero assumptions, zero location prompts).
   - Option 2: Pre-select a language/timezone-matched fallback city (changeable anytime).
3. **Blue Moon rule:**
   - Option 1 (recommended): Calendar Blue Moon (2nd full moon in a calendar month).
   - Option 2: Both calendar and seasonal Blue Moon (3rd of 4 full moons in a season).
