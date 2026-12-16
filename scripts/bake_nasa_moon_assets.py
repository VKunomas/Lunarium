#!/usr/bin/env python3
"""Bake 1024x1024 paired NASA LRO albedo + LOLA 3D normal WebP assets."""
import array
import math
import pathlib
import subprocess
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
TMP_DIR = pathlib.Path("/tmp/nasa_moon")
ALBEDO_TIF, DEM_TIF = TMP_DIR / "lroc_color_poles_4k.tif", TMP_DIR / "ldem_16_uint.tif"
ALBEDO_RAW, DEM_RAW = TMP_DIR / "lroc_4k.rgb", TMP_DIR / "ldem_16.raw"
OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT_ALBEDO_WEBP, OUT_NORMAL_WEBP = OUT_DIR / "moon_full.webp", OUT_DIR / "moon_normal.webp"

FFMPEG = "/usr/bin/ffmpeg"
COL_W, COL_H = 4096, 2048
DEM_W, DEM_H = 5760, 2880
OUT_SIZE = 1024
DISK_RADIUS_RATIO = 0.965
RR_BLEED_LIMIT = 1.035
R_MOON_M, DEM_SCALE_M, RELIEF_GAIN, SLOPE_CLAMP = 1737400.0, 0.5, 5.5, 1.6


def clamp_u8(v: float) -> int:
    n = int(round(v))
    return 255 if n > 255 else (0 if n < 0 else n)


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


def encode_webp(raw_path: pathlib.Path, out_path: pathlib.Path, quality: int) -> None:
    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error", "-f", "rawvideo", "-pix_fmt", "rgb24",
            "-s", f"{OUT_SIZE}x{OUT_SIZE}", "-i", str(raw_path),
            "-c:v", "libwebp", "-quality", str(quality), str(out_path),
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
    c, r = (OUT_SIZE - 1) / 2.0, OUT_SIZE / 2.0 * DISK_RADIUS_RATIO

    def disk_luma(lat_d: float, lon_d: float) -> tuple[int, int, float]:
        lat, lon = math.radians(lat_d), math.radians(lon_d)
        px = int(round(c + math.cos(lat) * math.sin(lon) * r))
        py = int(round(c - math.sin(lat) * r))
        idx = (py * OUT_SIZE + px) * 3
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


