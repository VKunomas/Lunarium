#!/usr/bin/env python3
"""Static and formula-parity verifier for Phase 1 (app.lunarium pure native Compose core)."""
import json
import math
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
ANDROID = ROOT / "android"
SRC_ROOT = ANDROID / "app" / "src"

LEGACY_WEB_FILES = [
    "index.html", "style.css", "mobile.css", "app.js", "calendar.js",
    "moon.js", "mooncalc.js", "sky.js", "mobile.js", "moon-full.jpg", "moon-full.webp",
]

EXPECTED_FILES = [
    "android/app/src/main/java/app/lunarium/MainActivity.kt",
    "android/app/src/main/java/app/lunarium/domain/astronomy/MoonModels.kt",
    "android/app/src/main/java/app/lunarium/domain/astronomy/MoonEphemerisTables.kt",
    "android/app/src/main/java/app/lunarium/domain/astronomy/MoonCalculator.kt",
    "android/app/src/main/java/app/lunarium/domain/astronomy/MoonLighting.kt",
    "android/app/src/main/java/app/lunarium/domain/astronomy/LunarCalendarMath.kt",
    "android/app/src/main/java/app/lunarium/ui/LunariumApp.kt",
    "android/app/src/main/java/app/lunarium/ui/theme/LunariumTheme.kt",
    "android/app/src/main/java/app/lunarium/ui/i18n/LunariumStrings.kt",
    "android/app/src/main/java/app/lunarium/ui/i18n/LunariumCopy.kt",
    "android/app/src/main/java/app/lunarium/ui/components/LunariumChrome.kt",
    "android/app/src/main/java/app/lunarium/ui/components/LunariumIcons.kt",
    "android/app/src/main/java/app/lunarium/ui/sky/StarSkyCanvas.kt",
    "android/app/src/main/java/app/lunarium/ui/moon/MoonDiskCanvas.kt",
    "android/app/src/main/java/app/lunarium/ui/moon/MiniMoonCanvas.kt",
    "android/app/src/main/java/app/lunarium/ui/screens/MoonTodayScreen.kt",
    "android/app/src/main/java/app/lunarium/ui/screens/CalendarScreen.kt",
    "android/app/src/main/java/app/lunarium/ui/screens/MyMoonScreen.kt",
    "android/app/src/main/java/app/lunarium/ui/screens/PlaceholderTabs.kt",
    "android/app/src/test/java/app/lunarium/domain/astronomy/MoonCalculatorParityTest.kt",
    "android/app/src/test/java/app/lunarium/domain/astronomy/MoonLightingAndScrubTest.kt",
    "android/app/src/test/java/app/lunarium/domain/astronomy/LunarCalendarAndBirthdayTest.kt",
]

GREEN_LINE_BAND = 300
RED_LINE_LIMIT = 400


def strip_comments_and_strings(src: str) -> str:
    out: list[str] = []
    i = 0
    n = len(src)
    while i < n:
        c = src[i]
        nxt = src[i + 1] if i + 1 < n else ""
        if c == "/" and nxt == "/":
            i += 2
            while i < n and src[i] != "\n":
                i += 1
        elif c == "/" and nxt == "*":
            i += 2
            while i + 1 < n and not (src[i] == "*" and src[i + 1] == "/"):
                i += 1
            i += 2
        elif src[i:i + 3] == '"""':
            i += 3
            while i + 2 < n and src[i:i + 3] != '"""':
                i += 1
            i += 3
        elif c in ('"', "'"):
            q = c
            i += 1
            while i < n:
                if src[i] == "\\":
                    i += 2
                elif src[i] == q:
                    i += 1
                    break
                else:
                    i += 1
        else:
            out.append(c)
            i += 1
    return "".join(out)


def check_balanced_delimiters(text: str, rel_path: str, errors: list[str]) -> None:
    cleaned = strip_comments_and_strings(text)
    pairs = {"{": "}", "(": ")", "[": "]"}
    closing = {v: k for k, v in pairs.items()}
    stack: list[str] = []
    for ch in cleaned:
        if ch in pairs:
            stack.append(ch)
        elif ch in closing:
            if not stack or stack[-1] != closing[ch]:
                errors.append(f"Unbalanced delimiter {ch!r} in {rel_path}")
                return
            stack.pop()
    if stack:
        errors.append(f"Unclosed delimiter(s) {stack} in {rel_path}")


