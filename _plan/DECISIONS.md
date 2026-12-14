# Architectural Decisions Log

## TOC
- [2026-12-14 — D-01: Standalone Offline Android APK via Virtual-HTTPS WebView Shell](#2026-12-14--d-01-standalone-offline-android-apk-via-virtual-https-webview-shell)
- [2026-12-14 — D-02: Build-Time Asset Sync Instead of Duplicating Web Files](#2026-12-14--d-02-build-time-asset-sync-instead-of-duplicating-web-files)

---

### 2026-12-14 — D-01: Standalone Offline Android APK via Virtual-HTTPS WebView Shell
- **Decision:** Implement Variant 2 using a lightweight native Android project (`android/`) hosting a configured `android.webkit.WebView` that intercepts `https://moon.local/*` requests from bundled APK `assets/` and declares **zero** `INTERNET` permission in `AndroidManifest.xml`.
- **Why:** All 215 KB of Moon Cover already run 100% client-side. A pure Android SDK shell avoids megabytes of Capacitor/Cordova npm bridge bloat, produces a sub-1 MB APK, runs in a secure origin (so `localStorage` and `<canvas>` work cleanly without `file://` quirks), and proves offline privacy at the OS permission level.
- **Rejected Alternatives:** PWA-only / TWA (Variant 1 & 3 — require domain hosting on first launch); Capacitor wrapper (adds heavy `node_modules` and unused native bridge overhead).

### 2026-12-14 — D-02: Build-Time Asset Sync Instead of Duplicating Web Files
- **Decision:** Keep web assets in repository root and sync the explicit whitelist of web files into `android/app/src/main/assets/www/` via a Gradle `Copy` task (gitignoring the generated `assets/www/` folder).
- **Why:** Prevents drift between browser preview and Android package while keeping `git status --porcelain` clean during Executor passport verification.
- **Rejected Alternatives:** Moving web files permanently inside `android/` (breaks quick desktop browser development); tracking two copies in Git (causes merge/sync bugs).
