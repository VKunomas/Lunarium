/* Monthly calendar grid and the occasional soft glow of a random small moon. */
(function () {
  "use strict";
  var M = window.MoonCalc;
  function $(id) { return document.getElementById(id); }
  var SVGNS = "http://www.w3.org/2000/svg";
  var view = new Date(); view = new Date(view.getFullYear(), view.getMonth(), 1);
  var scrubKey = null; // highlighted scrubbed day while dragging the big Moon
  var selectedKey = null; // tapped/inspected calendar day

  function localDayKey(d) { return d.getFullYear() + "-" + d.getMonth() + "-" + d.getDate(); }

  function quarterMarks(year, month) {
    var marks = {};
    var start = new Date(year, month, 1), end = new Date(year, month + 1, 1);
    for (var q = 0; q < 4; q++) {
      var cursor = new Date(start.getTime() - 2 * 86400000);
      for (var i = 0; i < 3; i++) {
        var ev = M.nextPhase(cursor, q, true);
        if (!ev || ev >= end) break;
        if (ev >= start) marks[localDayKey(ev)] = q;
        cursor = new Date(ev.getTime() + 60000);
      }
    }
    return marks;
  }

  function render() {
    var A = window.MoonApp;
    var y = view.getFullYear(), m = view.getMonth();
    $("monthTitle").textContent = A.fmtDate(view, { month: "long", year: "numeric" });
    var wd = $("weekdays"); wd.innerHTML = "";
    A.t("wd").forEach(function (w) { var e = document.createElement("div"); e.textContent = w; wd.appendChild(e); });
    var days = $("days"); days.innerHTML = "";
    var offset = (new Date(y, m, 1).getDay() + 6) % 7;
    for (var i = 0; i < offset; i++) { var e0 = document.createElement("div"); e0.className = "day empty"; days.appendChild(e0); }
    var n = new Date(y, m + 1, 0).getDate();
    var marks = quarterMarks(y, m);
    var now = new Date(), todayKey = localDayKey(now);
    var selectedCell = null;
    for (var dnum = 1; dnum <= n; dnum++) {
      var noon = new Date(y, m, dnum, 12, 0, 0);
      var inf = M.info(noon);
      var key = localDayKey(noon);
      var cell = document.createElement("div");
      var isSel = key === selectedKey;
      cell.className = "day" +
        (scrubKey ? (key === scrubKey ? " scrub" : "") : (key === todayKey ? " today" : "")) +
        (isSel ? " selected" : "");
      cell.dataset.key = key;
      cell.dataset.ts = String(noon.getTime());
      var num = document.createElement("span"); num.className = "n"; num.textContent = dnum; cell.appendChild(num);
      var svg = document.createElementNS(SVGNS, "svg");
      svg.setAttribute("viewBox", "0 0 220 220"); svg.setAttribute("class", "moon");
      window.MoonDraw.drawMoon(svg, inf.phase, inf.illum);
      var dateStr = A.fmtShortDate ? A.fmtShortDate(noon) : A.fmtDate(noon, { day: "numeric", month: "long" });
      var label = dateStr + ": " + A.t("phases")[inf.nameIndex] + ", " + A.pct(inf.illum);
      svg.setAttribute("aria-label", label);
      var mk = marks[key];
      if (mk !== undefined) label += " — " + A.t("quarters")[mk];
      cell.title = label;
      cell.dataset.detail = label;
      cell.setAttribute("role", "button");
      cell.setAttribute("tabindex", "0");
      cell.setAttribute("aria-pressed", isSel ? "true" : "false");
      if (isSel) selectedCell = cell;
      cell.appendChild(svg);
      if (mk !== undefined) { var s = document.createElement("i"); s.className = "mk mk-" + mk; cell.appendChild(s); }
      days.appendChild(cell);
    }
    syncDetail(selectedCell);
  }

  function syncDetail(cell) {
    var detail = $("dayDetail");
    if (!detail) return;
    if (cell) {
      detail.textContent = cell.dataset.detail || "";
      detail.hidden = false;
    } else {
      detail.textContent = "";
      detail.hidden = true;
    }
  }

  function selectCell(cell) {
    if (!cell || cell.classList.contains("empty")) return;
    var key = cell.dataset.key;
    selectedKey = selectedKey === key ? null : key;
    var found = null;
    Array.prototype.forEach.call($("days").querySelectorAll(".day:not(.empty)"), function (c) {
      var active = c.dataset.key === selectedKey;
      c.classList.toggle("selected", active);
      c.setAttribute("aria-pressed", active ? "true" : "false");
      if (active) found = c;
    });
    syncDetail(found);
    if (window.MoonApp && window.MoonApp.previewDate) {
      if (found) window.MoonApp.previewDate(new Date(+found.dataset.ts), 3000);
      else window.MoonApp.previewDate(null, 0);
    }
  }

  function showMonthOf(d) {
    if (d.getFullYear() !== view.getFullYear() || d.getMonth() !== view.getMonth()) {
      view = new Date(d.getFullYear(), d.getMonth(), 1);
      return true;
    }
    return false;
  }

  // Highlight the scrubbed day instead of today (switching month if needed).
  function setScrub(date) {
    var key = date ? localDayKey(date) : null;
    var changedMonth = date ? showMonthOf(date) : false;
    if (key === scrubKey && !changedMonth) return;
    scrubKey = key;
    if (changedMonth) { render(); return; }
    Array.prototype.forEach.call(document.querySelectorAll("#days .day:not(.empty)"), function (c) {
      var k = c.dataset.key;
      c.classList.toggle("scrub", !!scrubKey && k === scrubKey);
      c.classList.toggle("today", !scrubKey && k === localDayKey(new Date()));
    });
  }

  function goToday() {
    var n = new Date();
    var changed = showMonthOf(n);
    scrubKey = null;
    selectedKey = null;
    syncDetail(null);
    if (changed) render();
    else setScrub(null), render();
  }

  $("prevMonth").addEventListener("click", function () { view = new Date(view.getFullYear(), view.getMonth() - 1, 1); render(); });
  $("nextMonth").addEventListener("click", function () { view = new Date(view.getFullYear(), view.getMonth() + 1, 1); render(); });
  $("curMonth").addEventListener("click", function () { var n = new Date(); view = new Date(n.getFullYear(), n.getMonth(), 1); render(); });
  $("days").addEventListener("click", function (e) {
    var cell = e.target.closest(".day:not(.empty)");
    if (cell) selectCell(cell);
  });
  $("days").addEventListener("keydown", function (e) {
    if (e.key !== "Enter" && e.key !== " ") return;
    var cell = e.target.closest(".day:not(.empty)");
    if (!cell) return;
    e.preventDefault();
    selectCell(cell);
  });

  // Every random 5-8 s, one random day cell's small moon softly glows and
  // scales to ~1.15 over 2 s (no spin).
  var lastPop = null, popTimer = null;
  function popRandomDay() {
    if (!window.MoonSky.reduced() && !document.hidden) {
      var cells = Array.prototype.filter.call(document.querySelectorAll("#days .day:not(.empty) .moon"), function (m) {
        return !m.classList.contains("pop");
      });
      if (cells.length) {
        var pick = cells[Math.floor(Math.random() * cells.length)];
        if (cells.length > 1 && pick === lastPop) pick = cells[(cells.indexOf(pick) + 1) % cells.length];
        lastPop = pick;
        pick.classList.add("pop");
        setTimeout(function () { pick.classList.remove("pop"); }, 2050);
      }
    }
    popTimer = setTimeout(popRandomDay, 5000 + Math.random() * 3000);
  }

  window.MoonCalendar = {
    render: render, setScrub: setScrub, goToday: goToday,
    startGlow: function () { popTimer = setTimeout(popRandomDay, 5000 + Math.random() * 3000); }
  };
})();
