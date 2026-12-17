# K-10g — Unified My Moon Wave 1 (Calm Luxury, Classic Biorhythms, 3 Voices, 2-Tier Anytime Calibration, Intraday Compass & Live Moon World) & Wave 2 (Lunar Tarot Sanctuary)

## Live Handoff Block
- **Status:** `✓` **COMPLETED (`K-10g.1` `1.0.6-test.c` + `K-10g.2` & Gilded Art/Polish `1.0.6-test.e`, `7.13 MiB`, `178/178` JVM tests, `K03_STATIC_OK`, committed on owner `! коммит`). Next wave moved to `K-10h` (`1.0.6-test.f`).**
- **Completed in `1.0.6-test.e` Polish & Gilded Art Pass (2026-12-17):**
  - **23 Gilded Observatory Tarot WebP Artworks (`assets/tarot/`, `1.39 MiB` total, `440×660` 2:3 `q=76`):** all 22 canonical Major Arcana (`major_00.webp`..`major_21.webp`) + reversible symmetrical lunar card back (`card_back.webp`) in unified gold-foil copperplate engraving on obsidian black, wired with LRU downsampled cache (`LunarTarotArtworkCache.kt`), card back, 180° turned aspect & Roman numeral header (`LunarTarotEngravingsA.kt`), and PNG share card exporter (`LunarTarotCardExporter.kt`).
  - **6 Visual Polish Fixes (3 parallel `workspace: "share"` tracks merged cleanly):**
    - *Sky Milky Way:* tangent-aligned elongated dust filaments + 5-stop soft radial falloff in `SkyMilkyWayRenderer.kt` (`386L -> 371L`), eliminating circular dark spots on zoom.
    - *Sky Planetarium Starfield:* extracted `SkyFieldStarRenderer.kt` (`126L`, trimming `SkyDomeCanvas.kt` `302L -> 265L` green), expanding non-constellation field stars `1,760 -> 4,500` across 3 crisp magnitude tiers with lifted planetarium brightness.
    - *Moon Dance Tidal-Lock:* enlarged raised matte pill (`TidalLockHintControl.kt`) with single-line label «Луна всегда одной стороной к Земле» + persisted first-time golden glow & hint «Почему у Луны всегда одно лицо?».
    - *3 Observatory Halls & Telescope:* smooth fade-through-dark transitions across Sky/Telescope/Moon Dance (`LunariumAppOverlays.kt`) + instant cached `512px` lunar preview fading cleanly into `3072px` high-res relief (`MoonMapViewport.kt`, zero 0.5s blank screen).
    - *«Моя Луна» & «Мир Луны»:* removed redundant top screen title in `MyMoonScreen.kt`, promoted `MyMoonHeroSection.kt` title to white `16.sp SemiBold` matching Verdict card, and unified `MoonWorldFlipCard.kt` Card 1 with top-left white `16.sp` title + right-aligned category badge next to coin token.
  - **Verification:** `verify_k02_static.py` (`K03_STATIC_OK files=200 yellow=22 max_lines=381`), `:app:testDebugUnitTest --offline` (`32 suites, 178 tests, 0 failures`), `:app:assembleLocalTest -PtestBuildLetter=e --offline` (`android/app/build/outputs/apk/localTest/Lunarium-Test.apk`, `7.13 MiB` / `7,474,193` bytes, `1.0.6-test.e`, `app.lunarium.test`, `APK_OK`).
