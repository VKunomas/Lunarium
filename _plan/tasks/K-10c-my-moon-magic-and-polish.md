# Task K-10c — My Moon Magic, Focus Lenses, Evening Echo, Lunar Pattern & 4-Mode Lunar Breathing

## Live Handoff
- **Status:** `✓` done (2026-12-17 — K-10c + K-10e Live-Test Polish + Telescope VP8L Normal-Map & Relief Crispness complete in `Lunarium-Test.apk` `1.0.6-test.a`)
- **Stop Point:** Fully verified locally (`139/139` JVM tests across `26` suites, `0` failures, `0` skipped; `K03_STATIC_OK` `files=155` `yellow=20` `max_lines=393`, `0` `.kt` files `> 400L` under `android/app/src/main/java/`; signed R8 `Lunarium-Test.apk` `versionName: "1.0.6-test.a"`, `5,623,004` bytes / `5.36 MB`, `APK_OK`). Official `release` APK untouched pending phone check and `! коммит`.
- **Key Results (K-10c + K-10e Polish):**
  - **Ultra-Sharp 2048×2048 NASA 8K Telescope (VP8L Normal Map):** paired `2048×2048` `moon_full.webp` (`561.4 KB` VP8) + lossless `moon_normal.webp` (`892.5 KB VP8 -> 2.34 MB VP8L`) from NASA 8K LROC albedo + LOLA 16-bit DEM; Telescope renders crisp relief at `2048`px off UI thread while main Moon disk stays fast at `512`px.
  - **Velvet OLED Black Cosmos (Default) + Optional Blue Cosmos + Gyro Parallax:** signature deep velvet black default + Settings toggle `"Синий оттенок космоса"` (`blueSpaceBackdrop`), 8 natural-temperature beacon stars with soft halos & async twinkle, and subtle low-pass gravity/tilt parallax.
  - **Observatory Hint Sync & Refined Tab Choreography:** `"Инструменты неба"` fades in with **+0.5s** lead delay after the shared capsule golden comet-beam starts, stays legible longer, and vanishes completely in stillness; rightmost `MY_MOON` (`Луна · Календарь · Мир Луны · Моя Луна`), sliding bottom-bar indicator pill, viscous adjacent glide, non-adjacent Celestial Depth Cross-Fade, and welcome double-pulse haptic into `Моя Луна`.
  - **My Moon K-10e Polish & Warm Polite Russian:** `1.0.6-test.a` build suffix (`testBuildLetter`); de-cluttered Hero with 4 tool pills moved to `MyMoonToolsFooterCard` at bottom and **«Лунный ориентир»** elevated right below Hero; balanced **2×2** Verdict Focus chips, **«Настрой дня»**, warm polite phrasing, unified `LunariumChrome` circular expand button; full Biorhythm names + `23 / 28 / 33 дня` + inline average badge + upgraded 15-day chart; starry Lunar Breathing Studio w/ Moon heart, `Vibrator`/`VibrationEffect` waveforms, and selectable visual themes; wider `SettingsDialog` with **«Строгая наука»** at the bottom of appearance/haptics.
  - **Parked Owner Ideas (`_plan/IDEAS.md`):** 15-min Sputnik-1 vibration window w/ onboarding ramp (`K-08a`), unlockable Sky Dawn/Dusk/Midnight selector (`K-08a`), zero-permission offline Sky Compass (`K-08b`), and Space Backdrop palette rewards (`K-08b`).
- **Next Step:** Owner live phone check on `Lunarium-Test.apk` (`1.0.6-test.a`), then `! коммит` + official `Lunarium.apk` release build, then proceed to `K-08a`.

---

