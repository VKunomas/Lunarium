# K-08a — Living Rewards, Companion ("Лунный цветок" / "Лунный кристалл") & Living Cosmos

## Live Handoff Block
- **Status:** `■` queued (target `1.1.2`, right after `K-10l`, `K-10m`, and `K-10n` land; `K-08b` themes/styles follow later)
- **Stop Point:** Revised non-punishing 2-axis Companion model, dual Flower/Crystal archetype, header placement (left of Planetarium button), private room sheet with single check-in bus, and `1.1.1` baseline approved by owner (`2026-12-23`).
- **Previous Baseline:** `1.1.1` — `K-10l` (Tarot practitioner tools), `K-10m` (semantic copy core, salience layer, extractive word mirror, `CopySurface.COMPANION`, warm "Friend" voice), and `K-10n` (encrypted `.lunarium` backup safety net). Existing foundation already includes Sputnik-1 golden rim / radio glints, aurora-opal comet trails, "True or Myth?" quiz, `LunariumSecretsCard`, and `SecretsDiscoveryState`.
- **Target Release:** `1.1.2` — **test-first APK policy (`D-10`):** build and verify `Lunarium-Test.apk` (`:app:assembleLocalTest`) before any `:app:assembleRelease`. APK ceiling: **`~12 MiB`** (accommodating rolling `K-10j` 2× Tarot art).
- **Next Concrete Step:** After `1.1.1` ships, read ONLY this card (`K-08a`), freeze shared Companion/rewards contracts (reusing `CopyCoreStore`, `LunarCalibrationStore`, `LunarJournalStore`, and `K-10m`'s `CopySurface.COMPANION` + extractive mirror — zero duplicate check-in tables), run `3` disjoint `executor` tracks in `workspace: "share"`, verify `:app:testDebugUnitTest` + `:app:assembleLocalTest` + `scripts/verify_apk.py`, and hand `Lunarium-Test.apk` to the owner.
- **Target Scope:** Pure-Kotlin 2-axis Companion & rewards engine + persistence (hooked into `K-10n` `.lunarium` backup) + JVM tests; header icon left of Planetarium & private Companion room sheet; Living Cosmos rewards (Rover/Beacon, 3D Earth Polar Aurora, Stardust Trail, Midnight Moon Whisper).
- **Hard Rules:** Zero punitive death/loss of growth; zero red notification badges; hidden completely in `SCIENCE` mode with zero data loss; all `.kt` files `<= 400` lines (target `<= 300`); native RU/EN copy with polite gender-neutral «вы» and past plural («Вчера вы отмечали…»); strict **`D-13` readability & zero mid-word ellipsis (`…`)** at `360 dp` + `1.15–1.2×` `fontScale` (RU/EN).

---

## 1. "Call of the Seed" & Non-Punishing 2-Axis Companion

### 1.1 Earning the Seed ("Зов Семени") & Archetype Choice
The Companion awakens via **3 Lunar Sparks** (any order, 100% offline, realistic in 1–2 evenings):
1. **Sky Spark:** tap a passing Comet or Sputnik-1 (`>= 1` catch).
2. **Knowledge Spark:** answer `>= 3` questions correctly in the Moon World "True or Myth?" quiz.
3. **Gaze Spark:** inspect the Moon in Telescope (`>= 1` visit) **or** set personal Birthday Moon date.
- **Serendipity Bonus:** visiting on Full Moon (`illumination >= 0.97`) or local midnight (`23:55..00:30`) awards a bonus spark if one is still missing.
- **Archetype Choice (Dual Temperament):** when planting Spark 3/3 (warm double haptic + golden droplet), the user chooses between:
  - **Moon Flower (`Цветок`)** — organic breathing petals, warm botanical dew aesthetic;
  - **Moon Crystal (`Кристалл`)** — faceted lunar mineral geometry, subtle prismatic shimmer & harmonic light.
  (Same fair mechanics, distinct visual language and gentle copy nuances; pure Compose Canvas, zero heavy bitmaps.)

### 1.2 Non-Punishing 2-Axis Model (Replaces Old 10-Day Wilting/Death)
No guilt, no death, no wiping progress on busy weeks (deterministic pure-Kotlin engine, JVM-tested):
- **Axis 1 — Evolution / Growth Stage (`1..5`, IRREVERSIBLE):**
  1. *Seed / Raw Shard* -> 2. *Sprout / First Facet* -> 3. *Bud / Twin Cluster* (hints emerging cultivar/mineral tint) -> 4. *Blooming Form* (breathes/glows with real lunar illumination) -> 5. *Radiant Completion* (full ornament, golden pollen / refracting motes).
  - Earned growth stages are **never lost** regardless of missed days.
  - Reaching Stage 5 moves the specimen permanently into the **Herbarium / Mineral Display Case** with its **Milestone Memories** and unlocks awakening a fresh Seed/Crystal.
- **Axis 2 — Resonance / Activity (Warm Sleep & Wake):**
  - **Days 0–4 since last care — Radiant:** full glow, upright petals / crisp facet shimmer, normal phase breathing.
  - **Days 5–7+ silence — Lunar Sleep:** Companion softly folds its petals or dims into calm silver-gold mist (quiet rest, zero dying plea, zero loss of Stage).
  - **First meaningful contact:** wakes warmly in one moment with a gentle ripple, subtle haptic, and a calm welcome line (e.g. via `K-10m` salience return-after-pause rule).

### 1.3 Milestone Memories & 4 Personality-Driven Cultivars / Minerals
Each stage transition (`1..5`) records a permanent **Milestone Memory** on its petal/facet: calendar date, lunar phase & lunar day, and the user's mood/calibration tag of that day (if present). Tapping a past petal/facet shows the memory note.

Dominant activity style shapes the emerging variety (explicitly explained in the in-app Guide with a live poetic hint):
1. **Sky Hunter** (Comets, Sputnik-1, Telescope) -> **Comet Lotus** / *Aurora Geode* (aurora-opal & cyan-gold shimmer).
2. **Knowledge Seeker** (Quiz, myths & notes) -> **Antique Gold Camellia** / *Brass Amber Prism* (etched antique gold lines).
3. **Night Keeper** (midnight / Full Moon visits, 3D Lunarium) -> **Full-Moon Orchid** / *Opaline Selenite* (pearlescent silver & stardust).
4. **Quiet Contemplator** (steady visits, phase scrubbing, calm check-ins) -> **Silver Moonflower** / *Frost Moonstone* (pure moonlight & fireflies).

---

## 2. Placement & Private Companion Room UX (Owner Decision)
- **Top Sky Header Icon:** compact Companion glyph placed **to the left of the Planetarium button** (with subtle adaptive scaling of the `"Lunarium"` title on narrow `360 dp` screens if needed to preserve visual breathing room).
- **Attention Cue:** gentle golden shimmer halo only when ready for care, evolution, or awakening — **zero red badges**, zero nagging counters.
- **Strict `SCIENCE` Mode Respect:** completely hidden in `SCIENCE` mode with **zero data loss** and zero layout jump (subtle pure-space rewards like Sputnik, comets, rover, and aurora remain visible).
- **Private Companion Room (Sheet/Card on Tap):**
  1. **Procedural Canvas Flower / Crystal** reacting to growth stage, lunar illumination, and Sleep/Radiant state (gentle tap/stroke gives Lunar Dew / Light Polish).
  2. **1-Line "Short Echo" of Yesterday:** powered by `K-10m` as `CopySurface.COMPANION` (using salience + optional extractive quoted word from the user's own notes). Always **polite gender-neutral «вы»** and past plural (e.g. *«Вчера вы отмечали…»*).
  3. **2-Step Chip Micro-Dialogue (`3–4` meaningful chips):** fast, cozy check-in feeding **directly** into existing `LunarCalibrationStore`, `LunarJournalStore`, and `CopyCoreStore` (**single check-in bus — zero duplicate SQLite or check-in tables**).
  4. **Contextual Deep-Links:** gentle action links straight to Biorhythms, Tarot Hall, or Lunar Breathing with clean back-return to the Companion room.
  5. **Herbarium / Mineral Display Shelf:** browse completed Stage 5 specimens and their Milestone Memories.
- **Readability & No-Ellipsis (`D-13`):** verify zero mid-word `…` clipping at `360 dp` with `1.15–1.2×` system `fontScale` (RU & EN) across the top Sky header (Companion icon left of Planetarium + slight scaling of the `"Lunarium"` title on `360 dp`), Companion room sheet headers/buttons, 2-step check-in chips, Milestone Memory cards, and Observatory / Herbarium Display labels (use short idiomatic phrasing and clean 2-line wrap where space permits).

---

## 3. Living Cosmos Rewards (Subtle World Upgrades)
1. **Wave 3A Baseline (wire into Shelf & Secrets Guide):** Sputnik-1 golden rim (`>= 1`) & golden radio glints (`>= 3`); aurora-opal / golden-cyan comet trails (`>= 1`).
2. **Tiny Lunar Rover & Blinking Beacon (Telescope):** unlocked at Quiz milestone (`>= 5` correct answers); appears on the Telescope crater map with a softly blinking golden radio beacon.
3. **Delicate Polar Aurora on 3D Earth (3D Lunarium):** unlocked after observing `>= 4` distinct lunar phases (or first Stage 5 completion); translucent aurora arcs over Earth's poles.
4. **Soft Stardust Finger Trail (Main Sky):** unlocked at Stage 2 / `>= 3` care days (or `>= 2` sky catches); slow finger glide leaves dissolving stardust motes without conflicting with Moon scrub or tab swipes.
5. **Midnight Moon Whisper:** local midnight visit (`23:55..00:30`) unlocks a quiet once-per-night whisper card and feeds Night Keeper affinity.

---

## 4. Parallel Execution Tracks (`workspace: "share"`) & Gates
Freeze shared domain contracts, `CopySurface.COMPANION` integration, and backup section key (`companion` in `K-10n`'s `.lunarium`) upfront, then run `3` disjoint `executor` tracks:
- **Track A (Domain & Tests):** pure Android-free `domain/rewards/` (`CompanionEngine`, `LivingRewardsCatalog`), persistence (wired into `K-10n` backup), and deterministic JVM tests for 3 sparks, Flower/Crystal archetypes, irreversible Stage `1..5`, 5–7+ day Sleep/Wake without loss, Milestone Memories, all 4 cultivars/minerals, and unlock rules.
- **Track B (Header Icon & Private Room UI):** Sky header icon left of Planetarium (including narrow `360 dp` title-scaling check), `SCIENCE`-mode hide rule, procedural Flower & Crystal Canvas, Private Companion Room sheet (1-line Echo + 2-step chip bus + deep-links with back-return + Herbarium/Display shelf), updated `LunariumSecretsCard` silhouettes & jump links, and **`D-13` `360 dp` + `1.15–1.2×` no-ellipsis check** across header, sheet, 2-step chips, milestone cards, and Observatory/Herbarium labels (RU/EN).
- **Track C (Living Cosmos):** Telescope Lunar Rover/Beacon, 3D Earth Polar Aurora (`DistantEarthRenderer` / `LunariumOrreryCanvas`), Main Sky Stardust Trail & Midnight Moon Whisper.
- **Gates:** zero duplicate check-in tables; all `.kt` files `<= 400` lines (target `<= 300`); `D-13` zero mid-word ellipsis at `360 dp` + `1.15–1.2×` `fontScale` (RU/EN) on header, Companion sheet, chips, milestone cards, and Observatory/Herbarium labels; offline `:app:testDebugUnitTest` + `RussianCopyLintTest` + `:app:assembleLocalTest` (`Lunarium-Test.apk`) + `scripts/verify_apk.py` (`~12 MiB` ceiling); owner verification before any release (`D-10`).
