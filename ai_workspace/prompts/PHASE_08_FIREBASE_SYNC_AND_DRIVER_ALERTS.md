# Phase 08: Firebase Firestore Sync & Driver Live Emergency Alerts

## Manual Prerequisite Before Running This Phase
1. Create a free Firebase Spark project in the Firebase Console, register Android package `com.example.routesync`, and enable **Cloud Firestore** (start in test mode for development/demo, or set clean rules).
2. Download `google-services.json` and place it at:
   `app/google-services.json`
3. Now run this Phase Prompt!

## Objective
Enable Firebase Firestore safely, implement silent startup `schedule_version` checking (1 tiny read!), protect local Favourites/Reminders during sync, build the PIN-based `StaffLoginScreen`, and deliver the **Driver Portal** with 4 one-tap 90-minute auto-expiring emergency alerts rendered live on the Commuter screen.

## Agents to Use
- **Primary:** `ai_workspace/agents/06_FIREBASE_PORTALS_AGENT.md`
- **Support:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md` (`DriverAlertBanner` on `CommuterScreen`)

## Exact Deliverables & Logic
1. **Enable Google Services Plugin:**
   - Uncomment `alias(libs.plugins.google.services)` in `app/build.gradle.kts` (verify `com.google.firebase:firebase-firestore` is via BoM `35.2.0`, NO `-ktx`).
2. **`data/remote/FirestoreModels.kt` & `FirestoreSyncManager.kt`:**
   - **Startup Version Check (`syncIfNeeded()`):**
     - Reads ONLY `meta/schedule_meta.scheduleVersion` with a safe timeout/try-catch.
     - If `remoteVersion > localDataStoreVersion`, fetches `routes`, `stops`, `buses`, `trips` (with embedded `stopTimes`), calls `transitDao.replaceTransitCatalog(...)`, and updates `DataStore[scheduleVersion]`.
     - If offline or Firestore empty/unreachable, logs safely and leaves local Room catalog intact (zero crashes!).
   - **Live Driver Alerts Listener (`observeActiveDriverAlerts(): Flow<List<ActiveDriverAlert>>`):**
     - Listens to `driver_alerts` collection via `callbackFlow` + `addSnapshotListener` (properly removes listener in `awaitClose`).
     - Filters strictly to `expiresAtMs > System.currentTimeMillis()` (enforcing 90-minute auto-expiry on the client without Cloud Functions).
     - Emits empty list gracefully when offline.
3. **Commuter Alert Integration (`DriverAlertBanner.kt`):**
   - Renders a high-contrast Material 3 warning banner at the top of the bus list when any bus on the active route has an unexpired driver alert (showing Bus Name, Alert Type, and remaining time).
   - Automatically turns that bus card's status pill to **Delayed (Red)**.
4. **`StaffLoginScreen.kt` & `DriverPortalScreen.kt`:**
   - Clean role tabs: **Driver** (Bus Number + 4-Digit PIN), **Bus Admin** (Staff ID + PIN), **Super Admin** (Admin ID + PIN).
   - Authenticates against Firestore `staff_accounts` with offline Room fallback (`StaffDao`).
   - **Driver Portal:** Shows assigned Bus Name/Number + 4 large, tactile one-tap alert buttons:
     1. **Traffic Delay**
     2. **Breakdown**
     3. **Roadblock**
     4. **Bus Full**
     Plus a **Clear Active Alert** button and live countdown showing remaining minutes until the 90-minute auto-expiry.

## Edge Cases to Watch Out For
- **CRITICAL:** Airplane Mode startup MUST remain 100% crash-free and instant—never block UI rendering waiting for Firestore.
- **CRITICAL:** Verify `FavouriteEntity` and `ReminderEntity` rows survive a remote schedule sync untouched.
- If a driver taps a second alert button while an alert is already active, overwrite the same `driver_alerts/{busId}` document cleanly (no duplicate banners).

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Test **Airplane Mode Cold Launch** first: kill app, enable Airplane Mode, open app -> verify zero crashes and instant local schedules.
2. Turn internet ON on two devices (or Phone + Emulator):
   - On **Device 1**, tap the top-right **Staff Portal** icon -> select **Driver** -> log in with the seeded Driver Bus Number & 4-digit PIN -> tap **Traffic Delay**.
   - On **Device 2** (Commuter screen), confirm the **Red Driver Alert Banner** appears live within 2–3 seconds and the affected bus card pill switches to **Delayed (Red)**.
   - On **Device 1**, tap **Clear Active Alert** -> confirm the banner vanishes on **Device 2**.
3. Commit: `git commit -m "feat(phase-08): firestore version sync and driver 90-min emergency alerts"`.
