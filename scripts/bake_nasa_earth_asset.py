#!/usr/bin/env python3
"""Bake compact 512x256 equirectangular NASA Blue Marble (day+clouds) and Black Marble (night lights) WebP assets."""
import pathlib
import subprocess

ROOT = pathlib.Path(__file__).resolve().parent.parent
TMP_DIR = pathlib.Path("/tmp/nasa_earth")
SRC_DAY_CLOUDS = TMP_DIR / "earth_bmng_clouds.png"
SRC_DAY_FALLBACK = TMP_DIR / "earth_bmng.jpg"
SRC_NIGHT = TMP_DIR / "earth_lights.jpg"

OUT_DIR = ROOT / "android" / "app" / "src" / "main" / "res" / "drawable-nodpi"
OUT_DAY = OUT_DIR / "earth_day.webp"
OUT_NIGHT = OUT_DIR / "earth_night.webp"

FFMPEG = "/usr/bin/ffmpeg"
JAVA = str(ROOT / ".toolchain" / "jdk-17" / "bin" / "java")
TARGET_W, TARGET_H = 512, 256

SUBSAMPLE_JAVA = r"""
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.*;

public class SubsamplePng {
    public static void main(String[] args) throws Exception {
        File src = new File(args[0]);
        File dst = new File(args[1]);
        try (ImageInputStream iis = ImageIO.createImageInputStream(src)) {
            ImageReader reader = ImageIO.getImageReaders(iis).next();
            reader.setInput(iis, true, true);
            int step = Math.max(1, reader.getWidth(0) / 2048);
            ImageReadParam param = reader.getDefaultReadParam();
            param.setSourceSubsampling(step, step, 0, 0);
            BufferedImage img = reader.read(0, param);
            int w = img.getWidth(), h = img.getHeight();
            byte[] rgb = new byte[w * h * 3];
            int idx = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = img.getRGB(x, y);
                    rgb[idx++] = (byte) ((p >> 16) & 0xFF);
                    rgb[idx++] = (byte) ((p >> 8) & 0xFF);
                    rgb[idx++] = (byte) (p & 0xFF);
                }
            }
            try (FileOutputStream fos = new FileOutputStream(dst)) {
                fos.write(rgb);
            }
            System.out.println(w + "x" + h);
        }
    }
}
"""


def bake_day() -> None:
    src = SRC_DAY_CLOUDS if SRC_DAY_CLOUDS.exists() and SRC_DAY_CLOUDS.stat().st_size > 1_000_000 else SRC_DAY_FALLBACK
    if not src.exists():
        raise FileNotFoundError(f"Missing NASA day texture: {src}")
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    if src.suffix.lower() == ".png":
        java_file = TMP_DIR / "SubsamplePng.java"
        raw_mid = TMP_DIR / "earth_day_mid.rgb"
        java_file.write_text(SUBSAMPLE_JAVA, encoding="utf-8")
        dims = subprocess.check_output(
            [JAVA, "-Xmx512m", str(java_file), str(src), str(raw_mid)],
            text=True,
        ).strip().splitlines()[-1]
        in_args = ["-f", "rawvideo", "-pix_fmt", "rgb24", "-s", dims, "-i", str(raw_mid)]
    else:
        in_args = ["-i", str(src)]

    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error", *in_args,
            "-vf", f"scale={TARGET_W}:{TARGET_H}:flags=lanczos,eq=contrast=1.12:saturation=1.15:brightness=0.02",
            "-c:v", "libwebp", "-quality", "88", str(OUT_DAY),
        ],
        check=True,
    )
    print(f"BAKED_DAY src={src.name} out={OUT_DAY.name} bytes={OUT_DAY.stat().st_size}")


def bake_night() -> None:
    if not SRC_NIGHT.exists():
        raise FileNotFoundError(f"Missing NASA night texture: {SRC_NIGHT}")
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            FFMPEG, "-y", "-v", "error", "-i", str(SRC_NIGHT),
            "-vf", f"scale={TARGET_W}:{TARGET_H}:flags=lanczos,eq=contrast=1.18:brightness=0.04",
            "-c:v", "libwebp", "-quality", "84", str(OUT_NIGHT),
        ],
        check=True,
    )
    print(f"BAKED_NIGHT src={SRC_NIGHT.name} out={OUT_NIGHT.name} bytes={OUT_NIGHT.stat().st_size}")


if __name__ == "__main__":
    bake_day()
    bake_night()