- **Completed in Chat 2 (`K-10g.2`, 2026-12-17):**
  - Frozen shared Tarot Sanctuary contracts (`LunarTarotContracts.kt`, `UserProfilePrefs.kt` reading style & turned aspect toggles) + 3 parallel `workspace: "share"` tracks merged cleanly (28 files landed, zero overlap, zero new yellow files):
    - **Track 2A:** pure-JVM `LunarTarotEngine` (lunar wave refraction, 5-spread draw + cross-card pattern synthesis, synodic New->New cycle analytics, deck search filter) + pure-Kotlin JSON `LunarTarotMirrorStore` + 11 new deterministic JVM unit tests.
    - **Track 2B:** complete RU/EN copy for all 22 Major Arcana (Core/Shadow/Question, 3 Life Domains, Classical Symbolism, Turned Aspect, Planetary label), 4 lunar waves, 3 Voices × 3 Genders × 2 Reading Styles, 7 calibration states, 5 spreads + phase-adaptive slots, cross-card synthesis, synodic insights & 6 parity tests (all split cleanly `<= 275L`).
    - **Track 2C:** authentic engraved lunar card back (`LunarTarotCardBackCanvas`, removed 4-point star), 22 unique procedural golden line-engravings (`LunarTarotEngravingsA/B`), tactile 22-card haptic fan + 5 distinct spatial spread geometries (`LunarTarotSpreadLayouts`), 4-tab OLED velvet `LunarTarotSanctuarySheet` crowned with live NASA `MoonDiskCanvas` (`Аркан дня · Расклады · Зеркало · Колода`), 1-tap calibration detach pill, searchable Deck Atlas, lunar-stamped `LunarTarotCardExporter` PNG share/save, and wiring in `MyMoonTarotRevealCard`, `MyMoonTarotDetailSheet`, `MyMoonToolsFooterCard`, and `MyMoonScreen` (including direct calibration CTA -> `MOMENT_PULSE` and full `pureAstronomy` hiding).
  - **Verification:** `verify_k02_static.py` (`K03_STATIC_OK files=197 yellow=23 max_lines=386`), `:app:testDebugUnitTest --offline` (`32 suites, 178 tests, 0 failures`), `:app:assembleLocalTest -PtestBuildLetter=d --offline` (`android/app/build/outputs/apk/localTest/Lunarium-Test.apk`, `5.73 MiB` / `6,010,680` bytes, `1.0.6-test.d`, `app.lunarium.test`, `APK_OK`).
- **Completed in Chat 1 (`K-10g.1`, 2026-12-17):**
  - Frozen shared contracts (`MyMoonK10gContracts.kt`, `UserProfilePrefs.kt` `guidanceVoice` + `breathingVibration`) + 3 parallel `workspace: "share"` tracks merged cleanly (52 files total, zero overlap):
    - **Track 1A:** classic `-100%..+100%` biorhythms (`100 × sin(2πt/P)`) + rising/falling trends & critical `0%` zero-crossings (incl. double/triple crossings), 6-factor cycle-vs-state `LunarCalibrationEngine` (incl. Stagnation/Procrastination & Conflict/Hurt), persisted `LunarCalibrationStore` (90-day local JSON), `LunarPatternMath` calibration bridge.
    - **Track 1B:** full RU/EN 3-Voice copy (`Точный / Тёплый / Собранный`) + gender nuances + 4 diurnal windows + 8 curated phase-linked lunar myths (`MyMoonK10g*Copy*.kt`), Calm Matte Settings/Profile (removed loud yellow fills + 3-Voice selector with 2-line descriptions + 1–2 configurable daily impulse windows), `TodayPhaseWidget` diurnal sync, 1–2 offline `AlarmManager` impulse notifications in user's voice, live «Мир Луны» («Миф и мысль дня» + Telescope Bridge jumping straight to featured crater/sea in `MoonBinocularsOverlay`), and `LunariumApp.kt` trimmed `394L -> 365L`.
    - **Track 1C:** Calm Luxury «Моя Луна» (unified Hero + Lunar Guidance, adaptive gender section order, 1-line bottom Settings link, unified `LunariumExpandCircleButton` on Tarot/Biorhythms/Breathing), calm matte «Настрой дня» + 2-tier anytime `LunarCalibrationSheet` (Quick Pulse + Deep Calibration + Breathing/Tarot 1-tap CTAs), double-height `232dp` `-100%..+100%` biorhythm chart with `0%` critical axis, local 3-level Breathing vibration (`Выкл / Мягкая / Яркая`), voice/calibration-aware Evening Echo & Pattern, and calibration-contextualized `MyMoonTarotDetailSheet`.
  - **Verification:** `verify_k02_static.py` (`K03_STATIC_OK files=174 yellow=23 max_lines=386`), `:app:testDebugUnitTest` (`29 suites, 161 tests, 0 failures`), `:app:assembleLocalTest -PtestBuildLetter=c` (`android/app/build/outputs/apk/localTest/Lunarium-Test.apk`, `5.64 MiB` / `5,912,380` bytes, `1.0.6-test.c`, `APK_OK`). `K-10f` closed `✓`.
