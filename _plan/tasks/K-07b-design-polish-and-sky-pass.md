# K-07b — Unified Gold UI Polish, Frameless 3D Lunarium, Comets/Parallax, Sky Planets & Telescope Sky

## Live Handoff Block
- **Status:** `✓` Pass 1–6 + owner pre-release micro-polish landed & verified (`100/100` tests, `2.79 MiB` APK `APK_OK`, all 13 modified `.kt` `<= 367` lines) -> **ready for `! коммит` + `! пуш` & GitHub Release tag (`v1.0.4`), then start `K-10` («Моя Луна»)**
- **Stop Point:** Pass 6 (`receipt-pass6.md`, `receipt-ui.md`, `receipt-haptics-widget.md`, `receipt-final-verify.md`) fully verified post-integration (`100/100` unit tests, fresh `Lunarium.apk` `2.79 MiB` `APK_OK`, 14 owned files modified). Included all 4 Pass 6 items plus owner's 4 pre-release polish additions: Moon World calm moonlight-silver text (`0.76f` / `0.84f` header), Main-screen Moon `+5%` diameter (`282.dp` portrait cap), adaptive Sputnik flyby haptic attenuation (`1.0f` for first 2 passes -> `0.60f` on pass 3+, tap-catch stays `1.0f`), and unmistakable gold 8-tooth settings gear icon on all 3 Glance widgets.
- **Previous Baseline:** Wave 1–3 + Pass 1–5 committed cleanly (`3f972e2`, `99/99` tests, `2.79 MiB` `APK_OK`).
- **Next Concrete Step:** On owner `! коммит` + `! пуш`, stage strictly the 14 owned files + `K-07b-design-polish-and-sky-pass.md` + `PLAN.md` (never `_plan/tasks/K-08a-living-rewards-and-moon-flower.md` or `_plan/runs/`), push `main` + release tag (`v1.0.4`, matching `versionName "1.0.4"` / `versionCode 5` in `android/app/build.gradle`) to trigger signed GitHub Release workflow, then move straight into `K-10` («Моя Луна»).

---

## Pass 6 — Final Immersive Micro-Polish (Recorded 2026-12-16)
1. **Sky Atlas — Fixed Ecliptic Label (`SkyDomeCanvas.kt`):** Anchor the `"Эклиптика"` / `"Ecliptic"` label to **one fixed celestial point** on the ecliptic arc so it rotates naturally with the sky instead of crawling along the line as the user pans.
2. **Sky Atlas — Bold Recognizable Spruce/Pine Forest Horizon (`SkyDomeHorizonSilhouette.kt`):** Replace the tiny jagged horizon bumps with **distinct, noticeably taller and clearly recognizable layered pine/spruce silhouettes** (a closer forest feel — bolder varied heights + crisp tiered conifer profiles + gentle rolling hills) so the horizon reads unmistakably as an atmospheric night forest.
3. **Moon Dance — Ephemeral Lit Phase Icons (`LunariumOrreryCanvas.kt`):** Hide the 4 cardinal phase symbols when inactive; **smoothly fade in and illuminate a slightly larger symbol ONLY as the orbiting Moon passes through** Full Moon, New Moon, or a Quarter.
4. **Moon Dance — Wider Calm Libration Bar Without Decimals (`MoonDanceDialog.kt`):** Stretch the bottom libration + slider strip wider horizontally so labels & values never crowd/overlap, and **drop decimal tenths** (display calm integer degrees & percentages — zero frantic flickering numbers for serene immersion).
- **Files Modified in Pass 3 (20 `.kt` files, all `<= 381` lines):**
  - Track A: `LunariumApp.kt`, `LunariumChrome.kt`, `CometPassRenderer.kt`, `MoonWorldFlipCard.kt`, `PlaceholderTabs.kt`, `LunariumHaptics.kt`, `StarSkyCanvas.kt`, `SkyEventRenderer.kt`, `SettingsDialog.kt`, `CityPickerDialog.kt`, `SputnikAndHapticsPolicyTest.kt`
  - Track B: `MoonDanceDialog.kt`, `LunariumOrreryCanvas.kt`
  - Track C: `SkyDomeMath.kt`, `SkyDomeCanvas.kt`, `SkyDomeOverlayRenderer.kt`, `MoonAstronomySheet.kt`, `MoonBinocularsOverlay.kt`, `MoonMapViewport.kt`, `SkyDomeMathTest.kt`

