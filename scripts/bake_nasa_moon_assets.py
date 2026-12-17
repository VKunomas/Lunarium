#!/usr/bin/env python3
"""Bake 3072x3072 NASA LRO albedo + 1536x1536 LOLA 3D normal WebP assets."""
import array
import math
import multiprocessing
import pathlib
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
TMP_DIR = pathlib.Path("/tmp/nasa_moon")
ALBEDO_TIF, DEM_TIF = TMP_DIR / "lroc_color_poles_8k.tif", TMP_DIR / "ldem_16_uint.tif"
ALBEDO_RAW, DEM_RAW = TMP_DIR / "lroc_8k.rgb", TMP_DIR / "ldem_16.raw"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT_ALBEDO_WEBP, OUT_NORMAL_WEBP = OUT_DIR / "moon_full.webp", OUT_DIR / "moon_normal.webp"

FFMPEG = "/usr/bin/ffmpeg"
COL_W, COL_H = 8192, 4096
DEM_W, DEM_H = 5760, 2880
ALBEDO_SIZE = 3072
NORMAL_SIZE = 1536
ALBEDO_QUALITY = 88
DISK_RADIUS_RATIO = 0.965
RR_BLEED_LIMIT = 1.035
R_MOON_M, DEM_SCALE_M, RELIEF_GAIN, SLOPE_CLAMP = 1737400.0, 0.5, 6.0, 2.5
NORMAL_QUANT_STEP = 7
MAX_NORMAL_MB = 2.00
MAX_COMBINED_MB = 3.10

_RGB: bytes = b""
_DEM: array.array = array.array("H")


def clamp_u8(v: float) -> int:
    n = int(v + 0.5) if v >= 0.0 else 0
    return 255 if n > 255 else n


def ensure_raw_inputs() -> None:
    if not ALBEDO_TIF.is_file() or not DEM_TIF.is_file():
        raise FileNotFoundError(f"Missing NASA source TIFFs in {TMP_DIR}")
    for src, dst, fmt, expected in (
        (ALBEDO_TIF, ALBEDO_RAW, "rgb24", COL_W * COL_H * 3),
        (DEM_TIF, DEM_RAW, "gray16le", DEM_W * DEM_H * 2),
    ):
        if not dst.is_file() or dst.stat().st_size != expected:
            subprocess.run(
                [FFMPEG, "-y", "-v", "error", "-i", str(src), "-f", "rawvideo", "-pix_fmt", fmt, str(dst)],
                check=True,
            )


def encode_albedo_webp(raw_path: pathlib.Path, out_path: pathlib.Path, quality: int) -> None:
    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24",
            "-s", f"{ALBEDO_SIZE}x{ALBEDO_SIZE}", "-i", str(raw_path),
            "-vf", "unsharp=3:3:0.25:3:3:0.0",
            "-c:v", "libwebp", "-quality", str(quality), str(out_path),
        ],
        check=True,
    )


def encode_normal_webp_vp8l(normal_bytes: bytearray, raw_quant_path: pathlib.Path, out_path: pathlib.Path) -> None:
    lut = bytes(
        max(0, min(255, 128 + int(round((b - 128) / NORMAL_QUANT_STEP)) * NORMAL_QUANT_STEP))
        for b in range(256)
    )
    raw_quant_path.write_bytes(bytes(lut[b] for b in normal_bytes))
    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24",
            "-s", f"{NORMAL_SIZE}x{NORMAL_SIZE}", "-i", str(raw_quant_path),
            "-c:v", "libwebp", "-lossless", "1", "-compression_level", "6", str(out_path),
        ],
        check=True,
    )


