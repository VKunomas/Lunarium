# K-10n — Локальный зашифрованный бэкап `.lunarium` и Markdown (`1.1.1`, Волна 3)

## Live Handoff Block
- **Status:** `■` queued (Волна 3 — обязательная страховка данных перед Компаньоном `K-08a`)
- **Stop Point:** Формат `.lunarium`, схема шифрования под `minSdk 24` и SAF-поток утверждены владельцем.
- **Previous Baseline:** `1.1.0` (`K-10l` + `K-10m`).
- **Target Release:** `1.1.1` (`Lunarium-Test.apk` первой по `D-10`).
- **Critical Constraint:** **`minSdk 24`** (`android/app/build.gradle:20`) — **нельзя** использовать `SecretKeyFactory("PBKDF2WithHmacSHA256")` (API 26+, падение на Android 7.0/7.1). Нужен pure-Kotlin `PBKDF2-HMAC-SHA256` на `Mac.getInstance("HmacSHA256")`.
- **Permissions & Deps:** **0** новых разрешений (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT` SAF), **0** внешних библиотек.
- **Next Concrete Step:** Реализовать `Pbkdf2HmacSha256`, `AesGcmBackupCipher`, `LunariumBackupCodec`, `MarkdownJournalExporter` + SAF-секцию в Настройках; прогнать round-trip JVM-тесты, `:app:assembleLocalTest` и `verify_apk.py`.
- **Verification Gate:** JVM round-trip тесты, `:app:testDebugUnitTest`, `verify_k02_static.py`, `:app:assembleLocalTest`, `scripts/verify_apk.py`.

---

## 1. Архитектура

### 1.1 Единый файл `.lunarium` и атомарное восстановление
- Версионированный JSON-манифест: `format = "lunarium-backup"`, `schemaVersion = 1`, `createdEpochMillis`, `appVersionName`, `encrypted`.
- Охваченные хранилища:
  - `lunar_journal.json` (`LunarJournalStore`)
  - `lunar_tarot_mirror.json` (`LunarTarotMirrorStore`, с полями `K-10l`)
  - `lunar_calibrations.json` (`LunarCalibrationStore`)
  - `lunarium_prefs` (`UserProfilePrefs`, типизированные пары)
  - `lunarium_copy_core_v1` (`CopyCoreStore` + `CopyInstallSalt`)
  - `secrets_and_rewards` (освоенные секреты + опциональный слот `companion` для `K-08a`)
- **Атомарность:** ограничение размера чтения -> проверка `format` / `schemaVersion` / SHA-256 или GCM-тега -> расшифровка и полный парсинг **до** записи на диск -> запись во временные файлы и атомарная замена с откатом при сбое.
- **UI в Настройках:** «Сохранить `.lunarium`» (опц. пароль), «Восстановить из `.lunarium`» (показ даты/версии, подтверждение замены), «Экспорт в Markdown (`.md`)». Пароли/ключи не логируются, буферы зануляются.

### 1.2 Шифрование (`minSdk 24`-safe)
- `AES/GCM/NoPadding` (`256`-бит ключ, `12`-Б IV `SecureRandom`, `128`-бит тег, AAD = заголовок).
- Pure-Kotlin `PBKDF2-HMAC-SHA256` (RFC 2898) поверх `javax.crypto.Mac.getInstance("HmacSHA256")`: случайная `16`-Б соль, число итераций в заголовке (`~100_000`).
- Различать неверный пароль (`AEADBadTagException`) и повреждённый/несовместимый файл (RU/EN).

### 1.3 Экспорт в Markdown (`.md`)
- Читаемый экспорт `LunarJournalStore` и `LunarTarotMirrorStore` через `ACTION_CREATE_DOCUMENT`: дата, лунный день/фаза, «Вечернее эхо», заметки, расклады Таро (отметка физической колоды, ориентация карт, вопрос, `outcomeNote`). RU/EN по языку приложения.

## 2. Треки (`workspace: "share"`)
- **A (Pure Kotlin):** `Pbkdf2HmacSha256.kt`, `AesGcmBackupCipher.kt`, `LunariumBackupCodec.kt`, `MarkdownJournalExporter.kt` + JVM-тесты.
- **B (Android SAF & UI):** `LunariumBackupRepository.kt`, `SettingsBackupSection.kt` (подключение в `SettingsDialog.kt`), RU/EN строки.

## 3. Критерии приёмки
- [ ] JVM round-trip: открытый бэкап, зашифрованный бэкап (+ вектор RFC 6070 для `PBKDF2-HMAC-SHA256`), отказ на неверном пароле, отказ на битом файле/чужой `schemaVersion` без перезаписи, совместимость без секции `companion`, корректный Markdown.
- [ ] `0` новых разрешений; нет вызовов `PBKDF2WithHmacSHA256`; `verify_apk.py` и `verify_k02_static.py` зелёные.
- [ ] `:app:testDebugUnitTest` и `:app:assembleLocalTest` (`Lunarium-Test.apk`) зелёные; живой цикл save->wipe->restore проверен (`D-10`).
