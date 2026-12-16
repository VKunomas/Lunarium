# K-07b — Unified Gold UI Polish, Frameless 3D Lunarium, Comets/Parallax, Sky Planets & Telescope Sky

## Live Handoff Block
- **Status:** `■` queued (ready to execute in fresh chat on `!`)
- **Stop Point:** Wave 1–3 committed cleanly (`93/93` JVM tests passing, release APK `2.77 MiB <= 8 MB`, all 30 modified/new `.kt` files `<= 346` lines).
- **Previous Baseline:** Clean Earth-view main screen, panoramic 3D Lunarium in Moon Dance, slow misty comets, interactive Sputnik tap + golden rim reward, uniform `14.dp` bottom baseline, always-Moon start, `USAGE_TOUCH` haptics, uniform `✕` close & tap-outside dismiss, and all Tamagotchi / My Moon ideas persisted in `_plan/IDEAS.md`.
- **Next Concrete Step:** Read ONLY this card (`K-07b`), split the 9 approved polish items below into `2–3` strictly disjoint parallel `executor` waves in `workspace: "share"`, verify full offline `:app:testDebugUnitTest` + `:app:assembleRelease` + `scripts/verify_apk.py`, and deliver direct clickable `Lunarium.apk` path on its own line.
- **Files Likely in Flight:** `LunariumChrome.kt`, `LunariumApp.kt`, `LunariumHaptics.kt`, `MoonTodayScreen.kt`, `CometPassRenderer.kt`, `StarDustField.kt`, `StarSkyCanvas.kt`, `MoonDanceDialog.kt`, `LunariumOrreryCanvas.kt`, `MoonWorldFlipCard.kt`, `PlaceholderTabs.kt`, `SkyDomeCanvas.kt`, `SkyDomeMath.kt`, `MoonAstronomySheet.kt`, `MoonBinocularsOverlay.kt`, `SettingsDialog.kt`, `CityPickerDialog.kt`, `CalendarMoonOverlay.kt`, `FullMoonShowcaseDialog.kt`, `LunariumSecretsCard.kt`.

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
