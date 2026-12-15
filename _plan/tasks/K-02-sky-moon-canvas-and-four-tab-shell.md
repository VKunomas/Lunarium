# K-02 — Shared Canvas Star Sky, Moon Disk with Disk-Bound Scrubbing & 4-Tab Shell

## Live Handoff
- **Status:** `✓` done (local offline 16-core Gradle build, 10/10 JUnit tests, R8 release APK `1,197,258` bytes / `1.14 MiB`, `aapt2`/`apksigner` `verify_apk.py`, and `verify_k02_static.py` all green)
- **Stop Point:** Completed full `app.mooncover` -> `app.lunarium` rename/package migration, portable `.toolchain/` setup (Temurin JDK 17, Gradle 8.10.2, Android SDK 35 + build-tools 35.0.0), and real local offline compilation & APK verification (`scripts/gradle_local.sh testDebugUnitTest assembleRelease --offline` -> 33s; R8 release APK `1,197,258` bytes <= 8 MB limit; `MoonCalculatorParityTest` 5/5 + `MoonLightingAndScrubTest` 5/5 passed). All 16 Kotlin/Java files `<= 294` lines (`AUDIT_CLEAN`).
- **Findings:** Keeping `syncWebAssets` and `REQUIRED_WEB` intact through K-02 preserves compatibility with `scripts/verify_apk.py` until K-03 removes legacy root web files. Custom `ImageVector` icons and `java.util.*` date/time keep zero extra dependencies and 100% API 24 compatibility.
- **Next Concrete Step:** Run `! коммит` (and `! пуш` if desired to validate CI compile + APK build on GitHub Actions) or proceed directly to **K-03** (native monthly Calendar grid & Birthday Moon parity, remove legacy v1.0 web files from `main`, and update `scripts/verify_apk.py` for pure native APK).
- **Files in Flight:** `_agents/profile.json`, `README.md`, `scripts/verify_apk.py`, `scripts/verify_k02_static.py`, `android/app/build.gradle`, `android/app/proguard-rules.pro`, `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/res/values/styles.xml`, `android/app/src/main/res/drawable-nodpi/moon_full.webp`, `android/app/src/main/java/app/lunarium/**`, `android/app/src/test/java/app/lunarium/**`

---

## Goal
Unify remaining live project identifiers and Android package structure under `Lunarium` / `app.lunarium` (D-05), replace the legacy v1.0 WebView `MainActivity` with the v2.0 native Jetpack Compose 4-tab shell (`Moon`, `Calendar`, `My Moon`, `Moon World`), and port the animated Canvas star sky and spherical Lambertian Moon disk with conflict-free disk-bound horizontal scrubbing and `‹` / `›` date stepping.

## Scope & Acceptance Criteria
1. **Rename & Package Cleanup (`app.lunarium`):**
   - Update `_agents/profile.json` (`project_id: "lunarium"`), `README.md`, `scripts/verify_apk.py`, `android/app/build.gradle` (`namespace "app.lunarium"`), `proguard-rules.pro`, `AndroidManifest.xml`, and `styles.xml` (`Theme.Lunarium`).
   - Migrate `domain/astronomy` (`MoonModels`, `MoonEphemerisTables`, `MoonCalculator`, `MoonCalculatorParityTest`) and `UpdateChecker` from `app.mooncover` to `app.lunarium`, removing the obsolete `app/mooncover/` directory and WebView `MainActivity.java`.
2. **Shared Canvas Star Sky (`ui/sky/StarSkyCanvas.kt`):**
   - Continuous animated full-screen Compose `Canvas` behind all 4 tabs: deep night vertical gradient + dual radial nebula glows, 2 tiled star layers (`400x400` & `290x290`) shifting with tab parallax depth, staggered star twinkling, periodic diagonal meteor bursts, and subtle upper-sky Sputnik-1 pass. Respect system reduced-motion setting.
3. **Spherical Moon Disk & Disk-Bound Scrubbing (`domain/astronomy/MoonLighting.kt`, `ui/moon/MoonDiskCanvas.kt`, `ui/screens/MoonTodayScreen.kt`):**
   - Bundle `moon-full.webp` as `res/drawable-nodpi/moon_full.webp` and render exact v1.0 spherical Lambertian phase shadow (`DISK = 0.965`, `SOFT = 0.07`, `EARTH = 0.17`, waxing right-lit / waning left-lit) + pulsing 7 s radial halo + 14 s idle float.
   - Bind horizontal drag scrubbing strictly to the circular Moon disk (`10.dp = 1 day`, 1000 ms hold + 2300 ms cubic ease-in-out return to Today), flanked by sticky `‹` (`-1d`) / `›` (`+1d`) step buttons, Today reset pill, golden-shimmer hint, 2x2 stats grid, and live Full Moon countdown.
4. **4-Tab Fade/Parallax Shell & RU/EN Settings (`ui/LunariumApp.kt`, `ui/screens/PlaceholderTabs.kt`):**
   - Smooth crossfade + subtle horizontal parallax slide between `Moon` (`Луна`), `Calendar` (`Календарь` with live upcoming month quarters preview), `My Moon` (`Моя Луна`), and `Moon World` (`Мир Луны`), without full-screen swipe gestures that fight Moon scrubbing.
   - Top bar with Lunarium branding and Settings dialog (`RU` / `EN` toggle persisted in `SharedPreferences`, default `ru`).
5. **Modularity & Verification:**
   - Every Kotlin/Java file `<= 300` lines (green band), zero `android.*` imports in `domain/astronomy/`, API 24 compatible (`java.util.*`, custom `ImageVector` icons).
   - Add JUnit 4 tests (`MoonLightingAndScrubTest.kt`) + local static/formula parity verifier (`scripts/verify_k02_static.py`) and ensure `python3 scripts/verify_apk.py --self-test` passes.