---

## Pass 3 — Final On-Device Micro-Polish (Owner Feedback 2026-12-16)

1. **Welcome Double-Vibration Timing (`LunariumApp.kt`):**
   - Double pulse now works reliably! Delay it by **`+500ms`** (`~0.5s` later) so it fires right once the Moon is clearly visible on screen and feels like a greeting directly from the Moon.
2. **Richer, Mistier Comet Tails (`CometPassRenderer.kt`):**
   - Nucleus looks good; make the tail **more expansive, wider, and genuinely misty/foggy** — less "glassy", less bright/thin/liquid, with richer soft multi-layered nebulous dust fullness.
3. **Bottom 4-Tab Bar Translucency (`LunariumChrome.kt`):**
   - Slightly **reduce blue saturation and increase transparency a bit more** so the bottom footer matches Calendar's subtle starry glass identically.
4. **Moon World Upper Card Breathing Room (`MoonWorldFlipCard.kt`):**
   - Now that there is generous free space below «Секреты Лунариума», expand the upper Lunar Stories (`FactsFace`) card height by **roughly `+1 full line` (`~+22–26.dp`)** so fact text has even less overlap with the translucent arrow bar while keeping zero vertical scroll.
5. **Sky Atlas Milky Way Neutral-White Tint (`SkyDomeOverlayRenderer.kt`):**
   - Shift the photographic Milky Way palette to be **whiter / cleaner pale silvery starlight**, dialing back the excess yellowish/bluish tint while keeping its realistic dark dust rifts.
6. **Sky Atlas Top Coordinates Pill (`MoonAstronomySheet.kt`):**
   - Remove the word `"Небо"` / `"Sky"` from the top pill and place a crisp **location pin icon** next to the city & coordinates so **both latitude AND full longitude fit cleanly with zero `"..."` ellipsis**.
7. **Sky Atlas Horizon Stability & Zero Milky-Way Bleed (`SkyDomeMath.kt`, `SkyDomeCanvas.kt`, `SkyDomeOverlayRenderer.kt`, `MoonAstronomySheet.kt`):**
   - Fix two issues: (a) the horizon still wanders too far up and down vertically -> **sharply reduce vertical pitch/horizon travel amplitude** (keep the horizon calmly anchored near the lower edge with minimal vertical movement, and lock pitch during horizontal drags — large vertical wandering feels confusing and unnecessary); (b) a blurry muddy band of the Milky Way currently bleeds past the horizon line into the black ground -> draw/clip the opaque dark ground mask cleanly **strictly ON TOP OF** the Milky Way and all sky layers right up to the exact crisp horizon curve (zero blurry band leaking below the horizon!).
8. **Telescope Sky Color Unity (`MoonBinocularsOverlay.kt`, `MoonMapViewport.kt`):**
   - Telescope's sky background is noticeably **too blue** compared to all other screens -> unify it to the exact same deep dark cosmic sky (`LunariumColors.Bg`) used across the rest of the app (keep the richer bluish cosmic glow strictly in **Moon Dance**'s 3D model where it provides great contrast).
9. **Moon Dance — 1.5× Narrower Libration Bar & +30% Larger 3D Model (`MoonDanceDialog.kt`, `LunariumOrreryCanvas.kt`):**
   - Make the bottom libration + slider card **~1.5× narrower (`~0.62–0.66f` width) and even subtler/more compact**, using the freed space to **enlarge the 3D Lunarium model by ~+30%**!
10. **Moon Dance — Fix Perigee Right-Side Hitch & Remove Perigee/Apogee Popup Badges (`MoonDanceDialog.kt`, `LunariumOrreryCanvas.kt`):**
    - Diagnose and fix why the 3D Moon model visibly **slows/hitches on the right side near Perigee** (ensure smooth fluid orbital motion without layout-reflow stutters or inverted speed).
    - **Completely remove the Perigee/Apogee popup badges** (the existing on-orbit label text is already completely sufficient — zero competing badge overwriting Full Moon!), and style both Apogee and Perigee labels in the same clean understated white.