def sample_rgb_bilinear(rgb: bytes, lat_rad: float, lon_rad: float) -> tuple[int, int, int]:
    u = (lon_rad + math.pi) / (2.0 * math.pi)
    v = (0.5 * math.pi - lat_rad) / math.pi
    fx = (u * COL_W) % COL_W
    fy = max(0.0, min(COL_H - 1.0, v * (COL_H - 1)))
    x0 = int(fx) % COL_W
    x1 = (x0 + 1) % COL_W
    y0, y1 = int(fy), min(COL_H - 1, int(fy) + 1)
    tx, ty = fx - int(fx), fy - y0
    w00, w10, w01, w11 = (1.0 - tx) * (1.0 - ty), tx * (1.0 - ty), (1.0 - tx) * ty, tx * ty
    i00, i10, i01, i11 = (y0 * COL_W + x0) * 3, (y0 * COL_W + x1) * 3, (y1 * COL_W + x0) * 3, (y1 * COL_W + x1) * 3
    return (
        clamp_u8(rgb[i00] * w00 + rgb[i10] * w10 + rgb[i01] * w01 + rgb[i11] * w11),
        clamp_u8(rgb[i00 + 1] * w00 + rgb[i10 + 1] * w10 + rgb[i01 + 1] * w01 + rgb[i11 + 1] * w11),
        clamp_u8(rgb[i00 + 2] * w00 + rgb[i10 + 2] * w10 + rgb[i01 + 2] * w01 + rgb[i11 + 2] * w11),
    )


def verify_source_orientation(rgb: bytes) -> None:
    def luma_deg(lat_d: float, lon_d: float) -> float:
        r, g, b = sample_rgb_bilinear(rgb, math.radians(lat_d), math.radians(lon_d))
        return (r + g + b) / 3.0

    imbrium, crisium = luma_deg(33.0, -16.0), luma_deg(17.0, 59.0)
    tycho, farside = luma_deg(-43.0, -11.0), luma_deg(0.0, 180.0)
    print(
        f"Source orientation luma: MareImbrium(+33,-16)={imbrium:.1f}, "
        f"MareCrisium(+17,+59)={crisium:.1f}, Tycho(-43,-11)={tycho:.1f}, FarSide(0,180)={farside:.1f}"
    )
    assert imbrium < tycho - 30.0 and imbrium < farside - 25.0, "Mare Imbrium orientation mismatch"
    assert crisium < tycho - 50.0 and crisium < farside - 50.0, "Mare Crisium orientation mismatch"


def verify_disk_orientation(albedo_out: bytearray) -> None:
    c, r = (ALBEDO_SIZE - 1) / 2.0, ALBEDO_SIZE / 2.0 * DISK_RADIUS_RATIO

    def disk_luma(lat_d: float, lon_d: float) -> tuple[int, int, float]:
        lat, lon = math.radians(lat_d), math.radians(lon_d)
        px = int(round(c + math.cos(lat) * math.sin(lon) * r))
        py = int(round(c - math.sin(lat) * r))
        idx = (py * ALBEDO_SIZE + px) * 3
        return px, py, (albedo_out[idx] + albedo_out[idx + 1] + albedo_out[idx + 2]) / 3.0

    ix, iy, imbrium = disk_luma(33.0, -16.0)
    cx, cy, crisium = disk_luma(17.0, 59.0)
    tx, ty, tycho = disk_luma(-43.0, -11.0)
    print(
        f"Disk sample pixels: Imbrium=({ix},{iy}) luma={imbrium:.1f}, "
        f"Crisium=({cx},{cy}) luma={crisium:.1f}, Tycho=({tx},{ty}) luma={tycho:.1f}"
    )
    assert ix < c and iy < c, "Mare Imbrium must be West (-x) and North (-y)"
    assert cx > c and cy < c, "Mare Crisium must be East (+x) and North (-y)"
    assert ty > c, "Tycho must be South (+y)"
    assert imbrium < tycho - 30.0 and crisium < tycho - 50.0, "Projected disk brightness mismatch"


