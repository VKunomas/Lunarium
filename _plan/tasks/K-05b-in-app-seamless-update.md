# K-05b — Seamless In-App APK Self-Update (Direct Download, SHA-256 Check & Native Installer)

## Live Handoff
- **Status:** `done` (`✓`) — ready for `! коммит` & `! пуш` + tag `v1.0.2`
- **Stop Point:** Full in-app APK self-update + immersive night-sky polish (`D-09`) + My Moon date cursor fix implemented and locally verified for `1.0.2` (`versionCode 3`): HTTPS-only download with progress bar, SHA-256 verification against `SHA256SUMS.txt` with delete-on-mismatch, stale cache cleanup, `FileProvider` + `REQUEST_INSTALL_PACKAGES` (`D-08`) native installer handoff; calm Full Moon countdown pill; dimmed full-screen Calendar Moon Window overlay (stays on Calendar, smooth phase glide, zero auto-rewind); daily lunar whisper in My Moon; larger counter-free shuffled facts in Moon World; 4-layer deep starfield + Milky Way stardust; and `TextFieldValue` cursor-preserving birth-date input.
- **Findings:** Local offline build & all JVM unit tests (`testDebugUnitTest assembleRelease`) pass; static check green (`55` files, max `275` lines, `LunariumApp.kt` `158/240`, `StarSkyCanvas.kt` `269/280`, `MoonTodayScreen.kt` `274/280`, `MyMoonScreen.kt` `247/285`); release APK `2,092,909` bytes (`2.00 MiB <= 8 MiB`) passes `verify_apk.py` & `--self-test`.
- **Next Concrete Step:** Commit owned files (`! коммит`), push `main` and tag `v1.0.2` (`! пуш`), then test live OTA update from `v1.0.1` to `v1.0.2` plus all new UI/animation improvements on phone.
- **Files in Flight:** Owned K-05b + immersive polish + cursor-fix changes uncommitted in working tree (see `_plan/runs/374a28f9-b415-4f5a-85aa-da5f35e1ad04/receipt.md`).

---

## Goal
Eliminate browser/GitHub redirects during app updates by embedding the entire update flow inside Lunarium: direct APK download with live progress in Settings, cryptographic SHA-256 verification against `SHA256SUMS.txt`, automatic cache cleanup, and direct launch of Android's native system "Update Lunarium?" installer sheet.

## Scope & Acceptance Criteria

1. **In-App APK Downloader & SHA-256 Verification (`UpdateDownloader.kt` / `UpdateChecker.java`)**
   - Strictly opt-in (D-04): zero network activity until the user explicitly taps the Update button (`"Обновить до <ver>"` / `"Update to <ver>"`).
   - Resolve direct asset URLs from GitHub tag `v<latestVersion>`:
     - APK: `https://github.com/VKunomas/Lunarium/releases/download/v<ver>/Lunarium-v<ver>.apk` (following HTTPS redirects cleanly, HTTPS-only, timeouts configured).
     - Checksum: `https://github.com/VKunomas/Lunarium/releases/download/v<ver>/SHA256SUMS.txt`.
   - Stream APK into `context.cacheDir/updates/Lunarium-v<ver>.apk` while emitting progress (`downloadedBytes`, `totalBytes`, `fraction`) and supporting clean cancellation/retry on network interruption.
   - Compute SHA-256 of the downloaded file and verify exact match against `SHA256SUMS.txt` (delete corrupt/mismatched file and show calm localized error if verification fails; never launch installer on mismatch).
   - Pure JVM unit tests for `SHA256SUMS.txt` parsing & checksum matching helper.
   - Clean stale cached APKs in `cacheDir/updates/` on app launch once `installedVersion >= cachedVersion`.

2. **Native Android Installer Handoff (`FileProvider` + `REQUEST_INSTALL_PACKAGES`)**
   - Register `androidx.core.content.FileProvider` (`authorities="${applicationId}.fileprovider"`, `exported="false"`, `grantUriPermissions="true"`) with `res/xml/file_paths.xml` exposing ONLY `<cache-path name="updates" path="updates/" />`.
   - Declare `<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />` in `AndroidManifest.xml` (document in `_plan/DECISIONS.md` as `D-08` — direct-distribution APK self-update; note that any future Google Play flavor in K-11 strips this permission).
   - Before firing `Intent(Intent.ACTION_VIEW)` (`application/vnd.android.package-archive`, `FLAG_GRANT_READ_URI_PERMISSION | FLAG_ACTIVITY_NEW_TASK`):
     - On Android 8+ (`API 26+`), check `packageManager.canRequestPackageInstalls()`. If `false`, show a calm inline explanation and open `Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES` (`package:app.lunarium`); automatically resume launching the installer when returning to `MainActivity` once permission is granted!

3. **Settings UI Polish (`SettingsDialog.kt`, `LunariumApp.kt`, `MainActivity.kt`)**
   - Replace `"Скачать обновление"` (which opened GitHub in browser) with `"Обновить до <ver>"` / `"Update to <ver>"`.
   - Show smooth inline progress bar + downloaded MB / percentage (`Скачивание… 1,4 / 2,0 МБ`), verifying state (`Проверка файла…`), and ready-to-install state (`Установить`) right inside `SettingsDialog`.
   - Remove unused browser redirect for updates (keep repo link only if needed for NASA/project attribution, never for the update button).

4. **Verification, Policy & Release `1.0.2`**
   - Update `scripts/verify_apk.py` (`ALLOWED_PERMISSIONS` + `--self-test` for `REQUEST_INSTALL_PACKAGES` with explicit D-08 comment, keeping location/camera/audio/contacts/storage/exact-alarm strictly forbidden).
   - Keep every `.kt`/`.java` file `<= 300` lines (`verify_k02_static.py` green), release APK `<= 8 MB`.
   - Bump `versionCode 3` and `versionName "1.0.2"` in `android/app/build.gradle` when ready to publish `v1.0.2` (and verify local offline `./scripts/gradle_local.sh --offline testDebugUnitTest assembleRelease`, `verify_k02_static.py`, `verify_apk.py --self-test`, `verify_apk.py Lunarium.apk`).