- **Hard Invariants:** 100% offline (zero network/LLM calls), APK `<= 8 MB` (lean diet target `<= 6.0–6.5 MB`, `scripts/verify_apk.py`), **phone-test delivery ALWAYS via `executor` running `assembleLocalTest -PtestBuildLetter=<next>` (`Lunarium-Test.apk`: `1.0.6-test.d` for Chat 2; NEVER build release APK before owner phone-tests & approves `localTest`, D-10)**, Kotlin file bands `<= 300` green / `301–400` yellow / `> 400` hard red, full RU/EN parity, gender grammar + behavioral nuances (`FEMALE` / `MALE` / `UNSPECIFIED`), `pureAstronomy` («Строгая наука») compatibility, and **3 parallel `executor`s (`gemini-4-hydrogen-high`) in `workspace: "share"`** per wave after freezing shared contracts.
- **Next Concrete Step:**
  1. Owner phone-tests `android/app/build/outputs/apk/localTest/Lunarium-Test.apk` (`1.0.6-test.d`).
  2. Apply any visual/copy polish from live testing if needed, then on `! коммит` stage strictly owned `K-10g.2` files, close `K-10g` as `✓` (archive card if desired), and move to `K-08a` (or Phase 3 release build once approved).

---

## Core Product Spine — Why This Is Uniquely *Lunarium*
Lunarium is neither a generic CBT chatbot nor a vacuum card shuffler. Every daily insight, midday state recalibration, Evening Echo, and Tarot reading is driven by a **6-Factor Lunar Synthesis**:
1. **Astronomical Moon Today:** exact phase, illumination %, waxing vs waning wave, lunar day (1–30), and proximity to Supermoon/apogee/perigee or eclipse.
2. **Personal Birth-Moon Resonance:** phase-angle & illumination resonance between today's Moon and the user's natal Moon.
3. **Local Diurnal & Lunar Sky Window:** morning vector, midday check-in, evening transition, and night echo (anchored to local time & offline city Sun/Moon rise/set).
4. **Classical 3-Channel Biorhythms (`-100%..+100%`):** Physical, Emotional, and Intellectual curves (`100 × sin(2πt/P)`) plus explicit critical `0%` zero-crossing transitions.
5. **Cross-App Anytime State Calibration:** live user-reported somatic/cognitive/emotional state persisted locally and shared across Daily Attunement, Lunar Breathing, Evening Echo, Personal Lunar Pattern, and the Tarot Sanctuary.
6. **Selected Guidance Voice (`GuidanceVoice`):** user-chosen communication character in `Settings -> Личное`.

---

## Chat 1 (`K-10g.1`) — Calm Luxury «Моя Луна», Classic Biorhythms, 3 Voices, 2-Tier Anytime Calibration, Intraday Compass & Live «Мир Луны» (`1.0.6-test.c`)

### 1. «Моя Луна» Calm Luxury Redesign, Adaptive Gender Order & Nuances
- **Calm Visual Discipline (zero visual noise / "попугайство"):**
  - Strict 3-tier typography scale (Card Title / Body / Quiet Caption) in warm white & calm silver-grey — zero competing tiny yellow labels or clashing font weights.
  - **One-accent-per-card rule:** reserve gold as a rare focal highlight (no competing yellow badges, remove yellow vertical left bar on Blind Spot, remove loud yellow fill on default selections in `SettingsDialog.kt` / `PersonalProfileSection.kt` such as «Фокус вердикта: Общий» and «Пол: не указан»).
  - Rock-solid symmetric bottom pair («Лучше поддержать» / «Стоит отложить») aligned cleanly even on 2-line wrapping.
  - **Unified circular expand button (`LunariumExpandCircleButton`)** in top-right corner across ALL expandable cards: revealed Tarot card, Biorhythms card, AND **Lunar Breathing card** (remove oversized bottom button and cryptic `"3-1-2 · ~1 мин"` pill from Breathing card header; use warm invitation copy + circular expand button top-right, moving rhythm detail quietly into subtitle/sheet).
  - **Footer De-clutter:** replace heavy bottom profile hint block with **one subtle single-line caption** at the very bottom (*«Изменить дату рождения и профиль можно в Настройках»*, tappable straight to Settings).
