# T-03 — Touch Affordances: Swipe Hint, Calendar Day Tap-to-Inspect & WebView Ergonomics

## Live Handoff
- **Status:** `✓` done
- **Assigned Architect:** `gemini-4-neon-high` (`executor`: `gemini-4-hydrogen-high`)
- **Stop Point:** Completed and verified (`Passport-ID: T-03-mobile-touch-ux` + `T-03b-calendar-moon-preview`); live browser verification PASSED across `360x800`, `320x568`, and `800x360`, and calendar date clicks now preview that date on the big Moon with a 3s hold and smooth 2.3s ease-in-out return to today (`?v=6c`).
- **Findings:** `index.html` (124L), `calendar.js` (166L), `mobile.css` (151L), `mobile.js` (59L) all deep green (`<= 170L`); `app.js`, `style.css`, `sky.js` untouched. Bilingual swipe hint, tap-to-inspect calendar day bar, and background `body.paused` toggle wired cleanly with `?v=6b`.
- **Next Concrete Step:** Run live mobile browser DOM/layout check (`360x800`, `320x568`, `800x360`) while `executor` scaffolds `T-04` (`android/` offline WebView shell).
- **Files in Flight:** none (closed)

---

## Scope & Mobile Interaction Enhancements
1. **Visible Touch Scrubbing Hint (RU + EN):**
   - Display a subtle, non-intrusive bilingual hint under the hero Moon on touch/mobile screens (e.g., `« Потяните Луну влево или вправо »` / `« Swipe the Moon left or right »`) that gently fades or updates once the user performs their first scrub, plus a quick "Return to Today" tap action while scrubbing.
2. **Calendar Day Tap-to-Inspect on Phones:**
   - Replace the unusable desktop `title` tooltip on touch devices with a sleek inline detail bar right beneath the calendar grid (or inside `.card.calendar`).
   - Tapping any non-empty `.day` cell highlights the tapped cell and displays its formatted date, phase name, illumination percentage, and quarter event (if any) in active language (`RU` / `EN`), updating cleanly when switching language or month.
3. **Android WebView Lifecycle & Selection Hygiene:**
   - Suppress accidental text-selection callouts (`user-select: none`) on interactive chrome (header, Moon scrubber, calendar grid, buttons) while allowing text selection on Moon facts if desired.
   - Toggle `document.body.classList.toggle("paused", document.hidden)` on `visibilitychange` / `pagehide` / `pageshow` so CSS keyframe animations pause cleanly whenever the Android app is backgrounded.

## Executor Passport Blueprint
- **Passport-ID:** `T-03-mobile-touch-ux`
- **Metric:** `invisible drag gesture + inaccessible calendar title tooltips on touch -> bilingual swipe hint + tap-to-inspect calendar detail bar + auto-pause on background`
- **File Whitelist:**
  - `index.html`
  - `calendar.js`
  - `mobile.css`
  - `mobile.js`
  - *(Optional, only if required)* `app.js` (lines `88-115` and `167-185`; keep total `<= 320` lines)

### Acceptance Criteria
1. Every created/modified file stays in green band (`<= 300` lines; `app.js` `<= 320` if touched; `sky.js` untouched at `449` lines).
2. Tapping a calendar day on a mobile viewport renders its localized date, phase, illumination, and quarter marker in the detail bar; switching `RU`/`EN` updates both the swipe hint and calendar detail bar immediately.
3. `node --check mobile.js && node --check calendar.js && node --check app.js` passes with zero syntax errors, and `?v=` cache-busting is bumped in `index.html`.
4. Interactive mobile verification via `browser` subagent confirms smooth Moon drag and calendar tap at `360x800`.

### Verification Commands
- `node --check mobile.js && node --check calendar.js && node --check app.js`
- `wc -l index.html calendar.js mobile.css mobile.js app.js`
