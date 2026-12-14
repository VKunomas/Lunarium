# T-01 — Initialize Git Baseline, `.gitignore`, and Android Toolchain Probe

## Live Handoff
- **Status:** `✓` done
- **Assigned Architect:** `gemini-4-neon-high` (`scout` & `executor`: `gemini-4-hydrogen-high`)
- **Stop Point:** Completed and verified (`Passport-ID: T-01-git-baseline`).
- **Findings:** Git initialized on `main`; `.gitignore` created excluding `.cache/`, build dirs, keystores, and synced assets. Machine has `node v24.18.0`, `python3 3.12.3`, `curl 8.5.0`, `wget 1.21.4`, `git 2.43.0`, `7.8G` free disk; no JDK, Android SDK, Gradle, `unzip`, or Docker/Podman installed locally. Total 9 root web assets = `215,140` bytes (`sky.js` = 449L, `app.js` = 309L).
- **Next Concrete Step:** Proceed to `T-02` (responsive phone layout & touch targets); for `T-05`, support both local portable JDK/SDK build and GitHub Actions APK CI.
- **Files in Flight:** none (closed)

---

## Goal & Why First
`orchestration-core` Executor stop-hooks verify `git status --porcelain` against the active passport whitelist. Initializing Git + `.gitignore` first gives every subsequent task deterministic change tracking, while probing local JDK/Android SDK availability lets Neon High confirm whether `T-05` compiles locally, via portable SDK/JDK download, or via GitHub Actions CI (or both).

## Scout Recon Checklist (`scout` — `gemini-4-hydrogen-high`, read-only)
1. Probe machine for any installed JDK (`17+`), Android SDK / command-line tools, Gradle, or container engines (`docker`, `podman`) outside default PATH.
2. Confirm exact byte size and line counts of all 9 root web assets.
3. Report findings concisely so Architect can record any toolchain decision in `_plan/DECISIONS.md` before `T-05`.

## Executor Passport Blueprint (`executor` — `gemini-4-hydrogen-high`)
- **Passport-ID:** `T-01-git-baseline`
- **Metric:** `0 git tracking + unignored hook cache -> initialized git repo with clean .gitignore excluding .cache/, build outputs, keystores, and synced android assets`
- **File Whitelist:**
  - `.gitignore`

### Acceptance Criteria
1. Git repository is initialized on branch `main` (do **not** run `git commit` unless owner explicitly sends `! коммит` / `! commit`).
2. `.gitignore` excludes `.cache/`, `node_modules/`, `android/.gradle/`, `android/build/`, `android/app/build/`, `android/local.properties`, `android/app/src/main/assets/www/`, `*.keystore`, `*.jks`, and `*.apk` build outputs.
3. All existing web files and `_plan/` / `_agents/` remain intact with zero unintended edits.

### Verification Commands
- `git status --short`
- `test -f .gitignore && grep -q '^\.cache/' .gitignore && grep -q 'assets/www/' .gitignore`
