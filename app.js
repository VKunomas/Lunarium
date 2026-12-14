(function () {
  "use strict";
  var M = window.MoonCalc;

  var T = {
    ru: {
      brand: "Лунный календарь", title: "Лунный календарь — фазы Луны",
      illum: "Освещённость", age: "Возраст Луны", nextNew: "Следующее новолуние", nextFull: "Следующее полнолуние",
      calendar: "Календарь фаз", thisMonth: "Текущий",
      birthday: "Луна в день рождения", birthdayHint: "Введите дату и узнайте, какой была Луна в этот день.", show: "Показать",
      factTitle: "Факт о Луне", about: "О приложении",
      share: "Поделиться",
      shareText: "Лунный календарь — фазы Луны, календарь на месяц и Луна в день рождения. Работает без интернета.",
      shareCopied: "Ссылка скопирована",
      settings: "Настройки", langLabel: "Язык", updatesTitle: "Обновления", autoUpdate: "Проверять раз в неделю", checkNow: "Проверить сейчас",
      checking: "Проверяю…", upToDate: "У вас актуальная версия", updateAvailable: "Доступно обновление", updateOffline: "Нет связи для проверки", downloadUpdate: "Скачать обновление", webVersionNote: "Свежие релизы на GitHub",
      credit: "Фото Луны: NASA/JPL/USGS (Galileo, 1992)", author: "Автор: VK",
      footer: "Автономное приложение о Луне и её фазах. Расчёты выполняются локально на устройстве без интернета по астрономическим формулам (возможна погрешность в несколько минут). Сеть используется только для необязательной еженедельной проверки обновлений — её можно отключить в настройках.",
      phases: ["Новолуние", "Растущий серп", "Первая четверть", "Растущая Луна", "Полнолуние", "Убывающая Луна", "Последняя четверть", "Убывающий серп"],
      quarters: ["Новолуние", "Первая четверть", "Полнолуние", "Последняя четверть"],
      p0: "Новолуние", p2: "Первая четверть", p4: "Полнолуние", p6: "Последняя четверть",
      wd: ["Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"],
      days: "дн.", countdown: "До полнолуния:", cdNow: "Полнолуние сегодня!",
      cdParts: ["д", "ч", "мин"],
      lines: [
        "Луна тогда почти спряталась — время загадывать желания.",
        "Тонкий серп — хорошее начало для чего-то нового.",
        "Ровно половина Луны — день равновесия и решимости.",
        "Луна набирала свет — впереди много интересного.",
        "Вы родились в полнолуние! Говорят, такие люди особенно яркие.",
        "Луна понемногу убывала — время подводить итоги и мечтать.",
        "Половина Луны на исходе — день спокойствия и ясности.",
        "Последний тонкий серп — время отдыха перед новым циклом."
      ],
      facts: [
        "Среднее расстояние от Земли до Луны — около 384 400 км. Свет проходит этот путь примерно за 1,3 секунды.",
        "Лунный месяц — от новолуния до новолуния — длится в среднем 29,53 суток. Его называют синодическим месяцем.",
        "Луна всегда повёрнута к Земле одной стороной: она вращается вокруг своей оси за то же время, за которое обходит Землю. Это называют приливным захватом.",
        "20 июля 1969 года астронавты «Аполлона-11» Нил Армстронг и Базз Олдрин впервые высадились на Луну.",
        "Диаметр Луны — около 3474 км, чуть больше четверти диаметра Земли.",
        "Сила тяжести на поверхности Луны примерно в 6 раз меньше земной: человек весом 60 кг там весил бы около 10 кг.",
        "Приливы и отливы в океанах вызваны главным образом притяжением Луны.",
        "Луна удаляется от Земли примерно на 3,8 см в год — это измерили с помощью лазерных отражателей, оставленных экспедициями «Аполлон».",
        "У Луны почти нет атмосферы, поэтому небо там всегда чёрное, а перепады температуры огромны: примерно от −170 °C ночью до +120 °C днём.",
        "Обратную сторону Луны люди впервые увидели в 1959 году на снимках советской станции «Луна-3».",
        "Лунные и солнечные затмения возможны потому, что видимые размеры Луны и Солнца на небе почти одинаковы.",
        "На Луне есть вода в виде льда — в постоянно затенённых кратерах у полюсов.",
        "Относительно звёзд Луна обходит Землю за 27,3 суток — это сидерический месяц, он короче синодического."
      ]
    },
    en: {
      brand: "Moon Calendar", title: "Moon Calendar — lunar phases",
      illum: "Illumination", age: "Moon age", nextNew: "Next new moon", nextFull: "Next full moon",
      calendar: "Phase calendar", thisMonth: "Current",
      birthday: "The Moon on your birthday", birthdayHint: "Enter a date to see what the Moon looked like that day.", show: "Show",
      factTitle: "Moon fact", about: "About",
      share: "Share",
      shareText: "Moon Calendar — lunar phases, monthly calendar, and the Moon on your birthday. Works offline.",
      shareCopied: "Link copied",
      settings: "Settings", langLabel: "Language", updatesTitle: "Updates", autoUpdate: "Check weekly", checkNow: "Check now",
      checking: "Checking…", upToDate: "You are up to date", updateAvailable: "Update available", updateOffline: "Offline — cannot check", downloadUpdate: "Download update", webVersionNote: "Latest releases on GitHub",
      credit: "Moon photo: NASA/JPL/USGS (Galileo, 1992)", author: "Author: VK",
      footer: "An offline app about the Moon and its phases. All calculations run locally on your device using astronomical formulae (they may be off by a few minutes). Network access is used only for optional weekly update checks and can be disabled in settings.",
      phases: ["New Moon", "Waxing Crescent", "First Quarter", "Waxing Gibbous", "Full Moon", "Waning Gibbous", "Last Quarter", "Waning Crescent"],
      quarters: ["New Moon", "First Quarter", "Full Moon", "Last Quarter"],
      p0: "New Moon", p2: "First Quarter", p4: "Full Moon", p6: "Last Quarter",
      wd: ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"],
      days: "days", countdown: "Until full moon:", cdNow: "Full moon today!",
      cdParts: ["d", "h", "min"],
      lines: [
        "The Moon was almost hidden then — a good time for wishes.",
        "A thin crescent — a fine start for something new.",
        "Exactly half the Moon — a day of balance and resolve.",
        "The Moon was gathering light — plenty of good things ahead.",
        "Born under a full moon! They say such people shine a little brighter.",
        "The Moon was slowly waning — a time to reflect and dream.",
        "Half the Moon on its way out — a day of calm and clarity.",
        "The last thin crescent — a rest before a new cycle."
      ],
      facts: [
        "The average distance from the Earth to the Moon is about 384,400 km. Light covers it in about 1.3 seconds.",
        "A lunar month — from one new moon to the next — lasts 29.53 days on average. It is called the synodic month.",
        "The Moon always shows the same face to the Earth: it spins on its axis in the same time it takes to orbit us. This is called tidal locking.",
        "On 20 July 1969, Apollo 11 astronauts Neil Armstrong and Buzz Aldrin became the first people to walk on the Moon.",
        "The Moon's diameter is about 3,474 km, a little more than a quarter of the Earth's.",
        "Gravity on the Moon's surface is about one sixth of Earth's: a 60 kg person would weigh about 10 kg there.",
        "Ocean tides are caused mainly by the Moon's gravitational pull.",
        "The Moon drifts away from the Earth by about 3.8 cm per year, measured with laser reflectors left by the Apollo missions.",
        "The Moon has almost no atmosphere, so its sky is always black and temperatures swing wildly: from about −170 °C at night to +120 °C in daytime.",
        "People first saw the far side of the Moon in 1959, in pictures sent by the Soviet Luna 3 probe.",
        "Lunar and solar eclipses are possible because the Moon and the Sun appear almost the same size in our sky.",
        "The Moon has water in the form of ice, hidden in permanently shadowed craters near its poles.",
        "Relative to the stars, the Moon orbits the Earth in 27.3 days — the sidereal month, shorter than the synodic month."
      ]
    }
  };

  var lang = "ru";
  try { var saved = localStorage.getItem("moonLang"); if (saved === "en" || saved === "ru") lang = saved; } catch (e) {}
  function t(k) { return T[lang][k]; }
  function locale() { return lang === "ru" ? "ru-RU" : "en-GB"; }
  function $(id) { return document.getElementById(id); }

  function pad2(n) { return (n < 10 ? "0" : "") + n; }
  function fmtRuDate(d) { return pad2(d.getDate()) + "-" + pad2(d.getMonth() + 1) + "-" + d.getFullYear(); }
  function fmtDate(d, opts) { return d.toLocaleDateString(locale(), opts); }
  function fmtShortDate(d) { return lang === "ru" ? fmtRuDate(d) : fmtDate(d, { day: "numeric", month: "long", year: "numeric" }); }
  function fmtDateTime(d) {
    return (lang === "ru" ? fmtRuDate(d) : fmtDate(d, { day: "numeric", month: "long" })) +
      ", " + d.toLocaleTimeString(locale(), { hour: "2-digit", minute: "2-digit" });
  }
  function fmtAge(a) {
    return a.toLocaleString(locale(), { minimumFractionDigits: 1, maximumFractionDigits: 1 }) + " " + t("days");
  }
  function pct(x) { return Math.round(x * 100) + "%"; }

  window.MoonApp = { t: t, fmtDate: fmtDate, fmtShortDate: fmtShortDate, pct: pct, previewDate: previewDate };

  // offsetDays: time offset shown by the big Moon (0 = now). Set by dragging.
  var offsetDays = 0;
  var scrubbing = false;

  function shownDate() { return new Date(Date.now() + offsetDays * 86400000); }

  function renderToday() {
    var now = shownDate();
    var inf = M.info(now);
    window.MoonDraw.drawPhotoMoon($("todayMoon"), inf.phase, inf.illum);
    $("todayMoon").setAttribute("aria-label", t("phases")[inf.nameIndex]);
    $("todayDate").textContent = lang === "ru" ? fmtDate(now, { weekday: "long" }) + ", " + fmtRuDate(now)
      : fmtDate(now, { weekday: "long", day: "numeric", month: "long", year: "numeric" });
    $("todayPhase").textContent = t("phases")[inf.nameIndex];
    $("todayIllum").textContent = pct(inf.illum);
    $("todayAge").textContent = fmtAge(inf.age);
    $("todayNextNew").textContent = fmtDateTime(inf.nextNew);
    $("todayNextFull").textContent = fmtDateTime(inf.nextFull);
    renderCountdown(now, inf.nextFull);
    $("today").classList.toggle("scrubbing", scrubbing);
  }

  function renderCountdown(now, full) {
    var ms = full - now;
    var parts = t("cdParts");
    if (ms < 3600000 && ms >= 0) { $("countdown").textContent = t("cdNow"); return; }
    var sign = ms < 0 ? "−" : "";
    mins = Math.floor(Math.abs(ms) / 60000);
    var dd = Math.floor(mins / 1440), hh = Math.floor((mins % 1440) / 60), mm = mins % 60;
    $("countdown").textContent = t("countdown") + " " + sign + dd + " " + parts[0] + " " + hh + " " + parts[1] + " " + mm + " " + parts[2];
  }
  var mins;

  // Birthday
  function parseBday(value) {
    var s = (value || "").trim(), y, mo, day;
    var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
    if (m) { y = +m[1]; mo = +m[2]; day = +m[3]; }
    else if ((m = /^(\d{1,2})[-./](\d{1,2})[-./](\d{4})$/.exec(s))) { day = +m[1]; mo = +m[2]; y = +m[3]; }
    else return null;
    if (y < 1900 || y > 2100 || mo < 1 || mo > 12 || day < 1 || day > 31) return null;
    var d = new Date(y, mo - 1, day, 12, 0, 0);
    return (d.getFullYear() === y && d.getMonth() === mo - 1 && d.getDate() === day) ? d : null;
  }

  function renderBirthday(value) {
    var d = parseBday(value);
    if (!d) return;
    var inf = M.info(d);
    window.MoonDraw.drawPhotoMoon($("bdayMoon"), inf.phase, inf.illum);
    $("bdayDate").textContent = fmtShortDate(d);
    $("bdayPhase").textContent = t("phases")[inf.nameIndex];
    $("bdayIllum").textContent = t("illum") + ": " + pct(inf.illum) + " · " + t("age") + ": " + fmtAge(inf.age);
    $("bdayLine").textContent = t("lines")[inf.nameIndex];
    $("bdayResult").hidden = false;
    $("bdayResult").dataset.shown = "1";
  }

  // Facts
  var factIdx = Math.floor(Math.random() * T.ru.facts.length), factTimer = null;
  function renderFact() {
    var f = t("facts");
    factIdx = ((factIdx % f.length) + f.length) % f.length;
    $("factText").textContent = f[factIdx];
    $("factCount").textContent = (factIdx + 1) + " / " + f.length;
  }
  function scheduleFacts() {
    if (factTimer) clearInterval(factTimer);
    factTimer = setInterval(function () { factIdx++; renderFact(); }, 12000);
  }

  function applyLang() {
    document.documentElement.lang = lang;
    document.title = t("title");
    document.querySelectorAll("[data-i18n]").forEach(function (e) { e.textContent = t(e.getAttribute("data-i18n")); });
    document.querySelectorAll(".lang button").forEach(function (b) { b.classList.toggle("active", b.dataset.lang === lang); });
    var bdayInput = $("bday"), pickBtn = $("bdayPickBtn");
    if (bdayInput) {
      bdayInput.placeholder = lang === "ru" ? "дд-мм-гггг" : "yyyy-mm-dd";
      var parsed = parseBday(bdayInput.value);
      if (parsed) bdayInput.value = lang === "ru" ? fmtRuDate(parsed) : parsed.getFullYear() + "-" + pad2(parsed.getMonth() + 1) + "-" + pad2(parsed.getDate());
    }
    if (pickBtn) pickBtn.setAttribute("aria-label", lang === "ru" ? "Выбрать дату" : "Pick date");
    renderToday(); window.MoonCalendar.render(); renderFact();
    if ($("bdayResult").dataset.shown) renderBirthday($("bday").value);
    updateDragLabel();
  }

  document.querySelectorAll(".lang button").forEach(function (b) {
    b.addEventListener("click", function () {
      lang = b.dataset.lang;
      try { localStorage.setItem("moonLang", lang); } catch (e) {}
      applyLang();
    });
  });
  $("bdayForm").addEventListener("submit", function (e) { e.preventDefault(); renderBirthday($("bday").value); });
  $("factPrev").addEventListener("click", function () { factIdx--; renderFact(); scheduleFacts(); });
  $("factNext").addEventListener("click", function () { factIdx++; renderFact(); scheduleFacts(); });

  // ---- Draggable big Moon -------------------------------------------------
  // Drag LEFT = future, drag RIGHT = past (the terminator moves right-to-left
  // over time in the Northern-hemisphere view); ~1 day per 10 px (fractional).
  // On release: hold ~1 s, then ease back to now over ~2.3 s (ease-in-out).
  var PX_PER_DAY = 10;
  var moonEl = $("photoMoon");
  var drag = null, returnRAF = 0, framePending = false, keyIdle = null;

  function updateDragLabel() {
    moonEl.setAttribute("aria-label", lang === "ru"
      ? "Луна. Потяните влево, чтобы увидеть будущее, вправо — прошлое. Стрелка влево — будущее, вправо — прошлое."
      : "Moon. Drag left to see the future, right for the past. Left arrow: future, right arrow: past.");
  }
  moonEl.setAttribute("role", "slider");
  moonEl.setAttribute("tabindex", "0");
  moonEl.setAttribute("aria-valuemin", "-365");
  moonEl.setAttribute("aria-valuemax", "365");

  function scheduleFrame() {
    if (framePending) return;
    framePending = true;
    requestAnimationFrame(function () {
      framePending = false;
      renderToday();
      if (scrubbing) window.MoonCalendar.setScrub(shownDate());
      moonEl.setAttribute("aria-valuenow", offsetDays.toFixed(1));
    });
  }

  function beginScrub() {
    cancelReturn();
    scrubbing = true;
    moonEl.classList.add("dragging");   // pauses float/tilt
  }

  var holdTimer = null;
  function cancelReturn() {
    if (holdTimer) { clearTimeout(holdTimer); holdTimer = null; }
    if (returnRAF) { cancelAnimationFrame(returnRAF); returnRAF = 0; }
  }

  function endScrub(holdMs) {
    if (!scrubbing) return;
    moonEl.classList.remove("dragging");
    var HOLD = typeof holdMs === "number" ? holdMs : 1000;
    if (Math.abs(offsetDays) < 1e-4 || window.MoonSky.reduced()) {
      if (window.MoonSky.reduced() && HOLD > 0 && Math.abs(offsetDays) >= 1e-4) {
        holdTimer = setTimeout(function () {
          holdTimer = null;
          offsetDays = 0; scrubbing = false;
          renderToday(); window.MoonCalendar.goToday();
        }, HOLD);
        return;
      }
      offsetDays = 0; scrubbing = false;
      renderToday(); window.MoonCalendar.goToday();
      return;
    }
    var from = offsetDays, start = null, DUR = 2300;
    function step(ts) {
      if (start === null) start = ts;
      if (ts - start < HOLD) { returnRAF = requestAnimationFrame(step); return; }   // hold before return
      var k = Math.min(1, (ts - start - HOLD) / DUR);
      var e = k < 0.5 ? 4 * k * k * k : 1 - Math.pow(-2 * k + 2, 3) / 2;   // ease-in-out
      offsetDays = from * (1 - e);
      renderToday();
      window.MoonCalendar.setScrub(shownDate());
      if (k < 1) returnRAF = requestAnimationFrame(step);
      else {
        returnRAF = 0; offsetDays = 0; scrubbing = false;
        renderToday(); window.MoonCalendar.goToday();
      }
    }
    returnRAF = requestAnimationFrame(step);
  }

  function previewDate(targetDate, holdMs) {
    cancelReturn();
    if (keyIdle) { clearTimeout(keyIdle); keyIdle = null; }
    if (!targetDate) {
      offsetDays = 0; scrubbing = false;
      renderToday(); window.MoonCalendar.goToday();
      return;
    }
    offsetDays = (targetDate.getTime() - Date.now()) / 86400000;
    scrubbing = true;
    renderToday();
    window.MoonCalendar.setScrub(targetDate);
    endScrub(typeof holdMs === "number" ? holdMs : 3000);
  }

  moonEl.addEventListener("pointerdown", function (e) {
    if (e.button !== undefined && e.button !== 0 && e.pointerType === "mouse") return;
    drag = { id: e.pointerId, x: e.clientX, y: e.clientY, base: offsetDays, active: false, type: e.pointerType };
    if (e.pointerType === "mouse") { try { moonEl.setPointerCapture(e.pointerId); } catch (err) {} }
    if (e.pointerType === "mouse") e.preventDefault();
  });
  moonEl.addEventListener("pointermove", function (e) {
    if (!drag || e.pointerId !== drag.id) return;
    var dx = e.clientX - drag.x, dy = e.clientY - drag.y;
    if (!drag.active) {
      if (Math.abs(dx) < 4) return;
      if (drag.type !== "mouse" && Math.abs(dy) > Math.abs(dx)) { drag = null; return; } // vertical scroll
      drag.active = true;
      beginScrub();
      moonEl.classList.add("grabbing");
      try { moonEl.setPointerCapture(e.pointerId); } catch (err) {}
    }
    offsetDays = drag.base - dx / PX_PER_DAY;
    scheduleFrame();
    e.preventDefault();
  });
  function release(e) {
    if (!drag || (e && e.pointerId !== drag.id)) return;
    var wasActive = drag.active;
    drag = null;
    moonEl.classList.remove("grabbing");
    if (wasActive) endScrub();
  }
  moonEl.addEventListener("pointerup", release);
  moonEl.addEventListener("pointercancel", release);
  // no lostpointercapture handler: touch pointers fire it right after pointerdown

  moonEl.addEventListener("keydown", function (e) {
    var step = e.shiftKey ? 7 : 1;
    if (e.key === "ArrowLeft" || e.key === "ArrowUp") offsetDays += step;
    else if (e.key === "ArrowRight" || e.key === "ArrowDown") offsetDays -= step;
    else if (e.key === "Escape" || e.key === "Home") offsetDays = 0;
    else return;
    e.preventDefault();
    beginScrub();
    renderToday();
    if (offsetDays === 0) { endScrub(); return; }
    window.MoonCalendar.setScrub(shownDate());
    if (keyIdle) clearTimeout(keyIdle);
    keyIdle = setTimeout(function () { keyIdle = null; endScrub(); }, 1500);
  });
  moonEl.addEventListener("blur", function () { if (keyIdle) { clearTimeout(keyIdle); keyIdle = null; endScrub(); } });

  // ---- Start ---------------------------------------------------------------
  $("year").textContent = new Date().getFullYear();
  applyLang();
  scheduleFacts();
  setInterval(function () { if (!scrubbing) renderToday(); }, 60000);
  window.MoonCalendar.startGlow();
  window.MoonSky.init();
})();
