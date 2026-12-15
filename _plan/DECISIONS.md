# Architectural Decisions Log

## TOC
- [2026-12-14 — D-01: Standalone Offline Android APK via Virtual-HTTPS WebView Shell](#2026-12-14--d-01-standalone-offline-android-apk-via-virtual-https-webview-shell)
- [2026-12-14 — D-02: Build-Time Asset Sync Instead of Duplicating Web Files](#2026-12-14--d-02-build-time-asset-sync-instead-of-duplicating-web-files)
- [2026-12-15 — D-03: v2.0 Migration to Native Kotlin + Jetpack Compose with Strict APK Diet](#2026-12-15--d-03-v20-migration-to-native-kotlin--jetpack-compose-with-strict-apk-diet)
- [2026-12-15 — D-04: Opt-In Network Policy (Variant B) and Offline-First Guarantee](#2026-12-15--d-04-opt-in-network-policy-variant-b-and-offline-first-guarantee)
- [2026-12-15 — D-05: Final App Brand "Lunarium / Лунариум" and Clean v2.0 Application ID](#2026-12-15--d-05-final-app-brand-lunarium--лунариум-and-clean-v20-application-id)
- [2026-12-15 — D-06: Workspace-Scoped Portable Android Toolchain (`.toolchain/`) & Laptop GPU Acceleration](#2026-12-15--d-06-workspace-scoped-portable-android-toolchain-toolchain--laptop-gpu-acceleration)
- [2026-12-15 — D-07: Phase 2 Permission Policy for Offline Reminders, Reboot Persistence & Glance](#2026-12-15--d-07-phase-2-permission-policy-for-offline-reminders-reboot-persistence--glance)

---

### 2026-12-14 — D-01: Standalone Offline Android APK via Virtual-HTTPS WebView Shell
- **Decision:** Implement Variant 2 using a lightweight native Android project (`android/`) hosting a configured `android.webkit.WebView` that intercepts `https://moon.local/*` requests from bundled APK `assets/` and declares **zero** `INTERNET` permission in `AndroidManifest.xml`.
- **Why:** All 215 KB of Moon Cover already run 100% client-side. A pure Android SDK shell avoids megabytes of Capacitor/Cordova npm bridge bloat, produces a sub-1 MB APK, runs in a secure origin (so `localStorage` and `<canvas>` work cleanly without `file://` quirks), and proves offline privacy at the OS permission level.
- **Rejected Alternatives:** PWA-only / TWA (Variant 1 & 3 — require domain hosting on first launch); Capacitor wrapper (adds heavy `node_modules` and unused native bridge overhead).

### 2026-12-14 — D-02: Build-Time Asset Sync Instead of Duplicating Web Files
- **Decision:** Keep web assets in repository root and sync the explicit whitelist of web files into `android/app/src/main/assets/www/` via a Gradle `Copy` task (gitignoring the generated `assets/www/` folder).
- **Why:** Prevents drift between browser preview and Android package while keeping `git status --porcelain` clean during Executor passport verification.
- **Rejected Alternatives:** Moving web files permanently inside `android/` (breaks quick desktop browser development); tracking two copies in Git (causes merge/sync bugs).


### 2026-12-15 — D-03: v2.0 Migration to Native Kotlin + Jetpack Compose with Strict APK Diet
- **Decision:** Supersede D-01/D-02 for v2.0 by migrating to a native Android Kotlin + Jetpack Compose application with 4 single-screen tabs (Moon, Calendar, My Moon, Moon World) over a shared Canvas star-sky backdrop with smooth fade/parallax transitions, disk-bound Moon phase scrubbing, Glance homescreen widgets, and R8 release shrinking capped at `<= 8 MB` APK. Archive v1.0 web baseline in a dedicated Git tag/branch and clean `main` to a pure Kotlin project once parity is verified. Keep current working ID (`app.mooncover`) until the final app brand name is chosen.
- **Why:** Approved product scope combines rich astronomy visuals, multiple homescreen widgets, offline alarm notifications, live theme switching (dark / OLED black / red night-vision), encyclopedia, Tarot, journal, and shareable cards. Migrating now (~2.1K LOC) avoids implementing 20+ native-heavy features twice and avoids XML boilerplate across multi-screen state.
- **Rejected Alternatives:** Keeping WebView shell + JS bridges (high friction for widgets, alarms, local storage, share sheets, and custom photo pickers); Classic Android Views/XML (harder theme switching and heavier boilerplate for 4 rich sections + sheets); Flutter/React Native (12–25+ MB runtime overhead).

### 2026-12-15 — D-04: Opt-In Network Policy (Variant B) and Offline-First Guarantee
- **Decision:** Declare `android.permission.INTERNET` strictly for explicit user-triggered / opt-in update checks (Variant B), while keeping 100% of core astronomy, widgets, notifications, encyclopedia, Tarot, and journal strictly offline with zero background network calls when opt-in is off. Defer geomagnetic storm forecasts to the parking lot.
- **Why:** Owner requested keeping an in-app update check behind a dedicated access toggle while clearly communicating that the app always works fully offline. Store/README copy must accurately state "100% offline-capable; internet is used only when you explicitly enable update checks" (never falsely claiming zero internet permission).
- **Rejected Alternatives:** Variant A (zero `INTERNET` permission + browser redirect only — rejected by owner in favor of in-app opt-in update check).


### 2026-12-15 — D-05: Final App Brand "Lunarium / Лунариум" and Clean v2.0 Application ID
- **Decision:** Adopt **Lunarium** (EN) / **Лунариум** (RU) as the official v2.0 application name and switch both Android `namespace` and `applicationId` to `app.lunarium` (Variant 2: clean standalone v2.0 install alongside v1.0 rather than in-place upgrade over `app.mooncover`). Preserve the untouched v1.0 web baseline in Git branch `archive/v1-web`.
- **Why:** Owner selected Lunarium for strong astronomical/planetary identity and chose Variant 2 so v2.0 starts with a clean brand-aligned package ID before acquiring long-term users or Play Store listing (where a subtitle such as "Lunarium: Moon World" can distinguish it if published).
- **Rejected Alternatives:** Keeping `app.mooncover` package ID (Variant 1 — leaves legacy name permanently baked into Play Store ID); postponing rename to K-11 (unnecessary churn once more Kotlin modules exist).

### 2026-12-15 — D-06: Workspace-Scoped Portable Android Toolchain (`.toolchain/`) & Laptop GPU Acceleration
- **Decision:** Install a self-contained user-space Android build toolchain (Temurin OpenJDK 17, Gradle 8.10.2, Android SDK API 35 + Build-Tools 35.0.0, and `GRADLE_USER_HOME` dependency cache) inside gitignored `.toolchain/` at the workspace root (`Variant 1`), invoked via `scripts/gradle_local.sh` (`--offline` after initial cache warmup). Use local 16-core CPU compilation/testing/R8 APK verification as the primary verification loop on every task, and leverage the laptop's `NVIDIA RTX A2000 Laptop GPU (4 GB VRAM)` whenever heavy procedural textures, ephemeris/visibility tables, or image-processing tasks arise.
- **Why:** Local 16-core `--offline` incremental builds finish in seconds inside the standard sandbox without permission prompts or waiting on GitHub Actions queues, while catching real Kotlin/Compose/R8/aapt2 issues immediately before commit.
- **Rejected Alternatives:** Relying solely on GitHub Actions CI for Gradle compilation (slow feedback loop); global `/home/vk` SDK install (`Variant 2` — requires sandbox bypass on every build/test command).

### 2026-12-15 — D-07: Phase 2 Permission Policy for Offline Reminders, Reboot Persistence & Glance
- **Decision:** Declare `POST_NOTIFICATIONS` (requested strictly at runtime on API 33+ when the user enables a lunar reminder toggle) and `RECEIVE_BOOT_COMPLETED` (rescheduling offline `AlarmManager.setAndAllowWhileIdle` lunar alerts and refreshing Glance widgets across reboots/clock changes), alongside Glance/`WorkManager`'s merged non-sensitive system permissions (`WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `FOREGROUND_SERVICE`). Keep location, camera, microphone, contacts, storage, and exact-alarm (`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`) permissions strictly forbidden.
- **Why:** Users can opt into offline lunar phase/eclipse alerts without intrusive startup permission prompts or exact-alarm special access, while `verify_apk.py` keeps enforcing strict least-privilege APK checks.
- **Rejected Alternatives:** Exact alarms (`SCHEDULE_EXACT_ALARM` — unnecessary special permission on API 33+ for ±few-minute lunar reminders); foreground service daemon for timers (wasteful battery drain).
