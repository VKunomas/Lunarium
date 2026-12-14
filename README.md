# Moon Calendar / Лунный календарь

**100% Offline · Zero Android Permissions · `< 1 MB` APK · Bilingual (RU / EN)**

An astronomy-powered lunar calendar web app and zero-permission Android WebView APK. Calculates real-time lunar phases, illumination, Moon age, and upcoming New/Full Moons directly on your device with no network access.

> **По-русски:** Полностью офлайн-приложение для Android и браузера без единого разрешения (без доступа к интернету и трекинга). Интерактивный глобус Луны, календарь фаз на месяц с предпросмотром любого дня на большой Луне (пауза 3 с и плавный возврат), Луна в день рождения и факты о Луне.

---

## Features

- **Interactive Moon Globe:** Drag or swipe the Moon horizontally to scrub forward or backward through time (keyboard arrows supported), then watch it smoothly ease back to today.
- **Monthly Phase Calendar:** Full month grid with quarter markers (New Moon, First Quarter, Full Moon, Last Quarter). Tap any date to inspect its details and preview that day's phase on the big Moon for **3 seconds** before it glides back to today.
- **Birthday Moon Calculator:** Enter any date from `1900-01-01` to `2100-12-31` to see the exact lunar phase, illumination, Moon age, and a short reflection.
- **Moon Facts & Night Sky:** Rotating curated lunar facts alongside twinkling stars, shooting meteors, and an orbiting satellite (automatically paused when backgrounded or when `prefers-reduced-motion` is enabled).
- **Mobile-First Android Shell:** Safe-area inset support for punch-hole cameras and gesture bars, `>= 44px` touch targets, and balanced portrait/landscape layouts down to `320px`.

## Download & Install on Android

1. **From GitHub Releases (recommended):**
   - Open the repository's **Releases** page and download `moon-calendar-v*.apk` (and optionally `SHA256SUMS.txt`).
2. **From GitHub Actions (latest `main` build):**
   - Open **Actions -> Build Android APK**, select the latest green run, and download the `moon-calendar-apk` artifact containing `moon-calendar.apk` and `SHA256SUMS.txt`.
3. **Optional checksum verification:**
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
4. **Install on your phone:**
   - Tap the `.apk` file on your Android device (Android 7.0 / API 24 or newer). If prompted, allow **Install unknown apps** for your browser or file manager.

## Privacy & Offline Design

- **Zero Permissions:** `AndroidManifest.xml` declares **zero** `<uses-permission>` entries — not even `android.permission.INTERNET`.
- **Self-Contained Local Serving:** `MainActivity` intercepts `https://moon.local/*` inside Android's `WebView`, serves only the bundled files under `assets/www/`, rejects path traversal, and blocks any external URL with HTTP `403`.
- **Pure Local Math:** All lunar calculations run locally in `mooncalc.js`; only your chosen `RU`/`EN` language preference is stored locally in `localStorage`.

## Local Build & Verification

Requires **JDK 17**, **Android SDK (API 35)**, **Gradle 8.10.2**, and **Python 3**.

```bash
# Sync web assets and build the Android APK
cd android
gradle assembleRelease --no-daemon
cd ..

# Self-test the verifier and validate the built APK
python3 scripts/verify_apk.py --self-test
python3 scripts/verify_apk.py android/app/build/outputs/apk/release/app-release.apk
```

When `MOON_KEYSTORE_PATH`, `MOON_KEYSTORE_PASSWORD`, `MOON_KEY_ALIAS`, and `MOON_KEY_PASSWORD` are set, Gradle signs with your release keystore; otherwise it falls back to debug signing for local testing.

## Credits & License

- **Moon Photo:** NASA/JPL/USGS (Galileo, 1992)
- **License:** [MIT License](LICENSE)
