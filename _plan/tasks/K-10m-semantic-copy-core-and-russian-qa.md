# K-10m — Семантическое ядро, голос «Тёплый друг» и QA русского (`1.1.0`, Волна 2)

## Live Handoff Block
- **Status:** `■` queued (Волна 2 `1.1.0` — персонализация, голос и системный ремонт RU)
- **Stop Point:** Все 4 офлайн-практики, детекция сдвига, `LensManifest` и аудит RU-дефектов утверждены владельцем.
- **Previous Baseline:** `K-10k` (`6f7968b`, `491/491` тестов, кодек `207` Б) + `K-10l` (Волна 1 `1.1.0`).
- **Target Release:** `1.1.0` (`Lunarium-Test.apk` первой по `D-10`).
- **Core Constraint:** 100% офлайн, pure Kotlin, ноль внешних ML/NLP SDK, профиль `< 4 КБ`.
- **Next Concrete Step:** Заморозить `LensManifest`, `RussianMorphology`, `ShiftAwareLearning` и `RuNoteSemanticAnalyzer`, распараллелить 3 трека (`workspace: "share"`), прогнать `100×365` + `RussianCopyLintTest` + `:app:assembleLocalTest` + `verify_apk.py`.
- **Prepares For:** `K-08a` (`CopySurface.COMPANION` и экстрактивное зеркало слов).
- **Hard Rules:** Родной RU пишется первым (без дословного EN->RU); вежливое нейтральное «вы» (не «Вы», без мужского рода на «вы»); `.kt <= 400` строк (цель `<= 300`).
- **Verification Gate:** `:app:testDebugUnitTest` (`100×365` + `RussianCopyLintTest`), `verify_k02_static.py`, `:app:assembleLocalTest`, `verify_apk.py`.

---

## 1. Офлайн-персонализация и детекция сдвига

1. **Обучение по факту сдвига (вместо `HALF_LIFE_DAYS = 20.0` в `CopyLearningProfile.kt:29-36,232`):** ноль затухания в календарной паузе; двухслойная память (устойчивый якорь + короткое окно активных сигналов); мягкая перевесовка запускается только при реальном дрейфе (оконная доля «Не про меня» / смещение тем). Кодек `< 4 КБ`, миграция совместима.
2. **Офлайн-анализатор RU-заметок (`~50–100 КБ` pure Kotlin):** детерминированный стеммер + словарь `~300–500` корней, маппинг на 6 тем `LifeAxis` и 5 состояний (*усталость, тревога, напряжение, ясность, подъём/границы*). Читает `LunarJournalStore` и `LunarTarotMirrorStore` (включая `outcomeNote` из `K-10l`).
3. **«Зеркало собственных слов» (Extractive Mirroring):** экстрактор частых слов-якорей и коротких фраз (без стоп-слов), показ **строго в кавычках** (ноль ошибок склонения) в «Лунном паттерне» / «Моей Луне» + переиспользуемый сервис для `K-08a`.
4. **Автосмягчение голоса:** при усталости/тревоге подавлять напористые коучинговые строки и отдавать короткий, заземляющий, тёплый личный тон.

## 2. Salience-слой, голос и `LensManifest`

5. **Salience («Снайпер», стиль Elan Ruskin / Emily Short):** приоритетный слой над `CopySelector` для `3–4` одновременных условий (`~30–40` живых строк: усталость + низкий физ. биоритм + убывающая Луна; `3` промаха подряд; возврат после паузы; вечер воскресенья; Аркан + пик оси) с откатом в матрицу `6×6`.
6. **Стартовый голос в Настройках** (превью 1 строкой): **«Тёплый друг»** (личное «вам / у вас», тёплый домашний регистр) / **«Коротко по делу»** / **«Созерцательный»**; далее дообучается детектором сдвига.
7. **Декларативный `LensManifest`:** заменить разбросанные `if (mode == SCIENCE/MYSTIC)` единым манифестом; разделить пулы `RHYTHM` и `MYSTIC` (`WAVES_MYSTIC` без офисного/таб/чат-жаргона); зарезервировать `CopySurface.COMPANION`.

## 3. Системный ремонт RU и `RussianCopyLintTest`

- **Пуши и хардкод:** в `PushCopyEngine.kt`, `PushCopyPoolsRu.kt`, `LunariumNotificationCopy.kt` разделить UI-подпись (`за 12 ч`) и текст события (`через 12 ч` / `через сутки` / `уже сейчас`), исправить `в 24-12-2026, 18:30`, заменить `Locale.US` точки на запятые. Вынести советы из `MyMoonBiorhythmDetailSheet.kt:237,282`, `MyMoonK10gCalibrationCopyRu.kt:167,209-212` и старых фасадов в ядро.
- **Аудированные дефекты RU:** `MyMoonVerdictPoolsRu.kt:71,194,277,295`, `MyMoonBiorhythmDetailSheet.kt:237,282`, `LunariumCopy.kt:130,137`, `WelcomeAndModeCopy.kt:34,41,101`, `MyMoonThemesPools.kt:156`, `MyMoonK10gMythsRuPart3.kt:52`, `ArcanaDailyBridge.kt:189,209,215,217`, `MyMoonDailyWhisperPools.kt:116,146`, `WidgetCopyPoolsRu.kt:58,111,118,234,236`, `LunarTarotSpreadCopyRu.kt:294` («аркан «Влюблённые» задаёт…»).
- **`RussianMorphology.kt`:** `3-и / 23-и лунные сутки`, плюрализация, десятичные запятые.
- **`RussianCopyLintTest`** (расширение `LunarTarotPoolsLintRuTest`): все RU-пулы + матрица рендера (`30` лунных суток, все интервалы пушей, `22` Аркана, все теги калибровки). Проверки: `две` + не-жен., `3-е/23-е сутки`, десятичные точки, предлоги перед полной датой, `Вы/Ваш`, `оффлайн`, мужской род на «вы», `ANTI_ADVICE` `«Не » <= 45%`, тавтологии, нераскрытые `{slot}`.

## 4. Треки (`workspace: "share"`) и приёмка
- **A (Домен):** `ShiftAwareLearning`, `RuNoteSemanticAnalyzer`, `ExtractiveWordMirror`, `SalienceRuleEngine`, `LensManifest`, `RussianMorphology.kt`.
- **B (Контент/UI):** фикс всех RU-дефектов, пуши, `WAVES_MYSTIC`, стартовый голос с превью, перенос хардкода.
- **C (QA):** `RussianCopyLintTest`, обновление `100×365`, тесты паузы/сдвига/смягчения.

- [ ] 30-дневная пауза не роняет веса; реальный сдвиг перевешивает профиль.
- [ ] Стеммер pure Kotlin (`<= 100 КБ`), цитаты в кавычках, смягчение при тревоге/усталости работает.
- [ ] Голос в Настройках с превью, `LensManifest` и чистый `WAVES_MYSTIC` внедрены.
- [ ] `RussianCopyLintTest` = `0` нарушений; `:app:testDebugUnitTest`, `100×365`, `verify_k02_static.py`, `:app:assembleLocalTest`, `verify_apk.py` зелёные.
