# Lunarium / Лунариум

**100% Offline · Native Kotlin + Jetpack Compose · `<= 8 MB` APK · Bilingual (RU / EN)**

**Lunarium** (`app.lunarium`) is a native, 100% offline Android lunar calendar and Moon companion built with Kotlin, Jetpack Compose, and custom Canvas rendering. All astronomy calculations, widgets, and lunar notifications run **100% offline** on your device using Jean Meeus algorithms, with **zero internet/network (`INTERNET`) or package-install (`REQUEST_INSTALL_PACKAGES`) permissions**, zero analytics, and zero ads. See [PRIVACY.md](PRIVACY.md) for details.

> **По-русски:** **Лунариум** — полностью автономное нативное Android-приложение (Kotlin + Jetpack Compose) о Луне и её фазах. Все астрономические расчёты, виджеты и лунные уведомления работают **на 100% офлайн** на вашем устройстве — без разрешений на доступ в интернет и установку пакетов, без аналитики и рекламы. Подробнее — в [PRIVACY.md](PRIVACY.md).

---

## Features

- **Deep Star Sky (`StarSkyCanvas`, `StarDustField`):** Multi-layer deep starfield and Milky Way stardust parallax across tabs, nebula wisps, staggered twinkling stars, periodic meteor bursts, and an orbiting Sputnik-1 pass (respecting system reduced-motion settings).
- **Spherical Moon Disk & Scrubbing (`MoonDiskCanvas`, `MoonLighting`):** Photo-backed Moon texture with spherical Lambertian terminator lighting, earthshine, pulsing halo, and smooth horizontal drag scrubbing (`‹` / `›` date stepping + Today reset).
- **Monthly Lunar Calendar (`CalendarScreen`, `CalendarMoonOverlay`):** Monday-first monthly lunar grid evaluated at local noon with stylized mini-Moons, quarter markers, and a dimmed full-screen Moon overlay with smooth day-to-day phase transitions.
- **My Moon / Birthday Moon (`MyMoonScreen`, `MyMoonInsightsCard`):** Birth-date entry + native date picker (`1900–2100`), lunar phase and illumination, match with today's Moon, and a daily lunar whisper.
- **Moon World (`MoonWorldPlaceholderTab`):** Shuffled offline Moon facts with smooth crossfade transitions.
- **Homescreen Widgets & Offline Alerts:** Glance widgets (**Today's Phase**, **Week Ahead**, **Full Moon Countdown**) and offline Full Moon, New Moon, and lunar eclipse notifications.
- **100% Offline & Private:** Requests zero internet (`INTERNET`) or package-install (`REQUEST_INSTALL_PACKAGES`) permissions, runs with zero telemetry, ads, or third-party SDKs, and stores all settings, birth date, journal, and calibration strictly on your device ([Privacy Policy](PRIVACY.md)).
- **Bilingual UI (`LunariumApp`):** Smooth 4-tab pager across **Луна / Moon**, **Календарь / Calendar**, **Моя Луна / My Moon**, and **Мир Луны / Moon World**, with instant RU / EN switching.

---

## Download & Install on Android

1. **From GitHub Releases (recommended):**
   - Open the repository's **Releases** page (`https://github.com/VKunomas/Lunarium/releases/latest`) and download `Lunarium-v*.apk` (and optionally `SHA256SUMS.txt`).
2. **From GitHub Actions (latest `main` build):**
   - Open **Actions -> Build Android APK**, select the latest green run, and download the `lunarium-apk` artifact containing `Lunarium.apk` and `SHA256SUMS.txt`.
3. **Optional checksum verification:**
   ```bash
   sha256sum -c SHA256SUMS.txt
   ```
4. **Install on your phone:**
   - Tap the `.apk` file on your Android device (Android 7.0 / API 24 or newer). If prompted, allow **Install unknown apps** for your browser or file manager. Lunarium itself requests neither internet nor package-install permissions.

---

## Local Build & Verification

Requires **JDK 17**, **Android SDK (API 35)**, **Gradle 8.10.2**, and **Python 3**.

```bash
# Run JVM unit tests and build R8-shrunk release APK
./scripts/gradle_local.sh --offline testDebugUnitTest assembleRelease

# Run static checks and APK verification
python3 -B scripts/verify_k02_static.py
python3 -B scripts/verify_apk.py --self-test
python3 -B scripts/verify_apk.py android/app/build/outputs/apk/release/Lunarium.apk
```

When `MOON_KEYSTORE_PATH`, `MOON_KEYSTORE_PASSWORD`, `MOON_KEY_ALIAS`, and `MOON_KEY_PASSWORD` are set, Gradle signs with your release keystore; otherwise it falls back to debug signing for local testing.

---

## Credits & License

- **Moon Photo:** NASA/JPL/USGS (Galileo, 1992)
- **Privacy Policy:** [PRIVACY.md](PRIVACY.md)
- **License:** [MIT License](LICENSE)