def _bake_albedo_band(args: tuple[int, int]) -> tuple[int, bytes]:
    y_start, y_end = args
    rgb = _RGB
    rows = y_end - y_start
    albedo_chunk = bytearray(rows * ALBEDO_SIZE * 3)

    c = (ALBEDO_SIZE - 1) / 2.0
    inv_radius = 1.0 / (ALBEDO_SIZE / 2.0 * DISK_RADIUS_RATIO)
    pi, two_pi, half_pi = math.pi, 2.0 * math.pi, 0.5 * math.pi
    col_h_m1 = COL_H - 1
    stride = COL_W * 3
    asin, atan2, sqrt = math.asin, math.atan2, math.sqrt

    for local_y, y in enumerate(range(y_start, y_end)):
        ny = (y - c) * inv_radius
        ny2 = ny * ny
        row_off = local_y * ALBEDO_SIZE * 3
        for x in range(ALBEDO_SIZE):
            nx = (x - c) * inv_radius
            rr = nx * nx + ny2
            if rr > RR_BLEED_LIMIT:
                continue
            if rr > 1.0:
                inv_len = 1.0 / sqrt(rr)
                sx, sy, sz = nx * inv_len, -ny * inv_len, 0.0
            else:
                sx, sy, sz = nx, -ny, sqrt(max(0.0, 1.0 - rr))

            lat = asin(-1.0 if sy < -1.0 else (1.0 if sy > 1.0 else sy))
            lon = atan2(sx, sz)
            u = (lon + pi) / two_pi
            v = (half_pi - lat) / pi
            fx = (u * COL_W) % COL_W
            fy = max(0.0, min(float(col_h_m1), v * col_h_m1))

            ix, iy = int(fx), int(fy)
            tx, ty = fx - ix, fy - iy
            tx2, tx3 = tx * tx, tx * tx * tx
            ty2, ty3 = ty * ty, ty * ty * ty
            wx0, wx1 = -0.5 * tx + tx2 - 0.5 * tx3, 1.0 - 2.5 * tx2 + 1.5 * tx3
            wx2, wx3 = 0.5 * tx + 2.0 * tx2 - 1.5 * tx3, -0.5 * tx2 + 0.5 * tx3
            wy0, wy1 = -0.5 * ty + ty2 - 0.5 * ty3, 1.0 - 2.5 * ty2 + 1.5 * ty3
            wy2, wy3 = 0.5 * ty + 2.0 * ty2 - 1.5 * ty3, -0.5 * ty2 + 0.5 * ty3

            xm1, x0, x1, x2 = ((ix - 1) % COL_W) * 3, (ix % COL_W) * 3, ((ix + 1) % COL_W) * 3, ((ix + 2) % COL_W) * 3
            ym1 = (0 if iy - 1 < 0 else iy - 1) * stride
            y0 = iy * stride
            y1 = (col_h_m1 if iy + 1 > col_h_m1 else iy + 1) * stride
            y2 = (col_h_m1 if iy + 2 > col_h_m1 else iy + 2) * stride

            idx = row_off + x * 3
            for ch in (0, 1, 2):
                r0 = rgb[ym1 + xm1 + ch] * wx0 + rgb[ym1 + x0 + ch] * wx1 + rgb[ym1 + x1 + ch] * wx2 + rgb[ym1 + x2 + ch] * wx3
                r1 = rgb[y0 + xm1 + ch] * wx0 + rgb[y0 + x0 + ch] * wx1 + rgb[y0 + x1 + ch] * wx2 + rgb[y0 + x2 + ch] * wx3
                r2 = rgb[y1 + xm1 + ch] * wx0 + rgb[y1 + x0 + ch] * wx1 + rgb[y1 + x1 + ch] * wx2 + rgb[y1 + x2 + ch] * wx3
                r3 = rgb[y2 + xm1 + ch] * wx0 + rgb[y2 + x0 + ch] * wx1 + rgb[y2 + x1 + ch] * wx2 + rgb[y2 + x2 + ch] * wx3
                albedo_chunk[idx + ch] = clamp_u8(r0 * wy0 + r1 * wy1 + r2 * wy2 + r3 * wy3)

    return y_start, bytes(albedo_chunk)