11. **Permanent Fix for Disappearing Sputnik & Meteor Vibrations (`LunariumApp.kt`, `LunariumHaptics.kt`, `StarSkyCanvas.kt`, `SkyEventRenderer.kt`):**
    - **Root Cause #1 (Mutual Contradiction in `LunariumApp.kt:203` & `207`!):** `LunariumApp.kt:203` calls `if (currentTab != LunariumTab.MOON) SuppressSkyAmbientHaptics()`, while line `207` sets `drawSputnik = (currentTab != LunariumTab.MOON)`! That literally muted ALL Sputnik & meteor vibrations on every tab where Sputnik is visible (Calendar, My Moon, Moon World)!
      - Fix: **Remove `if (currentTab != LunariumTab.MOON) SuppressSkyAmbientHaptics()`** (keep `SuppressSkyAmbientHaptics()` ONLY inside full-screen modal overlays/dialogs like Settings, CityPicker, Telescope, MoonDance, SkyAtlas) so meteor & Sputnik haptics work cleanly across all main tabs whenever no modal covers the starry sky!
    - **Root Cause #2 (Sub-Threshold Amplitudes + Mute-Depth Leak Risk in `LunariumHaptics.kt`):**
      - `playBrightMeteorPulse` (`15ms`, amp `70`) and `playSputnikBeep` (`26ms/amp 92`, `22ms/amp 68`) are below real phone haptic-motor perceptibility on many devices and easily dropped by Android's vibrator HAL. Raise to crisp, unmistakable yet gentle tactile pulses (`playBrightMeteorPulse`: `~24ms` / amp `125` + `performHapticFeedback` fallback; `playSputnikBeep`: `~32ms / 135ms / 28ms` at amps `125 / 100` — clear & cozy, never silent!).
      - Replace fragile global `skyAmbientMuteDepth` `AtomicInteger` push/pop with deterministic Compose state (`hasModalOverlay = exploreOverlay != null || showSettings || showCityPicker || overlayEpochMillis != null || showSecrets`) passed directly into `StarSkyCanvas(suppressAmbientHaptics = isScrubbingMoon || hasModalOverlay)` so mute state can NEVER leak or get stuck `true`!
      - Also audit `isScrubbingMoon` reset on gesture cancellation and `StarSkyCanvas` `isResumed` initialization (`lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)`) + `SkyEventHapticGate` cooldowns so ambient haptics NEVER silently stop mid-session.

---

## Owner-Approved Scope (All 9 Items + Refinements)

1. **Unified Gold Navigation Color & Uniform Button Diameter**
   - Make all close buttons (`✕`), help buttons (`?`), navigation arrows, spoilers, and circular navigation controls across the entire app (including Moon Dance, Telescope, Sky, Secrets, Settings, and dialogs) **warm gold (`AccentGold`)** and the **exact same circular diameter** (including equalizing all 4 top-bar circles — the 3 observatory circles and the Settings gear circle!).

