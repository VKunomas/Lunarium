# K-07 — Interactive Crater/Sea Map, "Visible Today in Binoculars" & "Moon Dance"

## Live Handoff
- **Status:** `✓` Done (Wave 1 + Wave 2 + 2 Owner Device Polish Passes verified; ready for final Pixel 9 Pro XL test & `! коммит` in fresh chat, then next wave: K-09 Facts<->Quiz coin-flip token + Secrets of Lunarium + K-08 Live Sky Dome in 3 parallel executors)
- **Stop Point:** K-07 Waves 1 & 2 + 2 Owner Device Polish Passes (layered `SputnikPassOverlay` passing behind Moon UI chrome & over the Moon disk, proportional `7.45R`/`9.0R` antennas, `fade >= 0.55f` / `satProg >= 0.14f` beep gate, `CalendarScreen` subtle Today border + `CalendarEventLegend`, `MoonMapViewport` quarter/half/full km scale ticks, `decorFitsSystemWindows = false` edge-to-edge `MoonBinocularsOverlay` & `MoonDanceDialog` with continuous `withFrameNanos` loop + seam fade, and `SuppressSkyAmbientHaptics()` / `tickLensDetent` / `pulsePerigeeBreath`) complete and verified. Static check (`87` files, max `297`L <= `300`L), unit tests (`15` suites / `65` tests, `0` skipped, `0` failures), R8 release APK (`android/app/build/outputs/apk/release/Lunarium.apk`, `2,743,946 bytes` / `2.62 MB` <= `8 MB`), and `verify_apk.py` (`APK_OK`, bundled `moon_full.webp` + `moon_normal.webp`, `VIBRATE` allowlisted) all green.
- **Metrics (Before -> After):**
  - Moon assets: `57 KB` (`240x240` flat) -> `0.505 MB` (`1024x1024` paired NASA LRO albedo + LOLA 3D normal WebP), rendered at `512px` main / `1024px` Telescope zoom / `256px` 60-frame Moon Dance.
  - Kotlin codebase: `87` files, max `297L` (`SettingsDialog.kt`; `SkyEventRenderer.kt` `250L`, `StarSkyCanvas.kt` `272L`, `MoonTodayScreen.kt` `276L`, `CalendarScreen.kt` `282L`, `MoonDanceDialog.kt` `236L`).
  - Unit tests: `15` suites / `65` tests passing (`0` failures, `0` skipped).
  - Release APK: `android/app/build/outputs/apk/release/Lunarium.apk` (`2.62 MB`, `2,743,946 bytes`).
- **Next Concrete Step:** Final Pixel 9 Pro XL smoke test of `android/app/build/outputs/apk/release/Lunarium.apk` and `! коммит` in fresh chat, then launch next wave (K-09 Facts<->Quiz coin-flip token + Secrets of Lunarium + K-08 Live Sky Dome in 3 parallel executors).
- **Files in Flight:** Uncommitted K-07 Wave 1 + Wave 2 + 2 Owner Device Polish Passes implementation, assets & plan updates (ready for commit).

---

## Scope (`_plan/ROADMAP.md` Phase 3)
1. **Interactive Crater & Sea Map:** Curated catalog of ~20–24 iconic lunar Maria and Craters with selenographic coordinates `(latDeg, lonDeg)`, diameter, instrument difficulty, and orthographic disk projection shifted by optical libration.
2. **"Visible Today in Binoculars":** Solar selenographic colongitude & per-feature solar altitude (`1°..18°` peak shadow zone near the terminator) ranking the best craters and sunlit seas for any selected date.
3. **"Moon Dance" Time-Lapse:** 5-second looping 1-lunation animation (60 deterministic frames across `29.53` days) combining phase illumination, optical libration `(l, b)` wobble, and real perigee–apogee apparent size breathing (`±7%`).

## Planned Waves (`<= 300`L Green Band)
- **Wave 1 — Pure Astronomy Core (zero `android.*` / `java.time.*`):**
  - `domain/astronomy/LunarFeaturesCatalog.kt` (~170L)
  - `domain/astronomy/LunarLibrationAndBinocularsMath.kt` (~240L)
  - `test/.../domain/astronomy/K07LibrationAndFeaturesTest.kt` (~140L)
- **Wave 2 — Explore UI & Copy (after owner confirms 2 UX forks):**
  - `ui/i18n/LunariumExploreCopy.kt` (~220L)
  - `ui/components/MoonFeatureMapOverlay.kt` (~170L)
  - `ui/components/BinocularsSheet.kt` (~160L)
  - `ui/components/MoonDanceDialog.kt` (~190L)
  - Minimal triggers in `MoonTodayExtras.kt` & `MoonTodayScreen.kt` (`<= 280`L).

## Pending UX Forks for Wave 2
1. **Interactive Sea/Crater Map placement:**
   - Option 1 (recommended): Dedicated zoomed Moon Map / Binoculars overlay (keeps main Moon screen uncluttered and phase-scrubbing smooth).
   - Option 2: Toggleable pins directly on the main Moon disk.
2. **Moon Dance libration visual emphasis:**
   - Option 1 (recommended): Authentic `±7%` size breathing + subtle live `l° / b°` crosshair & libration wobble indicator.
   - Option 2: Slightly exaggerated (~2x) libration marker shift on a subtle grid so the wobble stands out more on small screens.