def bake_maps() -> None:
    ensure_raw_inputs()
    rgb = ALBEDO_RAW.read_bytes()
    verify_source_orientation(rgb)

    dem = array.array("H")
    dem.frombytes(DEM_RAW.read_bytes())
    if sys.byteorder != "little":
        dem.byteswap()

    d_lon, d_lat = 2.0 * math.pi / DEM_W, math.pi / (DEM_H - 1)
    ds_north, dem_h_m1 = 2.0 * R_MOON_M * d_lat, DEM_H - 1

    def sample_dem_m(fx: float, fy: float) -> float:
        x0 = int(fx) % DEM_W
        x1 = (x0 + 1) % DEM_W
        if fy <= 0.0:
            y0, y1, ty = 0, 0, 0.0
        elif fy >= dem_h_m1:
            y0, y1, ty = dem_h_m1, dem_h_m1, 0.0
        else:
            y0, y1, ty = int(fy), int(fy) + 1, fy - int(fy)
        tx = fx - math.floor(fx)
        r0, r1 = y0 * DEM_W, y1 * DEM_W
        h0 = dem[r0 + x0] + (dem[r0 + x1] - dem[r0 + x0]) * tx
        h1 = dem[r1 + x0] + (dem[r1 + x1] - dem[r1 + x0]) * tx
        return (h0 + (h1 - h0) * ty) * DEM_SCALE_M

    albedo_out = bytearray(OUT_SIZE * OUT_SIZE * 3)
    normal_out = bytearray(OUT_SIZE * OUT_SIZE * 3)
    c = (OUT_SIZE - 1) / 2.0
    inv_radius = 1.0 / (OUT_SIZE / 2.0 * DISK_RADIUS_RATIO)
    pi, two_pi, half_pi = math.pi, 2.0 * math.pi, 0.5 * math.pi

    for y in range(OUT_SIZE):
        ny = (y - c) * inv_radius
        ny2 = ny * ny
        row_off = y * OUT_SIZE * 3
        for x in range(OUT_SIZE):
            nx = (x - c) * inv_radius
            rr = nx * nx + ny2
            idx = row_off + x * 3
            if rr > RR_BLEED_LIMIT:
                normal_out[idx], normal_out[idx + 1], normal_out[idx + 2] = 128, 128, 255
                continue
            if rr > 1.0:
                inv_len = 1.0 / math.sqrt(rr)
                sx, sy, sz = nx * inv_len, -ny * inv_len, 0.0
            else:
                sx, sy, sz = nx, -ny, math.sqrt(max(0.0, 1.0 - rr))

            lat = math.asin(-1.0 if sy < -1.0 else (1.0 if sy > 1.0 else sy))
            lon = math.atan2(sx, sz)
            albedo_out[idx], albedo_out[idx + 1], albedo_out[idx + 2] = sample_rgb_bilinear(rgb, lat, lon)

            fx_d, fy_d = ((lon + pi) / two_pi) * DEM_W, ((half_pi - lat) / pi) * dem_h_m1
            h_e, h_w = sample_dem_m(fx_d + 1.0, fy_d), sample_dem_m(fx_d - 1.0, fy_d)
            h_n, h_s = sample_dem_m(fx_d, fy_d - 1.0), sample_dem_m(fx_d, fy_d + 1.0)
            cos_lat, cos_lon, sin_lon = math.cos(lat), math.cos(lon), math.sin(lon)
            ds_east = 2.0 * R_MOON_M * (0.05 if cos_lat < 0.05 else cos_lat) * d_lon
            s_east = SLOPE_CLAMP * math.tanh(((h_e - h_w) / ds_east) * RELIEF_GAIN / SLOPE_CLAMP)
            s_north = SLOPE_CLAMP * math.tanh(((h_n - h_s) / ds_north) * RELIEF_GAIN / SLOPE_CLAMP)

            px = sx - s_east * cos_lon + s_north * sy * sin_lon
            py = sy - s_north * cos_lat
            pz = sz + s_east * sin_lon + s_north * sy * cos_lon
            inv_n = 1.0 / math.sqrt(px * px + py * py + pz * pz)
            normal_out[idx] = clamp_u8((px * inv_n * 0.5 + 0.5) * 255.0)
            normal_out[idx + 1] = clamp_u8((py * inv_n * 0.5 + 0.5) * 255.0)
            normal_out[idx + 2] = clamp_u8((pz * inv_n * 0.5 + 0.5) * 255.0)

    verify_disk_orientation(albedo_out)
    raw_albedo, raw_normal = TMP_DIR / "moon_full_1024.rgb", TMP_DIR / "moon_normal_1024.rgb"
    raw_albedo.write_bytes(albedo_out)
    raw_normal.write_bytes(normal_out)
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    encode_webp(raw_albedo, OUT_ALBEDO_WEBP, 90)
    encode_webp(raw_normal, OUT_NORMAL_WEBP, 92)

    a_kb = OUT_ALBEDO_WEBP.stat().st_size / 1024.0
    n_kb = OUT_NORMAL_WEBP.stat().st_size / 1024.0
    total_mb = (OUT_ALBEDO_WEBP.stat().st_size + OUT_NORMAL_WEBP.stat().st_size) / (1024.0 * 1024.0)
    print(f"Baked moon_full.webp={a_kb:.1f} KB, moon_normal.webp={n_kb:.1f} KB, total={total_mb:.3f} MB")
    assert total_mb <= 1.25, f"Combined WebP size {total_mb:.3f} MB exceeds 1.25 MB limit"


if __name__ == "__main__":
    bake_maps()