def check_rename_and_cleanup(errors: list[str]) -> None:
    for old_dir in (
        SRC_ROOT / "main" / "java" / "app" / "mooncover",
        SRC_ROOT / "test" / "java" / "app" / "mooncover",
    ):
        if old_dir.exists():
            errors.append(f"Legacy directory still exists: {old_dir.relative_to(ROOT)}")

    for name in LEGACY_WEB_FILES:
        if (ROOT / name).exists():
            errors.append(f"Legacy root web file still exists: {name}")

    if (SRC_ROOT / "main" / "assets" / "www").exists():
        errors.append("Legacy android/app/src/main/assets/www directory still exists")

    profile_path = ROOT / "_agents" / "profile.json"
    profile = json.loads(profile_path.read_text(encoding="utf-8"))
    if profile.get("project_id") != "lunarium":
        errors.append(f"profile.json project_id expected 'lunarium', got {profile.get('project_id')!r}")

    targets = [
        profile_path,
        ROOT / "README.md",
        ROOT / "scripts" / "verify_apk.py",
        ANDROID / "app" / "build.gradle",
        ANDROID / "app" / "proguard-rules.pro",
        ANDROID / "settings.gradle",
        ANDROID / "build.gradle",
    ]
    for folder in (SRC_ROOT / "main", SRC_ROOT / "test"):
        for p in folder.rglob("*"):
            if p.is_file() and p.suffix in {".kt", ".java", ".xml"}:
                targets.append(p)

    pattern = re.compile(r"mooncover|moon-cover|moon cover", re.IGNORECASE)
    for path in targets:
        if pattern.search(path.read_text(encoding="utf-8")):
            errors.append(f"Leftover mooncover reference in {path.relative_to(ROOT)}")

    gradle_txt = (ANDROID / "app" / "build.gradle").read_text(encoding="utf-8")
    if 'namespace "app.lunarium"' not in gradle_txt:
        errors.append('build.gradle missing namespace "app.lunarium"')
    if 'applicationId "app.lunarium"' not in gradle_txt:
        errors.append('build.gradle missing applicationId "app.lunarium"')
    if "syncWebAssets" in gradle_txt:
        errors.append("build.gradle still contains legacy syncWebAssets task")

    manifest_txt = (SRC_ROOT / "main" / "AndroidManifest.xml").read_text(encoding="utf-8")
    styles_txt = (SRC_ROOT / "main" / "res" / "values" / "styles.xml").read_text(encoding="utf-8")
    if "@style/Theme.Lunarium" not in manifest_txt:
        errors.append("AndroidManifest.xml missing @style/Theme.Lunarium")
    if 'name="Theme.Lunarium"' not in styles_txt:
        errors.append("styles.xml missing Theme.Lunarium")


def check_kotlin_and_java_files(errors: list[str]) -> list[tuple[str, int]]:
    counts: list[tuple[str, int]] = []
    for rel in EXPECTED_FILES:
        if not (ROOT / rel).is_file():
            errors.append(f"Missing expected source/test file: {rel}")

    forbidden_global = (
        ("java.time.", "java.time.* is forbidden on minSdk 24"),
        ("RuntimeShader", "RuntimeShader (API 33+) is forbidden on minSdk 24"),
        ("androidx.compose.material.icons", "material-icons dependency is not included"),
    )

    runtime_shader_allowlist = (
        "android/app/src/main/java/app/lunarium/ui/components/TelescopeAtmosphereFx.kt"
    )
    runtime_shader_guards = ("Build.VERSION_CODES.TIRAMISU", "@RequiresApi")

    for folder in (SRC_ROOT / "main" / "java", SRC_ROOT / "test" / "java"):
        for p in sorted(folder.rglob("*")):
            if not p.is_file() or p.suffix not in {".kt", ".java"}:
                continue
            rel = p.relative_to(ROOT).as_posix()
            text = p.read_text(encoding="utf-8")
            lines = text.splitlines()
            counts.append((rel, len(lines)))
            if len(lines) > RED_LINE_LIMIT:
                errors.append(f"Line limit > {RED_LINE_LIMIT} ({len(lines)} lines) in {rel}")

            check_balanced_delimiters(text, rel, errors)

            rel_pkg = p.parent.relative_to(folder).as_posix().replace("/", ".")
            pkg_match = re.search(r"^\s*package\s+([a-zA-Z0-9_.]+)", text, re.MULTILINE)
            if not pkg_match or pkg_match.group(1) != rel_pkg:
                errors.append(f"Package mismatch in {rel}: found {pkg_match.group(1) if pkg_match else None}, expected {rel_pkg}")

            for token, reason in forbidden_global:
                if token in text:
                    if token == "RuntimeShader" and rel == runtime_shader_allowlist:
                        code_only = strip_comments_and_strings(text)
                        missing = [g for g in runtime_shader_guards if g not in code_only]
                        if missing:
                            errors.append(
                                f"RuntimeShader in {rel} missing required guard(s): {', '.join(missing)}"
                            )
                        continue
                    errors.append(f"Forbidden token {token!r} ({reason}) in {rel}")

            if "domain/astronomy/" in rel and re.search(r"^\s*import\s+android\.", text, re.MULTILINE):
                errors.append(f"Forbidden android.* import in pure astronomy file {rel}")

    return counts


