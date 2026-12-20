# K-10h — Planetary Immersion, Photorealistic Milky Way, Ambient Self-Onboarding & «Моя Луна» 3-Second Personal Hook (`1.0.6-test.f`)

## Live Handoff Block
- **Status:** `▷` **Release `1.0.7` (`versionCode 8`) verified locally — awaiting owner `! коммит` & `! пуш` for GitHub tag `v1.0.7` (item 5 still queued for design gate in fresh chat)**
  - `✓` **Release `1.0.7` (`versionCode 8`) local dry-run:** `K03_STATIC_OK` (213 files / 0 red / max 385L), `verify_apk.py --self-test` PASS, `193/193` JVM tests across 35 suites PASS, `:app:assembleRelease` (`Lunarium.apk`) = `7.40 MiB` <= `8.0 MiB` cap with `REQUEST_INSTALL_PACKAGES` intact (`localTest` stays stripped).
  - `✓` **Items 1–4 + App relaunch flash fix + `localTest` self-update strip + Polish wave:** all landed & verified.
  - `■` **Item 5 («Моя Луна» 3-Second Personal Hook & 2-Tier Architecture):** queued behind design gate for next fresh chat (runs right after pre-requisite `K-10h.1` — [Tab Harmony, Personal Wow-Conversion, Unified Modals & Welcome Flow](K-10h1-tab-harmony-unified-modals-and-welcome.md)).
- **Owner Direction Locked (2026-12-17):**
  - App has **two strong halves united by one cohesive spine**: (1) awe-inspiring astronomical observatory (Moon, Cosmos, Sky, Telescope, Moon Dance) and (2) intimate personal sanctuary with companion/Tamagotchi elements («Моя Луна» + upcoming Moon Flower Confidant in `K-08a`).
  - **CRITICAL DESIGN GATE (Next Step for Item 5):** Before coding the «Моя Луна» Hero redesign, review best-in-class personal apps (Oura, WHOOP, The Pattern, How We Feel, Gentler Streak, Endel, Finch, classic astronomical horologium/astrolabe instruments) and align with the owner on a dignified, high-craft **3-second personal hook** (NOT simplistic/kitschy) + cohesive **2-tier aesthetic architecture**.
- **Next Concrete Step:**
  1. On owner `! коммит` + `! пуш` (confirming inclusion of pre-existing uncommitted app source files required for GitHub Actions to compile `1.0.7`, excluding `_plan/runs/`): commit, tag `v1.0.7`, push `main` + `v1.0.7` so `.github/workflows/build-apk.yml` signs with production secrets and publishes `Lunarium-v1.0.7.apk` to GitHub Releases.
  2. Start a fresh chat for Item 5 design review (context > 400 KB red threshold).

---

## Scope & Concrete Deliverables

### 1. Awe-Inspiring Photorealistic Milky Way (`~250–350 KB` WebP)
- Replace the artificial procedural dark-stripe Milky Way rift with a seamless, high-detail **astrophotographic Milky Way galactic band texture** (`WebP`, ~250–350 KB, real Sagittarius star cloud, organic asymmetric Great Rift / Coalsack dust nebulae, micro-star scatter), projected along true galactic coordinates underneath our 4,500 planetarium field stars (which the owner already praised as "огонь, похожи на настоящие").
- Budget check: current `1.0.6-test.e` APK is `7.13 MiB`; adding `~0.25–0.35 MiB` keeps APK around `~7.4–7.5 MiB` (comfortably under the `8.0 MiB` hard cap).

### 2. Planetarium Immersion & Naming
- Rename **«Инструменты неба» -> «Планетарий»** (EN: **«Planetarium»**).
- Extend the dark-fade transition across the 3 Planetarium halls (Sky, Telescope, Moon Dance) by **`+0.3s`** (~580–640 ms velvet lights-dimming + calm reveal) so entering and switching halls evokes lights gently dimming inside a real planetarium dome.

### 3. Ambient Self-Onboarding System («Самообучение»)
- Design a unified, lightweight, first-time-only ambient cue mechanism (persisted per cue in `lunarium_prefs`, honoring `reducedMotion`, never modal-spammy — subtle golden shimmer/pulse + concise micro-hint that permanently disappears after first interaction):
  - **Moon Dance Tidal-Lock (fix separation!):** separate elevated, larger circular icon on bottom-right (NO white pill box around icon+text!). Before first tap: periodic golden shimmer + gentle prompt **«Почему у Луны всегда одно лицо?»**. Calm silver label **«Луна всегда одной стороной к Земле»** appears **ONLY when the icon is active** alongside the Earth-Moon tether line.
  - **Tarot Reveal Card -> Sanctuary Cue:** once today's Tarot card flips open, animate a subtle golden pulse + brief 1-line hint on `LunariumExpandCircleButton` showing that tapping opens full card lore & spreads.
  - **Moon World Facts <-> Quiz Flip Cue:** subtle self-onboarding affordance & clear *«Проверь себя»* invite near the flip token so users immediately discover the quiz mode.

### 4. «Мир Луны» Editorial Separation & Polish
- Ensure Card 1 and Card 2 feel cleanly distinct rather than competing:
  - **Card 1 («Лунные истории» / Facts <-> Quiz):** astronomy facts & curious science/hypotheses + explicit interactive self-check quiz mode, aligned with the unified gold kicker + large white title rhythm.
  - **Card 2 («Миф и мысль дня»):** expand from 8 to **24–30 rich world lunar myths** (one full synodic month across diverse cultures — Slavic, Norse, Greek, Japanese, Mayan, Celtic, Polynesian, Hindu, Chinese, Native American, etc.), clearly framed as cultural folklore & evening philosophical reflection (distinct from Card 1's astronomy facts).
  - **Card 3 («Ориентир дня на Луне»):** unified gold kicker *«Ориентир дня на Луне»*, single-line white headline **«Кратер Тихо · 85 км»** (never standalone «Тихо»!), and the **same iconic Telescope emblem used in Planetarium** paired cleanly with «Показать в телескопе».

### 5. «Моя Луна» — 3-Second Personal Hook & 2-Tier Cohesive Design Architecture
- **Rule of 3 Seconds:** First screen of «Моя Луна» must immediately communicate unmistakable personal relevance (*"this is calibrated specifically to ME and my Moon today"*) with elegance, astronomical credibility, and human warmth — avoiding both cold clinical sterility and cheap horoscope clichés.
- **Two-Level Visual Cohesion (with strict sense of measure):**
  - *Shared Spine:* unified Lunarium typography scale, obsidian dark-luxury discipline, gold/silver accents, shared chrome & gestures.
  - *Level 1 («Моя Луна» Tab):* warmer charcoal-bronze obsidian card tone & subtle antique-atlas craft framing separating the intimate human space from the cooler deep-space tabs (Today / Calendar / Planetarium).
  - *Level 2 (Opened Sub-Sanctuaries — distinct harmonious atmospheres):*
    - **Tarot Sanctuary:** refined gothic / antique copperplate gilded engraving aesthetic.
    - **Biorhythms Sheet:** crisp, subtly technical astronomical-instrument telemetry aesthetic (fine precision grid, delicate hairlines).
    - **Lunar Breathing Sheet:** calm nocturnal botanical / meditative aura (gentle organic flora/breath rhythm).
- **Future Bridge (`K-08a` Moon Flower Confidant):** align «Моя Луна» personal state/pattern memory so the upcoming Moon Flower (`K-08a`) grows beyond a cute toy into an intimate personal companion who remembers the user's rhythms/reflections and offers deeply personal offline wisdom (architected cleanly for an optional future online LLM layer while v2.0 stays 100% offline).