- **Unified Top Hero + Calm «Настрой дня»:**
  - Merge «Ваша Луна сегодня» + «Лунный ориентир» into **one intimate Hero card**: personal hook («Ваша Луна сегодня» + poetic daily line + calm Resonance % badge), demoting dry technical `"Первая четверть · 49%"` into a quiet small silver caption beside the Moon disk.
  - Calm matte segmented lens switcher (`Общий · Дела · Близкие · Энергия`) without loud yellow fill, paired with the new repeatable **«Калибровка сейчас»** control (superseding the old static 4-chip strip).
- **Adaptive Section Order & Behavioral Copy Nuances by Gender (no feature removal):**
  - **Female / Unspecified:** Unified Hero -> «Настрой дня» -> **Ваш Аркан дня (Таро)** -> Биоритмы дня -> Лунное дыхание -> Вечернее эхо -> Личный лунный узор -> 4 Tools Footer -> 1-line Settings link.
  - **Male:** Unified Hero -> «Настрой дня» -> **Биоритмы дня** -> Лунное дыхание -> **Ваш Аркан дня (Таро)** -> Вечернее эхо -> Личный лунный узор -> 4 Tools Footer -> 1-line Settings link.
  - **Copy & accent nuances (beyond grammar):** Female — warmer emphasis on intuition, emotional nuance, relationships, self-care; Male — grounded, perceptive emphasis on clarity, inner compass, action, boundaries, subtle intuition (never patronizing or dry); Unspecified — balanced warm polite copy.
  - **`pureAstronomy` («Строгая наука»):** cleanly hides Tarot & esoteric hints for any gender while keeping all 3 Voices, calibration, intraday windows, classic biorhythms, breathing, and «Миф и мысль дня».

### 2. Three Guidance Voices in Personal Profile (`Settings -> Личное`)
Calm matte selector (zero loud yellow fill; subtle gold border on active option) with **clean adjective titles + 2-line conscious-choice descriptions** in RU and EN (owner-locked naming):
- **`PRECISE`** — **Точный** / **Precise**
  - *RU:* Глубокий взгляд без лишних украшений. Показывает точные связи между ритмом Луны, вашими циклами и скрытыми мотивами момента.
  - *EN:* Unvarnished psychological clarity. Connects today's Moon, your personal cycles, and subtle inner patterns without fluff.
- **`WARM`** — **Тёплый** / **Warm**
  - *RU:* Мягкий, дружественный тон без давления. Помогает выдохнуть, принять своё состояние под текущей Луной и выбрать посильный шаг.
  - *EN:* Empathetic, unhurried guidance. Honors your current state under today's Moon, eases pressure, and offers one kind step forward.
- **`FOCUSED`** — **Собранный** / **Focused**
  - *RU:* Ясный ритм для решений и дел. Отсекает лишний шум, опирается на сильное окно лунного дня и переводит смысл в конкретное действие.
  - *EN:* Grounded clarity for decisions and action. Cuts through noise, leans on your strongest lunar window, and sets a clear next move.

### 3. Two-Tier Anytime State Calibration («Калибровка сейчас» / «Recalibrate Now»)
Replaces the old static 4-chip modulo shift on `MyMoonVerdictCard` with a repeatable intraday calibration bottom sheet usable morning, afternoon, or night:
- **Tier 1 — «Быстрый пульс» / Quick Pulse (~5 seconds, 2 taps for low-effort moments):**
  1. *Current state (7 chips — including restored Stagnation/Procrastination & Conflict/Hurt):* На подъёме / Собран · Ровно / Спокойно · Устал / Нет сил · В ступоре / Откладываю · Тревожно / Шум в голове · Конфликт / Обида · В сомнениях (`Energized · Steady · Low Energy · Stuck / Procrastinating · Anxious · Conflict / Hurt · Uncertain`).
  2. *Immediate aim (6 chips):* Сдвинуть важное дело · Пройти важный разговор · Принять решение · Прожить конфликт / границы · Восстановиться · Бережно прожить день (`Move Key Work · Key Conversation · Decide · Conflict & Boundaries · Recover · Gentle Pace`).
