/* Moon phase calculations — Jean Meeus, Astronomical Algorithms, ch. 49
   (periodic terms as ported by the MIT-licensed astronomia library).
   Results are in Terrestrial Time; TT-UTC (~69 s) is ignored. */
(function (global) {
  "use strict";
  var D2R = Math.PI / 180, CK = 1 / 1236.85, SYN = 29.530588861;
  var sin = Math.sin, cos = Math.cos;

  function snap(y, q) { var k = (y - 2000) * 12.3685; return Math.floor(k - q + 0.5) + q; }

  function horner(T, c) { var r = 0; for (var i = c.length - 1; i >= 0; i--) r = r * T + c[i]; return r; }

  var NC = [-0.4072, 0.17241, 0.01608, 0.01039, 0.00739, -0.00514, 0.00208, -0.00111,
    -0.00057, 0.00056, -0.00042, 0.00042, 0.00038, -0.00024, -0.00017, -0.00007,
    0.00004, 0.00004, 0.00003, 0.00003, -0.00003, 0.00003, -0.00002, -0.00002, 0.00002];
  var FC = [-0.40614, 0.17302, 0.01614, 0.01043, 0.00734, -0.00515, 0.00209, -0.00111,
    -0.00057, 0.00056, -0.00042, 0.00042, 0.00038, -0.00024, -0.00017, -0.00007,
    0.00004, 0.00004, 0.00003, 0.00003, -0.00003, 0.00003, -0.00002, -0.00002, 0.00002];
  var AC = [0.000325, 0.000165, 0.000164, 0.000126, 0.00011, 0.000062, 0.00006, 0.000056,
    0.000047, 0.000042, 0.00004, 0.000037, 0.000035, 0.000023];

  // Quarter q: 0 new, 0.25 first, 0.5 full, 0.75 last. Returns JDE.
  function phaseJDE(k, q) {
    var T = k * CK, T2 = T * T;
    var jde = horner(T, [2451550.09766, SYN / CK, 0.00015437, -0.00000015, 0.00000000073]);
    var E = horner(T, [1, -0.002516, -0.0000074]);
    var M = horner(T, [2.5534 * D2R, 29.1053567 * D2R / CK, -0.0000014 * D2R, -0.00000011 * D2R]);
    var Mp = horner(T, [201.5643 * D2R, 385.81693528 * D2R / CK, 0.0107582 * D2R, 0.00001238 * D2R, -0.000000058 * D2R]);
    var F = horner(T, [160.7108 * D2R, 390.67050284 * D2R / CK, -0.0016118 * D2R, -0.00000227 * D2R, 0.000000011 * D2R]);
    var O = horner(T, [124.7746 * D2R, -1.56375588 * D2R / CK, 0.0020672 * D2R, 0.00000215 * D2R]);
    var c = 0;
    if (q === 0 || q === 0.5) {
      var C = q === 0 ? NC : FC;
      c = C[0] * sin(Mp) + C[1] * sin(M) * E + C[2] * sin(2 * Mp) + C[3] * sin(2 * F) +
        C[4] * sin(Mp - M) * E + C[5] * sin(Mp + M) * E + C[6] * sin(2 * M) * E * E +
        C[7] * sin(Mp - 2 * F) + C[8] * sin(Mp + 2 * F) + C[9] * sin(2 * Mp + M) * E +
        C[10] * sin(3 * Mp) + C[11] * sin(M + 2 * F) * E + C[12] * sin(M - 2 * F) * E +
        C[13] * sin(2 * Mp - M) * E + C[14] * sin(O) + C[15] * sin(Mp + 2 * M) +
        C[16] * sin(2 * (Mp - F)) + C[17] * sin(3 * M) + C[18] * sin(Mp + M - 2 * F) +
        C[19] * sin(2 * (Mp + F)) + C[20] * sin(Mp + M + 2 * F) + C[21] * sin(Mp - M + 2 * F) +
        C[22] * sin(Mp - M - 2 * F) + C[23] * sin(3 * Mp + M) + C[24] * sin(4 * Mp);
    } else {
      c = -0.62801 * sin(Mp) + 0.17172 * sin(M) * E - 0.01183 * sin(Mp + M) * E +
        0.00862 * sin(2 * Mp) + 0.00804 * sin(2 * F) + 0.00454 * sin(Mp - M) * E +
        0.00204 * sin(2 * M) * E * E - 0.0018 * sin(Mp - 2 * F) - 0.0007 * sin(Mp + 2 * F) -
        0.0004 * sin(3 * Mp) - 0.00034 * sin(2 * Mp - M) * E + 0.00032 * sin(M + 2 * F) * E +
        0.00032 * sin(M - 2 * F) * E - 0.00028 * sin(Mp + 2 * M) * E * E +
        0.00027 * sin(2 * Mp + M) * E - 0.00017 * sin(O) - 0.00005 * sin(Mp - M - 2 * F) +
        0.00004 * sin(2 * Mp + 2 * F) - 0.00004 * sin(Mp + M + 2 * F) + 0.00004 * sin(Mp - 2 * M) +
        0.00003 * sin(Mp + M - 2 * F) + 0.00003 * sin(3 * M) + 0.00002 * sin(2 * Mp - 2 * F) +
        0.00002 * sin(Mp - M + 2 * F) - 0.00002 * sin(3 * Mp + M);
      var w = 0.00306 - 0.00038 * E * cos(M) + 0.00026 * cos(Mp) -
        0.00002 * (cos(Mp - M) - cos(Mp + M) - cos(2 * F));
      c += q === 0.25 ? w : -w;
    }
    var A = [299.70 + 0.107408 * k - 0.009173 * T2, 251.88 + 0.016321 * k,
      251.83 + 26.651886 * k, 349.42 + 36.412478 * k, 84.66 + 18.206239 * k,
      141.74 + 53.303771 * k, 207.17 + 2.453732 * k, 154.84 + 7.30686 * k,
      34.52 + 27.261239 * k, 207.19 + 0.121824 * k, 291.34 + 1.844379 * k,
      161.72 + 24.198154 * k, 239.56 + 25.513099 * k, 331.55 + 3.592518 * k];
    for (var i = 0; i < 14; i++) c += AC[i] * sin(A[i] * D2R);
    return jde + c;
  }

  function jdeToDate(jde) { return new Date(Math.round((jde - 2440587.5) * 86400000)); }
  function dateToJDE(d) { return d.getTime() / 86400000 + 2440587.5; }
  function decimalYear(d) { return d.getUTCFullYear() + (d.getUTCMonth() + d.getUTCDate() / 31) / 12; }

  // quarter index: 0 new, 1 first, 2 full, 3 last
  function phaseNear(date, qi) {
    var q = qi / 4, y = decimalYear(date);
    var k0 = snap(y, q), best = null, target = dateToJDE(date);
    for (var dk = -2; dk <= 2; dk++) {
      var k = k0 + dk, jde = phaseJDE(k, q);
      if (best === null || Math.abs(jde - target) < Math.abs(best - target)) best = jde;
    }
    return jdeToDate(best);
  }

  function nextPhase(date, qi, inclusive) {
    var q = qi / 4, k0 = Math.floor(snap(decimalYear(date), q)) + q;
    for (var dk = -3; dk <= 4; dk++) {
      var t = jdeToDate(phaseJDE(k0 + dk, q));
      if (inclusive ? t >= date : t > date) return t;
    }
    return null;
  }
  function prevNewMoon(date) {
    var k0 = Math.floor(snap(decimalYear(date), 0)), best = null;
    for (var dk = -3; dk <= 3; dk++) {
      var t = jdeToDate(phaseJDE(k0 + dk, 0));
      if (t <= date && (best === null || t > best)) best = t;
    }
    return best;
  }


  // Illuminated fraction: Meeus ch. 48, formula (48.4) phase angle, k = (1 + cos i)/2
  function illumFraction(date) {
    var jde = dateToJDE(date), T = (jde - 2451545.0) / 36525;
    var D = horner(T, [297.8501921, 445267.1114034, -0.0018819, 1 / 545868, -1 / 113065000]) * D2R;
    var m = horner(T, [357.5291092, 35999.0502909, -0.0001536, 1 / 24490000]) * D2R;
    var mp = horner(T, [134.9633964, 477198.8675055, 0.0087414, 1 / 69699, -1 / 14712000]) * D2R;
    var i = Math.PI - ((D % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI) - 6.289 * D2R * sin(mp) +
      2.1 * D2R * sin(m) - 1.274 * D2R * sin(2 * D - mp) - 0.658 * D2R * sin(2 * D) -
      0.214 * D2R * sin(2 * mp) - 0.11 * D2R * sin(D);
    return (1 + cos(i)) / 2;
  }

  function info(date) {
    var prevNew = prevNewMoon(date);
    var nextNew = nextPhase(prevNew, 0, false);
    var p = (date - prevNew) / (nextNew - prevNew); // 0..1
    var illum = illumFraction(date);
    var age = (date - prevNew) / 86400000;
    var idx;
    if (p < 0.0339 || p >= 0.9661) idx = 0;
    else if (p < 0.2161) idx = 1;
    else if (p < 0.2839) idx = 2;
    else if (p < 0.4661) idx = 3;
    else if (p < 0.5339) idx = 4;
    else if (p < 0.7161) idx = 5;
    else if (p < 0.7839) idx = 6;
    else idx = 7;
    return { phase: p, illum: illum, age: age, nameIndex: idx, waxing: p < 0.5,
      prevNew: prevNew, nextNew: nextNew,
      nextFull: nextPhase(date, 2, true) };
  }

  global.MoonCalc = { info: info, nextPhase: nextPhase, prevNewMoon: prevNewMoon,
    illumFraction: illumFraction, phaseNear: phaseNear, phaseJDE: phaseJDE, jdeToDate: jdeToDate };
})(typeof window !== "undefined" ? window : globalThis);
