<!-- ideas-index: K-08a:4, K-08b:4, K-09:2, K-11:1 -->
# Execution Plan — Lunarium (Лунариум) Native Kotlin v2.0

**Active Architect (`A`):** `gemini-4-neon-high` (`_agents/profile.json`)
**Workers (`scout` / `executor`):** `gemini-4-hydrogen-high`
**Status Legend:** `✓` done · `▷` in progress · `■` queued · `‖` paused · `✕` dropped

## Orchestration Operating Notes for Neon High
1. Follow `_agents/profile.json` strictly: delegate read-only inspection/diagnostics to `scout` (`gemini-4-hydrogen-high`) and file mutations + acceptance checks to `executor` (`gemini-4-hydrogen-high`) via scoped passports in `_plan/runs/<conv_id>/passport.md`. Never use `inherit` or `self`.
2. Respect line-count bands on all new Kotlin files: `<= 300` green / `301–400` yellow / `> 400` hard red. Keep pure astronomy math Android-free (`domain/astronomy`) with deterministic JVM unit tests.
3. Enforce APK diet (`<= 8 MB` release APK with R8 shrinking) and Variant B opt-in network policy (`INTERNET` declared solely for explicit user-triggered update checks) in `scripts/verify_apk.py`.
4. Official v2.0 app brand is **Lunarium / Лунариум** with clean package ID `app.lunarium` (D-05); v1.0 web baseline preserved in branch `archive/v1-web`.
5. Primary build & test loop runs **locally** via `scripts/gradle_local.sh` against the workspace-scoped portable `.toolchain/` (OpenJDK 17 + Gradle 8.10.2 + Android SDK 35, `--offline` inside sandbox after cache warmup; D-06). Laptop has 16 CPU cores + `NVIDIA RTX A2000 (4 GB VRAM)` GPU available for heavy procedural asset/ephemeris tasks.
6. Release versioning: Phase 2 shipped as `1.0.1` (`versionCode 2`); **closing Phase 3 (`K-07b` + `K-10` + `K-08a`) triggers the next GitHub Release** (signed `Lunarium.apk`, next version bump) before moving into Phase 4; completion of all 4 phases targets `1.1.0`.
7. **Parallel-by-Default Executor Rule:** when a wave splits into `2–3` independent non-overlapping file tracks, Architect MUST launch `2–3` parallel `executor` workers in isolated `workspace: "share"` working copies with per-worker passports/receipts, reserving sequential runs only for true file/artifact dependencies.
8. **Mandatory Side-by-Side Test Build Rule (`Lunarium-Test.apk`):** before official release or `! коммит`, ALWAYS deliver phone-test builds via `assembleLocalTest -PtestBuildLetter=<next>` (sequential letter: `1.0.6-test.a` -> `1.0.6-test.b` -> `1.0.6-test.c`, package `app.lunarium.test`, output `android/app/build/outputs/apk/localTest/Lunarium-Test.apk`), verified via `scripts/verify_apk.py` and `output-metadata.json`. Never offer only `release` APK for live testing.

---

## Archive — v1.0 WebView Prototype (Completed)
- `✓` **T-01** — [Git baseline & Android toolchain probe](tasks/T-01-repo-and-toolchain-baseline.md)
- `✓` **T-02** — [Responsive phone layout & safe-area insets](tasks/T-02-phone-screen-layout-and-touch-ux.md)
- `✓` **T-03** — [Touch affordances & mobile calendar tap ergonomics](tasks/T-03-mobile-calendar-tap-and-app-ergonomics.md)
- `✓` **T-04** — [Zero-permission Android WebView shell & adaptive icon](tasks/T-04-android-offline-webview-shell.md)
- `✓` **T-05** — [Gradle asset sync, APK signing & structural verification](tasks/T-05-apk-build-signing-and-verification.md)

---

## Phase 1 — Foundation 2.0: Native Kotlin + Compose Core
- `✓` **K-01** — [Archive v1.0 web baseline, scaffold Kotlin + Compose + R8 project & port astronomy engine with parity tests](tasks/K-01-kotlin-compose-scaffold-and-astronomy-port.md)
- `✓` **K-02** — [Shared Canvas star sky, Moon disk with disk-bound scrubbing (`‹`/`›`) & 4-tab fade/parallax shell](tasks/K-02-sky-moon-canvas-and-four-tab-shell.md)
- `✓` **K-03** — [Native Calendar & Birthday Moon parity, clean v1.0 web files from `main` & CI APK check (`<= 8 MB`)](tasks/K-03-calendar-birthday-parity-and-ci-check.md)

