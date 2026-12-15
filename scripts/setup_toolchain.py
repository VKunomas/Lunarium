#!/usr/bin/env python3
"""Set up portable user-space JDK 17, Gradle 8.10.2, and Android SDK 35 in .toolchain/."""
import argparse
import os
import pathlib
import shutil
import subprocess
import sys
import tarfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
TOOLCHAIN = ROOT / ".toolchain"
DOWNLOADS = TOOLCHAIN / "_downloads"
JDK_DIR = TOOLCHAIN / "jdk-17"
GRADLE_DIR = TOOLCHAIN / "gradle"
SDK_DIR = TOOLCHAIN / "android-sdk"
CMDLINE_DIR = SDK_DIR / "cmdline-tools" / "latest"
GRADLE_HOME = TOOLCHAIN / "gradle-home"
LOCAL_PROPS = ROOT / "android" / "local.properties"

JDK_URL = "https://api.adoptium.net/v3/binary/latest/17/ga/linux/x64/jdk/hotspot/normal/eclipse"
GRADLE_URL = "https://services.gradle.org/distributions/gradle-8.10.2-bin.zip"
CMDLINE_URL = "https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"


def run_cmd(cmd: list[str], env: dict[str, str] | None = None, input_text: str | None = None) -> None:
    res = subprocess.run(cmd, env=env, input=input_text, text=True, check=False)
    if res.returncode != 0:
        raise RuntimeError(f"Command failed ({res.returncode}): {' '.join(cmd)}")


def download_archives() -> None:
    DOWNLOADS.mkdir(parents=True, exist_ok=True)
    jobs = [
        (JDK_DIR / "bin" / "java", DOWNLOADS / "jdk-17.tar.gz", JDK_URL, "Temurin JDK 17"),
        (GRADLE_DIR / "bin" / "gradle", DOWNLOADS / "gradle-8.10.2-bin.zip", GRADLE_URL, "Gradle 8.10.2"),
        (CMDLINE_DIR / "bin" / "sdkmanager", DOWNLOADS / "commandlinetools.zip", CMDLINE_URL, "Android cmdline-tools"),
    ]
    for marker, dest, url, label in jobs:
        if marker.exists():
            print(f"[skip] {label} already installed")
            continue
        if dest.is_file() and dest.stat().st_size > 0:
            print(f"[skip] {label} archive already downloaded")
            continue
        tmp = dest.with_suffix(dest.suffix + ".part")
        if tmp.exists():
            tmp.unlink()
        print(f"[download] {label}...")
        run_cmd(["curl", "-fsSL", "-L", "-o", str(tmp), url])
        tmp.rename(dest)


def _strip_first_component(rel: str) -> str | None:
    parts = pathlib.PurePosixPath(rel).parts
    if len(parts) <= 1:
        return None
    return pathlib.PurePosixPath(*parts[1:]).as_posix()


def extract_tar_strip(archive: pathlib.Path, target_dir: pathlib.Path) -> None:
    if target_dir.exists():
        shutil.rmtree(target_dir)
    target_dir.mkdir(parents=True, exist_ok=True)
    with tarfile.open(archive, "r:gz") as tf:
        for member in tf.getmembers():
            stripped = _strip_first_component(member.name)
            if not stripped:
                continue
            dest = target_dir / stripped
            if member.isdir():
                dest.mkdir(parents=True, exist_ok=True)
            elif member.issym():
                dest.parent.mkdir(parents=True, exist_ok=True)
                if dest.exists() or dest.is_symlink():
                    dest.unlink()
                os.symlink(member.linkname, dest)
            elif member.isfile():
                dest.parent.mkdir(parents=True, exist_ok=True)
                src = tf.extractfile(member)
                if src is not None:
                    with src, open(dest, "wb") as out:
                        shutil.copyfileobj(src, out)
                    os.chmod(dest, member.mode & 0o777)


def extract_zip_strip(archive: pathlib.Path, target_dir: pathlib.Path) -> None:
    if target_dir.exists():
        shutil.rmtree(target_dir)
    target_dir.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(archive, "r") as zf:
        for info in zf.infolist():
            stripped = _strip_first_component(info.filename)
            if not stripped:
                continue
            dest = target_dir / stripped
            if info.is_dir():
                dest.mkdir(parents=True, exist_ok=True)
                continue
            dest.parent.mkdir(parents=True, exist_ok=True)
            with zf.open(info, "r") as src, open(dest, "wb") as out:
                shutil.copyfileobj(src, out)
            mode = (info.external_attr >> 16) & 0o777
            if mode:
                os.chmod(dest, mode)


