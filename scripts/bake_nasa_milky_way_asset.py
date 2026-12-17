#!/usr/bin/env python3
"""Bake 2048x512 NASA SVS 4851 Gaia DR2 galactic Milky Way WebP texture."""
import array
import math
import pathlib
import subprocess

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC_EXR = pathlib.Path("/tmp/starmap_2020_4k_gal.exr")
SRC_JPG = pathlib.Path("/tmp/starmap_2020_4k_gal_print.jpg")
OUT_WEBP = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi" / "milky_way_band.webp"

FFMPEG = "/usr/bin/ffmpeg"
FFPROBE = "/usr/bin/ffprobe"

TARGET_W = 2048
TARGET_H = 512
MIN_BYTES = 225_280   # 220 KiB
MAX_BYTES = 340_000   # < 340 KB
WEBP_QUALITY = 89


def probe_source(src: pathlib.Path) -> tuple[int, int, str]:
    out = subprocess.check_output(
        [
            FFPROBE, "-v", "error",
            "-show_entries", "stream=width,height,codec_name",
            "-of", "default=noprint_wrappers=1",
            str(src),
        ],
        text=True,
    ).strip().splitlines()
    kv = dict(line.split("=", 1) for line in out if "=" in line)
    return int(kv["width"]), int(kv["height"]), kv["codec_name"].strip()


def patch_luma_rgb48(arr: array.array, w: int, h: int, cx: int, cy: int, radius: int = 6) -> float:
    total = 0.0
    count = 0
    for y in range(max(0, cy - radius), min(h, cy + radius + 1)):
        for x in range(max(0, cx - radius), min(w, cx + radius + 1)):
            i = (y * w + x) * 3
            r = arr[i] / 65535.0
            g = arr[i + 1] / 65535.0
            b = arr[i + 2] / 65535.0
            total += 0.2126 * r + 0.7152 * g + 0.0722 * b
            count += 1
    return total / max(1, count)


