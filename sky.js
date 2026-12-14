/* Background starfield with visible twinkling, and meteors. */
(function () {
  "use strict";
  var reduceMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)");
  function reduced() { return !!(reduceMotion && reduceMotion.matches); }

  // The v2 CSS starfield, recreated as DOM dots (same positions, sizes,
  // colours and tile offsets). Stars stay behind the content (.sky z-index -1).
  var sky = document.querySelector(".sky");
  var stars = [];
  var LAYERS = [
    { tile: 400, alpha: 0.55, pts: [[20, 30, 1, "#fff"], [140, 80, 1, "#cfd8ff"], [230, 160, 1.5, "#fff"],
      [310, 40, 1, "#dfe6ff"], [90, 220, 1, "#fff"], [360, 260, 1.5, "#fff"], [40, 330, 1, "#cfd8ff"], [270, 350, 1, "#fff"]] },
    { tile: 290, alpha: 0.35, pts: [[60, 120, 1, "#fff"], [180, 260, 1, "#e8ecff"], [250, 60, 2, "rgba(255,255,255,.9)"],
      [120, 40, 1, "#fff"]] }
  ];

  // A star is "visible" if it is on screen and not hidden behind a card/header.
  function isVisible(x, y) {
    if (x < 0 || y < 0 || x > window.innerWidth || y > window.innerHeight) return false;
    var el = document.elementFromPoint(x, y);
    if (!el) return false;
    return !el.closest(".card, .top, footer, button");
  }

  function buildStars() {
    stars.forEach(function (s) { s.el.parentNode && s.el.parentNode.removeChild(s.el); });
    stars = [];
    var W = window.innerWidth + 60, H = Math.max(window.innerHeight, document.documentElement.scrollHeight) + 60;
    LAYERS.forEach(function (L) {
      for (var ty = -1; ty * L.tile - 50 < H; ty++) {
        for (var tx = -1; tx * L.tile - 50 < W; tx++) {
          L.pts.forEach(function (p) {
            var x = tx * L.tile + p[0] - 50, y = ty * L.tile + p[1] - 50;
            if (x < -10 || y < -10) return;
            var el = document.createElement("i");
            el.className = "star";
            var sz = p[2] * 2; // radial-gradient radius -> diameter
            el.style.cssText = "left:" + (x - p[2]) + "px;top:" + (y - p[2]) + "px;width:" + sz + "px;height:" + sz +
              "px;background:" + p[3] + ";opacity:" + L.alpha + ";--so:" + L.alpha;
            sky.appendChild(el);
            stars.push({ el: el, x: x, y: y, r: p[2], base: L.alpha, busy: false });
          });
        }
      }
    });
    sky.classList.add("stars-dom");
  }

  var twinkleTimer = null, activeTwinkles = 0;
  function twinkleOne() {
    if (reduced() || document.hidden || !stars.length) return;
    // prefer brighter / larger stars that are actually visible on screen
    var free = stars.filter(function (s) { return !s.busy && s.base >= 0.5 && isVisible(s.x, s.y); });
    if (!free.length) free = stars.filter(function (s) { return !s.busy && isVisible(s.x, s.y); });
    if (!free.length) return;
    var s = free[Math.floor(Math.random() * free.length)];
    s.busy = true; activeTwinkles++;
    var period = 4000 + Math.random() * 2000;       // 4-6 s per cycle
    var cycles = Math.random() < 0.5 ? 1 : 2;
    s.el.style.animation = "twinkle " + Math.round(period) + "ms ease-in-out " + cycles;
    setTimeout(function () {
      s.el.style.animation = ""; s.busy = false; activeTwinkles--;
    }, period * cycles + 60);
  }
  function twinkleLoop() {
    if (twinkleTimer) clearTimeout(twinkleTimer);
    if (reduced()) return;
    var target = 4 + (Math.random() < 0.5 ? 1 : 0);   // 4-5 at a time, overlapping
    for (var g = 0; activeTwinkles < target && g < 5; g++) twinkleOne();
    twinkleTimer = setTimeout(twinkleLoop, 250 + Math.random() * 350);
  }

  // Meteors: fixed full-viewport canvas above content, pointer-events none.
  var meteorCanvas = null, mctx = null, meteors = [], meteorRAF = 0, burstTimer = null;
  var DPR = 1;
  function setupMeteors() {
    meteorCanvas = document.createElement("canvas");
    meteorCanvas.className = "meteors";
    meteorCanvas.setAttribute("aria-hidden", "true");
    document.body.appendChild(meteorCanvas);
    mctx = meteorCanvas.getContext("2d");
    sizeMeteors();
  }
  function sizeMeteors() {
    if (!meteorCanvas) return;
    DPR = Math.min(window.devicePixelRatio || 1, 2);
    meteorCanvas.width = Math.round(window.innerWidth * DPR);
    meteorCanvas.height = Math.round(window.innerHeight * DPR);
  }
  function spawnMeteor(crossOverride) {
    var W = window.innerWidth, H = window.innerHeight;
    var ang = (45 + (Math.random() * 24 - 12)) * Math.PI / 180; // down-left, jitter ±12°
    var dx = -Math.cos(ang), dy = Math.sin(ang);
    var sx, sy;
    if (Math.random() < 0.5) { sx = Math.random() * W; sy = -10; }       // top edge
    else { sx = W + 10; sy = Math.random() * H; }                        // right edge
    var tLeft = dx < 0 ? (sx + 40) / -dx : Infinity;
    var tBottom = (H + 40 - sy) / dy;
    var dist = Math.min(tLeft, tBottom);
    var diag = Math.sqrt(W * W + H * H);
    var cross = crossOverride || (0.5 + Math.random() * 2.0);   // 0.5-2.5 s for a full-diagonal crossing
    // variety: faint .. bright; tail length ~3x range; width variety
    var bright = 0.08 + Math.pow(Math.random(), 1.2) * 0.92;   // barely visible .. bright
    var glow = bright > 0.85 && Math.random() < 0.7;  // occasional bright meteor with a glow
    if (glow) bright = 1;
    meteors.push({
      x: sx, y: sy, dx: dx, dy: dy, dist: dist, travelled: 0,
      speed: diag / cross,
      tail: (0.06 + Math.random() * 0.18) * diag * (glow ? 1.25 : 1),   // ~3x range
      bright: bright,
      width: (0.7 + Math.random() * 1.9) * (glow ? 1.3 : 1),
      glow: glow
    });
  }
  function drawMeteors(ts) {
    meteorRAF = 0;
    if (!mctx) return;
    var now = ts || performance.now();
    var dt = drawMeteors.last ? Math.min(0.05, (now - drawMeteors.last) / 1000) : 0.016;
    drawMeteors.last = now;
    var W = window.innerWidth, H = window.innerHeight;
    mctx.setTransform(DPR, 0, 0, DPR, 0, 0);
    mctx.clearRect(0, 0, W, H);
    meteors = meteors.filter(function (m) { return m.travelled - m.tail < m.dist + 60; });
    meteors.forEach(function (m) {
      m.travelled += m.speed * dt;
      var headD = Math.min(m.travelled, m.dist + 40);
      var tailD = Math.max(0, Math.min(m.travelled, m.dist + 40) - m.tail);
      var hx = m.x + m.dx * headD, hy = m.y + m.dy * headD;
      var tx = m.x + m.dx * tailD, ty = m.y + m.dy * tailD;
      var fade = 1;
      if (m.travelled > m.dist) fade = Math.max(0, 1 - (m.travelled - m.dist) / m.tail);
      if (m.glow) {
        mctx.save();
        mctx.shadowColor = "rgba(190,210,255," + (0.9 * fade).toFixed(3) + ")";
        mctx.shadowBlur = 14;
      }
      var g = mctx.createLinearGradient(tx, ty, hx, hy);
      g.addColorStop(0, "rgba(200,215,255,0)");
      g.addColorStop(0.7, "rgba(215,225,255," + (0.35 * m.bright * fade).toFixed(3) + ")");
      g.addColorStop(1, "rgba(255,255,255," + (0.95 * m.bright * fade).toFixed(3) + ")");
      mctx.strokeStyle = g;
      mctx.lineWidth = m.width;
      mctx.lineCap = "round";
      mctx.beginPath(); mctx.moveTo(tx, ty); mctx.lineTo(hx, hy); mctx.stroke();
      if (m.glow) mctx.restore();
      if (m.travelled <= m.dist + 10) {
        var hr = m.width * (m.glow ? 6 : 3.5);
        var rg = mctx.createRadialGradient(hx, hy, 0, hx, hy, hr);
        rg.addColorStop(0, "rgba(255,255,255," + (0.9 * m.bright * fade).toFixed(3) + ")");
        rg.addColorStop(1, "rgba(200,215,255,0)");
        mctx.fillStyle = rg;
        mctx.beginPath(); mctx.arc(hx, hy, hr, 0, Math.PI * 2); mctx.fill();
      }
    });
    if (meteors.length && !document.hidden && !reduced()) meteorRAF = requestAnimationFrame(drawMeteors);
    else { drawMeteors.last = 0; if (!meteors.length) mctx.clearRect(0, 0, W, H); }
  }
  function startMeteorAnim() {
    if (!meteorRAF && meteors.length) { drawMeteors.last = 0; meteorRAF = requestAnimationFrame(drawMeteors); }
  }
  function burst() {
    burstTimer = null;
    if (!reduced() && !document.hidden) {
      var n = 2 + (Math.random() < 0.5 ? 1 : 0);
      // v5e: each meteor in a burst gets its own speed band, so siblings are
      // clearly different. Crossing time 0.5-2.5 s is split into n bands
      // (shuffled); speed ~ 1/cross, overall range unchanged.
      // bands of crossing time (s): n=2 -> fast 0.5-0.95 / slow 1.55-2.5;
      // n=3 -> fast 0.5-0.8 / medium 1.05-1.45 / slow 1.8-2.5.
      // Even the closest pair across neighbouring bands is >=1.5x apart in speed
      // for the outer bands, and fastest vs slowest is always >= ~1.6x.
      var ranges = n === 2 ? [[0.5, 0.95], [1.55, 2.5]] : [[0.5, 0.8], [1.05, 1.45], [1.8, 2.5]];
      var bands = [];
      for (var b = 0; b < n; b++) bands.push(b);
      for (var q = bands.length - 1; q > 0; q--) { var r = Math.floor(Math.random() * (q + 1)); var tmp = bands[q]; bands[q] = bands[r]; bands[r] = tmp; }
      var delay = 0;
      for (var i = 0; i < n; i++) {
        (function (d, bi) { setTimeout(function () {
          if (!reduced() && !document.hidden) {
            var rg = ranges[bi];
            spawnMeteor(rg[0] + Math.random() * (rg[1] - rg[0]));
            startMeteorAnim();
          }
        }, d); })(delay, bands[i]);
        delay += 100 + Math.random() * 400;           // 0.1-0.5 s between meteors
      }
    }
    scheduleBurst(false);
  }
  function scheduleBurst(first) {
    if (burstTimer) clearTimeout(burstTimer);
    if (reduced()) return;
    var wait = first ? 2500 + Math.random() * 3000 : 5000 + Math.random() * 5000; // 5-10 s between bursts
    burstTimer = setTimeout(burst, wait);
  }


  // Satellite: a recognizable Sputnik-1 — shiny metallic sphere (~20-26 px,
  // x0.8 on mobile) with 4 long thin swept-back antennas trailing behind —
  // crossing left-to-right on a gentle arc in the upper ~60% of the screen,
  // in 15-25 s, every random 40-90 s (first one 10-20 s after load).
  // Lives inside .sky, so it stays behind the cards like the stars.
  var satEl = null, satRAF = 0, satTimer = null, satState = null;
  var SPK_CX = 128, SPK_CY = 60, SPK_R = 12, SPK_VBW = 170, SPK_VBH = 120;

  // Sputnik-1 antennas as 3D vectors. Real craft: sphere 58 cm, four whips in
  // two pairs (2.4 m and 2.9 m) on the front hemisphere, each 35 deg from the
  // longitudinal axis, ~90 deg apart around it (a cone / X in 3D).
  // Model frame: +x forward (direction of motion), +y down on screen, +z toward viewer.
  // Lengths are drawn at ~60% of true scale so the craft stays compact on screen,
  // keeping the 2.4 : 2.9 ratio.
  var SPK_ANT = (function () {
    var D = 2 * SPK_R, k = 0.6, sweep = 35 * Math.PI / 180, beta = 50 * Math.PI / 180;
    var list = [];
    for (var i = 0; i < 4; i++) {
      var phi = (45 + 90 * i) * Math.PI / 180;          // azimuth around the roll axis
      var len = ((i % 2 === 0) ? 2.4 : 2.9) / 0.58 * D * k;
      list.push({
        base: [SPK_R * Math.cos(beta), SPK_R * Math.sin(beta) * Math.cos(phi), SPK_R * Math.sin(beta) * Math.sin(phi)],
        dir: [-Math.cos(sweep), Math.sin(sweep) * Math.cos(phi), Math.sin(sweep) * Math.sin(phi)],
        len: len
      });
    }
    return list;
  })();
  // v5e: the Sputnik is painted on a small <canvas> (ball, 3D antennas with
  // depth cue, highlight, glint, flash). Canvas painting never touches DOM
  // layout; the element itself is only moved with translate3d + rotate.
  var satCanvas = null, sctx = null, satPad = 24, satDpr = 1;
  function setupSatCanvas(scale) {
    satDpr = Math.min(window.devicePixelRatio || 1, 3);
    var w = (SPK_VBW + 2 * satPad) * scale, h = (SPK_VBH + 2 * satPad) * scale;
    satEl.style.width = w + "px";
    satEl.style.height = h + "px";
    satCanvas.style.width = w + "px";
    satCanvas.style.height = h + "px";
    satCanvas.width = Math.round(w * satDpr);
    satCanvas.height = Math.round(h * satDpr);
  }
  function strokeRun(pts, color, width, opacity) {
    if (pts.length < 2) return;
    sctx.strokeStyle = color;
    sctx.lineWidth = width;
    sctx.globalAlpha = opacity;
    sctx.beginPath();
    sctx.moveTo(pts[0].x, pts[0].y);
    for (var i = 1; i < pts.length; i++) sctx.lineTo(pts[i].x, pts[i].y);
    sctx.stroke();
    sctx.globalAlpha = 1;
  }
  function antennaRuns(rho) {
    var cr = Math.cos(rho), sr = Math.sin(rho);
    var back = [], front = [];
    SPK_ANT.forEach(function (a) {
      var N = 28, pts = [];
      for (var j = 0; j <= N; j++) {
        var t = a.len * j / N;
        var x = a.base[0] + a.dir[0] * t, y = a.base[1] + a.dir[1] * t, z = a.base[2] + a.dir[2] * t;
        var y2 = y * cr - z * sr, z2 = y * sr + z * cr;
        pts.push({ x: SPK_CX + x, y: SPK_CY + y2, z: z2 });
      }
      var runs = [], cur = null;
      for (var j2 = 0; j2 < pts.length; j2++) {
        var p = pts[j2];
        var inside = (p.x - SPK_CX) * (p.x - SPK_CX) + (p.y - SPK_CY) * (p.y - SPK_CY) < SPK_R * SPK_R;
        var isBack = p.z < 0 && inside;
        if (!cur || cur.back !== isBack) {
          var nr = { back: isBack, pts: [] };
          if (cur) nr.pts.push(cur.pts[cur.pts.length - 1]);
          runs.push(nr); cur = nr;
        }
        cur.pts.push(p);
      }
      runs.forEach(function (r) {
        if (r.pts.length < 2) return;
        var zAvg = r.pts.reduce(function (acc, q) { return acc + q.z; }, 0) / r.pts.length;
        var depth = Math.max(-1, Math.min(1, zAvg / (SPK_R * 1.6)));
        if (r.back) {
          back.push({ pts: r.pts, color: "#7d8696", width: 0.9, opacity: 0.7 });
        } else {
          var lum = Math.round(200 + 40 * depth), op = 0.78 + 0.2 * (depth + 1) / 2;
          var col = "rgb(" + lum + "," + (lum + 4) + "," + Math.min(255, lum + 14) + ")";
          var item = { pts: r.pts, color: col, width: 1.0 + 0.15 * depth, opacity: op };
          if (zAvg < 0) back.push(item); else front.push(item);
        }
      });
    });
    return { back: back, front: front };
  }
  function drawSputnik(rho, angDeg) {
    if (!sctx) return;
    var sc = satState.scale;
    var k = sc * satDpr;
    sctx.setTransform(1, 0, 0, 1, 0, 0);
    sctx.clearRect(0, 0, satCanvas.width, satCanvas.height);
    // viewBox coords -> canvas px, with padding; rotate around the sphere centre
    sctx.setTransform(k, 0, 0, k, satPad * k, satPad * k);
    sctx.translate(SPK_CX, SPK_CY);
    sctx.rotate(angDeg * Math.PI / 180);
    sctx.translate(-SPK_CX, -SPK_CY);
    sctx.lineCap = "round";
    sctx.lineJoin = "round";
    var runs = antennaRuns(rho);
    runs.back.forEach(function (r) { strokeRun(r.pts, r.color, r.width, r.opacity); });
    // sphere body
    var gB = sctx.createRadialGradient(SPK_CX, SPK_CY, 0, SPK_CX, SPK_CY, 0.7 * 2 * SPK_R); // SVG r=70% of bbox diagonal (= bbox width)
    gB.addColorStop(0, "#c3cad7"); gB.addColorStop(0.6, "#8d97a8");
    gB.addColorStop(0.88, "#5f6879"); gB.addColorStop(1, "#454d5d");
    sctx.fillStyle = gB;
    sctx.beginPath(); sctx.arc(SPK_CX, SPK_CY, SPK_R, 0, Math.PI * 2); sctx.fill();
    sctx.strokeStyle = "rgba(40,46,60,.55)"; sctx.lineWidth = 0.6; sctx.stroke();
    // shade: gradient centre at 38%/32% of the bounding box, r 75%
    var bx = SPK_CX - SPK_R, by = SPK_CY - SPK_R, bw = 2 * SPK_R;
    var gS = sctx.createRadialGradient(bx + 0.38 * bw, by + 0.32 * bw, 0, bx + 0.38 * bw, by + 0.32 * bw, 0.75 * 2 * SPK_R); // SVG r=75% of bbox diagonal
    gS.addColorStop(0, "rgba(255,255,255,.75)"); gS.addColorStop(0.35, "rgba(230,235,243,.35)");
    gS.addColorStop(0.7, "rgba(109,119,137,0)"); gS.addColorStop(1, "rgba(32,38,58,.55)");
    sctx.fillStyle = gS;
    sctx.beginPath(); sctx.arc(SPK_CX, SPK_CY, SPK_R, 0, Math.PI * 2); sctx.fill();
    runs.front.forEach(function (r) { strokeRun(r.pts, r.color, r.width, r.opacity); });
    // highlights clipped to the ball
    var c = Math.cos(rho), sn = Math.sin(rho);
    var hx = 123.5 + 1.2 * sn, hy = 60 - 5.2 * c;
    var flash = Math.pow(Math.max(0, Math.cos(rho - 0.6)), 24);
    sctx.save();
    sctx.beginPath(); sctx.arc(SPK_CX, SPK_CY, 12.3, 0, Math.PI * 2); sctx.clip();
    sctx.save();
    sctx.translate(hx, hy - 0); // specular centred at (hx, hy); base centre (123.5, 55)
    sctx.translate(0, 0);
    sctx.rotate(-30 * Math.PI / 180);
    sctx.globalAlpha = 0.85 * (0.45 + 0.45 * Math.max(0, -sn * 0.3 + Math.abs(c) * 0.7));
    sctx.fillStyle = "#fff";
    sctx.beginPath(); sctx.ellipse(0, 0, 3.6, 2.4, 0, 0, Math.PI * 2); sctx.fill();
    sctx.restore();
    var gG = sctx.createRadialGradient(hx + 0.5, hy + 0.5, 0, hx + 0.5, hy + 0.5, 7);
    gG.addColorStop(0, "rgba(255,255,255,.95)"); gG.addColorStop(1, "rgba(255,255,255,0)");
    sctx.globalAlpha = 0.2 + 0.35 * Math.abs(c) + 0.45 * flash;
    sctx.fillStyle = gG;
    sctx.beginPath(); sctx.arc(hx + 0.5, hy + 0.5, 7, 0, Math.PI * 2); sctx.fill();
    sctx.globalAlpha = 1;
    if (flash > 0.002) {
      var dxf = hx - 124, dyf = hy - 55.5;
      sctx.globalAlpha = flash;
      sctx.fillStyle = "#fff";
      sctx.beginPath();
      [[124, 50.5], [125, 54.5], [129, 55.5], [125, 56.5], [124, 60.5], [123, 56.5], [119, 55.5], [123, 54.5]].forEach(function (pt, i) {
        if (i === 0) sctx.moveTo(pt[0] + dxf, pt[1] + dyf); else sctx.lineTo(pt[0] + dxf, pt[1] + dyf);
      });
      sctx.closePath(); sctx.fill();
      sctx.globalAlpha = 1;
    }
    sctx.restore();
  }

  function scheduleSatellite(first) {
    if (satTimer) clearTimeout(satTimer);
    if (reduced()) return;
    var wait = first ? 4000 + Math.random() * 3000 : 18000 + Math.random() * 10000;
    satTimer = setTimeout(startSatellite, wait);
  }
  function pickSatY(W, H) {
    var lanes = [], total = 0, i, j, y, x, el, score, w;
    for (i = 0; i < 7; i++) {
      y = H * (0.10 + (0.75 * i) / 6);
      score = 0;
      for (j = 0; j < 5; j++) {
        x = W * (0.15 + j * 0.175);
        el = document.elementFromPoint(x, y);
        if (!el || !el.closest(".card, .top, footer")) score++;
      }
      w = (score + 0.5) * (score + 0.5);
      lanes.push({ y: y, w: w });
      total += w;
    }
    var r = Math.random() * total;
    for (i = 0; i < lanes.length; i++) {
      r -= lanes[i].w;
      if (r <= 0) return lanes[i].y;
    }
    return H * 0.25;
  }
  function startSatellite() {
    satTimer = null;
    if (reduced() || document.hidden) { scheduleSatellite(false); return; }
    if (!satEl) {
      satEl = document.createElement("div");
      satEl.className = "satellite";
      satCanvas = document.createElement("canvas");
      satEl.appendChild(satCanvas);
      sctx = satCanvas.getContext("2d");
      sky.appendChild(satEl);
    }
    var W = window.innerWidth, H = window.innerHeight;
    var scale = (window.innerWidth < 600 ? 0.8 : 1) * (0.85 + Math.random() * 0.25); // sphere ~20-26 px
    var y0 = pickSatY(W, H);
    var dir = Math.random() < 0.5 ? 1 : -1;
    var bend = (Math.random() < 0.5 ? -1 : 1) * H * (0.04 + Math.random() * 0.08);
    setupSatCanvas(scale);
    satState = { t0: null, dur: (15 + Math.random() * 10) * 1000, W: W, y0: y0, dir: dir, bend: bend,
      slope: (Math.random() - 0.5) * 0.12, scale: scale, scroll0: window.scrollY || 0,
      roll: (6000 + Math.random() * 4000), rollPhase: Math.random() * Math.PI * 2 };
    satRAF = requestAnimationFrame(stepSatellite);
  }
  function satPos(k) {
    var span = satState.W + 260 * satState.scale;
    var x = satState.dir === 1
      ? (-110 * satState.scale + k * span)
      : (satState.W + 110 * satState.scale - k * span);
    var y = satState.y0 + satState.slope * (x - satState.W / 2) + satState.bend * Math.sin(Math.PI * k);
    return [x, y];
  }
  function stepSatellite(ts) {
    satRAF = 0;
    if (!satState) return;
    if (document.hidden) { satState.pausedAt = ts; return; }
    if (satState.t0 === null) satState.t0 = ts;
    var el = ts - satState.t0;
    var k = el / satState.dur;
    if (k >= 1) {
      satEl.style.opacity = "0"; satState = null;
      scheduleSatellite(false);
      return;
    }
    var p = satPos(k), q = satPos(Math.min(1, k + 0.002));
    var x = p[0], y = p[1];
    var dyScroll = (satState.scroll0 - (window.scrollY || 0)) * 0.35;
    // orient so the antennas trail opposite to the direction of motion
    var ang = Math.atan2(q[1] - y, q[0] - x) * 180 / Math.PI;
    var fade = Math.min(1, k / 0.05, (1 - k) / 0.05);
    // sphere centre in the padded canvas is at (SPK_CX + pad, SPK_CY + pad) * scale
    var sc = satState.scale;
    var ox = (SPK_CX + satPad) * sc, oy = (SPK_CY + satPad) * sc;
    satEl.style.transform = "translate3d(" + (x - ox) + "px," + (y + dyScroll - oy) + "px,0)";
    var op = (fade * 0.95).toFixed(3);
    if (satEl.style.opacity !== op) satEl.style.opacity = op;

    // slow roll about the axis along the direction of motion (period 6-10 s)
    var rho = satState.rollPhase + 2 * Math.PI * el / satState.roll;
    drawSputnik(rho, ang);
    satRAF = requestAnimationFrame(stepSatellite);
  }

  function init() {
    buildStars();
    setupMeteors();
    if (!reduced()) { twinkleLoop(); scheduleBurst(true); scheduleSatellite(true); }
  }
  var resizeTimer = null;
  window.addEventListener("resize", function () {
    clearTimeout(resizeTimer);
    resizeTimer = setTimeout(function () { buildStars(); sizeMeteors(); }, 200);
  });
  document.addEventListener("visibilitychange", function () {
    document.body.classList.toggle("paused", document.hidden);
    if (!document.hidden && !reduced()) {
      startMeteorAnim();
      if (!twinkleTimer) twinkleLoop();
      if (!burstTimer) scheduleBurst(false);
      if (satState && !satRAF) { satState.t0 += performance.now() - satState.pausedAt; satRAF = requestAnimationFrame(stepSatellite); }
      else if (!satState && !satTimer) scheduleSatellite(false);
    }
  });
  if (reduceMotion && reduceMotion.addEventListener) {
    reduceMotion.addEventListener("change", function () {
      if (reduced()) {
        meteors = []; if (mctx) mctx.clearRect(0, 0, window.innerWidth, window.innerHeight);
        stars.forEach(function (s) { s.el.style.animation = ""; s.el.classList.remove("tw"); s.busy = false; });
        activeTwinkles = 0;
        if (satEl) satEl.style.opacity = "0"; satState = null;
      } else { twinkleLoop(); scheduleBurst(true); scheduleSatellite(true); }
    });
  }

  window.MoonSky = { init: init, reduced: reduced };
})();
