# K-10l — Инструменты практика Таро и фикс шкалы чипов (`1.1.0`, Волна 1)

## Live Handoff Block
- **Status:** `✓` Волна 1 (`K-10l` + `D-14`) завершена и зафиксирована коммитом (`1.0.9-test.y`, `519/519` тестов, `84` suites, `K03_STATIC_OK`, `APK_OK`, `7.92 MiB` / `8,302,282` B); готова чистая база для старта `K-10m` (Волна 2) в свежем чате.
- **Stop Point:** P0 Pre-Expert Polish + `D-14` (все карточки «Моей Луны» + Зал Таро поверх живого неба) + `1.0.9-test.x` + `1.0.9-test.y` выполнены в `/home/vk/Lunarium` (uncommitted):
  1. **Единый размер карт (`192.dp` × `288.dp`, скругление `16.dp`) и чистый верх раскладов (`1.0.9-test.y`):** `LunarTarotArcanaDetailSheet.kt` (`186`), `LunarTarotSpreadReadingPanel.kt` (`224`), `LunarTarotSpreadLayouts.kt` (`383`) — карта в «Колоде», 1-карточный расклад «Импульс момента» (с `36.dp` кнопкой `180°` на правом нижнем углу) и вкладка «Сегодня» теперь одного размера и стиля; убраны тяжёлая верхняя плашка (заменена на лёгкую строку `← К раскладам` без рамки) и строка «Нажмите 180°...»; в многокарточных раскладах убраны тесные кнопки под каждой картой, укрупнены слоты (`72×108`, `82×123`, `70×105`), а `36.dp` кнопка `180°` перенесена в шапку выбранной карты.
  2. **Сквозной стандарт `D-14` + единый тёплый дизайн Таро (`1.0.9-test.u–x`):** все карточки «Моей Луны» и все 3 входа в Зал Таро работают внутри основного окна поверх живого неба с кометами и бесшовным сворачиванием; единые тёплые `×`, векторные стрелки, 1-строчная шапка «Колоды», 5 чипов стихий в 1 строку без скачка, `36.dp` кнопка `180°` с крупным заполненным треугольным наконечником.
  3. **Верификация `1.0.9-test.y`:** `verify_k02_static.py` (`K03_STATIC_OK`), `:app:testDebugUnitTest` (`519/519`, `0` failed), `:app:assembleLocalTest -PtestBuildLetter=y` (`1.0.9-test.y`, `vc 10`, `7.92 MiB`), `verify_apk.py` (`APK_OK`).
