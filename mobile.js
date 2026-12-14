/* Mobile touch affordances and WebView lifecycle ergonomics (T-03) */
(function () {
  "use strict";
  function $(id) { return document.getElementById(id); }

  var hint = $("swipeHint"), today = $("today"), moon = $("photoMoon");
  var hasDragged = false, shimmerTimer = null, shimmerOff = [], shimmerKey = "";
  var reduceMQ = window.matchMedia ? window.matchMedia("(prefers-reduced-motion: reduce)") : null;
  function isRu() { return (document.documentElement.lang || "ru").toLowerCase().indexOf("ru") === 0; }
  function isReducedMotion() {
    return !!(window.MoonSky && typeof window.MoonSky.reduced === "function" && window.MoonSky.reduced()) ||
      !!(reduceMQ && reduceMQ.matches);
  }
  function clearShimmer() {
    if (shimmerTimer) { clearTimeout(shimmerTimer); shimmerTimer = null; }
    while (shimmerOff.length) clearTimeout(shimmerOff.pop());
    if (hint) hint.querySelectorAll(".sh-ch.lit").forEach(function (el) { el.classList.remove("lit"); });
  }
  function scheduleShimmer() {
    if (shimmerTimer || !hint || document.hidden || isReducedMotion()) return;
    if ((moon && moon.classList.contains("dragging")) || (today && today.classList.contains("scrubbing"))) return;
    shimmerTimer = setTimeout(function () {
      shimmerTimer = null;
      var spans = hint ? Array.prototype.slice.call(hint.querySelectorAll(".sh-ch:not(.lit)")) : [];
      if (spans.length && !document.hidden && !isReducedMotion()) {
        var count = Math.min(spans.length, 1 + Math.floor(Math.random() * 5));
        for (var i = 0; i < count; i++) {
          var sp = spans.splice(Math.floor(Math.random() * spans.length), 1)[0];
          sp.classList.add("lit");
          (function (n) { shimmerOff.push(setTimeout(function () { n.classList.remove("lit"); }, 1100 + Math.random() * 700)); })(sp);
        }
      }
      scheduleShimmer();
    }, 900 + Math.random() * 600);
  }
  function buildHintChars(text) {
    hint.setAttribute("aria-label", text);
    hint.textContent = "";
    for (var i = 0; i < text.length; i++) {
      var ch = text.charAt(i);
      if (/[A-Za-zА-Яа-яЁё]/.test(ch)) {
        var s = document.createElement("span");
        s.className = "sh-ch"; s.setAttribute("aria-hidden", "true"); s.textContent = ch;
        hint.appendChild(s);
      } else hint.appendChild(document.createTextNode(ch));
    }
  }
  function updateHint() {
    if (!hint) return;
    var ru = isRu(), dragging = !!(moon && moon.classList.contains("dragging")), scrubbing = !!(today && today.classList.contains("scrubbing"));
    if (dragging || scrubbing) hasDragged = true;
    hint.classList.toggle("used", hasDragged);
    if (dragging || scrubbing) {
      clearShimmer(); shimmerKey = ""; hint.removeAttribute("aria-label");
      hint.textContent = dragging ? (ru ? "Отпустите для возврата к сегодня" : "Release to return to today")
        : (ru ? "Возврат к сегодняшнему дню…" : "Returning to today…");
      return;
    }
    var idle = ru ? "← Потяните Луну влево или вправо →" : "← Swipe the Moon left or right →";
    if (shimmerKey !== idle) { clearShimmer(); shimmerKey = idle; buildHintChars(idle); }
    scheduleShimmer();
  }
  if (typeof MutationObserver === "function") {
    new MutationObserver(function () { updateHint(); syncSettingsLang(); }).observe(document.documentElement, { attributes: true, attributeFilter: ["lang"] });
    var dragObs = new MutationObserver(updateHint);
    if (today) dragObs.observe(today, { attributes: true, attributeFilter: ["class"] });
    if (moon) dragObs.observe(moon, { attributes: true, attributeFilter: ["class"] });
  }
  if (reduceMQ && reduceMQ.addEventListener) {
    reduceMQ.addEventListener("change", function () { if (isReducedMotion()) clearShimmer(); else scheduleShimmer(); });
  }
  function syncPaused(force) {
    if (!document.body) return;
    var paused = typeof force === "boolean" ? force : !!document.hidden;
    document.body.classList.toggle("paused", paused);
    if (paused) clearShimmer(); else scheduleShimmer();
  }
  document.addEventListener("visibilitychange", function () { syncPaused(); });
  window.addEventListener("pagehide", function () { syncPaused(true); });
  window.addEventListener("pageshow", function () { syncPaused(false); });
  syncPaused();

  var bday = $("bday"), picker = $("bdayPicker"), pickBtn = $("bdayPickBtn");
  function pad2(n) { return (n < 10 ? "0" : "") + n; }

  function toIsoDate(val) {
    var s = (val || "").trim(), y, m, d;
    var iso = /^(\d{4})-(\d{2})-(\d{2})$/.exec(s);
    if (iso) { y = +iso[1]; m = +iso[2]; d = +iso[3]; }
    else {
      var ru = /^(\d{1,2})[-./](\d{1,2})[-./](\d{4})$/.exec(s);
      if (!ru) return "";
      d = +ru[1]; m = +ru[2]; y = +ru[3];
    }
    if (y < 1900 || y > 2100 || m < 1 || m > 12 || d < 1 || d > 31) return "";
    var dt = new Date(y, m - 1, d, 12, 0, 0);
    if (dt.getFullYear() !== y || dt.getMonth() !== m - 1 || dt.getDate() !== d) return "";
    return y + "-" + pad2(m) + "-" + pad2(d);
  }

  function syncPicker() {
    if (bday && picker) picker.value = toIsoDate(bday.value);
  }

  if (bday) {
    bday.addEventListener("input", function (e) {
      var val = bday.value;
      if (isRu() && val.indexOf(".") === -1 && val.indexOf("/") === -1) {
        if (val.slice(-2) === "--") {
          bday.value = val.slice(0, -1);
        } else if (!(e.inputType && e.inputType.indexOf("delete") === 0) && !/-$/.test(val)) {
          var parts = val.split("-");
          if (parts.length === 1 || (parts.length >= 2 && parts[0].length === 2 && (parts[1].length >= 2 || parts.length === 2))) {
            var dig = val.replace(/\D/g, "").slice(0, 8);
            if (dig.length > 4) bday.value = dig.slice(0, 2) + "-" + dig.slice(2, 4) + "-" + dig.slice(4);
            else if (dig.length > 2) bday.value = dig.slice(0, 2) + "-" + dig.slice(2);
            else if (dig.length === 2 && val === dig) bday.value = dig + "-";
          }
        }
      }
      syncPicker();
    });
    bday.addEventListener("change", syncPicker);
  }

  if (pickBtn && picker) {
    pickBtn.addEventListener("click", function () {
      syncPicker();
      if (typeof picker.showPicker === "function") {
        try { picker.showPicker(); return; } catch (err) {}
      }
      picker.focus();
      picker.click();
    });
    picker.addEventListener("change", function () {
      if (!bday || !picker.value) return;
      var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(picker.value);
      if (!m) return;
      bday.value = isRu() ? m[3] + "-" + m[2] + "-" + m[1] : picker.value;
    });
  }

  var aboutToggle = $("aboutToggle"), aboutBody = $("aboutBody");
  if (aboutToggle && aboutBody) {
    aboutToggle.addEventListener("click", function () {
      var open = aboutBody.hidden;
      aboutBody.hidden = !open;
      aboutToggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
  }
  var SHARE_URL = "https://github.com/VKunomas/moon-cover/releases/latest";
  var shareBtn = $("shareBtn"), shareStatus = $("shareStatus"), shareTimer = null;
  function shareStr(key, ruText, enText) {
    if (window.MoonApp && typeof window.MoonApp.t === "function") {
      var val = window.MoonApp.t(key);
      if (val) return val;
    }
    return isRu() ? ruText : enText;
  }
  function showShareStatus(msg) {
    if (!shareStatus) return;
    shareStatus.textContent = msg; shareStatus.hidden = false;
    if (shareTimer) clearTimeout(shareTimer);
    shareTimer = setTimeout(function () { shareStatus.hidden = true; shareStatus.textContent = ""; shareTimer = null; }, 2500);
  }
  function legacyCopy(value) {
    var ta = document.createElement("textarea");
    ta.value = value; ta.setAttribute("readonly", "");
    ta.style.cssText = "position:fixed;opacity:0;pointer-events:none";
    document.body.appendChild(ta); ta.select();
    try { document.execCommand("copy"); } catch (err) {}
    document.body.removeChild(ta);
  }
  function copyShareText(fullText, copiedMsg) {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
      navigator.clipboard.writeText(fullText).then(function () { showShareStatus(copiedMsg); },
        function () { legacyCopy(fullText); showShareStatus(copiedMsg); });
      return;
    }
    legacyCopy(fullText); showShareStatus(copiedMsg);
  }
  if (shareBtn) {
    shareBtn.addEventListener("click", function () {
      var title = shareStr("brand", "Лунный календарь", "Moon Calendar");
      var text = shareStr("shareText",
        "Лунный календарь — фазы Луны, календарь на месяц и Луна в день рождения. Работает без интернета.",
        "Moon Calendar — lunar phases, monthly calendar, and the Moon on your birthday. Works offline.");
      var copiedMsg = shareStr("shareCopied", "Ссылка скопирована", "Link copied");
      var fullText = text + "\n" + SHARE_URL;
      if (window.MoonNative && typeof window.MoonNative.share === "function") { window.MoonNative.share(title, fullText); return; }
      if (typeof navigator.share === "function") {
        navigator.share({ title: title, text: text, url: SHARE_URL }).catch(function (err) {
          if (!err || err.name !== "AbortError") copyShareText(fullText, copiedMsg);
        });
        return;
      }
      copyShareText(fullText, copiedMsg);
    });
  }

  var settingsBtn = $("settingsBtn"), settingsPanel = $("settingsPanel");
  var autoToggle = $("autoUpdateToggle"), checkBtn = $("checkUpdateBtn");
  var appVerEl = $("appVersion"), updateStatus = $("updateStatus"), updateDot = $("updateDot");
  var updateDlBtn = $("updateDownloadBtn"), updateBanner = $("updateBanner");
  var updateBannerText = $("updateBannerText"), updateBannerBtn = $("updateBannerBtn"), updateBannerClose = $("updateBannerClose");
  var lastUpState = {}, bannerDismissed = false;

  function setSettingsOpen(open) {
    if (!settingsBtn || !settingsPanel) return;
    settingsPanel.hidden = !open;
    settingsBtn.setAttribute("aria-expanded", open ? "true" : "false");
  }
  function syncSettingsLang() {
    var lbl = shareStr("settings", "Настройки", "Settings");
    if (settingsBtn) settingsBtn.setAttribute("aria-label", lbl);
    if (settingsPanel) settingsPanel.setAttribute("aria-label", lbl);
    if (lastUpState && lastUpState.status) applyUpdateState(lastUpState);
  }
  var STATUS_MSG = {
    checking: ["checking", "Проверяю…", "Checking…"],
    up_to_date: ["upToDate", "У вас актуальная версия", "You are up to date"],
    offline: ["updateOffline", "Нет связи для проверки", "Offline — cannot check"],
    web: ["webVersionNote", "Свежие релизы на GitHub", "Latest releases on GitHub"]
  };
  function applyUpdateState(st) {
    lastUpState = st || {};
    var avail = !!(lastUpState.available || lastUpState.status === "available");
    var verTag = lastUpState.latestVersion ? " v" + lastUpState.latestVersion : "";
    if (appVerEl && lastUpState.version) appVerEl.textContent = "v" + lastUpState.version;
    if (autoToggle && typeof lastUpState.autoCheck === "boolean") autoToggle.checked = lastUpState.autoCheck;
    if (updateDot) updateDot.hidden = !avail;
    if (updateDlBtn) updateDlBtn.hidden = !avail;
    if (updateStatus) {
      updateStatus.classList.toggle("avail", avail);
      var m = STATUS_MSG[lastUpState.status];
      updateStatus.textContent = avail
        ? shareStr("updateAvailable", "Доступно обновление", "Update available") + verTag
        : (m ? shareStr(m[0], m[1], m[2]) : "");
    }
    if (updateBanner) {
      if (avail && !bannerDismissed) {
        if (updateBannerText) updateBannerText.textContent = shareStr("updateAvailable", "Доступно обновление", "Update available") + verTag;
        updateBanner.hidden = false;
      } else if (!avail) updateBanner.hidden = true;
    }
  }
  window.MoonUpdates = { onState: applyUpdateState };

  if (settingsBtn && settingsPanel) {
    settingsBtn.addEventListener("click", function (e) { e.stopPropagation(); setSettingsOpen(settingsPanel.hidden); });
    document.addEventListener("click", function (e) {
      if (!settingsPanel.hidden && !settingsPanel.contains(e.target) && !settingsBtn.contains(e.target)) setSettingsOpen(false);
    });
    document.addEventListener("keydown", function (e) { if (e.key === "Escape" && !settingsPanel.hidden) setSettingsOpen(false); });
  }
  if (autoToggle) {
    if (window.MoonNative && typeof window.MoonNative.getUpdateConfig === "function") {
      try { applyUpdateState(JSON.parse(window.MoonNative.getUpdateConfig())); } catch (err) {}
    } else {
      try { autoToggle.checked = localStorage.getItem("moonAutoUpdate") !== "0"; } catch (err) {}
    }
    autoToggle.addEventListener("change", function () {
      var on = !!autoToggle.checked;
      try { localStorage.setItem("moonAutoUpdate", on ? "1" : "0"); } catch (err) {}
      if (window.MoonNative && typeof window.MoonNative.setAutoUpdateCheck === "function") window.MoonNative.setAutoUpdateCheck(on);
    });
  }
  function openReleasePage() {
    if (window.MoonNative && typeof window.MoonNative.openReleases === "function") window.MoonNative.openReleases();
    else window.open(SHARE_URL, "_blank", "noopener");
  }
  if (checkBtn) {
    checkBtn.addEventListener("click", function () {
      if (window.MoonNative && typeof window.MoonNative.checkUpdatesNow === "function") {
        applyUpdateState({ version: lastUpState.version, autoCheck: lastUpState.autoCheck, status: "checking" });
        window.MoonNative.checkUpdatesNow();
      } else {
        openReleasePage();
        applyUpdateState({ status: "web" });
      }
    });
  }
  if (updateDlBtn) updateDlBtn.addEventListener("click", openReleasePage);
  if (updateBannerBtn) updateBannerBtn.addEventListener("click", openReleasePage);
  if (updateBannerClose && updateBanner) {
    updateBannerClose.addEventListener("click", function () { bannerDismissed = true; updateBanner.hidden = true; });
  }
  var repoLink = $("repoLink");
  if (repoLink) {
    repoLink.addEventListener("click", function (e) {
      if (window.MoonNative && typeof window.MoonNative.openRepo === "function") {
        e.preventDefault();
        window.MoonNative.openRepo();
      }
    });
  }
  updateHint();
  syncSettingsLang();
})();