def verify_orientation(src: pathlib.Path) -> None:
    vw, vh = 512, 256
    raw = subprocess.check_output(
        [
            FFMPEG, "-v", "error", "-i", str(src),
            "-vf", f"scale={vw}:{vh}:flags=area",
            "-f", "rawvideo", "-pix_fmt", "rgb48le", "-",
        ]
    )
    arr = array.array("H", raw)
    gc = patch_luma_rgb48(arr, vw, vh, vw // 2, vh // 2, radius=6)
    north_pole = patch_luma_rgb48(arr, vw, vh, vw // 2, 6, radius=5)
    south_pole = patch_luma_rgb48(arr, vw, vh, vw // 2, vh - 7, radius=5)
    polar_floor = max(1e-6, 0.5 * (north_pole + south_pole))

    # In galactic plate carree with l decreasing left->right (+180..0..-180):
    # LMC at l=280 deg (l_signed=-80 deg), b=-33 deg -> x = (180 - (-80))/360 * W
    lmc_x = round((180.0 - (-80.0)) / 360.0 * vw)
    lmc_mirror_x = round((180.0 - 80.0) / 360.0 * vw)
    lmc_y = round((90.0 - (-33.0)) / 180.0 * vh)
    lmc = patch_luma_rgb48(arr, vw, vh, lmc_x, lmc_y, radius=5)
    lmc_mirror = patch_luma_rgb48(arr, vw, vh, lmc_mirror_x, lmc_y, radius=5)

    assert gc > polar_floor * 4.0, (
        f"Galactic Center peak too weak vs polar floor: gc={gc:.5f}, polar={polar_floor:.5f}"
    )
    assert lmc > lmc_mirror * 2.0, (
        f"Longitude orientation check failed (mirrored?): lmc={lmc:.5f}, mirror={lmc_mirror:.5f}"
    )
    print(
        f"ORIENTATION_OK gc={gc:.4f} polar={polar_floor:.4f} "
        f"lmc_right={lmc:.4f} lmc_mirror_left={lmc_mirror:.4f}"
    )


def build_tone_lut(is_exr: bool) -> bytearray:
    lut_n = 4096
    lut = bytearray(lut_n + 1)
    if is_exr:
        floor = 0.0048
        gain = 2.8
        gamma = 1.0 / 1.72
        for i in range(lut_n + 1):
            x = max(0.0, (i / lut_n) - floor) / (1.0 - floor)
            x_toe = x * (x / (x + 0.006))
            v = x_toe * gain
            v = v / (1.0 + 0.50 * v)
            v = pow(min(1.0, max(0.0, v)), gamma)
            lut[i] = min(255, max(0, int(round(v * 255.0))))
    else:
        floor = 11.0 / 255.0
        gain = 1.25
        gamma = 1.0 / 1.15
        for i in range(lut_n + 1):
            x = max(0.0, (i / lut_n) - floor) / (1.0 - floor)
            v = pow(min(1.0, max(0.0, x * gain)), gamma)
            lut[i] = min(255, max(0, int(round(v * 255.0))))
    return lut


def main() -> None:
    src = SRC_EXR if SRC_EXR.is_file() else SRC_JPG
    if not src.is_file():
        raise FileNotFoundError(f"Missing NASA Milky Way source: {SRC_EXR} / {SRC_JPG}")

    src_w, src_h, codec = probe_source(src)
    print(f"SOURCE path={src} size={src_w}x{src_h} codec={codec}")
    verify_orientation(src)

    pad_src = max(8, round(src_w * 64 / 4096))
    pad_dst = round(pad_src * TARGET_W / src_w)
    scaled_w = TARGET_W + 2 * pad_dst
    crop_y = round(src_h * 50.0 / 180.0)
    crop_h = round(src_h * 80.0 / 180.0)

    vf = (
        f"format=gbrpf32le,"
        f"crop={src_w}:{crop_h}:0:{crop_y},"
        f"split=3[a][b][c];"
        f"[a]crop={pad_src}:ih:iw-{pad_src}:0[left];"
        f"[c]crop={pad_src}:ih:0:0[right];"
        f"[left][b][right]hstack=inputs=3,"
        f"scale={scaled_w}:{TARGET_H}:flags=lanczos,"
        f"crop={TARGET_W}:{TARGET_H}:{pad_dst}:0"
    )
    raw = subprocess.check_output(
        [FFMPEG, "-v", "error", "-i", str(src), "-vf", vf, "-f", "rawvideo", "-pix_fmt", "gbrpf32le", "-"]
    )
    arr = array.array("f", raw)
    n_px = TARGET_W * TARGET_H
    if len(arr) != n_px * 3:
        raise RuntimeError(f"Unexpected float buffer length {len(arr)} != {n_px * 3}")

    g_arr = arr[0:n_px]
    b_arr = arr[n_px:2 * n_px]
    r_arr = arr[2 * n_px:3 * n_px]

    lut = build_tone_lut(is_exr=(src == SRC_EXR))
    lut_n = len(lut) - 1

    row_fade: list[float] = []
    for y in range(TARGET_H):
        b_deg = 40.0 - 80.0 * (y + 0.5) / TARGET_H
        ab = abs(b_deg)
        if ab <= 30.0:
            row_fade.append(1.0)
        elif ab >= 40.0:
            row_fade.append(0.0)
        else:
            c = math.cos(((ab - 30.0) / 10.0) * math.pi * 0.5)
            row_fade.append(c * c)

    rgb24 = bytearray(n_px * 3)
    for y in range(TARGET_H):
        fade = row_fade[y]
        if fade == 0.0:
            continue
        row_base = y * TARGET_W
        for x in range(TARGET_W):
            idx = row_base + x
            rv = lut[min(lut_n, max(0, int(r_arr[idx] * lut_n)))]
            gv = lut[min(lut_n, max(0, int(g_arr[idx] * lut_n)))]
            bv = lut[min(lut_n, max(0, int(b_arr[idx] * lut_n)))]
            if fade < 1.0:
                rv = int(rv * fade)
                gv = int(gv * fade)
                bv = int(bv * fade)
            oi = idx * 3
            rgb24[oi] = rv
            rgb24[oi + 1] = gv
            rgb24[oi + 2] = bv

    OUT_WEBP.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error",
            "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{TARGET_W}x{TARGET_H}", "-i", "-",
            "-c:v", "libwebp", "-quality", str(WEBP_QUALITY), "-compression_level", "6",
            str(OUT_WEBP),
        ],
        input=rgb24,
        check=True,
    )

    out_bytes = OUT_WEBP.stat().st_size
    assert MIN_BYTES <= out_bytes <= MAX_BYTES, (
        f"milky_way_band.webp size {out_bytes} B out of strict range [{MIN_BYTES}, {MAX_BYTES}]"
    )
    print(f"BAKED_MILKY_WAY out={OUT_WEBP.relative_to(ROOT)} dim={TARGET_W}x{TARGET_H} bytes={out_bytes}")


if __name__ == "__main__":
    main()
