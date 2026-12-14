# T-04 — Zero-Permission Android WebView Shell, Dark Theme & Adaptive Icon

## Live Handoff
- **Status:** `✓` done
- **Assigned Architect:** `gemini-4-neon-high` (`executor`: `gemini-4-hydrogen-high`)
- **Stop Point:** Completed and verified (`Passport-ID: T-04-android-shell`).
- **Findings:** Created 16 pure-SDK files under `android/` (337 lines total; `MainActivity.java` 185L). Zero permissions in `AndroidManifest.xml`, all 11 XML resources parsed cleanly, dark `#070a14` theme + API 24-35 system-bar insets + `https://moon.local/*` offline loader + RU/EN app labels + adaptive/legacy vector Moon icons.
- **Next Concrete Step:** Proceed to `T-05` (`syncWebAssets` Gradle task, signing config, `scripts/verify_apk.py`, and `.github/workflows/build-apk.yml`).
- **Files in Flight:** none (closed)

---

## Native Shell Architecture (`android/`)
1. **Zero-Permission Manifest (`AndroidManifest.xml`):**
   - Package ID: `app.mooncover` (label RU: `Лунный календарь`, default/EN: `Moon Calendar` via `res/values/strings.xml` and `res/values-ru/strings.xml`).
   - **Omit** `android.permission.INTERNET` and all other dangerous/network permissions so Android OS marks the app as 100% offline.
   - Support portrait & landscape orientations seamlessly (`configChanges="orientation|screenSize|keyboardHidden|uiMode"` so rotating the phone never reloads the WebView or resets the user's selected birthday/month!).
2. **Virtual-HTTPS Offline Asset Loader (`MainActivity`):**
   - Configure `WebView` (`domStorageEnabled = true`, `javaScriptEnabled = true`, `allowFileAccess = false`, `allowContentAccess = false`, background color `#070a14` to eliminate any white flash on cold start, `overScrollMode = OVER_SCROLL_NEVER`).
   - Intercept `https://moon.local/*` in `shouldInterceptRequest`, resolve path strictly inside `assets/www/` (normalizing `/` -> `index.html` and rejecting any `..` traversal), serve exact MIME types (`text/html`, `text/css`, `application/javascript`, `image/webp`, `image/jpeg`, `image/svg+xml`) with UTF-8 encoding, and return `404` / empty response for any external host.
   - Forward `Activity.onPause()` -> `webView.onPause()` / `pauseTimers()` and `Activity.onResume()` -> `webView.onResume()` / `resumeTimers()` so background battery usage is zero.
   - Handle system Back gesture/button cleanly (navigate back if history exists, otherwise finish activity).
3. **Edge-to-Edge Dark Bars & Adaptive Icon:**
   - Dark theme (`#070a14`) for `statusBarColor`, `navigationBarColor`, and `windowBackground`, with light status/nav icons disabled (i.e. white/light system icons on dark `#070a14` background) and proper window insets forwarding to WebView.
   - Vector adaptive launcher icon (`mipmap-anydpi-v26` + legacy fallback drawable): deep night sky `#070a14` background + warm lunar crescent/globe `#e9e3cf` foreground within the Android 66dp safe zone.

## Executor Passport Blueprint
- **Passport-ID:** `T-04-android-shell`
- **Metric:** `no Android project -> complete zero-permission Android WebView shell under android/ with RU/EN app label, dark #070a14 theme, orientation state retention, and adaptive vector Moon icon`
- **File Whitelist:** explicit list of created files under `android/` (zero wildcards in actual passport!).

### Acceptance Criteria
1. Every file under `android/` is `<= 220` lines (green band).
2. `AndroidManifest.xml` contains zero `uses-permission` entries (specifically no `INTERNET`).
3. `MainActivity` sets `WebView` background `#070a14`, blocks path traversal and non-`moon.local` origins, retains state across screen rotation, and pauses timers/WebView when backgrounded.

### Verification Commands
- `! grep -rn "android.permission.INTERNET" android/`
- `find android -type f -exec wc -l {} +`
