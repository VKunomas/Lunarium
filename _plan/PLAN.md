<!-- ideas-index: K-10i:1, K-10j:3, K-10n:1, K-08a:8, K-08b:4, K-08c:1, K-09:3, K-11:1, v2.0+:2 -->
# План реализации — Lunarium Native Kotlin (`1.1.x`)

**Архитектор:** `gemini-4-neon-high` · **Исполнители:** `gemini-helium-high` (`_agents/profile.json`)
**Статусы:** `✓` готово · `▷` в работе · `■` очередь · `‖` пауза · `✕` снято

## Правила
1. Разведка — `scout`, правки и проверки — `executor` по паспорту (`_plan/runs/<conv_id>/`). `inherit`/`self` запрещён.
2. Новые `.kt`: `<=300` зелёная / `301–400` жёлтая / `>400` красная. `domain/astronomy` — без Android, с JVM-тестами.
3. **100% офлайн (`D-11`):** 0 `INTERNET`/`REQUEST_INSTALL_PACKAGES` (`verify_apk.py`). Защитный предел APK: `<=16 MiB` (порог `8 MiB` снят под крупные карты Таро, ориентир `10–12+ MiB`).
4. **Бренд/версии (`D-05`, `D-12`):** `app.lunarium`, `archive/v1-web`, цикл `1.0.9 -> 1.1.x -> 1.2.x`.
5. **Toolchain (`D-06`):** `scripts/gradle_local.sh` (`.toolchain/`, `--offline`, 16 ядер + RTX A2000).
6. **Ритм (Вариант 1):** `1.0.1`–`1.0.8` (`vc 9`) выпущены; `1.0.9` (`K-10j` 1–2.7, `K-10k` `6f7968b`, `491/491`). `K-10j` 3–4 — rolling non-blocking. Очередь: `1.1.0` (`K-10l`->`K-10m`) -> `1.1.1` (`K-10n`) -> `1.1.2` (`K-08a`) -> `1.1.3+ / 1.2.x`.
7. **Параллель:** `2–3` независимых трека — в `workspace: "share"` с раздельными паспортами.
8. **Test-first (`D-10`):** до одобрения — только `assembleLocalTest -PtestBuildLetter=<next>` (`Lunarium-Test.apk`, `app.lunarium.test`).
9. **Читаемость и ноль обрезки слов (везде, включая виджеты, `D-13`):** на всех экранах, вкладках, шторках, карточках и виджетах рабочего стола (`360 dp`, системный шрифт `1.15–1.2×`, RU и EN) запрещены обрезанные на середине слова заголовки, кнопки, чипы и подписи (`…`); использовать лаконичные нативные формулировки, опрятный перенос до 2 строк и жёсткие бюджеты длины строк для виджетов, проверяемые в автотестах.
10. **Карточки поверх живого неба (`D-14`):** все полноэкранные карточки со вкладок рендерятся внутри основного окна (`LunariumDimmerOverlay`, без отдельного системного `Dialog`), гасят интерфейс вкладки (`chromeAlpha -> 0f`), оставляют чистое живое небо с кометами в шапке и снизу под закруглённым краем, а для плотного текста используют глубокое дымчатое стекло (`~75–80%`).

## Архив — v1.0 WebView (`✓`)
- `✓` **T-01** — [База Git и toolchain](tasks/T-01-repo-and-toolchain-baseline.md)
- `✓` **T-02** — [Адаптивная вёрстка и safe-area](tasks/T-02-phone-screen-layout-and-touch-ux.md)
- `✓` **T-03** — [Эргономика тапов календаря](tasks/T-03-mobile-calendar-tap-and-app-ergonomics.md)
- `✓` **T-04** — [WebView-оболочка и иконка](tasks/T-04-android-offline-webview-shell.md)
- `✓` **T-05** — [Ассеты, подпись и проверка APK](tasks/T-05-apk-build-signing-and-verification.md)

## Фаза 1 — Фундамент Kotlin + Compose
- `✓` **K-01** — [Каркас Compose + R8 и астрономия](tasks/K-01-kotlin-compose-scaffold-and-astronomy-port.md)
- `✓` **K-02** — [Canvas неба, Луна и 4 вкладки](tasks/K-02-sky-moon-canvas-and-four-tab-shell.md)
- `✓` **K-03** — [Календарь, Луна рождения и CI](tasks/K-03-calendar-birthday-parity-and-ci-check.md)

## Фаза 2 — Виджеты и уведомления
- `✓` **K-04** — [Виджеты Glance](tasks/K-04-glance-homescreen-widgets.md)
- `✓` **K-05** — [Офлайн `AlarmManager` (апдейтер удалён)](tasks/K-05-offline-notifications-and-optin-updates.md)
- `✓` **K-05b** — [Self-update APK (удалён по `D-11`)](tasks/K-05b-in-app-seamless-update.md)

