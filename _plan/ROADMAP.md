# Moon Cover — Standalone Android App Roadmap (Variant 2)

## Vision & Target Outcome
Transform the existing zero-network lunar phase landing page (~215 KB of static HTML, CSS, JS, and lunar imagery) into a **100% self-contained, offline Android application (APK)** tailored specifically for **phone screens (portrait & landscape)** — with zero external server dependency, zero network permissions, thumb-friendly touch ergonomics, adaptive launcher iconography, and native dark system chrome.

## Architecture Principles
1. **Phone-First Ergonomics & Responsive Layout:** Optimize for real phone viewports (`320px`, `360x800`, `390x844`, and landscape `800x360`): Android `48dp` (`>= 44px`) touch targets, safe-area insets for punch-hole cameras and gesture bars, balanced first-screen hero Moon sizing, touch-friendly calendar cells (replacing desktop-only hover/title tooltips with tap-to-inspect), visible swipe-to-scrub hint, and `:active` feedback instead of sticky `:hover`.
2. **Line-Band & Modularity Discipline:** Respect `<= 300` green / `301-400` yellow / `> 400` red line caps. Keep `sky.js` (`449` lines) untouched and avoid bloating `app.js` (`309` lines); deliver phone-screen styles and touch helpers in dedicated modular files (`mobile.css`, `mobile.js`, each `<= 200` lines) with `?v=` cache-busting in `index.html`.
3. **Single Source of Truth for Web Assets:** Keep web sources in repository root and copy the explicit asset whitelist into `android/app/src/main/assets/www/` at Gradle build time (gitignored) to eliminate duplicate tracked files.
4. **Zero-Dependency Virtual-HTTPS WebView Shell:** Use standard Android SDK `Activity` + `WebView` with `WebViewClient.shouldInterceptRequest` serving bundled `assets/www/` under `https://moon.local/`. Omit `android.permission.INTERNET`, synchronize `WebView.onPause()/onResume()` with app lifecycle for zero background battery drain, and match window/system bars to `#070a14`.

## Strategic Phases

### Phase 1 — Repository & Build Toolchain Baseline (`T-01`)
- Initialize Git repository + `.gitignore` (required for Executor passport `git status --porcelain` verification) and audit local/CI Android SDK + JDK availability.

### Phase 2 — Phone Screen Layout & Touch UX Adaptation (`T-02`, `T-03`)
- Adapt viewport (`viewport-fit=cover`), safe-area insets, first-screen hero proportions, `>= 44px` touch targets, narrow-screen birthday card & calendar grid, landscape phone layout, tap-to-inspect calendar day detail bar, and visible touch-scrubbing affordance. Verify across mobile viewports.

### Phase 3 — Native Android Offline Shell & Visual Identity (`T-04`)
- Scaffold minimal zero-permission Android app (`android/`), virtual-HTTPS asset loader, system bar edge-to-edge dark theme (`#070a14`, zero white flash), lifecycle pause/resume, back-button behavior, and vector adaptive Moon launcher icon.

### Phase 4 — APK Packaging, Signing & End-to-End Verification (`T-05`)
- Wire Gradle asset-sync task, deterministic APK build + signing (local SDK and/or GitHub Actions workflow), and automated APK structural verification (zero `INTERNET` permission, all assets bundled, valid V2/V3 signature, compact size).
