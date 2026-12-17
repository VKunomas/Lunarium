# K-10f — Calm Luxury Redesign («Моя Луна»), Deep Tarot, Classic −100..+100 Biorhythms, Smooth 3D Dance, Wow Milky Way + Offline Compass & Telescope Sharpness Audit

## Live Handoff Block
- **Status:** `✓` **DONE** — Wave 1 (Visual Polish: §§6, 7, 8 + Seamless Tab Glide) committed in `54d2681` (`1.0.6-test.b`, `5.58 MiB`), and remaining §§1, 3, 4, 5 («Моя Луна» Calm Luxury, classic `-100%..+100%` biorhythms, 3-level Breathing vibration, live «Мир Луны») delivered & verified in `K-10g.1` (`1.0.6-test.c`, `5.64 MiB`, `161/161` tests).
- **Consolidated Remaining Scope (`§§1, 3, 4, 5`):** Merged cleanly into **`K-10g.1`** ([K-10g-lunar-compass-calibration-and-tarot-sanctuary.md](K-10g-lunar-compass-calibration-and-tarot-sanctuary.md)) targeting `1.0.6-test.c` so «Моя Луна» Calm Luxury redesign, adaptive gender order, classic `-100%..+100%` biorhythms, 3-level Lunar Breathing vibration, and live «Мир Луны» ship in one unified pass alongside the 3 Voices (`Точный · Тёплый · Собранный`) & 2-tier anytime calibration. Mark `K-10f ✓` once `K-10g.1` lands.
- **Completed in Wave 1 (committed in `54d2681`):**
  - **§8 Telescope Sharpness (`k10f-track1-telescope-sharpness`):** `moon_full.webp` upgraded `2048px -> 3072px` Catmull-Rom + unsharp (`1.267 MiB`); `moon_normal.webp` re-baked to `1536px` 1-px Sobel lossless `VP8L step=7` (`2.341 -> 1.820 MiB`, RMS `0.01568`, zero chroma banding); crisp airless terminator + refined lunar relief lighting; memory-safe `inSampleSize` in `MoonTextureCache.kt` & `WidgetMoonRenderer.kt`.
  - **§7 Sky Atlas (`k10f-track2-sky-atlas-compass`):** starry scatter Wow Milky Way (`SkyMilkyWayRenderer.kt`), Velvet OLED black default (`blueSpaceBackdrop` wired), live offline sky compass (`SkyCompassSensor.kt`, zero new permissions), `10°..80°` vertical tilt, zoom-locked horizon, fixed Moon label, clean diurnal arc with disk clearance, and seamless `0°/360°` ecliptic.
  - **§6 3D Moon Dance (`k10f-track3-orrery-3d-dance`):** off-UI-thread pre-baked Earth/Moon frames (eliminating 3/4 loop freeze), crisp dark maria & sub-pixel float positioning, removed double Keplerian eccentricity, calm `8s` cycle with `1× / 0,5×`, and compact corner/bottom control.
  - **Seamless Multi-Page Tab Glide (`k10f-track2b-seamless-tab-glide`):** Variant 1 continuous smooth glide across intermediate pages with subtle depth dimming (zero fade-to-black void on non-adjacent jumps).

---

## Locked Owner Decisions for `K-10f` (`1.0.6-test.b`)

### 1. «Моя Луна» — Calm Luxury Design System & Information Architecture
- **Calm Visual Discipline (fix visual noise / "попугайство"):**
  - Strict 3-tier typography scale (Card Title / Body / Quiet Caption) in warm white & calm silver-grey — zero random tiny yellow labels or competing font weights.
  - **One-accent-per-card rule:** reserve gold as a rare focal highlight (never two bright yellow badges fighting each other, never yellow text + bold bright font simultaneously, remove yellow vertical left bar on Blind Spot).
  - Symmetric bottom pair («Лучше поддержать» / «Стоит отложить») with rock-solid alignment even when copy wraps onto 2 lines.
  - **Unified circular expand button (`LunariumExpandCircleButton`)** consistently in top-right corner across ALL expandable cards: revealed Tarot card, Biorhythms card, AND **Lunar Breathing card** (remove oversized bottom button and cryptic `"3-1-2 · ~1 мин"` pill from the top of Breathing card; replace with warm clear invitation text + circular expand button top-right, moving rhythm detail quietly into subtitle/sheet).
  - **Personal Block in Settings (`SettingsDialog.kt`):** remove loud yellow fill on default selections («Фокус вердикта: Общий», «Пол: не указан») — calm subtle selection treatment so users naturally see what can be tapped without yellow clutter.
  - **Footer De-clutter:** replace heavy bottom profile hint block with **one subtle single-line caption** at the very bottom (*«Изменить дату рождения и профиль можно в Настройках»*, tappable straight to Settings).

