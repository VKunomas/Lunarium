# Task K-10 — My Moon, Lunar Passport, Compatibility, Biorhythms, Journal & v1.0.6 Polish

## Live Handoff
- **Status:** `✓` done (2026-12-16, including K-10b UX overhaul & side-by-side grey-icon `Lunarium-Test.apk`)
- **Stop Point:** K-10 + K-10b UX pass complete and verified locally (`123/123` tests, `K03_STATIC_OK` across `130` files max `390`L, signed R8 `Lunarium-Test.apk` `3,024,632` bytes / `2.88 MB`). Official `release` build untouched pending owner's `! коммит` / release step.
- **Key Results:**
  - **Side-by-Side Test Workflow (`localTest`):** `app.lunarium.test` (`Лунариум Тест` / `Lunarium Test`), neutral grey launcher icon (`src/localTest/res/drawable/ic_launcher_*.xml`), R8-minified ~2.88 MB; official GitHub app stays completely isolated and untouched.
  - **My Moon K-10b Redesign:** when birthday is already set in Settings, redundant birthdate input form AND birthdate text are hidden; leads with compact Birth Moon Hero + 4 action pills (**Passport**, **Compatibility**, **Journal**, **For a Loved One**) -> centerpiece **Daily Verdict** card (with harmonic score + Share Forecast Card PNG button) -> modular conclusion cards (**Birth Moon Resonance**, **Daily Biorhythms 23/28/33**, interactive tap-to-reveal **Daily Tarot Card**, **Daily Lunar Aspect**; Tarot/horoscope hidden when **Pure Astronomy** is ON).
  - **Forecast for a Loved One + Shareable Card:** dedicated sheet allowing optional name + birth date without overwriting user's saved birthday, generating today's verdict & shareable/savable starry `1080×1440` PNG card with subtle Lunarium brand footer (`DailyVerdictCardExporter`).
  - **Lunar Passport Fix:** scrollable preview + always-visible pinned bottom action bar (`navigationBarsPadding`) with both **Save to gallery** (`MediaStore`) and **Share** buttons; birth date omitted by default.
  - **Journal, Observatory Badges & Daily Push:** live `MiniMoonCanvas` + lunar day/illumination in note editor top-right corner; top 3 observatory badges switched to calm random-order sparkles + clockwise golden rim sweep + subtle sky-tools invite hint; `DAILY_PERSONAL` push delivers the synthesized Daily Verdict (honoring Pure Astronomy).
  - **v1.0.6 Polish (Shipped in K-10):** pure live starry sky behind Secrets of Lunarium + star/meteor reveal; zero-jitter tabular Moon Dance strip + calm silver scrubber; textured tidally-locked 3D Moon with Earthshine + 3.5s tap/`?` hint. Telescope ultra-sharp NASA LRO asset bake deferred to `K-11` (requires network download).
- **Next Step:** Owner tests [Lunarium-Test.apk](android/app/build/outputs/apk/localTest/Lunarium-Test.apk) on phone; in a **fresh chat** (context reached red threshold), run `! коммит` (staging strictly K-10/K-10b/localTest files, leaving sibling `K-08a` untouched) + build official release `Lunarium.apk` when ready, then proceed to `K-08a`.

---

## Scope & Acceptance Criteria
1. **Rich Birthday Moon & Empty-State Preview:** feather-light postcard gold framing on Birthday Moon; calm muted preview badges for locked personal modules (Horoscope, Tarot, Biorhythms, Passport) when birthday is unset.
2. **Personal Daily Synthesis & Offline Biorhythms (`birth_ymd`):** pure JVM 23/28/33-day biorhythm curves + deterministic daily birth-date Tarot & lunar horoscope card; respects global **Pure Astronomy** toggle; extensible slot for future geomagnetic index.
3. **Privacy-First Lunar Passport PNG Export:** clean modal preview sheet + high-DPI Android Canvas PNG export via `FileProvider` + native Share Sheet; **birth date omitted by default** (`includeBirthDate = false`).
4. **Two-Birthdays Compatibility:** pure JVM phase-angle resonance, illumination balance & biorhythm sync calculator + clean modal comparison sheet with dual Moon visuals.
5. **Personal Offline Lunar Journal:** zero-dependency `org.json` local storage (`lunar_journal.json`) with mood tags, auto-captured Moon phase/lunar day, add/edit/delete, and chronological browsing sheet.
6. **Personal Moon Notifications & Pure Astronomy Toggle:** opt-in monthly **Lunar Return** & daily **Personal Moon** offline `AlarmManager` notifications + `Pure Astronomy` switch in Settings.
7. **Bundled v1.0.6 UI Polish (`_plan/IDEAS.md` L24–26):**
   - **Secrets of Lunarium:** hide underlying main-screen chrome/icons behind the translucent scrim so only the live starry sky shows; add twinkling stars & shooting meteors during upward reveal.
   - **Moon Dance & 3D Lunarium:** zero-jitter fixed-width tabular bottom telemetry strip + calm muted moonlight silver scrubber; realistic textured tidally-locked orbital Moon with pale-blue Earthshine (zero default diagram lines) + tap/`?` ephemeral 3.5s synchronous-rotation tether hint.

## Verification Gates
- `python3 scripts/verify_k02_static.py` (0 violations, every `.kt` file `<= 400` lines, prefer `<= 300` green)
- `./scripts/gradle_local.sh testDebugUnitTest` (all existing + new K-10 JVM tests pass)
- `./scripts/gradle_local.sh assembleRelease && python3 scripts/verify_apk.py android/app/build/outputs/apk/release/Lunarium.apk` (`<= 8 MB`, zero forbidden permissions)
