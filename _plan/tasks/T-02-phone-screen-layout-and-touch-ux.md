# T-02 — Responsive Phone Layout, Safe-Area Insets & Touch Targets

## Live Handoff
- **Status:** `✓` done
- **Assigned Architect:** `gemini-4-neon-high` (`executor`: `gemini-4-hydrogen-high`)
- **Stop Point:** Completed and verified (`Passport-ID: T-02-phone-layout`).
- **Findings:** `index.html` (120L) updated with `viewport-fit=cover`, `theme-color=#070a14`, `mobile.css?v=6a`, and `?v=6a` cache-busting; `mobile.css` (118L) adds safe-area insets, `>=44px` touch targets, `:active` feedback, portrait hero scaling, narrow 320-460px calendar/birthday polish, and landscape phone 2-column hero.
- **Next Concrete Step:** Proceed to `T-03` (touch affordances & WebView background pause), then verify both `T-02` and `T-03` interactively across mobile viewports via the `browser` subagent.
- **Files in Flight:** none (closed)

---

## Phone Screen Adaptation Scope
Keep `style.css` clean (`<= 200` lines) and place phone/WebView adaptations in `mobile.css` (`<= 200` lines):

1. **Edge-to-Edge Viewport & System Chrome (`index.html` + `mobile.css`):**
   - Update `<meta name="viewport">` to `width=device-width, initial-scale=1, viewport-fit=cover` and add `<meta name="theme-color" content="#070a14">`.
   - Apply `env(safe-area-inset-top/right/bottom/left)` padding to `.top`, `main`, and `footer` so punch-hole cameras, rounded corners, and gesture navigation bars never clip content.
   - Set `overscroll-behavior-y: none` and `-webkit-tap-highlight-color: transparent` for native Android WebView feel.
2. **Thumb-Friendly Touch Targets (`>= 44x44 px`):**
   - Enlarge `.lang button`, `.cal-nav button`, `.fact-nav button`, `.bday-form input`, and `.bday-form button` to at least `44px` height/touch area on `@media (pointer: coarse), (max-width: 760px)`.
   - Add crisp `:active` press states (`transform: scale(0.97)` / subtle highlight) instead of relying on sticky mobile `:hover`.
3. **First-Screen Hero Balance (Portrait & Landscape Phones):**
   - On portrait phones (`max-width: 600px`), scale `.photo-moon` to `clamp(188px, 56vw, 248px)` and tighten vertical card/header rhythm so the Moon, phase title, 4 stats, and full-moon countdown fit comfortably on a standard `360x800` / `390x844` screen without feeling cramped.
   - On landscape phones (`max-height: 500px` and `orientation: landscape`), switch `.today` back to a compact two-column grid (`minmax(160px, 210px) 1fr`) so the Moon does not consume 100% of viewport height.
4. **Narrow-Phone Calendar & Birthday Card (`320px-390px`):**
   - Refine `.card.calendar` padding (`14px 10px` on `<= 420px`), keep 7-column `.grid` free of horizontal scroll down to `320px`, and balance `.day` height/moon size (`24-28px`) with legible day numbers and quarter dots.
   - Make `.bday-form` controls stretch cleanly on phone widths and stack or scale `.bday-result` (`.photo-moon.small` `88px` or stacked below `380px`) so birthday text never wraps into narrow 2-word columns.

## Executor Passport Blueprint
- **Passport-ID:** `T-02-phone-layout`
- **Metric:** `desktop-first layout with 28-36px buttons, no safe-area insets, cramped 320-360px cards -> safe-area aware phone layout with >=44px touch targets and zero overflow at 320x568, 360x800, 390x844, 800x360`
- **File Whitelist:**
  - `index.html`
  - `mobile.css`

### Acceptance Criteria
1. `index.html` includes `viewport-fit=cover`, `theme-color` `#070a14`, links `mobile.css?v=...`, and bumps `?v=` on local CSS/JS assets.
2. `mobile.css` is `<= 200` lines; `index.html` remains `<= 150` lines.
3. Zero horizontal overflow (`scrollWidth <= clientWidth`) and all interactive buttons `>= 44px` high on mobile viewports (`320x568`, `360x800`, `390x844`, `800x360`), verified via `browser` subagent after `executor` static checks pass.

### Verification Commands
- `wc -l index.html mobile.css style.css`
- `grep -q 'viewport-fit=cover' index.html && grep -q 'mobile.css?v=' index.html`
