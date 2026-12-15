# K-05 — Offline AlarmManager Notification Hub & Variant B Opt-In Update Check

## Live Handoff
- **Status:** `done` (`✓`)
- **Stop Point:** Offline `AlarmManager` notification hub (`Full Moon`, `New Moon`, Meeus Ch. 54 `Lunar Eclipse` detection + K-06 override hook, `0h`/`12h`/`24h` lead offsets, reboot/time rescheduling), scrollable `SettingsDialog`, `D-07` permission policy, and strict Variant B opt-in update check (`auto_check=false` default, zero silent network calls) implemented and verified offline.
- **Findings:** Release R8 APK (`Lunarium.apk`) is `2,043,329` bytes (`1.95 MiB`, well within `8.00 MiB` cap); all 44 `.kt`/`.java` files `<= 275` lines (`verify_k02_static.py` & `verify_apk.py` green). Includes Phase 2 UX polish: zero-jump 1-screen Moon tab with interactive Full Moon showcase dialog, inverted top-Moon/bottom-grid Calendar without "Текущий", live My Moon lunar insights, symmetric 8-tooth settings gear, and horizontal tab swipes.
- **Next Concrete Step:** Phase 2 complete; ready for owner review / `! коммит` or Phase 3 (`K-06`–`K-08`).
- **Files in Flight:** None (ready for commit).

---

## Goal
Build an offline Settings Notification Hub using `AlarmManager` to schedule deterministic Full Moon, New Moon, and Lunar Eclipse reminders without network or exact-alarm special permissions, and tighten the Variant B update checker so zero network requests ever occur unless the user explicitly triggers or enables update checks.

## Scope & Acceptance Criteria

1. **Pure JVM Reminder & Eclipse-Season Schedule Math (`domain/astronomy/LunarReminderMath.kt`)**
   - Zero `android.*` and zero `java.time.*` imports.
   - Compute upcoming reminder candidates for enabled categories (`Full Moon`, `New Moon`, and offline `Lunar Eclipse` syzygy node check / extensible eclipse hook ready for K-06 catalog enrichment) with configurable lead-time offset (`0h` exact peak, `12h` before, `24h` before).
   - Deterministic event key deduplication (`lastFiredEventKey`) so clock changes or reboot reschedules never double-fire an already delivered notification.
   - JUnit 4 tests in `LunarReminderMathTest.kt` verifying lead-time calculation, next-event selection across toggle combinations, deduplication, and lunar eclipse syzygy detection.

2. **Offline `AlarmManager` Scheduler, Receiver & Reboot Persistence (`notifications/`)**
   - `LunarReminderPrefs.kt`: stores toggles (`Full Moon`, `New Moon`, `Lunar Eclipses` — all `false` by default) and lead-time hours (`0`, `12`, `24`) in `"lunarium_prefs"`.
   - `LunarAlarmScheduler.kt`: schedules the next enabled reminder via `AlarmManager.setAndAllowWhileIdle` (`RTC_WAKEUP`, immutable `PendingIntent`, zero `SCHEDULE_EXACT_ALARM` permission required) or cancels alarms when all toggles are off.
   - `LunarAlarmReceiver.kt`: posts localized RU/EN notification in channel `"lunar_events"` (tapping opens `MainActivity`), refreshes Glance widgets via `LunariumWidgetUpdater`, advances schedule to the next lunar event, and handles `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`, and `MY_PACKAGE_REPLACED`.

3. **Settings Notification Hub UI & Variant B True Opt-In (`D-04`)**
   - Extract scrollable `SettingsDialog.kt` (`<= 260` lines) from `LunariumChrome.kt` so all UI files remain comfortably `<= 300` lines.
   - Add **Offline Notifications** section: Full Moon, New Moon, and Lunar Eclipse switches, lead-time chips (`0h` / `−12h` / `−24h`), live next-reminder summary line, and API 33+ `POST_NOTIFICATIONS` runtime permission prompt triggered strictly when enabling a notification toggle.
   - Fix `UpdateChecker.java` & `MainActivity.kt` so `auto_check` defaults to `false` on fresh installs and `checkAsync(false, ...)` performs zero network activity when `auto_check` is off, fulfilling strict Variant B opt-in (`D-04`).

4. **Manifest Policy, Decision Log & Full Verification**
   - Record `D-07` in `_plan/DECISIONS.md` and update `ALLOWED_PERMISSIONS` / `FORBIDDEN_PERMISSIONS` + `--self-test` in `scripts/verify_apk.py` for `POST_NOTIFICATIONS` (opt-in runtime) and `RECEIVE_BOOT_COMPLETED`, keeping location, camera, microphone, contacts, storage, and exact-alarm permissions strictly forbidden.
   - Pass `./scripts/gradle_local.sh --offline testDebugUnitTest assembleRelease`, `scripts/verify_k02_static.py`, and `scripts/verify_apk.py` (`<= 8 MB`).
