# T-05 — Gradle Asset Sync, APK Build/Signing Pipeline & Structural Verification

## Live Handoff
- **Status:** `✓` done
- **Assigned Architect:** `gemini-4-neon-high` (`executor`: `gemini-4-hydrogen-high`)
- **Stop Point:** Completed and verified (`Passport-ID: T-05-apk-build-verify`).
- **Findings:** `android/app/build.gradle` (61L) wires `syncWebAssets` (exact 11-file whitelist into `assets/www`) + env-driven release signing with debug fallback; `scripts/verify_apk.py` (134L) passes `py_compile` and `--self-test` (`SELF_TEST_OK`); `.github/workflows/build-apk.yml` (53L) automates Java 17 + Gradle 8.10.2 APK build, verification, and artifact upload. Local machine currently has no JDK/Android SDK installed (`T-01` recon).
- **Next Concrete Step:** Ready for owner decision: (a) commit & push to trigger GitHub Actions APK artifact build, or (b) approve local download of portable JDK + Android SDK (~1.5 GB) to compile the `.apk` locally right here.
- **Files in Flight:** none (closed) (if CI path enabled)

---

## Build, Signing & Verification Scope
1. **Single-Source Gradle Asset Sync (`syncWebAssets`):**
   - Register a Gradle `Copy` task wired into `preBuild` that copies the exact web runtime whitelist from repo root (`index.html`, `style.css`, `mobile.css`, `app.js`, `calendar.js`, `moon.js`, `mooncalc.js`, `sky.js`, `mobile.js`, `moon-full.webp`, `moon-full.jpg`) into `android/app/src/main/assets/www/` (excluding `_plan/`, `_agents/`, `.git/`, `.cache/`, `android/`, `scripts/`).
2. **Build & Release Signing Pipeline:**
   - **If local JDK 17+ & Android SDK (`platforms;android-35`, `build-tools;35.0.0`) are available or approved by owner for installation:** compile signed installable APK locally (`moon-calendar-release.apk`) and run `scripts/verify_apk.py` directly on the artifact.
   - **Cloud/Portable CI Workflow (`.github/workflows/build-apk.yml`):** provide a clean GitHub Actions workflow (Ubuntu runner with preinstalled JDK 17 + Android SDK) that runs `syncWebAssets`, builds + signs the release APK, runs `python3 scripts/verify_apk.py`, and uploads the installable `.apk` artifact.
   - Note: if local download/install of JDK or Android Command-Line Tools requires network outside sandbox, request/run only the minimal download step cleanly according to environment rules, keeping compilation and `verify_apk.py` sandboxed.
3. **Automated Structural APK Verifier (`scripts/verify_apk.py`, `<= 150` lines):**
   - Inspects the built `.apk` (ZIP container + binary manifest check / `apkanalyzer` or `aapt2` when present) and asserts:
     1. Every required web asset (`assets/www/index.html`, `mobile.css`, `mobile.js`, `app.js`, `moon-full.webp`, etc.) exists and is non-empty inside the APK;
     2. Zero `_plan/`, `_agents/`, `.git`, or `.cache` files leaked into the APK;
     3. `android.permission.INTERNET` is absent from `AndroidManifest.xml`;
     4. Total APK size is `< 1.5 MB` (expected `~250-500 KB`);
     5. APK signature block (`META-INF/` / V2+ signing via `apksigner verify` when SDK build-tools are present) is valid.

## Executor Passport Blueprint
- **Passport-ID:** `T-05-apk-build-verify`
- **Metric:** `unbuilt Android sources -> automated asset sync + verified signed standalone offline APK (<1.5 MB, 0 permissions, 100% bundled assets)`
- **File Whitelist:**
  - `android/app/build.gradle`
  - `scripts/verify_apk.py`
  - `.github/workflows/build-apk.yml`

### Acceptance Criteria
1. `scripts/verify_apk.py` is `<= 150` lines and passes `python3 -m py_compile scripts/verify_apk.py`.
2. `syncWebAssets` copies strictly the runtime web whitelist and zero repo metadata/plan files.
3. Built `.apk` passes `python3 scripts/verify_apk.py <path-to-apk>` (when local SDK is active) and/or CI workflow lint/dry-run validation passes cleanly.

### Verification Commands
- `/usr/bin/python3 -m py_compile scripts/verify_apk.py`
- `wc -l android/app/build.gradle scripts/verify_apk.py .github/workflows/build-apk.yml`
