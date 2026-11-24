# RouteSync — Antigravity CLI Root Context

**MANDATORY STARTUP INSTRUCTION FOR EVERY AI / ANTIGRAVITY CLI SESSION:**
Before reading, editing, or generating ANY file in this repository, you MUST first read:
1. `ai_workspace/MASTER_SYSTEM_PROMPT.md`
2. `ai_workspace/ARCHITECTURE_AND_STRUCTURE.md`
3. The specific Agent file(s) and Phase Prompt file requested by the user inside `ai_workspace/agents/` and `ai_workspace/prompts/`.

## Quick Project Facts (Do Not Violate)
- **Package / Namespace:** `com.apex.routesync`
- **Git Default Branch:** `master` (never commit untested breaking code to `master`)
- **Stack:** Kotlin `2.4.21`, Jetpack Compose (Material 3, BOM `2026.11.01`), AGP `9.4.1`, KSP `2.3.12`, Room `2.8.0`, DataStore `1.3.0`, Navigation Compose `2.10.2`, OSMdroid `6.1.20`, Firebase BoM `35.2.0` (`firebase-firestore`, NO `-ktx` artifacts), `AlarmManager`, Manual DI (`AppContainer`).
- **Architecture Law:** 100% Offline-First Local Core (Room + Device Clock) with Lightweight Optional Cloud Sync (Firebase Firestore). Commuter flow is **strictly Zero-Login**.
- **White-Label Law:** Never hardcode the app name, logo drawable, theme hex colors, share message copy, arrival window (`±2.5 min`), alert expiry (`90 min`), or map coordinates inside UI or logic files. Always reference `core/config/AppBranding.kt`, `core/config/TransitConfig.kt`, and `res/values/strings.xml`.
- **Scope Law:** Build ONLY the planned features. Never invent extra user-facing features or pull in deferred backlog items (crowd-sourced bus full toggle, fare estimator, walking offset) unless explicitly instructed.

## Git Policy
- NEVER run `git commit` or `git push`. Leave all changes uncommitted so the user can review, test, and split commits manually.