def _bake_normal_band(args: tuple[int, int]) -> tuple[int, bytes]:
    y_start, y_end = args
    dem = _DEM
    rows = y_end - y_start
    normal_chunk = bytearray(rows * NORMAL_SIZE * 3)

    c = (NORMAL_SIZE - 1) / 2.0
    inv_radius = 1.0 / (NORMAL_SIZE / 2.0 * DISK_RADIUS_RATIO)
    pi, two_pi, half_pi = math.pi, 2.0 * math.pi, 0.5 * math.pi
    d_lon, d_lat = two_pi / DEM_W, pi / (DEM_H - 1)
    ds_north, dem_h_m1 = R_MOON_M * d_lat, DEM_H - 1
    asin, atan2, sqrt, cos, sin, tanh, floor = math.asin, math.atan2, math.sqrt, math.cos, math.sin, math.tanh, math.floor

    def sample_dem_m(fx: float, fy: float) -> float:
        x0 = int(fx) % DEM_W
        x1 = (x0 + 1) % DEM_W
        if fy <= 0.0:
            y0, y1, ty = 0, 0, 0.0
        elif fy >= dem_h_m1:
            y0, y1, ty = dem_h_m1, dem_h_m1, 0.0
        else:
            y0 = int(fy)
            y1, ty = y0 + 1, fy - y0
        tx = fx - floor(fx)
        r0, r1 = y0 * DEM_W, y1 * DEM_W
        h0 = dem[r0 + x0] + (dem[r0 + x1] - dem[r0 + x0]) * tx
        h1 = dem[r1 + x0] + (dem[r1 + x1] - dem[r1 + x0]) * tx
        return (h0 + (h1 - h0) * ty) * DEM_SCALE_M

    for local_y, y in enumerate(range(y_start, y_end)):
        ny = (y - c) * inv_radius
        ny2 = ny * ny
        row_off = local_y * NORMAL_SIZE * 3
        for x in range(NORMAL_SIZE):
            nx = (x - c) * inv_radius
            rr = nx * nx + ny2
            idx = row_off + x * 3
            if rr > RR_BLEED_LIMIT:
                normal_chunk[idx], normal_chunk[idx + 1], normal_chunk[idx + 2] = 128, 128, 255
                continue
            if rr > 1.0:
                inv_len = 1.0 / sqrt(rr)
                sx, sy, sz = nx * inv_len, -ny * inv_len, 0.0
            else:
                sx, sy, sz = nx, -ny, sqrt(max(0.0, 1.0 - rr))

            lat = asin(-1.0 if sy < -1.0 else (1.0 if sy > 1.0 else sy))
            lon = atan2(sx, sz)
            u = (lon + pi) / two_pi
            fx_d, fy_d = u * DEM_W, ((half_pi - lat) / pi) * dem_h_m1

            tl = sample_dem_m(fx_d - 0.5, fy_d - 0.5)
            tc = sample_dem_m(fx_d, fy_d - 0.5)
            tr = sample_dem_m(fx_d + 0.5, fy_d - 0.5)
            ml = sample_dem_m(fx_d - 0.5, fy_d)
            mr = sample_dem_m(fx_d + 0.5, fy_d)
            bl = sample_dem_m(fx_d - 0.5, fy_d + 0.5)
            bc = sample_dem_m(fx_d, fy_d + 0.5)
            br = sample_dem_m(fx_d + 0.5, fy_d + 0.5)
            dh_east = ((tr + 2.0 * mr + br) - (tl + 2.0 * ml + bl)) * 0.25
            dh_north = ((tl + 2.0 * tc + tr) - (bl + 2.0 * bc + br)) * 0.25

            cos_lat, cos_lon, sin_lon = cos(lat), cos(lon), sin(lon)
            ds_east = R_MOON_M * (0.05 if cos_lat < 0.05 else cos_lat) * d_lon
            s_east = SLOPE_CLAMP * tanh((dh_east / ds_east) * RELIEF_GAIN / SLOPE_CLAMP)
            s_north = SLOPE_CLAMP * tanh((dh_north / ds_north) * RELIEF_GAIN / SLOPE_CLAMP)

            px = sx - s_east * cos_lon + s_north * sy * sin_lon
            py = sy - s_north * cos_lat
            pz = sz + s_east * sin_lon + s_north * sy * cos_lon
            inv_n = 1.0 / sqrt(px * px + py * py + pz * pz)
            normal_chunk[idx] = clamp_u8((px * inv_n * 0.5 + 0.5) * 255.0)
            normal_chunk[idx + 1] = clamp_u8((py * inv_n * 0.5 + 0.5) * 255.0)
            normal_chunk[idx + 2] = clamp_u8((pz * inv_n * 0.5 + 0.5) * 255.0)

    return y_start, bytes(normal_chunk)


