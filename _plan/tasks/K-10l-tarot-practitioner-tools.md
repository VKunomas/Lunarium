# K-10l — Инструменты практика Таро и фикс шкалы чипов (`1.1.0`, Волна 1)

## Live Handoff Block
- **Status:** `■` queued (Волна 1 `1.1.0`, приоритет #1 для практиков Таро)
- **Stop Point:** ТЗ утверждено; аудит нашёл баг знаковой шкалы в `LunarTarotQuestionChips.kt:159-171`.
- **Previous Baseline:** `K-10k` (`6f7968b`, `491/491` тестов, `K03_STATIC_OK`) + `K-10j` (Этапы 1–2.7 `✓`).
- **Target Release:** `1.1.0` (`Lunarium-Test.apk` первой по `D-10`).
- **Product Boundary:** Слой 2 (Зал Таро) автономен — **не** подмешивать биоритмы/натальные углы в синтез расклада (`_plan/TEXT-GENERATION-AND-LEARNING.md:118-119`); отклики тихо питают обучение (`0.5x` Контур А, `1.0x` Контур Б2).
- **Next Concrete Step:** Прочитать только эту карточку, заморозить поля `TarotMirrorEntry`, разделить 3 `executor`-трека (`workspace: "share"`), прогнать тесты и собрать `Lunarium-Test.apk`.
- **Key Files:** `LunarTarotMirrorStore.kt`, `LunarTarotMirrorTab.kt`, `LunarTarotSpreadsTab.kt`, `LunarTarotSpreadLayouts.kt`, `LunarTarotQuestionChips.kt`, `LunarTarotSpreadCopy{Ru,En}.kt`, `MyMoonBiorhythmMath.kt`.
- **Hard Rules:** `.kt <= 300` строк (жёлтый `301–400`, стоп `> 400`); не трогать `LunarTarotArtworkCache` / 2× ассеты `K-10j`; без релизной сборки до проверки `Lunarium-Test.apk`.
- **Verification Gate:** `:app:testDebugUnitTest`, `:app:assembleLocalTest`, `scripts/verify_k02_static.py`, `scripts/verify_apk.py`.

---

## 1. Состав работ (4 блока)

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

---

## 2. Треки исполнения (`workspace: "share"`)
Заморозить `TarotMirrorEntry` и `TarotRetrospectivePolicy`, затем:
- **A (Домен и фикс):** `LunarTarotMirrorStore.kt`, `TarotRetrospectivePolicy.kt`, `LunarTarotQuestionChips.kt`, JVM-тесты.
- **B (Расклад и ввод):** `LunarTarotSpreadsTab.kt`, `LunarTarotSpreadLayouts.kt`, селектор 22 Арканов (RU/EN).
- **C (Зеркало):** `LunarTarotMirrorTab.kt`, RU/EN строки ретроспективы.

## 3. Критерии приёмки
- [ ] Физическая колода (`1/3/4` карты, 22 Аркана, без дублей, с ориентацией) синтезируется и сохраняется.
- [ ] Ручной переворот `180°` любой карты работает в обоих режимах, обновляя синтез и `turnedFlags`.
- [ ] `outcomeNote` редактируется, старый JSON совместим, 14-дневный офлайн-промпт тихий и без красных бейджей.
- [ ] Тест на реальном `MyMoonBiorhythmMath` (365 дн.) подтверждает живую ротацию `bioLow` / `bioHigh` / `lunarWave`.
- [ ] В синтезе раскладов нет биоритмов/натальных углов.
- [ ] `verify_k02_static.py`, `:app:testDebugUnitTest`, `:app:assembleLocalTest` (`Lunarium-Test.apk`) и `verify_apk.py` зелёные.
