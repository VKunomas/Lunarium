# Privacy Policy / Политика конфиденциальности

**App / Приложение:** Lunarium / Лунариум (`app.lunarium`)  
**Developer / Разработчик:** Vladimir Kozloff / Владимир Козлов  
**Effective Date / Дата вступления в силу:** 2026-12-18

---

## English

**Lunarium** (`app.lunarium`) is a 100% offline Android application developed by Vladimir Kozloff. Protecting your privacy is built into the architecture of the app: Lunarium does not connect to the internet and cannot transmit any data off your device.

### 1. Zero Network Access & Zero Data Collection
- **No Internet Permission:** Lunarium does **not** request `android.permission.INTERNET` or `android.permission.REQUEST_INSTALL_PACKAGES`. (AndroidX WorkManager, used for local homescreen widget updates, merges passive `ACCESS_NETWORK_STATE` metadata only; Lunarium performs zero network requests or data transfers.)
- **No Personal Data Collected:** Lunarium collects, reads, logs, sells, or transmits **zero** personal, device, location, or usage data.
- **No Ads, Analytics, or Tracking SDKs:** The app contains no advertising networks, no analytics libraries, no crash reporters, and no third-party tracking SDKs.

### 2. Local On-Device Storage Only
All user-provided and app-generated data stays strictly on your device in private app storage:
- **Preferences & Settings:** Language (RU/EN), display/optics options, selected city/coordinates, and local reminder preferences.
- **Personal Lunar Data:** Optional birth date (and compatibility date, if entered), personal lunar journal entries, and calibration notes.
- **Notifications & Widgets:** Optional local lunar phase/eclipse alerts (`POST_NOTIFICATIONS` on Android 13+) and homescreen widgets are computed entirely on-device.

You can delete all locally stored data at any time by clearing the app's storage in Android Settings or uninstalling the app.

### 3. Optional User-Initiated Sharing
When you explicitly tap **Share** on a lunar card, Lunarium renders an image into a temporary local cache file via Android's `FileProvider` and opens the standard Android system share sheet. You choose whether and with which app to share that image; Lunarium itself does not send anything over the network.

### 4. Children's Privacy & Policy Updates
Because Lunarium collects zero personal data and operates offline, it collects no data from children or adults. Any updates to this policy will be published in the official repository: `https://github.com/VKunomas/Lunarium`.

### 5. Contact
Developer: **Vladimir Kozloff** — `https://github.com/VKunomas/Lunarium`

---

## По-русски

**Лунариум** (`app.lunarium`) — полностью автономное Android-приложение разработчика Владимира Козлова. Приложение работает без доступа к сети и технически не может передавать данные за пределы вашего устройства.

### 1. Отсутствие доступа к сети и сбора данных
- **Нет разрешения на интернет:** Приложение **не запрашивает** разрешения `android.permission.INTERNET` и `android.permission.REQUEST_INSTALL_PACKAGES`. (Системная метаинформация `ACCESS_NETWORK_STATE`, пассивно добавляемая AndroidX WorkManager для локального обновления виджетов, не используется для сетевых подключений — приложение не выполняет никаких сетевых запросов.)
- **Нулевой сбор данных:** Лунариум не собирает, не считывает, не хранит на серверах и не передаёт третьим лицам никаких персональных, технических или геолокационных данных.
- **Без рекламы, аналитики и трекеров:** В приложении полностью отсутствуют рекламные модули, системы аналитики, телеметрия и сторонние SDK для отслеживания.

### 2. Хранение данных только на устройстве
Все настройки и пользовательские записи хранятся исключительно локально в защищённой области памяти приложения на вашем устройстве:
- **Настройки:** выбранный язык (RU/EN), параметры отображения и оптики, выбранный город/координаты, настройки локальных напоминаний.
- **Персональные данные:** необязательная дата рождения (и дата для расчёта совместимости при вводе пользователем), записи лунного дневника и данные персональной калибровки.
- **Уведомления и виджеты:** локальные уведомления о фазах Луны и затмениях (`POST_NOTIFICATIONS` на Android 13+) и виджеты рабочего стола рассчитываются полностью офлайн.

Вы можете в любой момент полностью удалить все локальные данные, очистив данные приложения в настройках Android или удалив приложение.

### 3. Отправка карточек по инициативе пользователя
Когда вы самостоятельно нажимаете кнопку **Поделиться**, приложение сохраняет изображение лунной карточки во временный локальный кэш через `FileProvider` и открывает стандартное системное окно «Поделиться» Android. Вы сами выбираете, отправлять ли изображение и через какое приложение; сам Лунариум не совершает сетевых передач.

### 4. Конфиденциальность детей и изменения политики
Поскольку приложение не собирает никаких данных и работает офлайн, данные детей и взрослых не собираются и не обрабатываются. Актуальная версия политики публикуется в официальном репозитории: `https://github.com/VKunomas/Lunarium`.

### 5. Контакты
Разработчик: **Владимир Козлов (Vladimir Kozloff)** — `https://github.com/VKunomas/Lunarium`