- **Previous Baseline:** `K-10k` (`6f7968b`, `491/491` тестов, `K03_STATIC_OK`) + `K-10j` (Этапы 1–2.7 `✓`) + `K-10l` (`1.0.9-test.x`, `519/519`).
- **Target Release:** `1.1.0` (`Lunarium-Test.apk` `1.0.9-test.y` первой по `D-10`; релизную сборку не запускать до одобрения владельца).
- **Biorhythm Scale Fix (Decision):** `LunarTarotQuestionChips.kt` calibrated to `-85/+85` dominant-extreme signed thresholds (`lowest <= -85`, `highest >= 85`; tie/dominance favors stronger extreme, neutral `0`), delivering balanced `~37% / 36% / 27%` (`bioLow` / `bioHigh` / `lunarWave`) coverage across a full 365-day year (verified via real `MyMoonBiorhythmMath.compute` in `LunarTarotQuestionChipsPoolTest`).
- **Product Boundary:** Слой 2 (Зал Таро) автономен — **не** подмешивать биоритмы/натальные углы в синтез расклада (`_plan/TEXT-GENERATION-AND-LEARNING.md:118-119`); отклики тихо питают обучение (`0.5x` Контур А, `1.0x` Контур Б2).
- **Next Concrete Step:** Проверка `1.0.9-test.y` на телефоне -> `! коммит` Волны 1 (`K-10l` + `D-14`) на чистую базу -> свежий чат для `K-10m` (Волна 2, 3 параллельных трека в `workspace: "share"`).
- **Key Files:** `LunarTarotContracts.kt`, `LunarTarotEngine.kt`, `TarotRetrospectivePolicy.kt`, `LunarTarotMirrorCodec.kt`, `LunarTarotMirrorStore.kt`, `LunarTarotQuestionChips.kt`, `LunarTarotPractitionerCopy.kt`, `LunarTarotPhysicalDeckPicker.kt`, `LunarTarotSpreadsTab.kt`, `LunarTarotSpreadReadingPanel.kt`, `LunarTarotSpreadLayouts.kt`, `LunarTarotRetrospectiveCard.kt`, `LunarTarotMirrorTab.kt`, `LunarTarotSavedViewer.kt`, `LunarTarotArcanaDetailSheet.kt`, `LunarTarotSettingsSheet.kt`, `LunarTarotSanctuarySheet.kt`, `LunarTarotDailyTab.kt`, `LunarTarotDeckTab.kt`, `MyMoonTarotDetailSheet.kt`, `MyMoonScreen.kt`, `LunariumApp.kt`, `LunariumAppOverlays.kt`, `LunariumModalChrome.kt`, `LunarCalibrationSheet.kt`, `MyMoonBiorhythmDetailSheet.kt`, `LunarCompatibilitySheet.kt`, `MyMoonTarotFoldedFace.kt`, `MyMoonTarotRevealedFace.kt`, `MyMoonTarotRevealCard.kt`.
- **Hard Rules:** `.kt <= 300` строк (жёлтый `301–400`, стоп `> 400`); не трогать `LunarTarotArtworkCache` / 2× ассеты `K-10j`; без релизной сборки до проверки `Lunarium-Test.apk`.
- **Verification Gate:** `verify_k02_static.py` (`K03_STATIC_OK`), `:app:testDebugUnitTest` (`519/519`), `:app:assembleLocalTest -PtestBuildLetter=y` (`1.0.9-test.y`, `7.92 MiB`), `verify_apk.py` (`APK_OK`).

---

## 1. Состав работ (5 блоков)

### 1.1 Физическая колода (ручной ввод 22 Старших Арканов)
- В `LunarTarotSpreadsTab.kt` добавить переключатель «Цифровая колода» / «Физическая колода» для раскладов `1`, `3`, `4` карты (Малый крест).
- Селектор `0..21` (поиск/номера `0–XXI`, блок дубликатов внутри расклада, выбор **прямая / перевёрнутая** для каждого слота).
- Синтез идёт через общий `LunarTarotSpreadCopyRu/En`; сохранение в `LunarTarotMirrorStore` с `isPhysicalDeck: Boolean = false` (совместимость со старым JSON).
- Ручные расклады не влияют на генератор вытягивания и антиповторы `LunarTarotAntiRepeatStore`.

### 1.2 Ручной разворот любой карты на 180° на столе расклада
- В `LunarTarotSpreadLayouts.kt` (цифровой и физический режимы) разрешить переворачивать любую отдельную карту на `180°` поверх глобального тумблера переворотов.
- Анимация `180°` + лёгкий haptic + мгновенное обновление `turnedFlags`, синтеза и `LunarTarotCardExporter` без сброса вопроса и заметки.

### 1.3 «Как развернулось на самом деле» + 14-дневная ретроспектива
- Расширить `TarotMirrorEntry` и `LunarTarotMirrorCodec` в `LunarTarotMirrorStore.kt` необязательными полями (старый `lunar_tarot_mirror.json` читается без потерь):
  - `outcomeNote: String = ""`
  - `outcomeEpochMillis: Long? = null`
  - `outcomeDismissed: Boolean = false`
- В `LunarTarotMirrorTab.kt` добавить редактируемое поле «Как развернулось на самом деле» / «How it actually unfolded» с датой сверки.
- Чистый доменный хелпер `TarotRetrospectivePolicy` (офлайн, без бейджей и пушей): тихое приглашение в Зеркале для записей **Новолуния / Полнолуния / Малого креста** возрастом `>= 14` суток при пустом `outcomeNote` и `!outcomeDismissed`.