- **Unified Top Hero + «Настрой дня» (Variant 1):**
  - Merge «Ваша Луна сегодня» + «Лунный ориентир» into **one intimate Hero card** (eliminate top-of-screen fragmentation).
  - Make the personal hook the true focal anchor: **«Ваша Луна сегодня»** + **«Что сегодня значит для меня»** / poetic daily line (*«Прислушайтесь к тихой идее»*) + calm **Resonance %** badge. Demote dry technical `"Первая четверть · 49%"` out of giant white heading into a quiet small silver caption beside the Moon disk.
  - **«Настрой дня» card below (Variant 1):**
    - Calm matte segmented lens switcher (`Общий · Дела · Близкие · Энергия`) without loud yellow fill.
    - **[SUPERSEDED by `K-10g.1`]:** The preliminary static 4-chip dialogue strip is replaced by the full 2-tier anytime «Калибровка сейчас» sheet in `K-10g.1`.

- **Adaptive Section Order by Gender (Variant 1 — no feature removal!):**
  - **Female / Unspecified:** Unified Hero + «Настрой дня» -> **Ваш Аркан дня (Таро)** -> Биоритмы дня -> Лунное дыхание -> Вечернее эхо -> Личный лунный узор -> 4 Tools Footer -> 1-line Settings link.
  - **Male:** Unified Hero + «Настрой дня» -> **Биоритмы дня** -> Лунное дыхание -> **Ваш Аркан дня (Таро)** -> Вечернее эхо -> Личный лунный узор -> 4 Tools Footer -> 1-line Settings link.
  - **Strict Science toggle («Строгая наука»):** cleanly hides Tarot & esoteric hints for any gender when enabled.

### 2. Deep Tarot («Ваш Аркан дня») — `[SUPERSEDED by K-10g.2 Lunar Tarot Sanctuary]`
- All Deep Tarot requirements (face-down prompt, authentic engraved card back without 4-point star, 22 unique procedural golden Major Arcana engravings, layered life-domain breakdown, reading-style toggle, 5 spreads with distinct geometries, searchable Deck Atlas, synodic Mirror, and gender-nuanced copy) have been unified into **`K-10g.2`** in [K-10g-lunar-compass-calibration-and-tarot-sanctuary.md](K-10g-lunar-compass-calibration-and-tarot-sanctuary.md).

### 3. Classic Biorhythms (−100% … 0% … +100%) & Double-Height Readable Chart
- **True Classical Formula (Fliess / Swoboda / Teltscher):**
  - `100 × sin(2π × t / P)` strictly on **`-100%` to `+100%`** (`P = 23 / 28 / 33` days from birth date).
  - **`+100%`** = peak potential; **`-100%`** = natural recharge/recovery phase; **`0%` (zero-crossing)** = **Critical Day** (phase transition requiring extra mindfulness; double/triple crossings explicitly called out!).
  - Display signed percentages (`+48%`, `-22%`, `0%`) + clear rising/falling trend arrows (`↗` / `↘`).
- **Chart Visual Upgrade:**
  - **Double height** (`~220–240 dp`) with large, glasses-free legible axis labels **`+100%`**, **`0%`** (prominent dashed zero/critical axis), **`-100%`**, unmistakable markers on **critical zero-crossings** and **peaks/troughs**, crisp `"Сегодня"` line with glowing nodes.

### 4. «Лунное дыхание» — Local 3-Level Vibration Selector
- Inside `LunarBreathingSheet` (not buried in global Settings), add a compact persisted 3-level vibration control:
  - **Выкл** (`OFF` — visual-only calm rhythm)
  - **Мягкая** (`SOFT` — ~45% amplitude, default)
  - **Яркая** (`STRONG` — 100% amplitude for eyes-closed palm/chest pacing)