2. **Moon Dance (`MoonDanceDialog.kt`, `LunariumOrreryCanvas.kt`)**
   - **Frameless 3D Lunarium with seamless cosmos transition:** remove the hard border/frame around the 3D Lunarium box! Keep quiet, calm deep dark space behind the big Moon above (so stars don't distract from the Moon), while keeping the cozy denser star-dust cluster and warm Sun glow around the 3D Lunarium below — joined by an **ultra-smooth, almost imperceptible vertical gradient transition** (zero frame lines!).
   - **Timeline slider & player controls:** make the time scrubber slider **thinner and white** (subtle, not visually heavy); replace Play/Pause text pills with **circular player-style icon buttons** (crisp play triangle `▶` and vertical pause bars `❚❚`).

3. **Top Bar Observatory Circles (`LunariumChrome.kt`, `LunariumApp.kt`)**
   - Match the diameter of all 4 top-bar circles (the 3 observatory buttons + Settings circle).
   - **Remove the bordered text tooltip pill** («Небо · Телескоп · Лунариум»); replace it with a sleek **sequential golden outline wave** rippling softly around the rims of the 3 observatory circles one-by-one (`1 -> 2 -> 3`) periodically until the user taps any of them.

4. **Welcome Double-Vibration & Haptic Strength Tuning (`LunariumHaptics.kt`, `LunariumApp.kt`, `SkyEventRenderer.kt`)**
   - **Fix missing welcome double-pulse on real Android devices:** diagnose why `vibrateWaveform` is still silent at launch on device (e.g., system ignoring un-gestured waveform vibration or splash-focus cancel); replace/reinforce with a reliable post-first-frame double haptic sequence (`withFrameNanos` + short settle delay, using `HapticFeedbackConstants.CONFIRM` / `GESTURE_START` + `USAGE_TOUCH` `vibrateOneShot` fallback, never cancelled by startup focus transitions).
   - **Strength balance:** make **tab-swipe / page-turn vibration slightly stronger/more tactile**, and make **Sputnik flyby vibration slightly softer/quieter**.

5. **Comets — Early Arrival on Every Launch, Longer Misty Tail & Wide Spatial Variety (`CometPassRenderer.kt`, `SkyEventRenderer.kt`)**
   - On **every** app launch (first or repeat), guarantee the first comet appears within **`12–20s`**, then switch to a rare **`~150–210s`** interval.
   - Keep the nucleus small/delicate, while making the **diffused misty tail noticeably longer and more expressive** (avoiding a tiny short "blob" feel).
   - Guarantee strong variation in vertical height (`0.08..0.78`), direction (alternating left/right), and angle between consecutive comets so the second comet never repeats the first comet's lane.

6. **Main Screen Moon Size, Milky Way Richness & 3D Tab Parallax (`MoonTodayScreen.kt`, `StarDustField.kt`, `StarSkyCanvas.kt`)**
   - Increase the main-screen Moon disk size by **~+5%**.
   - Make the main-screen Milky Way slightly **wider**, softer, and richer in fine star dust.
   - Restore a **noticeably richer, deeper 3D parallax** when swiping between tabs (without returning to jarring flat curtains).

7. **Moon World (`PlaceholderTabs.kt`, `MoonWorldFlipCard.kt`)**
   - **Meditative cross-phased token & card flip:** eliminate token jitter; make the gold token (`?`/`✦`) **start twisting in the opposite direction BEFORE the card begins flipping, at a slower dignified speed**, so the card smoothly finishes its flip while the token **gracefully completes its reverse rotation right after the card settles**!
   - **Equal vertical spacing across all 3 blocks:** eliminate the extra gap before «Секреты Лунариума» so spacing between History, Tarot, and Secrets is uniform (optionally add one richer line about the Lunar Day Tarot inside the Tarot card to balance heights cleanly!).
   - **More breathing room for Fact text:** instead of cramping fact text inside a tight box above a solid arrow bar, make the bottom arrow navigation row **semi-transparent with a subtle gradient overlay** so longer fact text can comfortably reach underneath/into that zone with generous readable space.

8. **Sky Atlas Tab (`SkyDomeCanvas.kt`, `SkyDomeMath.kt`, `MoonAstronomySheet.kt`, plus `PlanetaryConjunctionMath.kt` data)**
   - **Readable Moon label:** replace bare `"Луна 17°"` with clear human wording (e.g., `"Луна · 17° над горизонтом"` / `"Moon · 17° alt"`).
   - **Photorealistic Moon in Sky Dome:** render the Moon on the sky dome using our real phased NASA Moon texture (`MoonTextureCache`), slightly enlarged above true angular size so it reads immediately as the Moon.
   - **Horizon anchored to lower screen:** constrain camera vertical pitch so the horizon always stays cleanly in the **lower portion of the viewport** (never rising to mid-screen), making dome rotation natural and intuitive.
   - **Even more natural Milky Way:** refine cloud feathering and multi-scale dust transitions for seamless photographic depth.
   - **Visible planets + living sky guests:** plot visible bright planets above the horizon (Venus, Mars, Jupiter, Saturn, Mercury via existing offline astronomy math) with natural tints & crisp labels; occasionally let a **tiny moving satellite star** glide across the dome and **rarely spawn subtle meteors**!

9. **Telescope Tab (`MoonBinocularsOverlay.kt`)**
   - Add a **live starry night sky backdrop** behind the Moon (replacing the flat stark black void).
   - Combine the **zoom magnification readout (`1x / 5x / ...`) and distance/scale indicator** into one cohesive paired HUD control.
   - Make the close button a **gold circle** matching the unified app-wide navigation diameter.

## Parallel-Wave Reminder & Next Milestone
- After `K-07b` ships and is verified on device, next milestone is **K-10 («Моя Луна»)** — including the personal Lunar Horoscope + Birthday Daily Tarot (+ future geomagnetic wellbeing hook), Observatory Shelf of living visual rewards (golden Sputnik, lunar rover / blinking beacon lamp on Telescope map, rare comet trails, polar aurora in 3D Lunarium), Two-Birthdays Compatibility, Lunar Passport export, and offline journal (all detailed in `_plan/IDEAS.md`).