### 1.4 Критический багфикс шкалы биоритмов (`LunarTarotQuestionChips.kt:159-171`)
- **Баг:** `MyMoonBiorhythmMath.kt:47-48,103` отдаёт знаковые проценты `[-100..+100]`, а `resolveLivePool` проверяет `<= 35` / `>= 75`, из-за чего `105` вопросов из `bioHigh` и `lunarWave` голодают на `> 95%` дней.
- **Фикс:** откалибровать пороги на знаковой шкале: `bioLow` `<= -30`, `bioHigh` `>= 50`, остальное — `lunarWave` (проверить баланс частот на 365 днях).
- **Тесты:** JVM-регрессия с реальным `MyMoonBiorhythmMath` (`>= 365` дней: каждая ветка `> 10%` дней при отсутствии тега калибровки; границы `-100`, `-30`, `0`, `+50`, `+100`).

### 1.5 Эргономика, типографика и читаемость интерфейса Таро (без обрезки слов в многоточие)
- **Узкие экраны (`360 dp`, `fontScale 1.15×–1.2×`):** проверить все новые **и существующие** экраны, вкладки и шторки Зала Таро (RU/EN) — ноль обрезанных на середине слова заголовков, вкладок и кнопок (`…`).
- **Переключатель колоды:** короткие естественные RU-подписи (например, «В приложении / Свои карты» или «Колода / Бумажная» вместо длинного «Цифровая колода / Физическая колода», мешающего контролам расклада и оптики).
- **Селектор 22 Арканов:** просторный список или свободные 2-строчные карточки, чтобы длинные названия («Колесо Фортуны», «Справедливость», «Умеренность») и выбор прямой/перевёрнутой позиции никогда не обрезались в многоточие.
- **Стол расклада (особенно Малый крест из 4 карт):** ручной контрол разворота `180°` не перекрывает названия Арканов и не сжимает подписи позиций до многоточия.
- **Зеркало и чипы:** лаконичные заголовки и опрятный перенос до 2 строк для заголовков Зеркала Таро, кнопок действий, чипов вопросов, полей «Как развернулось на самом деле» / «Итог спустя время» и тихого 14-дневного промпта.
- **Ревизия существующего UI:** просмотреть текущие вкладки, шапки, карточки раскладов и кнопки Зала Таро в этой волне и устранить уже имеющиеся обрезки в многоточие.

---

## 2. Треки исполнения (`workspace: "share"`)
Заморозить `TarotMirrorEntry` и `TarotRetrospectivePolicy`, затем:
- **A (Домен и фикс):** `LunarTarotMirrorStore.kt`, `TarotRetrospectivePolicy.kt`, `LunarTarotQuestionChips.kt`, JVM-тесты.
- **B (Расклад и ввод):** `LunarTarotSpreadsTab.kt`, `LunarTarotSpreadLayouts.kt`, селектор 22 Арканов (RU/EN).
- **C (Зеркало):** `LunarTarotMirrorTab.kt`, RU/EN строки ретроспективы.

## 3. Критерии приёмки
- [x] Физическая колода (`1/3/4` карты, 22 Аркана, без дублей, с ориентацией) синтезируется и сохраняется.
- [x] Ручной переворот `180°` любой карты работает в обоих режимах, обновляя синтез и `turnedFlags`.
- [x] `outcomeNote` редактируется, старый JSON совместим, 14-дневный офлайн-промпт тихий и без красных бейджей.
- [x] Тест на реальном `MyMoonBiorhythmMath` (365 дн.) подтверждает живую ротацию `bioLow` / `bioHigh` / `lunarWave`.
- [x] В синтезе раскладов нет биоритмов/натальных углов.
- [x] Эргономика и читаемость Зала Таро (RU/EN, ширина 360 dp + шрифт 1.15–1.2×): ноль обрезанных на середине слова заголовков, вкладок, кнопок, подписей позиций и селектора 22 Арканов (включая существующие экраны Таро).
- [x] `verify_k02_static.py`, `:app:testDebugUnitTest`, `:app:assembleLocalTest` (`Lunarium-Test.apk`) и `verify_apk.py` зелёные.