### 5. «Мир Луны» — Replace Dead Tarot Placeholder (Variant 1 + Variant 2 Telescope Bridge)
- Remove the non-clickable `TarotArcanaCard` placeholder completely.
- **Primary live card («Миф и мысль дня» — Stoic + CHANI style):** daily phase-linked card pairing a short world-myth/cultural lunar story with one sharp psychological reflection prompt (works cleanly even in «Строгая наука»!), tappable to read the full 30-second story & browse entries.
- **Compact Telescope bridge badge/mini-card (from Variant 2):** featured lunar landmark of the day (e.g., Mare Tranquillitatis, Tycho, Lunokhod-1) with a neat **«Показать в телескопе»** pill that jumps straight into the Telescope focused on that crater/sea!

### 6. «Танец Луны» (3D Lunarium — Variant 1)
- **Fix grey/muddy Moon:** restore high-contrast dark maria & crisp lunar terminator (cut excessive blue-grey Earthshine wash, drop fuzzy halo stroke), clear golden tidal-lock indicator dot/tether during explanation.
- **Eliminate 3/4 freeze & inflection micro-stutters:**
  - Stop synchronous UI-thread CPU ray-tracing/bitmap creation (`LunariumOrreryMoonPainter` + `DistantEarthRenderer` FBM clouds -> precompute/throttle off UI thread or cache cleanly).
  - Remove double-counted Keplerian eccentricity (`keplerTruePhase` layered on already-Keplerian frames) and smooth loop wrap discontinuity.
  - Use sub-pixel float positioning (stop `.roundToInt()` staircase jitter at left/right inflections) and decouple haptic IPC from frame callback.
- **Speed & Explanation Control:**
  - Calm default cycle **`8 seconds`** + compact **`1× / 0,5×`** (8s / 14s) toggle beside Pause.
  - Remove floating mid-air top-right `?` (and its off-center squeezed glyph). Place a clean bottom control **`«Одной стороной»`** with a bespoke orbit/earth-ray icon under the 3D model, toggling or holding the golden tether explanation across a full smooth orbit.

### 7. «Карта неба» (Sky Atlas — Variant 1 + Wow Milky Way + Live Offline Compass)
- **Fix bouncing/flipping Moon label:** remove broken off-screen edge-clamping/vector-inversion completely; anchor label cleanly to the Moon disk and let it exit smoothly with the Moon.
- **Velvet OLED Black Cosmos:** pass `blueSpaceBackdrop` into Sky Atlas — deep velvet black default, blue tint ONLY when user enables «Синий оттенок космоса».
- **Wow Milky Way (Starry Scatter, not muddy smudge):** layer thousands of crisp multi-brightness/multi-temperature micro-stars (pearl, cool blue, warm gold densest toward Sagittarius/Cygnus) over a delicate subtle galactic veil & dark dust rift, with smooth alpha fade-out near horizon/projection edges (zero hard knife cuts).
- **Clean Moon Diurnal Arc & Seamless Ecliptic:** render Moon path honestly as a smooth rise-to-set diurnal arc (no awkward 13°-gap "almost-closed ring") with soft horizon fade; eliminate `0°/360°` dash seam on ecliptic.
- **Drop Pinch Zoom, Unlock Full Vertical Tilt + Live Offline Compass:**
  - Remove pinch zoom (`fovDeg` fixed at one balanced cinematic angle ~54°).
  - Unlock true vertical pan (`10°..80°` altitude from horizon to zenith instead of locked `36°..40°`).
  - Add opt-in **Live Offline Sky Compass** toggle button driven strictly by on-device rotation-vector/magnetometer+accelerometer sensors (zero location permissions, uses manually selected offline city) to rotate the sky dome live as the user points their phone!

### 8. Telescope Sharpness Audit & Fix (Owner Feedback on `1.0.6-test.a`)
- Scout to verify why `1.0.6-test.a` Telescope still didn't deliver "wow" sharpness despite `2048×2048` + `VP8L` normal map (check `moon_full.webp` VP8 lossy blur, `NORMAL_QUANT_STEP = 9`, `MoonReliefLighting` slope/shading curve, `5×` zoom upscaling / bilinear softness, and confirm actual decoded bitmap dimensions at runtime), then apply targeted sharpness upgrade within `<= 8 MB` APK budget.