def measure_normal_error(raw_normal: bytearray, webp_path: pathlib.Path) -> tuple[float, float]:
    dec = subprocess.run(
        [FFMPEG, "-v", "error", "-i", str(webp_path), "-f", "rawvideo", "-pix_fmt", "rgb24", "-"],
        capture_output=True, check=True,
    ).stdout
    sq_sum, max_err, count = 0.0, 0.0, 0
    scale = 2.0 / 255.0
    c = (NORMAL_SIZE - 1) / 2.0
    inv_r = 1.0 / (NORMAL_SIZE / 2.0 * DISK_RADIUS_RATIO)
    for y in range(0, NORMAL_SIZE, 2):
        ny = (y - c) * inv_r
        row_off = y * NORMAL_SIZE * 3
        for x in range(0, NORMAL_SIZE, 2):
            nx = (x - c) * inv_r
            if nx * nx + ny * ny > 0.98:
                continue
            i = row_off + x * 3
            ex = (dec[i] - raw_normal[i]) * scale
            ey = (dec[i + 1] - raw_normal[i + 1]) * scale
            err = math.hypot(ex, ey)
            sq_sum += ex * ex + ey * ey
            if err > max_err:
                max_err = err
            count += 1
    return math.sqrt(sq_sum / (2 * count)), max_err


def bake_maps() -> None:
    global _RGB, _DEM
    ensure_raw_inputs()
    _RGB = ALBEDO_RAW.read_bytes()
    verify_source_orientation(_RGB)

    _DEM = array.array("H")
    _DEM.frombytes(DEM_RAW.read_bytes())
    if sys.byteorder != "little":
        _DEM.byteswap()

    albedo_out = bytearray(ALBEDO_SIZE * ALBEDO_SIZE * 3)
    normal_out = bytearray(NORMAL_SIZE * NORMAL_SIZE * 3)
    band = 64
    ctx = multiprocessing.get_context("fork")
    with ctx.Pool() as pool:
        a_bands = [(y, min(ALBEDO_SIZE, y + band)) for y in range(0, ALBEDO_SIZE, band)]
        for y_start, a_bytes in pool.map(_bake_albedo_band, a_bands):
            off = y_start * ALBEDO_SIZE * 3
            albedo_out[off : off + len(a_bytes)] = a_bytes
        n_bands = [(y, min(NORMAL_SIZE, y + band)) for y in range(0, NORMAL_SIZE, band)]
        for y_start, n_bytes in pool.map(_bake_normal_band, n_bands):
            off = y_start * NORMAL_SIZE * 3
            normal_out[off : off + len(n_bytes)] = n_bytes

    verify_disk_orientation(albedo_out)
    raw_albedo = TMP_DIR / f"moon_full_{ALBEDO_SIZE}.rgb"
    raw_normal_q = TMP_DIR / f"moon_normal_{NORMAL_SIZE}_q{NORMAL_QUANT_STEP}.rgb"
    raw_albedo.write_bytes(albedo_out)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    encode_albedo_webp(raw_albedo, OUT_ALBEDO_WEBP, ALBEDO_QUALITY)
    encode_normal_webp_vp8l(normal_out, raw_normal_q, OUT_NORMAL_WEBP)

    rms_err, max_err = measure_normal_error(normal_out, OUT_NORMAL_WEBP)
    a_bytes_sz, n_bytes_sz = OUT_ALBEDO_WEBP.stat().st_size, OUT_NORMAL_WEBP.stat().st_size
    normal_mb = n_bytes_sz / (1024.0 * 1024.0)
    total_mb = (a_bytes_sz + n_bytes_sz) / (1024.0 * 1024.0)
    chunk = OUT_NORMAL_WEBP.read_bytes()[12:16].decode("ascii", errors="replace")
    print(
        f"Baked moon_full.webp={a_bytes_sz} B ({a_bytes_sz / 1048576:.3f} MiB, {ALBEDO_SIZE}px), "
        f"moon_normal.webp={n_bytes_sz} B ({normal_mb:.3f} MiB, {NORMAL_SIZE}px, {chunk}), "
        f"combined={total_mb:.3f} MiB, normal_RMS_nxny={rms_err:.5f}, max={max_err:.5f}"
    )
    assert normal_mb <= MAX_NORMAL_MB, f"moon_normal.webp {normal_mb:.3f} MiB exceeds {MAX_NORMAL_MB} MiB limit"
    assert total_mb <= MAX_COMBINED_MB, f"Combined WebP size {total_mb:.3f} MiB exceeds {MAX_COMBINED_MB} MiB limit"


if __name__ == "__main__":
    bake_maps()
