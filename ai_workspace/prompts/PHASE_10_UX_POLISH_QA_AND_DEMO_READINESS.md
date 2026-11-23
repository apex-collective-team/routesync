# Phase 10: UX Polish, Edge-Case Hardening & 2-Phone Live Demo QA

## Objective
Perform a thorough engineering audit across offline stability, R8 release rules, visual polish, white-label verification, and live 2-phone presentation rehearsal so RouteSync is rock-solid for final evaluation.

## Agents to Use
- **Primary:** `ai_workspace/agents/07_BUILD_QA_GATEKEEPER.md`
- **Support:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md` (minor visual polish only—NO new features!)

## Exact Deliverables & Logic
1. **R8 / Release Keep Rules (`app/src/main/keepRules/rules.keep`):**
   - Add proper keep rules for OSMdroid (`org.osmdroid.**`), Firestore DTO models (`com.example.routesync.data.remote.**`), and Room entities so release builds never strip required classes.
2. **UX & Visual Consistency Audit:**
   - Add a subtle, non-intrusive **Offline Mode** pill in the top bar when network is unavailable (purely informational—reassures evaluators the app is running 100% locally!).
   - Verify consistent padding, dark/light Material 3 readability, empty-state messaging, and clean back-button navigation across Commuter and all 3 Staff portals.
   - Confirm zero `TODO` stubs or dead buttons exist anywhere.
3. **Full Edge-Case Audit:**
   - Cold launch in Airplane Mode.
   - Late-night schedule rollover check.
   - Rapidly toggling Track ON/OFF and expanding/collapsing the map 10 times (check Logcat for zero leaks/crashes).
   - White-label sanity check: confirm `AppBranding.kt`, `TransitConfig.kt`, `strings.xml`, and `ic_brand_logo.xml` are the ONLY places holding brand identity and tuning numbers.
4. **Update `readme.md`:**
   - Replace the 1-line placeholder `# RouteSync` with a clean team README summarizing setup, architecture, demo credentials, and build commands.

## Build & Test Check
```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```
Confirm zero compile errors and 100% passing unit tests.

## Final 2-Phone Live Demo Rehearsal Checklist
1. **Offline Resilience Demo (Device 2 in Airplane Mode):**
   - Open app -> Instant load -> Swap direction (`⇅`) -> Tap Vamanjoor pin on map -> Show Bus Stand Timetable -> Toggle **Track** -> Expand map to 88% -> Show moving bus + `trackerHashId`.
2. **Live Driver Alert Demo (Internet ON):**
   - Device 1 (Driver Portal) taps **Traffic Delay** -> Device 2 immediately displays the red warning banner and marks bus **Delayed**.
3. **Live Bus Admin Sync Demo:**
   - Device 1 (Bus Admin) edits a stop time and publishes -> Device 2 syncs silently and shows the updated time in both the bus list and Bus Stand Timetable while keeping Favourites intact.
4. **Super Admin Governance Demo:**
   - Device 1 (Super Admin) shows registered fleet, unique `trackerHashId` tags, and Bus Admin controls.
5. Tag your final release: `git commit -m "chore(phase-10): qa polish, r8 rules, and demo readiness"` & `git tag v1.0-demo`.
