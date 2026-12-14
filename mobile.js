/* Mobile touch affordances and WebView lifecycle ergonomics (T-03) */
(function () {
  "use strict";
  function $(id) { return document.getElementById(id); }

  var hint = $("swipeHint");
  var today = $("today");
  var moon = $("photoMoon");
  var hasDragged = false;

  function isRu() {
    return (document.documentElement.lang || "ru").toLowerCase().indexOf("ru") === 0;
  }

  function updateHint() {
    if (!hint) return;
    var ru = isRu();
    var dragging = !!(moon && moon.classList.contains("dragging"));
    var scrubbing = !!(today && today.classList.contains("scrubbing"));
    if (dragging || scrubbing) hasDragged = true;
    hint.classList.toggle("used", hasDragged);
    if (dragging) {
      hint.textContent = ru
        ? "Отпустите для возврата к сегодня"
        : "Release to return to today";
    } else if (scrubbing) {
      hint.textContent = ru
        ? "Возврат к сегодняшнему дню…"
        : "Returning to today…";
    } else {
      hint.textContent = ru
        ? "← Потяните Луну влево или вправо →"
        : "← Swipe the Moon left or right →";
    }
  }

  if (typeof MutationObserver === "function") {
    var langObs = new MutationObserver(updateHint);
    langObs.observe(document.documentElement, { attributes: true, attributeFilter: ["lang"] });

    var dragObs = new MutationObserver(updateHint);
    if (today) dragObs.observe(today, { attributes: true, attributeFilter: ["class"] });
    if (moon) dragObs.observe(moon, { attributes: true, attributeFilter: ["class"] });
  }
  updateHint();

  function syncPaused(force) {
    if (!document.body) return;
    var paused = typeof force === "boolean" ? force : !!document.hidden;
    document.body.classList.toggle("paused", paused);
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
})();
