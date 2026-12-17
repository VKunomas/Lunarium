# Lunarium — Local Workspace Rules

Extends global `orchestration-core` rules and `_agents/profile.json` for this workspace.

## APK Builds & Verification
- **Test-first APK policy (D-10):** Never build a release APK (`Lunarium.apk` / `:app:assembleRelease`) until visual and functional changes have been tested and approved by the owner in the side-by-side test build (`Lunarium-Test.apk` / `:app:assembleLocalTest`, «Лунариум Тест»).
- **Executor-only builds & heavy checks:** Always delegate APK builds (both `localTest` and `release`) and heavy verification suites strictly to an `executor` worker via a scoped passport — never run APK builds directly from Architect.
