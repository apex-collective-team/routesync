# Antigravity CLI Operational Rules for RouteSync

## Session Initialization
- Always load `ai_workspace/MASTER_SYSTEM_PROMPT.md` as system law.
- Check `git status` and confirm the current branch before making multi-file edits.
- Only operate on files belonging to the active Phase Prompt (`ai_workspace/prompts/PHASE_XX_*.md`).

## Safe Build & Verification Rules
- Never upgrade `agp` above `9.4.1` in `gradle/libs.versions.toml` (the team's stable Android Studio Quail 4 supports up to AGP `9.4.1`).
- Never add `repositories {}` blocks inside `app/build.gradle.kts` (`settings.gradle.kts` enforces `RepositoriesMode.FAIL_ON_PROJECT_REPOS`).
- Never add deprecated `firebase-*-ktx` libraries (removed in Firebase BoM 34.0.0+). Always use the main module (`com.google.firebase:firebase-firestore`).
- Never add Dagger/Hilt. Dependency injection is handled cleanly via `core/di/AppContainer.kt`.
- After every phase implementation, run:
  ```powershell
  .\gradlew.bat :app:assembleDebug
  ```
  (and `.\gradlew.bat :app:testDebugUnitTest` for logic phases) to verify zero compile errors before handing off for physical phone / emulator testing.

## File Ownership Guardrails
- Do not modify files outside the active Phase's "Files to Create / Update" list without stating why.
- Keep commits atomic: one phase = one clean tested commit (or feature branch PR into `master`).
