#!/usr/bin/env python3
"""Verify pure native Lunarium APK assets, permission policy, size, and signature."""
import argparse
import pathlib
import shutil
import subprocess
import sys
import tempfile
import zipfile

REQUIRED_NATIVE_EXACT = ("AndroidManifest.xml", "resources.arsc")
FORBIDDEN_PREFIXES = ("_plan/", "_agents/", ".git/", ".cache/", ".toolchain/", "scripts/", "assets/www/")
ALLOWED_PERMISSIONS = {
    # Runtime opt-in only (API 33+) when user enables offline lunar reminders in Settings.
    "android.permission.POST_NOTIFICATIONS",
    # Non-sensitive system permissions for offline boot alarm reschedule & Glance/WorkManager runtime.
    "android.permission.WAKE_LOCK",
    # Passively merged by AndroidX WorkManager (via Glance widgets) without network transmission.
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.RECEIVE_BOOT_COMPLETED",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.VIBRATE",
    # Internal signature-level permission merged by androidx.core; grants no user/device access.
    "app.lunarium.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
    "app.lunarium.test.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}
FORBIDDEN_PERMISSIONS = (
    "INTERNET", "REQUEST_INSTALL_PACKAGES",
    "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION", "CAMERA", "RECORD_AUDIO",
    "READ_CONTACTS", "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE",
    "SCHEDULE_EXACT_ALARM", "USE_EXACT_ALARM",
)
DEFAULT_MAX_BYTES = 16_777_216  # 16 MiB


def verify_apk(apk_path: pathlib.Path, max_bytes: int = DEFAULT_MAX_BYTES,
               use_tools: bool = True) -> list[str]:
    errors: list[str] = []
    if not apk_path.is_file():
        return [f"APK not found: {apk_path}"]
    size = apk_path.stat().st_size
    if size > max_bytes:
        errors.append(f"APK size {size} exceeds limit {max_bytes}")

    raw = apk_path.read_bytes()
    try:
        with zipfile.ZipFile(apk_path, "r") as zf:
            infos = {info.filename: info for info in zf.infolist()}
            for name in REQUIRED_NATIVE_EXACT:
                if name not in infos:
                    errors.append(f"Missing required native entry: {name}")
                elif infos[name].file_size <= 0:
                    errors.append(f"Empty required native entry: {name}")

            if not any(f.startswith("classes") and f.endswith(".dex") and "/" not in f and infos[f].file_size > 0 for f in infos):
                errors.append("Missing non-empty classes*.dex in APK")

            if not any(f.startswith("res/") and f.endswith(".webp") and infos[f].file_size > 0 for f in infos):
                errors.append("Missing bundled .webp resource under res/")

            for fname in infos:
                if any(fname.startswith(p) or f"/{p}" in fname for p in FORBIDDEN_PREFIXES):
                    errors.append(f"Forbidden entry in APK: {fname}")

            if "AndroidManifest.xml" in infos:
                manifest = zf.read("AndroidManifest.xml")
                for short in FORBIDDEN_PERMISSIONS:
                    perm = f"android.permission.{short}"
                    if perm.encode("utf-8") in manifest or perm.encode("utf-16le") in manifest:
                        errors.append(f"Forbidden permission found in AndroidManifest.xml: {perm}")

            has_v1 = any(
                f.startswith("META-INF/") and f.endswith(".SF") and "/" not in f[9:]
                for f in infos
            )
            has_v2 = b"APK Sig Block 42" in raw
            if not (has_v1 or has_v2):
                errors.append("No APK signature found (META-INF/*.SF or APK Sig Block 42)")
    except zipfile.BadZipFile as exc:
        return [f"Invalid APK zip: {exc}"]

    aapt2 = shutil.which("aapt2") if use_tools else None
    if aapt2:
        res = subprocess.run([aapt2, "dump", "permissions", str(apk_path)],
                             capture_output=True, text=True, check=False)
        if res.returncode != 0:
            errors.append(f"aapt2 dump permissions failed: {res.stderr.strip()}")
        else:
            for line in res.stdout.splitlines():
                line = line.strip()
                if line.startswith("uses-permission:"):
                    marker = "name='"
                    if marker in line:
                        name = line.split(marker, 1)[1].split("'", 1)[0]
                    else:
                        name = line.split(":", 1)[1].strip()
                    if name not in ALLOWED_PERMISSIONS:
                        errors.append(f"Disallowed permission reported by aapt2: {name}")

    apksigner = shutil.which("apksigner") if use_tools else None
    if apksigner:
        res = subprocess.run([apksigner, "verify", str(apk_path)],
                             capture_output=True, text=True, check=False)
        if res.returncode != 0:
            errors.append(f"apksigner verify failed: {res.stderr.strip()}")
    return errors


def _write_synthetic(path: pathlib.Path, omit: str | None = None,
                     extra: tuple[str, bytes] | None = None,
                     manifest: bytes = b"<manifest/>") -> None:
    with zipfile.ZipFile(path, "w") as zf:
        zf.writestr("AndroidManifest.xml", manifest)
        zf.writestr("META-INF/CERT.SF", "Signature-Version: 1.0\n")
        if omit != "classes.dex":
            zf.writestr("classes.dex", b"dex\n035\x00")
        if omit != "resources.arsc":
            zf.writestr("resources.arsc", b"arsc")
        if omit != "res/drawable/moon_full.webp":
            zf.writestr("res/drawable-nodpi-v4/moon_full.webp", b"RIFF\x00\x00\x00\x00WEBP")
        if extra:
            zf.writestr(extra[0], extra[1])


def self_test() -> int:
    with tempfile.TemporaryDirectory() as tmp:
        d = pathlib.Path(tmp)
        good = d / "good.apk"
        good_manifest = "\n".join(sorted(ALLOWED_PERMISSIONS)).encode("utf-16le")
        _write_synthetic(good, manifest=good_manifest)
        errs = verify_apk(good, use_tools=False)
        assert not errs, f"Expected valid native APK (with allowed permissions) to pass, got: {errs}"
        assert {
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.WAKE_LOCK",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.RECEIVE_BOOT_COMPLETED",
            "android.permission.FOREGROUND_SERVICE",
        }.issubset(ALLOWED_PERMISSIONS)
        assert "android.permission.INTERNET" not in ALLOWED_PERMISSIONS
        assert "android.permission.REQUEST_INSTALL_PACKAGES" not in ALLOWED_PERMISSIONS

        bad_internet = d / "internet.apk"
        _write_synthetic(bad_internet, manifest="android.permission.INTERNET".encode("utf-16le"))
        assert verify_apk(bad_internet, use_tools=False), "Expected INTERNET permission APK to fail"

        bad_install = d / "self_update.apk"
        _write_synthetic(bad_install, manifest="android.permission.REQUEST_INSTALL_PACKAGES".encode("utf-16le"))
        assert verify_apk(bad_install, use_tools=False), "Expected REQUEST_INSTALL_PACKAGES permission APK to fail"

        bad_dex = d / "missing_dex.apk"
        _write_synthetic(bad_dex, omit="classes.dex")
        assert verify_apk(bad_dex, use_tools=False), "Expected APK without classes.dex to fail"

        bad_web = d / "legacy_web.apk"
        _write_synthetic(bad_web, extra=("assets/www/index.html", b"legacy"))
        assert verify_apk(bad_web, use_tools=False), "Expected APK with assets/www/ to fail"

        bad_leak = d / "leak.apk"
        _write_synthetic(bad_leak, extra=("_plan/secret.txt", b"leak"))
        assert verify_apk(bad_leak, use_tools=False), "Expected leaked _plan/ APK to fail"

        bad_perm = d / "perm.apk"
        _write_synthetic(bad_perm, manifest="android.permission.CAMERA".encode("utf-16le"))
        assert verify_apk(bad_perm, use_tools=False), "Expected CAMERA permission APK to fail"

        bad_exact = d / "exact_alarm.apk"
        _write_synthetic(bad_exact, manifest="android.permission.SCHEDULE_EXACT_ALARM".encode("utf-16le"))
        assert verify_apk(bad_exact, use_tools=False), "Expected SCHEDULE_EXACT_ALARM permission APK to fail"
    print("SELF_TEST_OK")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="Verify Lunarium APK")
    parser.add_argument("apk_path", nargs="?", help="Path to APK file")
    parser.add_argument("--max-bytes", type=int, default=DEFAULT_MAX_BYTES,
                        help="Maximum allowed APK size in bytes (default: 16 MiB)")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test:
        return self_test()
    if not args.apk_path:
        parser.error("apk_path is required unless --self-test is set")
    errs = verify_apk(pathlib.Path(args.apk_path), args.max_bytes)
    if errs:
        for e in errs:
            print(f"FAIL: {e}", file=sys.stderr)
        return 1
    print(f"APK_OK {args.apk_path}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
