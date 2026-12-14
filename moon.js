/* Moon drawing: small SVG moons (calendar) and the photo moon phase shadow. */
(function () {
  "use strict";
  var SVGNS = "http://www.w3.org/2000/svg";
  var uid = 0;

  // Draw the Moon for phase p (0 new, 0.5 full). Northern Hemisphere view:
  // waxing lit on the right, waning lit on the left.
  function drawMoon(svg, p, illum) {
    var cx = 110, cy = 110, r = 100;
    var id = "m" + (++uid);
    svg.innerHTML = "";
    function el(name, attrs, parent) {
      var e = document.createElementNS(SVGNS, name);
      for (var k in attrs) e.setAttribute(k, attrs[k]);
      (parent || svg).appendChild(e);
      return e;
    }
    var defs = el("defs", {});
    var g = el("radialGradient", { id: id + "g", cx: "40%", cy: "35%", r: "75%" }, defs);
    el("stop", { offset: "0%", "stop-color": "#f6f1df" }, g);
    el("stop", { offset: "70%", "stop-color": "#ded6bd" }, g);
    el("stop", { offset: "100%", "stop-color": "#b9b097" }, g);
    var clip = el("clipPath", { id: id + "c" }, defs);
    el("circle", { cx: cx, cy: cy, r: r }, clip);

    el("circle", { cx: cx, cy: cy, r: r, fill: "#171c2c" });
    el("circle", { cx: cx, cy: cy, r: r - 0.5, fill: "none", stroke: "rgba(160,170,200,.18)", "stroke-width": 1 });

    var lit = el("g", { "clip-path": "url(#" + id + "c)" });
    var waxing = p < 0.5;
    var d;
    if (illum >= 0.995) {
      el("circle", { cx: cx, cy: cy, r: r, fill: "url(#" + id + "g)" }, lit);
    } else if (illum > 0.004) {
      var rx = Math.abs(r * (1 - 2 * illum));
      var gibbous = illum > 0.5;
      var limbSweep = waxing ? 1 : 0;
      var termSweep = waxing ? (gibbous ? 1 : 0) : (gibbous ? 0 : 1);
      d = "M " + cx + " " + (cy - r) +
        " A " + r + " " + r + " 0 0 " + limbSweep + " " + cx + " " + (cy + r) +
        " A " + rx.toFixed(3) + " " + r + " 0 0 " + termSweep + " " + cx + " " + (cy - r) + " Z";
      el("path", { d: d, fill: "url(#" + id + "g)" }, lit);
    }
    var maria = el("g", { "clip-path": "url(#" + id + "c)", fill: "rgba(90,85,70,.16)" });
    [[-30, -38, 20, 16], [8, -50, 14, 11], [30, -20, 17, 14], [-12, -8, 13, 10], [40, 22, 12, 10],
     [-40, 18, 11, 9], [-5, 40, 16, 12], [22, 52, 9, 7]].forEach(function (c) {
      el("ellipse", { cx: cx + c[0], cy: cy + c[1], rx: c[2], ry: c[3] }, maria);
    });
    [[-55, -5, 4], [50, -48, 3], [-20, 62, 3.5], [62, 5, 2.5]].forEach(function (c) {
      el("circle", { cx: cx + c[0], cy: cy + c[1], r: c[2], fill: "none", stroke: "rgba(80,75,60,.22)", "stroke-width": 1.2 }, maria);
    });
  }

  // Photo moon: canvas shadow over the full-moon photo. Sphere lighting gives a
  // soft, natural terminator; the dark side stays faintly visible (earthshine).
  // Geometry and the per-pixel disc mask are precomputed once; the per-pixel
  // loop is split into lit / dark / edge ranges so scrubbing stays smooth.
  var DISK = 0.965; // disk radius relative to half the image size
  var S = 720, geo = null;
  function geometry() {
    if (geo) return geo;
    var R = S / 2 * DISK, c = (S - 1) / 2;
    var n = S * S;
    geo = { nx: new Float32Array(n), nz: new Float32Array(n), kind: new Uint8Array(n), edge: new Float32Array(n) };
    for (var y = 0; y < S; y++) {
      var ny = (y - c) / R;
      for (var x = 0; x < S; x++) {
        var nx = (x - c) / R, rr = nx * nx + ny * ny, i = y * S + x;
        if (rr >= 1.02) { geo.kind[i] = 0; continue; }
        geo.nx[i] = nx;
        geo.nz[i] = Math.sqrt(Math.max(0, 1 - rr));
        var edge = (Math.sqrt(rr) - 0.985) / 0.02;
        if (edge > 0) { geo.kind[i] = 2; geo.edge[i] = Math.min(1, edge); } else geo.kind[i] = 1;
      }
    }
    return geo;
  }

  function drawPhotoMoon(canvas, p, illum) {
    if (canvas.width !== S) { canvas.width = S; canvas.height = S; }
    var ctx = canvas.getContext("2d");
    var g = geometry();
    var img = ctx.createImageData(S, S);
    var d = img.data;
    var k = Math.max(0, Math.min(1, illum));
    var ci = 2 * k - 1;                 // cos(phase angle)
    var si = Math.sqrt(Math.max(0, 1 - ci * ci));
    var side = p < 0.5 ? 1 : -1;        // waxing: lit on the right
    var Lx = side * si, Lz = ci;
    var EARTH = 0.17, SOFT = 0.07;
    var n = S * S;
    for (var i = 0; i < n; i++) {
      var kind = g.kind[i], o = i * 4;
      if (kind === 0) continue;         // transparent (already 0)
      var mu = g.nx[i] * Lx + g.nz[i] * Lz;
      var t = (mu + SOFT) / (2 * SOFT);
      t = t < 0 ? 0 : t > 1 ? 1 : t;
      t = t * t * (3 - 2 * t);
      var bright = EARTH + (1 - EARTH) * t;
      var alpha = 1 - bright;
      if (kind === 2) alpha = alpha + (1 - alpha) * g.edge[i];
      d[o] = 5; d[o + 1] = 7; d[o + 2] = 15;
      d[o + 3] = Math.round(255 * alpha);
    }
    ctx.putImageData(img, 0, 0);
  }

  window.MoonDraw = { drawMoon: drawMoon, drawPhotoMoon: drawPhotoMoon };
})();