- **Tier 2 — «Точная настройка ↗» / Deep Calibration (~35–45 seconds, opt-in progressive disclosure):**
  1. *Three smooth haptic sliders (`0..100`):* Телесный ресурс (`Body Energy`), Ясность ума (`Mental Clarity`), Эмоциональная опора (`Emotional Grounding`).
  2. *Pressure factors (up to 2 tags):* Недосып / тело · Перегруз задачами · Ступор и прокрастинация · Неопределённость · Конфликт или обида · Внутренний критик · Сбой планов · Спокойный поиск глубины.
  3. *Core inner need (1 tag):* Ясность и структура · Тишина и границы · Тепло и опора · Решимость на шаг · Вернуть контроль · Отпустить лишнее.
  4. *Horizon:* На ближайшие 2 часа (`Next 2 Hours`) vs До конца дня (`Rest of Today`).
- **Cycle-vs-State Divergence, Voice Coupling & Actionable Output:**
  - Detects agreement or tension between Moon/biorhythm cycles and actual user state (e.g., peak cycle + exhaustion -> narrows scope to one high-leverage move; waning Moon + fatigue -> validates natural lunar ebb without guilt; stagnation/conflict -> concrete cognitive reframe + boundary/first-step move).
  - Outputs in user's `GuidanceVoice` & Gender nuance: **Lunar Resonance of the Moment** + **Attention Trap (CBT/ACT lens)** + **Concrete «Если -> То» (`If -> Then`) Protocol** + **1-tap launch into matched Lunar Breathing rhythm** + **1-tap jump to targeted Tarot card for this request** (hidden when `pureAstronomy = true`; in Wave 1 opens today's Tarot card/sheet contextualized with the active calibration, and in Wave 2 routes directly into Sanctuary's Moment Pulse draw).
  - Logs timestamped lunar-phase calibration points locally into **Personal Lunar Pattern**, adapts **Evening Echo** copy/prompts to `GuidanceVoice` + active state, and exposes today's active snapshot to Tarot (`K-10g.2`).

### 4. Four Intraday Lunar Windows, Widget Sync & 1–2 Configurable Impulse Notifications
- Card copy shifts naturally across **4 diurnal/lunar windows**: *Утренний вектор · Дневная сверка · Вечерний переход · Ночное эхо* (`Morning Vector · Midday Check-In · Evening Shift · Night Echo`).
- `TodayPhaseWidget` refreshes its compact secondary line by diurnal window.
- Opt-in offline `AlarmManager` impulse notifications support **1–2 configurable daily windows** (e.g., Morning + Midday or Evening), delivering a self-contained 1-line lunar-attuned thought in the user's chosen `GuidanceVoice` (respecting `pureAstronomy`).

### 5. Classic Biorhythms (−100% … 0% … +100%) & Double-Height Readable Chart
- True classical formula `100 × sin(2π × t / P)` strictly on **`-100%` to `+100%`** (`P = 23 / 28 / 33` days from birth date), displaying signed percentages (`+48%`, `-22%`, `0%`) and rising/falling trend arrows (`↗` / `↘`).
- Explicit **Critical Day (`0%` zero-crossing)** markers & callouts (including double/triple crossings).
- **Double-height chart** (`~220–240 dp`) with large, glasses-free axis labels (`+100%`, prominent dashed `0%` critical axis, `-100%`), clear peak/trough and zero-crossing markers, and glowing `"Сегодня"` line.

### 6. Local 3-Level Breathing Vibration & Live «Мир Луны»
- **`LunarBreathingSheet` local vibration selector:** compact persisted 3-level control right inside the breathing sheet — **Выкл** (`OFF`), **Мягкая** (`SOFT`, ~45% amplitude, default), **Яркая** (`STRONG`, 100% amplitude for eyes-closed palm/chest pacing).
- **«Мир Луны» (`PlaceholderTabs.kt`):** remove the non-clickable Tarot placeholder completely. Add:
  1. **«Миф и мысль дня»:** daily phase-linked card pairing a short world-myth/cultural lunar story with one sharp psychological reflection prompt (works cleanly even in «Строгая наука»), tappable to read the full 30-second story & browse entries.
  2. **Compact Telescope Bridge mini-card:** featured lunar landmark of the day (e.g., Mare Tranquillitatis, Tycho, Lunokhod-1) with a neat **«Показать в телескопе»** pill jumping straight into Telescope focused on that crater/sea.