def check_assets_and_moon_lighting_parity(errors: list[str]) -> None:
    res_webp = SRC_ROOT / "main" / "res" / "drawable-nodpi" / "moon_full.webp"
    if not res_webp.is_file():
        errors.append("Missing res/drawable-nodpi/moon_full.webp")
    else:
        raw = res_webp.read_bytes()
        if len(raw) < 10_000 or raw[:4] != b"RIFF" or raw[8:12] != b"WEBP":
            errors.append("res/drawable-nodpi/moon_full.webp is not a valid WebP image")

    lighting_kt = (SRC_ROOT / "main" / "java" / "app" / "lunarium" / "domain" / "astronomy" / "MoonLighting.kt").read_text(encoding="utf-8")
    kt_checks = [
        "DISK_RADIUS_RATIO = 0.965",
        "TERMINATOR_SOFTNESS = 0.07",
        "EARTHSHINE_FLOOR = 0.17",
        "SHADOW_R = 5",
        "SHADOW_G = 7",
        "SHADOW_B = 15",
        "normPhase < 0.5",
        "3.0 - 2.0 * rawT",
        "0.985",
        "0.02",
    ]
    for tok in kt_checks:
        if tok not in lighting_kt:
            errors.append(f"MoonLighting.kt missing parity constant/expression {tok!r}")

    for phase, illum in [(0.0, 0.0), (0.25, 0.5), (0.5, 1.0), (0.75, 0.5), (0.15, 0.22), (0.85, 0.22)]:
        ci = 2.0 * illum - 1.0
        si = math.sqrt(max(0.0, 1.0 - ci * ci))
        side = 1.0 if phase < 0.5 else -1.0
        lx, lz = side * si, ci
        mu = 0.6 * lx + 0.8 * lz
        t = max(0.0, min(1.0, (mu + 0.07) / 0.14))
        t = t * t * (3.0 - 2.0 * t)
        alpha = 1.0 - (0.17 + 0.83 * t)
        assert 0.0 <= alpha <= 0.83 + 1e-12


def check_offline_guards(errors: list[str]) -> None:
    forbidden_tokens = (
        "android.permission.INTERNET",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "HttpURLConnection",
        "HttpsURLConnection",
        "UpdateChecker",
        "SELF_UPDATE_ENABLED",
    )
    for p in sorted(SRC_ROOT.rglob("*")):
        if not p.is_file() or p.suffix not in {".kt", ".java", ".xml"}:
            continue
        text = p.read_text(encoding="utf-8")
        rel = p.relative_to(ROOT).as_posix()
        for tok in forbidden_tokens:
            if tok in text:
                errors.append(f"Forbidden network/self-update token {tok!r} in {rel}")


def main() -> int:
    errors: list[str] = []
    check_rename_and_cleanup(errors)
    counts = check_kotlin_and_java_files(errors)
    check_assets_and_moon_lighting_parity(errors)
    check_offline_guards(errors)

    if errors:
        for e in errors:
            print(f"FAIL: {e}", file=sys.stderr)
        return 1

    yellow_count = sum(1 for _, n in counts if GREEN_LINE_BAND < n <= RED_LINE_LIMIT)
    max_rel, max_lines = max(counts, key=lambda x: x[1])
    print(f"K03_STATIC_OK files={len(counts)} yellow={yellow_count} max_lines={max_lines} ({max_rel})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
