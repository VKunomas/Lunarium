# Native Android Roadmap — Lunarium (Лунариум) v2.0 Kotlin Edition

## Vision & Target Outcome
Evolve the v1.0 offline lunar web prototype into **Lunarium (Лунариум)** (`app.lunarium`) — a fast, compact, **native Android Kotlin + Jetpack Compose** application (APK `<= 8 MB` with R8 shrinking) built around **4 single-screen sections** floating over a single continuous animated star-sky backdrop with soft crossfade/parallax transitions. Every core feature works **100% offline**; network access (`INTERNET`) is strictly opt-in behind a dedicated update-check toggle (Variant B).

## Architecture Principles
1. **Strict APK Weight Diet (`<= 8 MB`):** Enable R8 code + resource shrinking on release builds, avoid heavy third-party SDKs, render Moon styles procedurally on one base texture, use vector icons, and enforce the automated size ceiling in `scripts/verify_apk.py`.
2. **Layered Modularity (`<= 300` green / `301–400` yellow / `> 400` red):** Separate pure Kotlin astronomy engine (`domain/astronomy`, zero Android imports, JVM-unit-tested for parity with v1.0), Canvas graphics (`ui/sky`, `ui/moon`), local persistence (`data/`), widgets/notifications (`system/`), and compact single-screen UI modules (`ui/screens/`).
3. **4 Single-Screen Sections + Non-Conflicting Gestures:**
   - **Moon** (live star sky, interactive Moon disk with disk-bound horizontal phase scrub + glow ring + `‹`/`›` date caption, supermoons/distance, optional Daily Hint).
   - **Calendar** (monthly grid with styled mini-Moons, eclipse/meteor/conjunction markers, rise/set times, quick journal link).
   - **My Moon** (single-screen hub: Birthday Moon, privacy-first Lunar Passport without birthdate on exported card by default, Two-Birthdays Compatibility, personal offline journal opened in clean sheets).
   - **Moon World** (single-screen showcase: Daily Tarot card, encyclopedia & myths opened in clean reading sheets).
   - **Settings** (Dark / OLED pure-black / Red night-vision themes, Moon styles + custom photo, offline city picker, Southern Hemisphere flip, offline notification hub, opt-in update check toggle, "Pure Astronomy" switch hiding Tarot/folklore).
4. **Offline-First & Clean Repo (Variant 1):** Preserve v1.0 web app in Git branch `archive/v1-web`; keep `main` a clean Kotlin Android project once Stage 1 reaches parity.

## Strategic Phases

### Phase 1 — Foundation 2.0: Native Kotlin + Compose Core (`K-01`–`K-03`)
- Archive v1.0 web baseline (`v1.0-web` tag/branch), scaffold Kotlin + Compose + R8 Android project, port astronomy math with JVM unit tests matching v1.0 outputs, implement shared Canvas star sky + Moon disk with disk-bound scrubbing (`‹`/`›` + hint), 4 single-screen tab shell with soft fade/parallax, monthly calendar, birthday Moon, and `<= 8 MB` CI APK verification.

### Phase 2 — Homescreen Widgets & Offline Notification Hub (`K-04`–`K-05`)
- Build Glance homescreen widgets (Today's Phase, Week Ahead, Full Moon Countdown) and Settings notification hub: offline `AlarmManager` reminders (Full Moon, New Moon, eclipse hook) plus explicit opt-in update check (Variant B, zero silent calls).

### Phase 3 — Astronomy+, Visuals & Night Stargazing (`K-06`–`K-08`)
- Offline supermoons/micromoons/Blue Moons/Full Moon names/Earth–Moon distance, lunar/solar eclipses, meteor showers, bright planetary conjunctions (Venus, Jupiter, Mars, Saturn) with sky-finding hint, offline city picker (Moonrise/Moonset, Golden/Blue Hour), Southern Hemisphere 180° flip, interactive seas/craters overlay + "Visible Today in Binoculars" (terminator craters with long shadows), "Moon Dance" 5s monthly time-lapse with optical libration, 4 procedural Moon styles + custom photo upload (applied everywhere including widgets), OLED black & red night-vision themes, and quarter-phase haptic pulse.

### Phase 4 — "Moon World", "My Moon" & Release Polish (`K-09`–`K-11`)
- Lunar encyclopedia & myths, 29–30 lunar day Tarot cards, opt-in Daily Hint (Pure Astronomy switch), My Moon hub (rich Birthday Moon, privacy-first Lunar Passport wallpaper/card export, Two-Birthdays Compatibility, offline lunar journal), and store-ready Lunarium branding/icon/description polish.