## Фаза 3 — «Моя Луна», Таро и цикл `1.0.9`–`1.1.2`
- `✓` **K-06** — [Суперлуния, затмения, города](tasks/K-06-extended-astronomy-and-offline-cities.md)
- `✓` **K-07** — [Кратеры, «Бинокль», «Танец Луны»](tasks/K-07-craters-binoculars-and-moon-dance.md)
- `✓` **K-07b** — [Полировка, 3D-Лунариум, кометы](tasks/K-07b-design-polish-and-sky-pass.md)
- `✓` **K-10** — [«Моя Луна»: паспорт, дневник, биоритмы](tasks/K-10-my-moon-passport-compatibility-journal.md)
- `✓` **K-10c** — [4 линзы, Таро, дыхание, эхо](tasks/K-10c-my-moon-magic-and-polish.md)
- `✓` **K-10e** — [Живой тест `1.0.6-test.a`, VP8L](tasks/K-10c-my-moon-magic-and-polish.md)
- `✓` **K-10f** — [Визуал, волна 1 (`1.0.6-test.b`)](tasks/K-10f-mymoon-calm-redesign-sky-orrery.md)
- `✓` **K-10g** — [Святилище Таро, Атлас (`1.0.6-test.e`)](tasks/K-10g-lunar-compass-calibration-and-tarot-sanctuary.md)
- `✓` **K-10h** — [Млечный Путь, Планетарий (`1.0.7`)](tasks/K-10h-immersion-my-moon-hook-and-milky-way.md)
- `✓` **K-10h.1** — [100% офлайн, 3D-компас, модалки (`1.0.8`)](tasks/K-10h1-tab-harmony-unified-modals-and-welcome.md)
- `✓` **K-10i** — [Релиз `1.0.8` (`vc 9`, `315/315`, `7.57 MiB`): сиинг, хром Спутника-1](tasks/K-10i-compass-sputnik-widget-glass-telescope.md) `[ideas: 1]`
- `▷` **K-10j** — [Таро `2×`, лупа: 1–2.7 `✓` (`1cd8d41`); Э3 эталон `v39b` (храмовый порог + единый свод красок: Жрица + Башня) на приёмке](tasks/K-10j-tarot-2x-mechanics-copy-and-loupe.md) `[ideas: 3]`
- `▷` **K-10k** — [Вариативность текстов/открытия: В1–4 `✓` (`6f7968b`, `1.0.9-test.k`, `491/491`), тест на телефоне](tasks/K-10k-widget-and-tips-copy-variability-audit.md)
- `✓` **K-10l** — [(`1.1.0` В1) Таро практиков: физ. колода, 180°, 14-дн. ретроспектива, `D-14` (`1.0.9-test.y`, `519/519`, `7.92 MiB`, `APK_OK`)](tasks/K-10l-tarot-practitioner-tools.md)
- `✓` **K-10m** — [(`1.1.0` В2) Смысловое ядро + QA RU: сдвиг, заметки, `LensManifest`, `CopyVoicePolicy`, `RussianCopyLintTest`, `D-13` (`4ca6967`, `1.0.9-test.aa`, `536/536`, `7.95 MiB`, `APK_OK`)](tasks/archive/K-10m-semantic-copy-core-and-russian-qa.md)
- `■` **K-10n** — [(`1.1.1`) Бэкап `.lunarium` SAF (`minSdk 24`, 0 разр.) + `.md`](tasks/K-10n-local-encrypted-backup.md) `[ideas: 1]`
- `■` **K-08a** — [(`1.1.2`) Спутник «Цветок / Кристалл» (ненаказывающий, слева от Планетария, поверх `K-10m`)](tasks/K-08a-living-rewards-and-moon-flower.md) `[ideas: 8]`

## Фаза 4 — Окружение, темы, «Мир Луны» и полировка (`1.1.3+ / 1.2.x`)
- `■` **K-08b** — Темы, фото Луны, Южн. полушарие, космос, переходы, 4-й виджет `[ideas: 4]`
- `■` **K-08c** — Планетарий: «Актуальное небо» `[ideas: 1]`
- `■` **K-09** — Культурные календари, «Факт / миф дня» (300+), гравюра мифов `[ideas: 3]`
- `■` **K-11** — Бренд, микро-звук (ВЫКЛ), PIN/биометрия `[ideas: 1]`

## Далёкий бэклог (`v2.0+`)
- `‖` **78 карт Таро + Кельтский крест, геомагнитные бури / opt-in cloud LLM** — [`IDEAS.md`](IDEAS.md) (`D-11`, `D-12`). `[ideas: 2]`
