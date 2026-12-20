# K-08a — Living Rewards, "Call of the Seed" & Moon Flower Tamagotchi

## Live Handoff Block
- **Status:** `■` queued (priority right after `K-10` "My Moon", closing Phase 3 ahead of the GitHub Release; `K-08b` themes/styles moved to start of Phase 4)
- **Stop Point:** Full concept, Seed quest, personality-driven cultivars, multi-warning Tamagotchi wilting, living cosmos rewards, discovery guide, Icon Call, and Ghost Bud UX approved by owner (`2026-12-16`).
- **Previous Baseline:** `K-07b` in progress, followed by `K-10` ("My Moon" hub, Birthday Moon, Passport, Compatibility, biorhythms & journal); existing foundation already wires Sputnik-1 golden rim (`>= 1`) / radio glints (`>= 3`), aurora-opal comet trails (`>= 1`), "True or Myth?" Lunar Quiz flip card, and `LunariumSecretsCard`.
- **Next Concrete Step:** After `K-10` ships, read ONLY this card (`K-08a`), freeze shared reward/flower contracts upfront (plugging directly into `K-10`'s finished «Моя Луна» hub, Birthday Moon & lunar journal), split into `3` strictly disjoint parallel `executor` tracks in `workspace: "share"` with named passports/receipts, verify `:app:testDebugUnitTest` + `:app:assembleRelease` + `scripts/verify_apk.py` (`<= 8 MB`), and deliver `Lunarium.apk` for the Phase 3 GitHub Release.
- **Target Scope:** Pure Kotlin flower/rewards engine + persistence + JVM tests; procedural Moon Flower Canvas, Herbarium & Observatory Shelf in «Моя Луна», Ghost Bud & Icon Call cues, transparent Secrets/Cultivar Guide; Living Cosmos rewards (Telescope Rover/Beacon, 3D Earth Polar Aurora, Sky Stardust Trail & Midnight Moon Whisper).

---

## 1. "Call of the Seed" & Moon Flower ("Лунный цветок" — Pocket Tamagotchi)

### 1.1 Earning the Seed ("Зов Семени")
The flower does not start planted — the user awakens the Seed via **3 Lunar Sparks** (any order, 100% offline, realistic in 1–2 evenings):
1. **Sky Spark:** tap a passing Comet or Sputnik-1 (`>= 1` catch; early comet arrival from `K-07b` makes Spark 1 immediate).
2. **Knowledge Spark:** answer `>= 3` questions correctly in the Moon World "True or Myth?" quiz.
3. **Gaze Spark:** inspect the Moon in Telescope (`>= 1` visit) **or** set personal Birthday Moon date.
- **Serendipity Bonus:** visiting on Full Moon (`illumination >= 0.97`) or local midnight (`23:55..00:30`) awards a bonus spark if one is still missing.
- **Planting Ritual:** Spark 3/3 drops a glowing golden seed droplet with warm double haptics; user plants it via a gentle long-press on the Moon Flower card in «Моя Луна».

### 1.2 Growth Stages, Phase Breathing & Lunar Dew Care
- **5 Procedural Stages** (pure Compose Canvas, gold/silver botanical aesthetic, zero heavy bitmaps, `<= 8 MB` APK safe):
  1. *Lunar Seed* -> 2. *Sprout* -> 3. *Leaves & Bud* (hints emerging cultivar tint) -> 4. *Blooming Flower* (petals breathe with real lunar illumination: wide toward Full Moon, softly curled toward New Moon with glowing dew) -> 5. *Radiant Full Bloom* (full cultivar ornament, golden pollen & lunar fireflies).
- **Lunar Dew Care:** daily check-in + gentle tap/stroke gives a drop of Lunar Dew (warm ripple + subtle haptic); bonus dew & style affinity flow from catching Comets/Sputnik-1, Quiz answers, Telescope/Sky visits, midnight/Full Moon visits, and (from `K-10`) lunar journal notes.

### 1.3 Personality-Driven Cultivars (4 Varieties — Explicitly Documented In-App)
The user's dominant activity style while raising the bud determines its bloom, **explicitly explained in the Flower Guide** alongside a live poetic bud hint (*«В бутоне чувствуется тяга к знаниям / небу / полуночи / созерцанию»*):
1. **Sky Hunter** (Comets, Sputnik-1, Sky Atlas/Telescope) -> **Comet Lotus (Кометный лотос)** *(aurora-opal & cyan-gold shimmer)*.
2. **Knowledge Seeker** (Quiz answers, stories & myths) -> **Antique Gold Camellia (Античная золотая камелия)** *(fine etched brass-gold botanical lines)*.
3. **Night Keeper** (midnight / Full Moon visits, 3D Lunarium) -> **Full-Moon Orchid (Полнолунная орхидея)** *(pearlescent silver petals & floating golden stardust)*.
4. **Quiet Contemplator** (steady daily visits, phase scrubbing, calm care) -> **Silver Moonflower (Серебряный лунник)** *(pure silver moonlight & delicate fireflies)*.
- **Herbarium Loop:** reaching Stage 5 permanently preserves the cultivar in the **Observatory Shelf Herbarium** and unlocks awakening a new Seed to grow another variety.

### 1.4 True Tamagotchi Vitality & Multi-Warning Wilting Curve
Real emotional stakes without sudden loss (deterministic day-counter logic, JVM unit-tested):
- **Days 0–3 since last care — Radiant:** full glow, upright posture, normal phase breathing.
- **Days 4–6 — Thirsty / Calling:** petals droop slightly, glow dims; Ghost Bud pulses warmer/more often near top observatory circles; card shows gentle plea (*«Лунный цветок просит каплю росы»*); optional single calm offline reminder if notifications are enabled.
- **Days 7–9 — Wilting:** gold fades toward pale silver mist, petals bow low; explicit final warning (*«Ещё один вечер без света — и лепестки осыплются в лунную пыль»*).
- **Days `>= 10` neglect — Faded into Moon Dust:** poetic dissolution into drifting silver dust.
- **Permanent Preservation:** all previously bloomed Herbarium cultivars and unlocked Living Cosmos Rewards remain **permanently preserved**; the user can awaken a fresh Seed anytime.

---

## 2. Living Cosmos Rewards (Subtle World Upgrades)
1. **Wave 3A Baseline (wire into Observatory Shelf & Discovery Guide):** Sputnik-1 golden rim (`>= 1`) & golden radio glints (`>= 3`); aurora-opal / golden-cyan comet trails (`>= 1`).
2. **Tiny Lunar Rover & Blinking Beacon (Telescope):** unlocked at Quiz milestone (`>= 5` correct answers); appears on the Telescope crater map with a softly blinking golden radio beacon.
3. **Delicate Polar Aurora on 3D Earth (3D Lunarium):** unlocked after observing `>= 4` distinct lunar phases (or first Full Bloom); awakens faint translucent aurora arcs over Earth's poles.
4. **Soft Stardust Finger Trail (Main Sky):** unlocked at Sprout / `>= 3` care days (or `>= 2` sky catches); slow finger glide leaves dissolving stardust motes without conflicting with Moon scrub or tab swipes.
5. **Midnight Moon Whisper:** local midnight visit (`23:55..00:30`) unlocks a quiet once-per-night poetic whisper card and feeds Night Keeper affinity.

---

## 3. Transparent Discovery UX
- **Integrated «Моя Луна» Hub (Built Directly on `K-10`):** interactive **Moon Flower Card** (with expandable **"How the Flower Grows & Cultivars" guide** covering Sparks, Dew, all 4 varieties, and wilting warnings) + **Observatory Shelf & Herbarium** cleanly woven into `K-10`'s finished «Моя Луна» hub (so Birthday Moon and lunar journal entries directly feed the Seed quest & Lunar Dew).
- **Clear Secrets Catalogue:** every Living Reward appears upfront in «Секреты Лунариума» / Observatory Shelf as a mysterious silhouette with poetic hint & calm progress dots; unlocking shows a short lore card with one-tap jump straight to the upgraded screen (Telescope / 3D Lunarium / My Moon).
- **Gentle "Icon Call" Cue (Zero Red Badges):** newly awakened rewards trigger `1–2` warm golden halo pulses + subtle micro-haptic tick on the target icon (Telescope, 3D Lunarium, Moon World, or My Moon) plus a tiny golden star glint until visited.
- **Ephemeral "Ghost Bud" Reminder:** normally invisible; periodically fades in near the top observatory circles when the Moon Flower wants dew, is ready to evolve/bloom, or is calling (Days 4–9), gently pulses `2–3` times, and dissolves back into space. Tap jumps straight to the flower.
- **Pure Astronomy Respect:** hides Moon Flower, Ghost Bud, and Midnight Whisper cleanly with zero layout jump; subtle pure-space upgrades (Sputnik, comets, rover, polar aurora) stay unobtrusive.

---

## 4. Parallel Execution Tracks (`workspace: "share"`) & Gates
Freeze shared domain models & preference keys first, then run `3` disjoint `executor` tracks:
- **Track A (Domain & Tests):** pure Android-free `domain/rewards/` (`MoonFlowerEngine`, `LivingRewardsCatalog`), `data/` persistence keys, and deterministic JVM tests for sparks, all 4 cultivars, 0–3/4–6/7–9/`>= 10` wilting tiers, Herbarium safety, and unlock rules.
- **Track B (Flower UI & Discovery UX):** procedural `MoonFlowerCanvas`, `MoonFlowerCard` + Cultivar Guide, `ObservatoryShelfCard` in «Моя Луна», `GhostBudIndicator`, golden `IconCall` cue, and updated `LunariumSecretsCard` silhouettes + jump links.
- **Track C (Living Cosmos):** Telescope Lunar Rover/Beacon, 3D Earth Polar Aurora (`DistantEarthRenderer` / `LunariumOrreryCanvas`), Main Sky Stardust Trail & Midnight Moon Whisper.
- **Gates:** all `.kt` files `<= 300` green (`301–400` yellow, `> 400` hard red); offline `:app:testDebugUnitTest` + `:app:assembleRelease` + `scripts/verify_apk.py` (`<= 8 MB`); complete RU/EN copy.
