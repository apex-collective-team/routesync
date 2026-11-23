# Phase 02: Offline Room Database & Vamanjoor Corridor Seed Data

## Objective
Build the complete Room `2.8.0` offline SQLite schema, DAOs, Preferences DataStore (`1.3.0`), and pre-populated `assets/seed_routes.json` covering 4 broad Vamanjoor-corridor routes with realistic coordinates and all-day schedules (06:00 AM – 10:30 PM).

## Agents to Use
- **Primary:** `ai_workspace/agents/02_OFFLINE_DB_AND_SEED_AGENT.md`
- **Support:** `ai_workspace/agents/01_LEAD_ARCHITECT.md` (wire `AppContainer`)

## Exact Deliverables & Logic
1. **Room Entities (`data/local/entity/`):**
   - `RouteEntity`, `StopEntity`, `BusEntity` (includes `trackerHashId`), `TripEntity` (`direction`: `TO_CAMPUS` / `FROM_CAMPUS`, `departureMinutes`), `StopTimeEntity` (`tripId`, `stopId`, `stopOrder`, `arrivalMinutes`), `FavouriteEntity`, `ReminderEntity`, `StaffAccountEntity`.
2. **Room DAOs (`data/local/dao/`):**
   - `TransitDao`: Reactive `Flow` queries for routes, route stops (ordered by `stopOrder`), trips per route+direction, stop times per trip, **Tap-a-Stop Bus Stand Timetable JOIN query** (all trips + bus info + route info passing through a given `stopId`, ordered by `arrivalMinutes`), and an atomic `@Transaction replaceTransitCatalog(...)` that **never touches** `favourites` or `reminders`.
   - `UserPrefsDao`: CRUD `Flow` queries for `FavouriteEntity` and `ReminderEntity`.
   - `StaffDao`: Lookup by `staffId`/`pin` and by `busNumber`/`pin` for offline-capable role authentication.
3. **`AppDatabase.kt` & `AppPreferences.kt`:**
   - Room database singleton wired inside `AppContainer`.
   - DataStore storing `scheduleVersion` (default `1L`), `lastRouteId`, and `lastDirection`.
4. **`assets/seed_routes.json` & `SeedDataLoader.kt`:**
   - Create realistic JSON data for 4 Mangalore–Vamanjoor corridor routes:
     1. **R1:** Statebank ↔ Vamanjoor / SJEC (Statebank → Jyothi → Nanthoor → Kulshekar → Vamanjoor → SJEC Gate)
     2. **R2:** Kankanady ↔ Vamanjoor / SJEC (Kankanady → Pumpwell → Nanthoor → Bikarnakatte → Kulshekar → Vamanjoor → SJEC Gate)
     3. **R3:** Moodbidri ↔ Vamanjoor / SJEC (Moodbidri → Ganjimutt → Kaikamba → Gurupura → Vamanjoor → SJEC Gate)
     4. **R4:** Kavoor ↔ Vamanjoor / SJEC (Kavoor → Bondel → Padavinangady → Kulshekar → Vamanjoor → SJEC Gate)
   - Include at least 8–10 buses with unique `trackerHashId` values (e.g., `TRK-3B-101`, `TRK-3C-204`) and frequent trips from **06:00 AM to 10:30 PM** in both directions so simulated tracking works at any demo time.
   - Include 3 default demo staff accounts in `seed_routes.json` (1 Driver, 1 Bus Admin, 1 Super Admin) for offline testing.
   - Parse with `org.json` on `Dispatchers.IO` idempotently on first launch.
5. **Phase 02 Verification Card on Home Screen:**
   - Display live Room counts (Routes, Stops, Buses, Trips) on the placeholder home screen to prove offline seeding succeeded.

## Edge Cases to Watch Out For
- Seeding must be idempotent: killing and reopening the app must NOT duplicate routes or trips.
- Coroutine seeding must never run on `Dispatchers.Main` (avoid ANR/StrictMode crashes).
- Use valid real-world Mangalore/Vamanjoor lat/lng coordinates (around `12.86–13.07 N, 74.83–74.99 E`).

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```
Verify KSP generates `AppDatabase_Impl` cleanly with 0 warnings/errors.

## Phone / Emulator Verification Steps
1. Turn **ON Airplane Mode** on your phone/emulator before opening the app.
2. Launch the app and verify the home card instantly shows: **4 Routes**, **15+ Stops**, **8+ Buses**, and **40+ Trips** loaded from Room.
3. Force-close the app and reopen it; confirm the counts stay identical (no duplicate seeding).
4. Commit: `git commit -m "feat(phase-02): room schema, datastore, and vamanjoor seed dataset"`.
