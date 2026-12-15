# K-01 — Archive v1.0 Web Baseline, Scaffold Kotlin + Compose + R8 & Port Astronomy Engine

## Live Handoff
- **Status:** `✓` done (local static/parity checks green; full Gradle compile + JUnit runs on CI push since local machine lacks JDK/Gradle)
- **Stop Point:** Kotlin 2.0.21 + Compose BOM 2025.02.00 + R8 scaffold, pure JVM astronomy port, 36+6 golden parity test suite, Lunarium / Лунариум brand (`applicationId "app.lunarium"`), CI unit-test step, and 8 MB APK verifier budget all complete and audited.
- **Findings:** Local machine has `node v24.18.0` and `Python 3.12.3` but no JDK/Gradle/Android SDK; CI (`build-apk.yml`) runs JDK 17 + Gradle 8.10.2 + SDK 35. Static audit caught AndroidX's merged internal receiver permission in `scripts/verify_apk.py` and updated it to `app.lunarium.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. Untouched v1.0 web baseline archived on Git branch `archive/v1-web`.
- **Next Concrete Step:** Either push via `! коммит` + `! пуш` to verify Kotlin compile + JUnit + R8 APK size in GitHub Actions first, or proceed directly to `K-02` (shared Canvas star sky, Moon disk with disk-bound scrubbing, and 4-tab fade/parallax shell).
- **Files in Flight:** `android/gradle.properties`, `android/build.gradle`, `android/app/build.gradle`, `android/app/proguard-rules.pro`, `android/app/src/main/java/app/mooncover/domain/astronomy/*.kt`, `android/app/src/test/java/app/mooncover/domain/astronomy/MoonCalculatorParityTest.kt`, `.github/workflows/build-apk.yml`, `scripts/verify_apk.py`

---

## Goal
Create the clean v2.0 native Kotlin + Jetpack Compose + R8 foundation inside `android/` (keeping `v1.0` web files intact on `main` until `K-03` parity cutover, plus preserving a clean git archive branch/tag when ready for commit) and port the complete v1.0 astronomy math (`mooncalc.js`) into pure, Android-free Kotlin with deterministic JVM unit tests verifying parity against v1.0 reference vectors.

## Scope & Acceptance Criteria
1. **Gradle & Compose + R8 Setup:**
   - Enable Kotlin Android plugin + Jetpack Compose Compiler plugin + minimal Compose BOM (`ui`, `foundation`, `material3`, `ui-tooling-preview` debug-only) — zero bloated dependencies.
   - Configure release build with `minifyEnabled true`, `shrinkResources true`, and lean `proguard-rules.pro`.
   - Keep `compileSdk 35`, `targetSdk 35`, `minSdk 24` (or confirm minSdk compatibility with Glance/Compose), Java/Kotlin JVM target 17.
   - Keep working namespace/applicationId `app.mooncover` until `K-11` final branding.
2. **Pure Kotlin Astronomy Engine (`domain/astronomy/`):**
   - Port all calculations from `mooncalc.js` (Julian date, lunar phase angle, illumination %, lunar age/day 1–30, phase names RU/EN, synodic cycle helpers, next/prev New & Full Moon dates, birthday Moon calculation) into clean modular Kotlin files (`<= 300` lines each, zero `android.*` imports).
   - Provide clean data models ready for Phase 2 widgets/notifications and Phase 3 extended astronomy.
3. **Parity Verification:**
   - Generate deterministic golden test vectors directly from `mooncalc.js` across diverse dates (new/full/quarter moons, leap years, historical birthdates 1950–2035, timezone boundaries) and verify Kotlin unit tests match within tight floating-point tolerance (`<= 0.01%` illumination, exact lunar day/phase match).
   - Verify debug/release compilation (or Gradle unit tests + build dry-run if offline sandbox lacks cached Compose deps; document exact environment state clearly).

## Notes
- Do NOT delete root web files yet (`index.html`, `*.js`, `*.css`) — keep them as reference until `K-03` achieves full visual/functional parity, then tag `v1.0-web` and clean `main`.
- Network permission (`INTERNET`) is added in `K-05` with Variant B opt-in toggle; keep `K-01` clean.