def chmod_executables(bin_dir: pathlib.Path) -> None:
    if not bin_dir.is_dir():
        return
    for item in bin_dir.iterdir():
        if item.is_file():
            os.chmod(item, 0o755)


def extract_all() -> None:
    jdk_tar = DOWNLOADS / "jdk-17.tar.gz"
    if not (JDK_DIR / "bin" / "java").exists() and jdk_tar.is_file():
        print("[extract] Temurin JDK 17...")
        extract_tar_strip(jdk_tar, JDK_DIR)
        chmod_executables(JDK_DIR / "bin")

    gradle_zip = DOWNLOADS / "gradle-8.10.2-bin.zip"
    if not (GRADLE_DIR / "bin" / "gradle").exists() and gradle_zip.is_file():
        print("[extract] Gradle 8.10.2...")
        extract_zip_strip(gradle_zip, GRADLE_DIR)
        chmod_executables(GRADLE_DIR / "bin")

    cmd_zip = DOWNLOADS / "commandlinetools.zip"
    if not (CMDLINE_DIR / "bin" / "sdkmanager").exists() and cmd_zip.is_file():
        print("[extract] Android cmdline-tools...")
        extract_zip_strip(cmd_zip, CMDLINE_DIR)
        chmod_executables(CMDLINE_DIR / "bin")

    GRADLE_HOME.mkdir(parents=True, exist_ok=True)
    LOCAL_PROPS.write_text(f"sdk.dir={SDK_DIR}\n", encoding="utf-8")
    gradle_local = ROOT / "scripts" / "gradle_local.sh"
    if gradle_local.is_file():
        os.chmod(gradle_local, 0o755)
    if DOWNLOADS.exists():
        shutil.rmtree(DOWNLOADS)
        print("[cleanup] Removed raw downloads")


def fix_sdk_perms() -> None:
    bt_dir = SDK_DIR / "build-tools" / "35.0.0"
    if bt_dir.is_dir():
        for p in bt_dir.rglob("*"):
            if p.is_file() and p.suffix not in {".jar", ".txt", ".xml", ".properties", ".cfg"}:
                with open(p, "rb") as f:
                    hdr = f.read(4)
                if hdr == b"\x7fELF" or hdr.startswith(b"#!"):
                    os.chmod(p, 0o755)
    chmod_executables(CMDLINE_DIR / "bin")


def install_sdk() -> None:
    sdkmgr = CMDLINE_DIR / "bin" / "sdkmanager"
    if not sdkmgr.is_file():
        raise RuntimeError(f"sdkmanager not found at {sdkmgr}")
    env = os.environ.copy()
    env["JAVA_HOME"] = str(JDK_DIR)
    env["ANDROID_HOME"] = str(SDK_DIR)
    env["ANDROID_SDK_ROOT"] = str(SDK_DIR)
    env["PATH"] = f"{JDK_DIR / 'bin'}:{CMDLINE_DIR / 'bin'}:{env.get('PATH', '')}"

    print("[sdkmanager] Accepting licenses...")
    run_cmd([str(sdkmgr), f"--sdk_root={SDK_DIR}", "--licenses"], env=env, input_text="y\n" * 20)
    print("[sdkmanager] Installing platforms;android-35 and build-tools;35.0.0...")
    run_cmd([str(sdkmgr), f"--sdk_root={SDK_DIR}", "platforms;android-35", "build-tools;35.0.0"], env=env)


def main() -> int:
    parser = argparse.ArgumentParser(description="Portable Android toolchain setup")
    parser.add_argument("--download", action="store_true")
    parser.add_argument("--extract", action="store_true")
    parser.add_argument("--install-sdk", action="store_true")
    parser.add_argument("--fix-perms", action="store_true")
    args = parser.parse_args()

    run_all = not (args.download or args.extract or args.install_sdk or args.fix_perms)
    if args.download or run_all:
        download_archives()
    if args.extract or run_all:
        extract_all()
    if args.install_sdk or run_all:
        install_sdk()
    if args.fix_perms or run_all:
        fix_sdk_perms()
    print("TOOLCHAIN_SETUP_OK")
    return 0


if __name__ == "__main__":
    sys.exit(main())