### 7. Parallel 3-Executor Split for Chat 1 (`workspace: "share"`)
- **Track 1A (Domain, Classic Biorhythms & Calibration Store):** `GuidanceVoice` (`PRECISE`/`WARM`/`FOCUSED`), `BreathingVibrationLevel`, `LunarCalibrationStore`, 6-factor intraday synthesis & cycle-vs-state divergence engine (with Stagnation/Procrastination & Conflict/Hurt scenarios), classic `-100..+100` `MyMoonBiorhythmMath` + critical zero-crossings, Evening Echo voice model + deterministic JVM tests.
- **Track 1B (Bilingual 3-Voice Copy, Settings/Profile, Widget, 1–2 Impulse Alarms & Live «Мир Луны»):** RU/EN 3-voice intraday & Evening Echo copy modules (`<= 300L` each), calm matte `PersonalProfileSection` / `SettingsDialog` (3-voice selector with descriptions + removal of loud yellow fills), `TodayPhaseWidget` diurnal sync, 1–2 configurable impulse windows in `LunarAlarmScheduler` / `LunarReminderPrefs` / `LunarAlarmReceiver`, and «Мир Луны» Myth & Thought + Telescope bridge.
- **Track 1C («Моя Луна» Calm Luxury UI, 2-Tier Calibration Sheet, Double-Height Biorhythms & 3-Level Breathing Vibration):** Unified Hero + Calm Luxury `MyMoonScreen` (adaptive gender order, 1-line bottom Settings link, unified `LunariumExpandCircleButton`), upgraded `MyMoonVerdictCard` + `LunarCalibrationSheet` (with Breathing + targeted Tarot jump), double-height `-100..+100` `MyMoonBiorhythmChart` / `MyMoonBiorhythmDetailSheet`, voice-aware `MyMoonEveningEchoCard` & `MyMoonLunarPatternCard`, and 3-level vibration in `LunarBreathingSheet` / `LunarBreathingHaptics` / `MyMoonBreathingCard`.

---

## Chat 2 (`K-10g.2`) — Lunar Tarot Sanctuary («Зал Лунного Таро», `1.0.6-test.d`)

### 1. Sanctuary Architecture, Navigation & Golden Observatory Engravings
- Keep the main 4-tab shell untouched (no 5th bottom tab). Open full-screen **`LunarTarotSanctuarySheet` («Зал Таро»)** via `LunariumExpandCircleButton` on `MyMoonTarotRevealCard`, a direct action in `MyMoonToolsFooterCard`, AND the 1-tap targeted Tarot jump from `LunarCalibrationSheet` (all hidden when `pureAstronomy = true`).
- Face-down feed card clarity: explicit title **«Ваш Аркан дня»** + gentle prompt *«Удерживайте, чтобы открыть карту Таро»*.
- Crown the Sanctuary header with a live mini-render of **today's real astronomical Moon** + current phase/lunar day caption.
- Calm 4-segment navigation inside Sanctuary: **`Аркан дня` · `Расклады` · `Зеркало` · `Колода`** (`Daily Arcana · Spreads · Mirror · Deck`).
- **Authentic Engraved Lunar Card Back (remove Gemini-like 4-point star!):** double arched botanical/celestial frame, crescent & fine rays, sacred octagram/ornament on velvet OLED black.
- **Unique procedural golden line-engravings for all 22 Major Arcana** (zero heavy raster PNGs; clean extensible ID architecture ready for 78 cards in a future phase).

