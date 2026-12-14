<!-- ideas-index: T-03=2, T-05=2 -->
# Execution Plan — Moon Cover Standalone Android App (Variant 2)

**Active Architect (`A`):** `gemini-4-neon-high` (`_agents/profile.json`)
**Workers (`scout` / `executor`):** `gemini-4-hydrogen-high`
**Status Legend:** `✓` done · `▷` in progress · `■` queued · `‖` paused · `✕` dropped

## Orchestration Operating Notes for Neon High
1. Follow `_agents/profile.json` strictly: delegate read-only inspection/diagnostics to `scout` (`gemini-4-hydrogen-high`) and file mutations + acceptance checks to `executor` (`gemini-4-hydrogen-high`) via scoped passports in `_plan/runs/<conv_id>/passport.md`. Never use `inherit` or `self`.
2. Respect line-count bands: `sky.js` is `449` lines (do NOT edit unless splitting `<= 300`); `app.js` is `309` lines (yellow band — expose minimal hooks if needed, keep new mobile logic in `mobile.js` `<= 200` lines and phone styles in `mobile.css` `<= 220` lines).
3. Every UI/web mutation task MUST bump `?v=` cache-busting query strings in `index.html` and pass post-mutation checks before `executor` writes `Status: done` in `receipt.md`.
4. For visual phone-viewport checks (`360x800`, `390x844`, `320x568`, `800x360`), delegate to the `browser` subagent (Architect must never call `mcp_chrome-devtools*` directly; do not read screenshot image files without `! скрин` / `! screen`).

---

## Phase 1 — Repository & Build Toolchain Baseline
- `✓` **T-01** — [Initialize Git baseline, `.gitignore`, and Android toolchain probe](tasks/T-01-repo-and-toolchain-baseline.md)

## Phase 2 — Phone Screen Layout & Touch UX Adaptation
- `✓` **T-02** — [Responsive phone layout, safe-area insets, `>= 44px` touch targets, and portrait/landscape fit](tasks/T-02-phone-screen-layout-and-touch-ux.md)
- `✓` **T-03** — [Touch affordances: swipe hint, tap-to-inspect calendar day bar, and WebView ergonomics](tasks/T-03-mobile-calendar-tap-and-app-ergonomics.md) `[ideas: 2]`

## Phase 3 — Native Android Offline Shell & Visual Identity
- `✓` **T-04** — [Zero-permission Android WebView shell (`https://moon.local`), dark edge-to-edge theme, and adaptive icon](tasks/T-04-android-offline-webview-shell.md)

## Phase 4 — APK Build, Signing & Verification
- `✓` **T-05** — [Gradle asset sync, APK build/signing pipeline (local + CI), and structural APK verification](tasks/T-05-apk-build-signing-and-verification.md) `[ideas: 2]`