## Completed Polish Pass (`K-10e` — Owner Live-Test Feedback 2026-12-17, Verified `✓`)
1. **✓ Test Build Letter Versioning (`build.gradle`):** bump a visible sequential letter suffix on every `localTest` build (e.g., `1.0.6-test.a`, `1.0.6-test.b`, `1.0.6-test.c`) shown in Settings -> About and APK versionName (`1.0.6-test.a` verified in `output-metadata.json`).
2. **✓ Observatory Capsule Hint Timing (`ObservatoryBadgeFx.kt`):** delay `"Инструменты неба"` / `"Sky tools"` appearance by **+0.5s** after the golden perimeter comet-beam starts (and keep visible slightly longer) so the eye reliably notices and reads it.
3. **✓ My Moon Layout De-clutter (`MyMoonScreen.kt` + `MyMoonHeroSection.kt` + `MyMoonToolsFooterCard.kt`):**
   - Move the 4 tool pills (**Карта Луны**, **Прогноз другу**, **Совместимость**, **Дневник**) OUT of the top Hero down into a calm **footer section** at the bottom of My Moon (stop them crowding the first screen).
   - Bring **«Лунный ориентир»** cleanly upward right below the live «Ваша Луна сегодня» header (flow: *Today's Moon + Lunar Aspect -> Daily Verdict -> Biorhythms -> Daily Arcana -> Evening Echo / Lunar Pattern / Breathing -> 4 Tools Footer*).
4. **✓ Daily Verdict Visual Harmony, 2×2 Focus Grid & Zero Informal Phrasing (`MyMoonVerdictCard.kt`, `MyMoonK10cVerdictCopy.kt`, `MyMoonK10cModels.kt`):**
   - Add a **4th dialogue chip** to every Focus Lens (`VerdictDialogueChoice` -> 4 options in a balanced **2×2 grid**, eliminating the awkward empty 4th slot — e.g. Work: *«Главный приоритет» / «Общая картина»* + *«Шансы на успех» / «Риск не сделать»*).
   - Rename `Главная волна дня` -> **«Настрой дня»** (owner approved; avoid slang like "вайб").
   - Remove remaining informal `Делай / Не делай` -> polite, warm impersonal phrasing (e.g., **«Лучше поддержать / Стоит отложить»**).
   - Keep clear visual hierarchy (don't flatten to identical weights): **«Настрой дня»** stays the slightly stronger focal anchor, while **«Слепая зона дня»** gets proper readable size + a subtle left accent bar so it feels equally valued; bottom positive/caution pair looks symmetrical and balanced. Keep the 4 Focus Lens pills with percentages (owner loved those!).
5. **✓ Biorhythms Polish (`MyMoonDailySynthesisCard.kt`, `MyMoonBiorhythmDetailSheet.kt`, `MyMoonBiorhythmChart.kt`):**
   - Eliminate ugly abbreviations (`Физ. / Эмоц. / Интелл.`) EVERYWHERE -> full natural words (**«Тело» / «Эмоции» / «Ум»** or **«Физический» / «Эмоциональный» / «Интеллект»**).
   - Explicitly show cycle lengths (**23 / 28 / 33 дня**) in the cycle header.
   - Highlight the average score cleanly inline/in a neat badge (**«Средний фон — 70%»** / **«Общий тонус: 70%»** — never an orphan number on a new line!).
   - Upgrade the 15-day chart to be **taller, crisper, and visually compelling** (subtle gradient fill under curves, clear vertical `"Сегодня"` axis with glowing dots on all 3 curves, unmistakable peak/low callouts).
6. **✓ Unified "Expand / Open Details" Button (`LunariumChrome.kt` + My Moon cards):**
   - Create one consistent signature circular expand button (matching `LunariumCloseCircleButton`'s tactile aesthetic — e.g., circular subtle-gold `↗` or `›` badge) and use it across Biorhythms, revealed Tarot, etc. — replace the awkward upward spoiler arrow on the Tarot card!
7. **✓ Lunar Breathing Studio Immersion, True Vibration Wave & Themes (`LunarBreathingCanvas.kt`, `LunarBreathingSheet.kt`, `LunarBreathingThemePainters.kt`, `LunarBreathingHaptics.kt`, `LunarBreathingCatalog.kt`):**
   - Add real **starry night sky backdrop** + **textured/glowing current Moon phase at the heart of the blooming lotus** so it unmistakably feels like *Lunar* Breathing!
   - Upgrade haptics from faint Compose `TextHandleMove` to real Android **`Vibrator` / `VibrationEffect`** (smooth amplitude-ramped waveform on slow inhale, distinct crisp pulse on double-inhale, complete stillness on hold, gentle fading release on exhale; graceful fallback on devices without amplitude control, respecting `hapticsEnabled`).
   - Implement selectable visual themes for Breathing (*Лунный лотос*, *Звёздный прилив / Орбиты*, *Ночной светлячок*) persisted in `UserProfilePrefs`.
8. **✓ Settings Dialog Layout & Copy (`SettingsDialog.kt`):**
   - Make the Settings dialog slightly wider (reduced horizontal outer margin) so `"Синий оттенок космоса"` fits cleanly on a single line.
   - Fix the extra vertical gap/line-wrapping around `"Синий оттенок космоса"` so title and helper caption sit snugly together.
   - Move `"Чистая астрономия"` to the very bottom of the «Оформление и отклик» section and rename it more clearly/warmly to **«Строгая наука»** (with clear 1-line explanation that it hides Tarot & esoteric hints).
9. **✓ Telescope VP8L Normal-Map & Relief Crispness (`scripts/bake_nasa_moon_assets.py`, `MoonMapViewport.kt`, `android/app/src/main/res/drawable-nodpi/moon_normal.webp`):**
   - Re-baked `moon_normal.webp` as lossless `VP8L` (`892.5 KB VP8 -> 2.34 MB VP8L`) and refined `MoonMapViewport` relief crispness for sharp Telescope crater shading within the `<= 8 MB` APK budget (`5,623,004` bytes / `5.36 MB`).

---

## Final Agreed Scope for K-10c

### 1. My Moon Narrative Flow, 4 Focus Lenses & Rich Daily Verdict
- **Hero (zero repeated birthdate text/input when saved):**
  - Compact Birth Moon Hero with **1 poignant daily intrigue teaser line** (3-second morning hook) + **4 uniform calm action buttons** (no pre-selected highlight on the first button, warm muted silver-gold text instead of harsh white, feedback only on tap):
    - **«Карта Луны»** / `Lunar Card`
    - **«Прогноз другу»** / `Friend's Forecast`
    - **«Совместимость»** / `Compatibility`
    - **«Дневник»** / `Journal`
- **Narrative order (buildup -> climax):**
  1. **Лунный ритм** (Birth Moon resonance + daily conclusion)
  2. **Биоритмы дня** (23/28/33 curves + peak/rest conclusion)
  3. **Аркан дня** (**Hold-to-Reveal** ~0.55s press with rising haptic pulse & glowing gold halo + quick-tap fallback; **strictly fixed height** in folded & revealed states so cards below NEVER jump; richer mystical framing & 2–3 sentence interpretation)
  4. **Лунный ориентир** (hidden in Pure Astronomy mode)
  5. **Итоговый вердикт дня (Grand Finale)** at the bottom:
     - **4 Focus Lenses** right inside the card (zero layout jump): **Общий** (`GENERAL`), **Дела** (`WORK`, Intellectual + phase), **Близкие** (`RELATIONSHIPS`, Emotional + birth resonance + Arcana), **Энергия** (`ENERGY`, Physical + lunar day).
     - **Default Focus & Optional Gender in Settings** (`default_verdict_lens` and `profile_gender`: `UNSPECIFIED` / `MALE` / `FEMALE` in `UserProfilePrefs` + Personal Profile section in `SettingsDialog`, 100% local on-device):
  - Show a clear friendly 1-line helper caption right under the gender selector explaining why it helps: *"Для более точных выводов, рекомендаций и живого обращения лучше указать пол (хранится только на устройстве)"* / *"Specify gender for more accurate insights, guidance, and phrasing (stored strictly on-device)"*.
  - Enables natural grammatical gender agreement in Russian across My Moon, Daily Verdict, Journal reflection prompts, Personal Lunar Pattern (*«чувствовал / чувствовала»*, *«готов / готова»*), and daily push notifications (neutral phrasing when `UNSPECIFIED`).
  - Also adds an optional compact gender chip (`— / М / Ж`) inside «Прогноз другу» so shared friend forecast cards match the recipient's gender naturally!
     - **1-Tap Personal Dialogue Chips** tailored to the active lens (*"На что хочешь сфокусироваться сегодня?" / "В чём нужен совет или предостережение?"*) that shape the verdict's guidance & precaution.
     - **3-Part Compelling Verdict:** **Главная волна дня** + **Слепая зона дня** + **Сегодня: ✓ Делай / ✕ Не делай**.
     - **Standard 3-Node Share Icon** in a neat circular top-right badge exporting the active lens onto the `1080×1440` starry PNG card.

### 2. Friend's Forecast («Прогноз другу») — 1.2s Magic & Viral Card
- Supports optional name, friend's birthday, AND focus lens (`Общий / Дела / Близкие / Энергия`) without touching user's saved profile.
- **1.2-second theatrical lunar calculation shimmer** (*"Сверяю лунный цикл и ритмы дня..."*) before revealing the rich 3-part Verdict card + always-visible Save & Share buttons.

### 3. Evening Echo («Вечернее эхо») & Personal Lunar Pattern («Личный лунный узор»)
- **Evening Echo (Stoic + Daylio):** after 19:00 local time, a calm 2-tap card in My Moon asks *"Попало ли ощущение дня?"* + 1-tap mood selection (zero typing needed!), saving straight into `LunarJournalStore` alongside today's real Moon phase & lunar day.
- **Personal Lunar Pattern (Daylio + How We Feel):** 100% offline local correlation over `LunarJournalStore` entries (pure JVM math + unit test!). Once `>= 5` entries exist, surfaces a warm discovery card showing which lunar phases most often align with the user's highest energy & calmest moods (and before 5 entries, shows a gentle progress counter like `"2 / 5 отметок до вашего лунного узора"`).

### 4. 4-Mode Tactile «Лунное дыхание» Micro-Studio (Evidence-Based, Zero Audio Bloat, Eyes-Closed Haptics)
A sleek full-screen dark starry breathing sheet accessible from My Moon (and contextually suggested by time of day / Verdict lens / low biorhythms!), with smooth sigmoid breathing Moon halo + **eyes-closed haptic pacing** (distinct rising inhale pulse, calm hold stillness, soft fading exhale) + optional 1-tap post-session check-in:
1. **«Лунный сон» (4-7-8, Dr. Andrew Weil — Убывающая Луна / Засыпание):** 4s inhale -> 7s hold -> 8s long parasympathetic exhale; ultra-dim OLED night palette + keep-screen-on during session.
2. **«Сброс тревоги» (Физиологический вздох, Stanford/Huberman — Полнолуние / SOS, ~60s):** double nasal inhale (deep + crisp top-off) -> long extended exhale; fastest scientifically proven stress reset ("3–5 лунных вдохов").
3. **«Ясный фокус» (Квадратное дыхание 4-4-4-4 — Четверть Луны / Концентрация):** equal 4s inhale / hold / exhale / hold with a calm golden rim beam tracing 4 quarters around the Moon.
4. **«Утренний импульс» (Бодрящий ритм 3-1-2 — Новолуние / Растущая Луна):** crisp energizing 3s inhale -> 1s pause -> 2s active exhale for morning wake-up or afternoon slump without caffeine.

### 5. Top 3 Observatory Badges & Lunar Journal Polish
- **Observatory Capsule:** icons gently blink in calm random order, then a refined, unmistakable **clockwise golden comet-beam sweeps around the SINGLE shared pill/capsule perimeter** enclosing all 3 icons, followed by 10–12s stillness.
- **Journal Editor:** real textured **`MoonDiskCanvas`** (NASA seas/craters + real terminator) + lunar day & illumination % in top-right corner; clean input field with **1 context-aware personal reflection question** above it matched to today's phase + active lens (plus optional 1-tap verdict quote chip).

---

## Connected to K-08a (Moon Flower Tamagotchi & Lunar Cycle Arc)
- **New Moon -> Full Moon Intention Arc (CHANI):** short New Moon intention saved in My Moon and tenderly echoed back on Full Moon (~14 days later).
- **Living Feedback Loop (Finch -> Moon Flower):** completing a daily Tarot reveal, Evening Echo, or Lunar Breathing micro-ritual gently nourishes the living Moon Flower in `K-08a`!