### 2. Lunar-Refracted Meanings, Reading Style, Life Domains & Calibration Coupling (RU + EN)
- Each of the 22 Major Arcana delivers:
  1. **Direct Archetype / Resource** · **Shadow / Stress Trap** (Jungian projection) · **Living Reflection Question**.
  2. **Layered Life-Domain Breakdown (no wall of text):** **Отношения** (`Relationships`), **Дела и решения** (`Work & Decisions`), and **Внутренний совет дня** (`Inner Guidance`).
  3. **«Под сегодняшней Луной» (`Under Today's Moon`):** dynamic lunar refraction modulated by today's waxing/full/waning phase, lunar day, and Birth-Moon resonance.
  4. **Voice, Gender Nuance & Live Calibration Layer:** shaped by `GuidanceVoice` (`PRECISE` / `WARM` / `FOCUSED`) and Gender grammar + behavioral accents; when a calibration from Chat 1 is active today, renders **«В вашем текущем состоянии» (`In Your Current State`)** with a 1-tap detach/reset pill.
  5. **Two Opt-In Sanctuary Settings Toggles:**
     - **Reading Style Toggle:** *Архетипы и психология* (`Archetypes & Psychology`, default) vs *Классический символизм* (`Classical Symbolism`).
     - **Optional «Обращённая грань» (`Inner / Turned Aspect`):** reversals toggle framed as inward or blocked energy rather than fatalistic doom.

### 3. Five Curated Spreads with Distinct Spatial Geometries, Tactile Fan & Cross-Card Synthesis
1. **Импульс момента / Moment Pulse (1 card, ~15s intraday draw):** centered focal altar — *"What am I overlooking / Where is my anchor right now?"* (also destination of calibration's targeted Tarot jump).
2. **Развилка / Fork in the Path (3 cards):** **diverging upper pair (`Path A` / `Path B`) + central lower base anchor (`True Decision Criterion`)**.
3. **Точка ясности / Point of Clarity (3 cards):** **balanced horizontal triad** (*Real Essence · Shadow / What Holds Back · Grounded Next Step*).
4. **Диалог и границы / Dialogue & Boundaries (3 cards):** **two opposing side cards facing each other + central bridge card** (*Where I Stand · Other Side / Context · Bridge or Boundary*).
5. **Лунный порог / Lunar Threshold (3 cards):** **crescent-arc lunar triad**, phase-adaptive (seeding on New/Waxing Moon; illumination/culmination on Full Moon; release/conservation on Waning Moon).
- **Tactile Fan & Holistic Synthesis:** curved 22-card face-down fan with subtle haptic ticks on finger scrub, smooth card lift & slot placement, sequential flip, **Spread Interaction Synthesis** (how positions modify one another under today's Moon), and clean lunar-stamped PNG share card.

### 4. Synodic «Зеркало арканов» (`Arcana Mirror`) & Searchable 22-Card Deck Atlas
- Local store of daily draws & spreads + 1-tap evening resonance tag (*«Срезонировало / Проявилось иначе»* + optional 1-line note).
- **Synodic Lunar Cycle Analytics (New Moon -> New Moon, 29.5d):** recurring Major Arcana, 4-element balance (Fire/Water/Air/Earth), waxing-vs-waning draw insights, and cross-reference with calibrated states.
- **Searchable Deck Atlas:** calm browsable gallery of all 22 engraved Major Arcana **with instant search/filter** (by title, number, element, or keyword) plus lunar & elemental correspondences.

### 5. Parallel 3-Executor Split for Chat 2 (`workspace: "share"`)
- **Track 2A (Tarot Domain, Reading Style, Spread Synthesis & Synodic Store):** lunar refraction math, reading-style & turned-aspect hooks, 5-spread draw + cross-card synthesis engine, synodic history/mirror store + deterministic JVM tests.
- **Track 2B (Bilingual Lunar Tarot Copy Modules):** RU/EN 22-Arcana × (Core/Shadow/Question + Relationships/Work-Decisions/Inner Guidance + Lunar Phase + Reading Style + 3 Voices/Gender/State) + 5-spread synthesis copy split cleanly across `<= 300L` files.
- **Track 2C (Procedural 22-Arcana Engravings, Engraved Card Back, Distinct Spread Geometries & Searchable Sanctuary UI):** non-4-point-star engraved lunar card back + 22 golden arcana Canvas painters, tactile fan & distinct spatial spread layouts, 4-tab `LunarTarotSanctuarySheet` (with Sanctuary toggles & Deck Atlas search), and lunar-stamped card exporter.
