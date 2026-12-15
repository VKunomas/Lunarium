# Lunarium / Лунариум

**Offline-First · Native Kotlin + Jetpack Compose · `<= 8 MB` APK · Bilingual (RU / EN)**

**Lunarium** (v2.0, `app.lunarium`) is a native Android lunar calendar and Moon companion built with Kotlin, Jetpack Compose, and custom Canvas rendering. Every astronomy calculation, phase visualizer, and calendar feature runs **100% offline** on your device using Jean Meeus algorithms (`domain/astronomy`). Network access (`INTERNET`) is used solely for optional, user-controlled update checks (Variant B).

> **По-русски:** **Лунариум** — автономное нативное Android-приложение (Kotlin + Jetpack Compose) о Луне и её фазах. Все астрономические расчёты и визуализация работают локально без интернета; сеть используется только для необязательной проверки обновлений в настройках.

---

## v2.0 Architecture & Features (K-03)

- **Shared Canvas Star Sky (`StarSkyCanvas`):** Continuous animated deep-night sky with nebula glows, two parallax star layers across tabs, staggered twinkling, periodic diagonal meteor bursts, and an orbiting Sputnik-1 pass (respecting system reduced-motion settings).
- **Spherical Moon Disk & Scrubbing (`MoonDiskCanvas`, `MoonLighting`):** Photo-backed Moon texture with spherical Lambertian terminator lighting, earthshine, pulsing halo, and disk-bound horizontal drag scrubbing (`‹` / `›` date stepping + Today reset).
- **Native Monthly Phase Calendar (`CalendarScreen`, `MiniMoonCanvas`):** Monday-first monthly lunar grid evaluated at local noon with stylized mini-Moons, quarter markers, selected-day detail banner, and one-tap Moon preview jump.
- **Birthday Moon (`MyMoonScreen`, `LunarCalendarMath`):** Auto-formatted date entry + native date picker (`1900–2100`), exact lunar phase, illumination, Moon age, and personal reflections.
- **4-Tab Fade/Parallax Shell (`LunariumApp`):** Smooth crossfade + subtle horizontal parallax transitions across **Луна / Moon**, **Календарь / Calendar**, **Моя Луна / My Moon**, and **Мир Луны / Moon World**, with RU/EN language settings.
- **Pure Kotlin `main` + v1.0 Web Archive:** `main` is now 100% native Kotlin + Jetpack Compose (`archive/v1-web` and tag `v1.0.0` preserve the untouched v1.0 web prototype).

---

## Download & Install on Android

1. **From GitHub Releases (recommended):**
   - Open the repository's **Releases** page (`https://github.com/VKunomas/Lunarium/releases/latest`) and download `lunarium-v*.apk` (and optionally `SHA256SUMS.txt`).
2. **From GitHub Actions (latest `main` build):**
   - Open **Actions -> Build Android APK**, select the latest green run, and download the `lunarium-apk` artifact containing `lunarium.apk` and `SHA256SUMS.txt`.
3. **Optional checksum verification:**
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
4. **Install on your phone:**
   - Tap the `.apk` file on your Android device (Android 7.0 / API 24 or newer). If prompted, allow **Install unknown apps** for your browser or file manager.

---

## Local Build & Verification

Requires **JDK 17**, **Android SDK (API 35)**, **Gradle 8.10.2**, and **Python 3**.

```bash
# Run JVM astronomy & lighting unit tests
cd android
gradle testDebugUnitTest --no-daemon

# Build R8-shrunk release APK
gradle assembleRelease --no-daemon
cd ..

# Run static parity checks and APK verification
python3 -B scripts/verify_k02_static.py
python3 -B scripts/verify_apk.py --self-test
python3 -B scripts/verify_apk.py android/app/build/outputs/apk/release/app-release.apk
```

When `MOON_KEYSTORE_PATH`, `MOON_KEYSTORE_PASSWORD`, `MOON_KEY_ALIAS`, and `MOON_KEY_PASSWORD` are set, Gradle signs with your release keystore; otherwise it falls back to debug signing for local testing.

---

## Credits & License

- **Moon Photo:** NASA/JPL/USGS (Galileo, 1992)
- **License:** [MIT License](LICENSE)