## Phase 2 — Homescreen Widgets & Offline Notification Hub
- `✓` **K-04** — [Glance homescreen widgets: Today's Phase, Week Ahead & Full Moon Countdown](tasks/K-04-glance-homescreen-widgets.md)
- `✓` **K-05** — [Offline `AlarmManager` notification hub (Full/New Moon) & opt-in update check (Variant B)](tasks/K-05-offline-notifications-and-optin-updates.md)
- `✓` **K-05b** — [Seamless in-app APK self-update (direct download, SHA-256 verification & native Android installer)](tasks/K-05b-in-app-seamless-update.md)

## Phase 3 — Astronomy+, Visuals, "My Moon" & Living World (GitHub Release Milestone)
- `✓` **K-06** — [Supermoons/distance, eclipses, meteor showers, planetary conjunctions & offline city rise/set](tasks/K-06-extended-astronomy-and-offline-cities.md)
- `✓` **K-07** — [Interactive crater/sea map, "Visible Today in Binoculars" & "Moon Dance" time-lapse with libration](tasks/K-07-craters-binoculars-and-moon-dance.md)
- `✓` **K-07b** — [Unified gold UI polish, frameless 3D Lunarium, comets/parallax, Sky planets & Telescope sky](tasks/K-07b-design-polish-and-sky-pass.md)
- `✓` **K-10** — [My Moon: rich Birthday Moon, privacy-first Lunar Passport export, Two-Birthdays Compatibility, biorhythms & journal](tasks/K-10-my-moon-passport-compatibility-journal.md)
- `✓` **K-10c** — [My Moon magic: 4 Focus Lenses, Hold-to-Reveal Tarot, Friend's Forecast shimmer, Evening Echo, Lunar Pattern & 4-mode Lunar Breathing](tasks/K-10c-my-moon-magic-and-polish.md)
- `✓` **K-10e** — [My Moon live-test polish (`1.0.6-test.a`): letter test versioning, layout de-clutter, 2×2 verdict grid, `Тело/Эмоции/Ум`, real Vibrator breathing wave & 3 themes, Telescope VP8L normal map](tasks/K-10c-my-moon-magic-and-polish.md)
- `✓` **K-10f** — [Visual Polish Wave 1 (`1.0.6-test.b`, `54d2681`) + remaining «Моя Луна» / «Мир Луны» delivered in `K-10g.1` (`1.0.6-test.c`)](tasks/K-10f-mymoon-calm-redesign-sky-orrery.md)
- `✓` **K-10g** — [2-Chat Unified My Moon Upgrade: Wave 1 (`1.0.6-test.c`, `5.64 MiB`) + Wave 2 (`1.0.6-test.e`, `7.13 MiB`, 178/178 tests: Lunar Tarot Sanctuary with 22 gilded collector WebP Major Arcana + symmetrical card back, 5 spreads + tactile fan, Synodic Mirror, Deck Atlas + 6 Sky/Planetarium/My Moon/Moon World polish fixes)](tasks/K-10g-lunar-compass-calibration-and-tarot-sanctuary.md)
- `■` **K-10h** — [Immersion & Personal Hook (`1.0.6-test.f`): photorealistic Milky Way WebP panorama, ambient self-onboarding cues (Moon Dance separation, Tarot/Quiz hints), +0.3s Planetarium dimming & rename, 24–30 world myths & Moon World differentiation, plus research-backed «Моя Луна» 3-second personal hook & 2-tier sub-sanctuary aesthetics](tasks/K-10h-immersion-my-moon-hook-and-milky-way.md)
- `■` **K-08a** — [Living Rewards, "Call of the Seed" & Moon Flower Tamagotchi (Rover, Polar Aurora, Stardust, Ghost Bud & Observatory Shelf)](tasks/K-08a-living-rewards-and-moon-flower.md) `[ideas: 4]`

## Phase 4 — Visual Themes, "Moon World" & Release Polish
- `■` **K-08b** — [Procedural Moon styles + custom photo (app & widgets), OLED/red night themes, Southern flip & haptics](tasks/K-08-styles-themes-hemisphere-and-haptics.md) `[ideas: 4]`
- `■` **K-09** — [Moon World: offline encyclopedia, myths, 29–30 lunar day Tarot & opt-in Daily Hint (Pure Astronomy toggle)](tasks/K-09-moon-world-lore-tarot-and-daily-hint.md) `[ideas: 2]`
- `■` **K-11** — [Lunarium visual/icon polish & store-ready offline/opt-in description](tasks/K-11-final-brand-and-release-polish.md) `[ideas: 1]`
