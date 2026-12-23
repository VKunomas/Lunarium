# Architectural Decisions Log

## TOC
- [2026-12-14 — D-01: Standalone Offline Android APK via Virtual-HTTPS WebView Shell](#2026-12-14--d-01-standalone-offline-android-apk-via-virtual-https-webview-shell)
- [2026-12-14 — D-02: Build-Time Asset Sync Instead of Duplicating Web Files](#2026-12-14--d-02-build-time-asset-sync-instead-of-duplicating-web-files)
- [2026-12-15 — D-03: v2.0 Migration to Native Kotlin + Jetpack Compose with Strict APK Diet](#2026-12-15--d-03-v20-migration-to-native-kotlin--jetpack-compose-with-strict-apk-diet)
- [2026-12-15 — D-04: Opt-In Network Policy (Variant B) and Offline-First Guarantee](#2026-12-15--d-04-opt-in-network-policy-variant-b-and-offline-first-guarantee)
- [2026-12-15 — D-05: Final App Brand "Lunarium / Лунариум" and Clean v2.0 Application ID](#2026-12-15--d-05-final-app-brand-lunarium--лунариум-and-clean-v20-application-id)
- [2026-12-15 — D-06: Workspace-Scoped Portable Android Toolchain (`.toolchain/`) & Laptop GPU Acceleration](#2026-12-15--d-06-workspace-scoped-portable-android-toolchain-toolchain--laptop-gpu-acceleration)
- [2026-12-15 — D-07: Phase 2 Permission Policy for Offline Reminders, Reboot Persistence & Glance](#2026-12-15--d-07-phase-2-permission-policy-for-offline-reminders-reboot-persistence--glance)
- [2026-12-15 — D-08: Direct-Distribution Seamless In-App APK Self-Update (`REQUEST_INSTALL_PACKAGES`)](#2026-12-15--d-08-direct-distribution-seamless-in-app-apk-self-update-request_install_packages)
- [2026-12-15 — D-09: Immersive & Hypnotic Night-Sky Motion Canon](#2026-12-15--d-09-immersive--hypnotic-night-sky-motion-canon)
- [2026-12-17 — D-10: Test-First Side-by-Side APK Policy & Executor-Only Builds](#2026-12-17--d-10-test-first-side-by-side-apk-policy--executor-only-builds)
- [2026-12-23 — D-11: Strict 100% Offline Zero-Network Canon (Supersedes D-04, D-08)](#2026-12-23--d-11-strict-100-offline-zero-network-canon-supersedes-d-04-d-08)
- [2026-12-23 — D-12: 1.1.x Versioning, Two-Layer Product Split, Rolling 2x Tarot Art & Non-Punishing Companion](#2026-12-23--d-12-11x-versioning-two-layer-product-split-rolling-2x-tarot-art--non-punishing-companion)
- [2026-12-23 — D-13: App-Wide Typography, No-Ellipsis & Widget Readability Canon](#2026-12-23--d-13-app-wide-typography-no-ellipsis--widget-readability-canon)
- [2026-12-23 — D-14: In-Window Live-Sky Overlay & Smoked Glass Card Standard](#2026-12-23--d-14-in-window-live-sky-overlay--smoked-glass-card-standard)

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

### 2026-12-15 — D-08: Direct-Distribution Seamless In-App APK Self-Update (`REQUEST_INSTALL_PACKAGES`)
- **Decision:** Declare `android.permission.REQUEST_INSTALL_PACKAGES` and a cache-scoped `androidx.core.content.FileProvider` (`cacheDir/updates/`) so direct-distribution builds can download `Lunarium-v<ver>.apk` over HTTPS-only redirects, verify SHA-256 against `SHA256SUMS.txt`, and hand off directly to the native Android package installer when the user taps `"Обновить до <ver>"` / `"Update to <ver>"`. Allow `REQUEST_INSTALL_PACKAGES` in `scripts/verify_apk.py` for direct-distribution APKs while keeping Google Play builds stripped via a dedicated flavor in K-11.
- **Why:** Redirecting users to a browser on GitHub Releases adds friction on mobile and skips automated checksum verification. In-app download + SHA-256 check + `FileProvider` install handoff provides a seamless, tamper-checked direct-update path while staying strictly opt-in (zero network activity until the user explicitly taps update, per D-04).
- **Rejected Alternatives:** Browser redirect only (`openReleases` — multi-step manual browser download and no SHA-256 check); Play In-App Updates API (unavailable for direct GitHub Releases APKs).

### 2026-12-15 — D-09: Immersive & Hypnotic Night-Sky Motion Canon
- **Decision:** Host secondary inspection experiences (such as Calendar's Moon Window) as serene dimmed full-screen overlays (`AnimatedVisibility` fade/scale with `BackHandler` and scrim dismiss) directly over the active tab with zero auto-dismiss timers, zero forced tab switches, and target-state crossfaded labels decoupled from smooth Moon phase interpolation (`tween(520, FastOutSlowInEasing)`). Pair this with calm dark-glass secondary accents (`CountdownBg`/`CountdownBorder`/`CountdownText`), multi-layer starfield + Milky Way stardust parallax (`StarDustField`), shuffled counter-free fact cards, and `isSystemReducedMotion`-gated animations.
- **Why:** Abruptly hijacking Tab 1 -> Tab 0 and auto-rewinding after 3 seconds flashed intermediate phases/weekdays and disoriented the user, while loud gold/blue secondary pills competed with the Moon focal point. Calm dimmed overlays, deep multi-layer parallax, and unhurried eased motion keep the Moon serene and central while respecting system reduced-motion preferences.
- **Rejected Alternatives:** Cross-tab navigation with auto-rewind (`CalendarMoonPreview` — disorienting tab switch and flashing intermediate text); static un-animated modal swap (loses the hypnotic lunar feel).

### 2026-12-17 — D-10: Test-First Side-by-Side APK Policy & Executor-Only Builds
- **Decision:** Do **not** build release APKs (`Lunarium.apk`) until changes are visually reviewed and approved by the owner in the side-by-side test build (`Lunarium-Test.apk`, «Лунариум Тест»). Delegate all APK builds and heavy verification suites strictly to an `executor` worker rather than running them directly from Architect.
- **Why:** Building both release and test APKs during iteration wastes build time and duplicates work before UI/visual changes are confirmed on-device, while delegating builds to `executor` preserves Architect context and respects the 5-role budget.
- **Rejected Alternatives:** Building both `assembleRelease` and `assembleLocalTest` on every visual iteration (slow double work); running APK builds directly as Architect.

### 2026-12-23 — D-11: Strict 100% Offline Zero-Network Canon (Supersedes D-04, D-08)
- **Decision:** Permanently remove `INTERNET` and `REQUEST_INSTALL_PACKAGES` (completed in `1.0.8`, `7cfdd81`) and enforce zero-network permissions via `scripts/verify_apk.py`. All personalization, semantic analysis, backup/export (Android SAF), and Tarot run strictly on-device. Supersedes `D-04` and `D-08`.
- **Why:** Guarantees verifiable OS-level privacy and aligns the product with its offline sanctuary promise without update-check attack surface or confusing permission disclosures.
- **Rejected Alternatives:** Keeping opt-in `INTERNET` / self-updater from `D-04` and `D-08` (contradicts strict 100% offline trust).

### 2026-12-23 — D-12: 1.1.x Versioning, Two-Layer Product Split, Rolling 2x Tarot Art & Non-Punishing Companion
- **Decision:** Drop premature `2.0` labeling for active releases (`1.0.9 -> 1.1.0 -> 1.1.1 -> 1.1.2 -> 1.2.x`; reserve `2.0` for colossal leaps such as a 78-card deck or opt-in cloud LLM). Keep Layer 1 (personal daily synthesis) separate from Layer 2 (autonomous Tarot Hall). Run `K-10j` `2×` Tarot art as a rolling non-blocking swap (2–3 cards at a time). Adopt a non-punishing 2-axis Companion (`Цветок/Кристалл`) placed left of Planetarium (`K-08a`), and replace blind 20-day calendar decay with fact-based shift detection plus lightweight offline semantic note analysis (`K-10m`). Defer 78 cards and Celtic Cross to `v2.0+`.
- **Why:** Accurate versioning prevents overclaiming; rolling art swaps avoid blocking high-value engineering releases; non-punishing growth and fact-based learning keep the companion calm, honest, and respectful.
- **Rejected Alternatives:** Blocking `1.1.x` releases on all 23 `2×` cards; punishing companion wilting/death; blind 20-day forgetting decay; shipping a 78-card deck inside `1.1.x`.

### 2026-12-23 — D-13: App-Wide Typography, No-Ellipsis & Widget Readability Canon
- **Decision:** Enforce a permanent zero-ellipsis readability canon across **all** app surfaces (Sky, Calendar, Atlas/Moon World, My Moon, Planetarium, Tarot Hall, Companion, Settings, modals/sheets) **and** all Glance home-screen widgets (Today Phase, Week Ahead, Full Moon Countdown) at `360 dp` width with `1.15–1.2×` system `fontScale` in both RU and EN. Mid-word ellipsis clipping (`…`) on titles, tabs, buttons, chips, and widget lines is forbidden; use concise native phrasing, clean 2-line wrap where space permits, and automated length-budget assertions in `RussianCopyLintTest` and widget tests.
- **Why:** Russian labels are routinely 15–30% longer than English equivalents, causing truncated words inside narrow headers, chips, and home-screen widgets when accessibility font scaling is active. Checking only Tarot copy left other screens and Glance widgets exposed.
- **Rejected Alternatives:** Limiting length checks to Tarot headers; relying on `TextOverflow.Ellipsis` on buttons/tabs/widget lines as a fallback; enforcing `fontScale = 1.0` instead of supporting `1.15–1.2×`.

### 2026-12-23 — D-14: In-Window Live-Sky Overlay & Smoked Glass Card Standard
- **Decision:** Adopt the `LunariumSecrets` overlay architecture as the mandatory standard for all full-screen / detail cards opened from tabs: render inside the main Activity window (`LunariumDimmerOverlay` / `LunariumModalCollapseHost`, never a separate Android `Dialog` window that breaks `enableEdgeToEdge` `navigationBarsPadding()`), fade the underlying tab chrome (`TopBar + HorizontalPager + BottomBar`) to `0f` so the real live `StarSkyCanvas` (stars, meteors, comets) shines at `0%` veil behind the header and below the rounded bottom gold edge, and calibrate card body opacity optically by density (airy dark glass ~`55–65%` for light atmospheric cards; deep smoked warm espresso-bronze glass ~`75–80%` on a dark base for reading-heavy warm cards like Tarot Hall and My Moon sheets, avoiding muddy low-alpha light brown). Roll out immediately to Tarot Hall (all 3 entry points) and the 4 primary MyMoon sheets (`PASSPORT`, `COMPATIBILITY`, `JOURNAL`, `LOVED_ONE_FORECAST`), with remaining secondary sheets (e.g. Biorhythm detail) migrated in a follow-up pass.
- **Why:** Separate `Dialog` windows under `targetSdk 35` lose Activity edge-to-edge nav-bar insets, clipping rounded bottom card corners off-screen, while opaque dialog scrims kill live sky meteors/comets and low-alpha light brown turns muddy gray over night blue.
- **Rejected Alternatives:** Keeping separate `Dialog` windows with static fake starfields (kills live comets and still clips on 3-button nav bars); flat 50% light-brown alpha (muddy gray-taupe and reduced text contrast); migrating every minor sub-dialog inside Wave 1 (unnecessary scope bloat before Wave 1 commit).
