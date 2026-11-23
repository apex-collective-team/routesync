# Phase 09: Bus Admin & Super Admin Portals (Live Fleet & Schedule Control)

## Objective
Complete the 4-tier role system by building the **Bus Admin Portal** (trip creation/removal, stop-by-stop timing editor, automatic `schedule_version` bump) and the **Super Admin Portal** (fleet bus registration/deletion, `trackerHashId` assignment, Bus Admin/Driver account management, and corridor overview).

## Agents to Use
- **Primary:** `ai_workspace/agents/06_FIREBASE_PORTALS_AGENT.md`
- **Support:** `ai_workspace/agents/02_OFFLINE_DB_AND_SEED_AGENT.md` (local mirror sync helper)

## Exact Deliverables & Logic
1. **Initial Cloud Seed Utility (Admin-Triggered):**
   - Provide a clean one-tap **"Sync Local Seed to Cloud"** button inside Super Admin (only needed once when initializing a fresh Firestore database) that uploads the 4 Vamanjoor corridor routes, stops, buses, trips, and initial `meta/schedule_meta (version = 1)` to Firestore cleanly.
2. **`BusAdminScreen.kt` (Login: Staff ID + PIN):**
   - Select any Route & Direction to view all scheduled trips.
   - **Add New Trip:** Pick a registered Bus, departure time, and auto-fill/customize stop-by-stop timings.
   - **Edit Stop-by-Stop Timings:** Tap any trip to adjust individual stop arrival minutes (validates strictly ascending stop times so interpolation never breaks!).
   - **Delete Trip:** Remove an obsolete trip with a confirmation dialog.
   - **Atomic Publish:** Every save writes to Firestore, increments `meta/schedule_meta.scheduleVersion` by `+1`, and mirrors immediately to local Room so both the Admin device and every Commuter device (and every Bus Stand Timetable!) reflect the exact new timings.
3. **`SuperAdminScreen.kt` (Login: Admin Credentials):**
   - **Fleet Registry Tab:** Register a new bus (Bus Number, Display Name, unique hardware **`trackerHashId`**), edit an existing bus's `trackerHashId`, or deactivate/delete a bus.
   - **Staff & Admins Tab:** Add/remove Bus Admin and Driver accounts (assigning 4-digit PINs and Bus Numbers for Drivers).
   - **Corridors Tab:** Inspect active transit corridors and route counts, with the one-tap initial cloud catalog initializer.

## Edge Cases to Watch Out For
- **Timing Validation:** Prevent Bus Admin from saving a stop time that is earlier than the previous stop on the same trip (show a clear inline validation error).
- **Unique `trackerHashId`:** Trim whitespace and enforce non-empty `trackerHashId` when registering buses.
- **Sync Safety:** After Bus Admin increments `schedule_version`, verify Commuter devices pull the update silently on next open or via a clean pull-to-refresh / sync icon without wiping saved Favourites or Reminders.

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Log in as **Super Admin** on Device 1:
   - Run the one-tap **"Sync Local Seed to Cloud"** (first time only) to populate Firestore.
   - Register a new bus (e.g., `"KA-19-ZZ-9999"`, `"Express 3X"`, `trackerHashId = "TRK-3X-999"`). Confirm it appears in the fleet list.
2. Log in as **Bus Admin** on Device 1:
   - Edit an existing trip's Vamanjoor stop timing by +5 minutes (or add a new trip using `"Express 3X"`) and tap **Save & Publish**.
3. On **Device 2** (Commuter screen):
   - Reopen the app (or tap the refresh/sync button).
   - Verify the updated timing appears in **both** the main Bus Card list **and** inside the **Tap-a-Stop Bus Stand Timetable** bottom sheet!
   - Confirm your saved **Favourites** on Device 2 are still intact.
4. Commit: `git commit -m "feat(phase-09): bus admin timetable editor and super admin fleet portal"`.
