# RouteSync — System Architecture & Workspace Structure

This document is the single technical source of truth for the entire team and all Antigravity CLI agents.

---

## 1. Complete Workspace & Project Folder Tree

```text
routesync/                                           # Git Repo Root (branch: master)
├── GEMINI.md                                        # Root auto-context pointer for Antigravity CLI
├── .antigravity/
│   └── config.md                                    # CLI guardrails & build commands
├── ai_workspace/                                    # All AI architecture, agents & phased prompts
│   ├── MASTER_SYSTEM_PROMPT.md                      # Constitution read before every CLI run
│   ├── ARCHITECTURE_AND_STRUCTURE.md                # This file
│   ├── HOW_TO_BUILD_GUIDE.md                        # Step-by-step human execution playbook
│   ├── agents/
│   │   ├── 01_LEAD_ARCHITECT.md
│   │   ├── 02_OFFLINE_DB_AND_SEED_AGENT.md
│   │   ├── 03_ENGINE_AND_ALARM_AGENT.md
│   │   ├── 04_COMPOSE_UI_AGENT.md
│   │   ├── 05_OSMDROID_MAP_AGENT.md
│   │   ├── 06_FIREBASE_PORTALS_AGENT.md
│   │   └── 07_BUILD_QA_GATEKEEPER.md
│   └── prompts/
│       ├── PHASE_01_FOUNDATION_AND_BRANDING.md
│       ├── PHASE_02_OFFLINE_DB_AND_SEED_DATA.md
│       ├── PHASE_03_ARRIVAL_ENGINE_AND_REPOSITORY.md
│       ├── PHASE_04_COMMUTER_LIST_AND_STOP_TIMETABLE.md
│       ├── PHASE_05_ALARM_REMINDERS_AND_FAVOURITES.md
│       ├── PHASE_06_OSMDROID_EXPANDABLE_MAP_AND_PINS.md
│       ├── PHASE_07_SIMULATED_LIVE_TRACKING.md
│       ├── PHASE_08_FIREBASE_SYNC_AND_DRIVER_ALERTS.md
│       ├── PHASE_09_ADMIN_PORTALS_AND_FLEET_CONTROL.md
│       └── PHASE_10_UX_POLISH_QA_AND_DEMO_READINESS.md
├── gradle/
│   └── libs.versions.toml                           # Locked AGP 9.4.1 + all dependencies
├── build.gradle.kts                                 # Root plugins
├── settings.gradle.kts                              # FAIL_ON_PROJECT_REPOS (google + mavenCentral)
└── app/
    ├── google-services.json                         # Added manually ONLY in Phase 08 (gitignored or team-shared safely)
    ├── build.gradle.kts
    └── src/
        ├── test/java/com/example/routesync/domain/  # Pure JVM unit tests (Window & Interpolation math)
        └── main/
            ├── AndroidManifest.xml
            ├── assets/
            │   └── seed_routes.json                 # Pre-populated 4 Vamanjoor-corridor routes (06:00–22:30)
            ├── res/
            │   ├── drawable/
            │   │   └── ic_brand_logo.xml            # Single vector logo (swap here to rebrand!)
            │   └── values/
            │       └── strings.xml                  # Single source for app_name & labels
            └── java/com/example/routesync/
                ├── RouteSyncApplication.kt          # Initializes AppContainer & OSMdroid config
                ├── MainActivity.kt                  # Edge-to-edge host + Compose NavHost
                ├── core/
                │   ├── config/
                │   │   ├── AppBranding.kt           # White-label name, tagline, share template, colors
                │   │   └── TransitConfig.kt         # ±2.5m window, 90m expiry, tick speed, map defaults
                │   ├── di/
                │   │   └── AppContainer.kt          # Manual DI container (DB, Prefs, Repo, Sync, Alarms)
                │   └── util/
                │       ├── ShareUtils.kt            # Android native/WhatsApp share intent helper
                │       └── TimeFormatUtils.kt       # Minutes-from-midnight <-> HH:mm / hh:mm a
                ├── data/
                │   ├── local/
                │   │   ├── AppDatabase.kt           # Room 2.8.0 Database
                │   │   ├── SeedDataLoader.kt        # org.json parser for assets/seed_routes.json
                │   │   ├── entity/
                │   │   │   ├── RouteEntity.kt
                │   │   │   ├── StopEntity.kt
                │   │   │   ├── BusEntity.kt
                │   │   │   ├── TripEntity.kt
                │   │   │   ├── StopTimeEntity.kt
                │   │   │   ├── FavouriteEntity.kt
                │   │   │   ├── ReminderEntity.kt
                │   │   │   └── StaffAccountEntity.kt
                │   │   └── dao/
                │   │       ├── TransitDao.kt        # Routes, Stops, Buses, Trips, StopTimes, Timetable JOIN
                │   │       ├── UserPrefsDao.kt      # Favourites & Reminders (never wiped on sync!)
                │   │       └── StaffDao.kt          # Offline fallback staff/driver PIN lookup
                │   ├── prefs/
                │   │   └── AppPreferences.kt        # DataStore (scheduleVersion, lastRouteId, lastDirection)
                │   ├── remote/
                │   │   ├── FirestoreModels.kt       # DTOs for meta, driver_alerts, schedules, staff
                │   │   └── FirestoreSyncManager.kt  # Safe offline-tolerant sync & live alert listener
                │   └── repository/
                │       └── TransitRepository.kt     # Single offline-first gateway for all ViewModels
                ├── domain/
                │   ├── model/
                │   │   ├── TransitModels.kt         # Clean UI/domain models (BusTripUi, StopTimetableRow, etc.)
                │   │   └── BusStatus.kt             # DEPARTED, NEXT_WINDOW, UPCOMING, DELAYED
                │   ├── engine/
                │   │   ├── ArrivalWindowCalculator.kt  # ±2.5 min window & midnight rollover math
                │   │   └── BusPositionInterpolator.kt  # Linear (lat, lng) interpolation between stops
                │   └── alarm/
                │       ├── ReminderScheduler.kt        # AlarmManager wrapper (API 26–37 safe)
                │       ├── ReminderBroadcastReceiver.kt # Fires local departure notification
                │       └── BootCompletedReceiver.kt    # Re-registers active alarms after reboot
                └── ui/
                    ├── theme/
                    │   ├── Color.kt                 # Centralized brand + status pill colors
                    │   ├── Theme.kt
                    │   └── Type.kt
                    ├── navigation/
                    │   └── AppNavGraph.kt           # Routes: commuter, staff_login, driver, bus_admin, super_admin
                    ├── commuter/
                    │   ├── CommuterViewModel.kt     # StateFlow combining Room, Clock, Alerts & Tracking
                    │   ├── CommuterScreen.kt        # Single-screen layout: Map + Alerts + Controls + List
                    │   └── components/
                    │       ├── ExpandableTransitMap.kt     # OSMdroid AndroidView (40% <-> 88% height)
                    │       ├── RouteControlBar.kt          # Route picker, Direction Swap (⇅), Fav filter
                    │       ├── DriverAlertBanner.kt        # Live 90-min emergency warning banner
                    │       ├── BusTripCard.kt              # Status pill, ±2.5m window, Track, Remind, Share
                    │       └── StopTimetableBottomSheet.kt # Tap-a-stop read-only bus stand timetable
                    └── staff/
                        ├── StaffViewModel.kt        # Handles PIN auth + Driver/BusAdmin/SuperAdmin actions
                        ├── StaffLoginScreen.kt      # Clean role selector + ID/BusNo + PIN login
                        ├── DriverPortalScreen.kt    # 4 huge 1-tap emergency buttons + active countdown
                        ├── BusAdminScreen.kt        # Add/remove trips, edit stop timings, bump version
                        └── SuperAdminScreen.kt      # Register/delete buses, assign trackerHashId, manage admins
```

---

## 2. Hybrid Local-First Data Flow

```text
                    ┌──────────────────────────────────────────┐
                    │       Firebase Firestore (Optional)      │
                    │  • meta/schedule_meta (scheduleVersion)  │
                    │  • driver_alerts/{busId} (90m expiry)    │
                    │  • routes / stops / buses / trips        │
                    └───────────────┬──────────────▲───────────┘
                                    │ Silent Sync  │ Admin/Driver
                                    │ (If Online)  │ Writes
                                    ▼              │
┌────────────────────┐     ┌───────────────────────┴───────────┐     ┌────────────────────┐
│  assets/           │────▶│        TransitRepository          │◀───▶│  DataStore Prefs   │
│  seed_routes.json  │1st  │  (Offline-First Single Gateway)   │     │  (scheduleVersion, │
└────────────────────┘Run  └───────────┬───────────────────────┘     │   lastRoute/Dir)   │
                                       │ Reactive Flow               └────────────────────┘
                                       ▼
┌────────────────────┐     ┌───────────────────────────────────┐     ┌────────────────────┐
│  Room SQLite DB    │◀───▶│        Domain Pure Engines        │◀────│   Device Clock     │
│  • Transit tables  │     │  • ArrivalWindowCalculator (±2.5m)│     │   (LocalTime)      │
│  • Favourites      │     │  • BusPositionInterpolator        │     └────────────────────┘
│  • Reminders       │     └───────────────┬───────────────────┘
└────────────────────┘                     │ Immutable UiState (StateFlow)
                                           ▼
                           ┌───────────────────────────────────┐
                           │    CommuterViewModel / StaffVM    │
                           └───────────────┬───────────────────┘
                                           ▼
                           ┌───────────────────────────────────┐
                           │   Jetpack Compose UI + OSMdroid   │
                           │  • Expandable Map (40% <-> 88%)   │
                           │  • Bus Cards + Stop BottomSheet   │
                           │  • Staff Portals                  │
                           └───────────────────────────────────┘
```

---

## 3. Room Database Schema (Offline Core)

All scheduled times are stored as **integers representing minutes since midnight** (`0` to `1439`, e.g., `08:15 AM = 495`, `06:30 PM = 1110`). This guarantees bug-free SQL sorting, instant arithmetic, and clean midnight rollover handling.

| Table | Primary Key | Key Columns | Purpose |
| :--- | :--- | :--- | :--- |
| `routes` | `routeId: String` | `routeCode`, `name`, `outboundLabel` (City→Campus), `inboundLabel` (Campus→City), `corridorTag`, `isActive` | Stores the 4 Vamanjoor corridor routes + any Admin-added routes. |
| `stops` | `stopId: String` | `name`, `latitude: Double`, `longitude: Double`, `landmark` | Physical bus stops plotted as clickable OSMdroid markers. |
| `buses` | `busId: String` | `busNumber`, `displayName`, `trackerHashId`, `isActive` | Fleet registry with unique hardware tag (`trackerHashId`) managed by Super Admin. |
| `trips` | `tripId: String` | `busId (FK)`, `routeId (FK)`, `direction` (`TO_CAMPUS` / `FROM_CAMPUS`), `departureMinutes: Int`, `isActive` | Individual scheduled bus runs on a route in a specific direction. |
| `stop_times` | `stopTimeId: Long (Auto)` | `tripId (FK)`, `stopId (FK)`, `stopOrder: Int`, `arrivalMinutes: Int` | Per-stop timetable enabling **both** Tap-a-Stop Bus Stand Timetables and smooth stop-to-stop `(lat, lng)` map interpolation. |
| `favourites` | `favId: Long (Auto)` | `routeId`, `direction`, `stopId?`, `createdAtMs` | User-saved commuter routes. **Isolated table—never cleared during schedule sync.** |
| `reminders` | `reminderId: Long (Auto)` | `tripId`, `stopId`, `busDisplayName`, `stopName`, `scheduledMinutes`, `triggerEpochMs`, `requestCode`, `isEnabled` | Persisted offline `AlarmManager` schedules restored on device reboot. |
| `staff_accounts` | `staffId: String` | `pin`, `role` (`DRIVER` / `BUS_ADMIN` / `SUPER_ADMIN`), `assignedBusId?`, `displayName`, `isActive` | Local seed + synced credentials allowing Staff Portal testing both online and offline. |

---

## 4. Firebase Firestore Collections (Free-Tier Friendly)

1. **`meta/schedule_meta`** *(1 document)*
   - Fields: `scheduleVersion: Long`, `updatedAtMs: Long`, `updatedBy: String`
   - **Rule:** Commuter app checks ONLY this single document on startup. If `remoteVersion <= localDataStoreVersion`, zero additional reads occur!
2. **`driver_alerts/{busId}`** *(1 document per active bus alert)*
   - Fields: `busId: String`, `busNumber: String`, `busDisplayName: String`, `routeId: String`, `alertType: String` (`TRAFFIC_DELAY` | `BREAKDOWN` | `ROADBLOCK` | `BUS_FULL`), `label: String`, `createdAtMs: Long`, `expiresAtMs: Long` (`createdAtMs + 90 * 60 * 1000`)
   - **Rule:** Commuter listener ignores any document where `expiresAtMs <= System.currentTimeMillis()`. No Cloud Functions or paid Blaze plan required!
3. **`routes/{routeId}`**, **`stops/{stopId}`**, **`buses/{busId}`**
   - Mirror the Room entities cleanly for Super Admin and Bus Admin writes.
4. **`trips/{tripId}`**
   - Fields: `tripId`, `busId`, `routeId`, `direction`, `departureMinutes`, `isActive`, plus embedded `stopTimes: List<Map<String, Any>>` (`stopId`, `stopOrder`, `arrivalMinutes`). Embedding `stopTimes` inside each trip slashes Firestore read counts by 80%!
5. **`staff_accounts/{staffId}`**
   - Fields: `staffId`, `pin`, `role`, `assignedBusId`, `displayName`, `isActive`.

---

## 5. White-Label & Rebrand-Ready Design

To change the **App Name, App Logo, Theme Colors, Share Text, or Core Rules** at any future time without touching feature screens:

| What You Want to Change | Single File to Edit |
| :--- | :--- |
| **App Name** (launcher icon + top bar) | `app/src/main/res/values/strings.xml` (`app_name`) |
| **App Logo** (launcher + header icon) | `app/src/main/res/drawable/ic_brand_logo.xml` + adaptive launcher icon in `res/mipmap-anydpi/` |
| **Tagline, Corridor Title & WhatsApp Share Text** | `core/config/AppBranding.kt` |
| **Brand Colors & Status Pill Colors** | `ui/theme/Color.kt` |
| **Arrival Window (`± 2.5 min`), Alert Expiry (`90 min`), Map Default Center/Zoom, Simulation Speed (`2000 ms`)** | `core/config/TransitConfig.kt` |

---

## 6. Edge-Case Prevention Checklist (Built Into Architecture)

1. **100% Airplane Mode Cold Start:** Room seeds synchronously/atomically on first launch before emitting UI state; Firestore calls sit behind `try-catch` and never block `CommuterScreen`.
2. **Sync Never Wipes User Data:** `TransitDao.replaceTransitCatalog(...)` runs in a `@Transaction` that updates ONLY `routes`, `stops`, `buses`, `trips`, and `stop_times`—leaving `favourites` and `reminders` untouched.
3. **Midnight & End-of-Day Rollover:** When current `LocalTime` passes the final bus of the day (e.g., 10:45 PM), `ArrivalWindowCalculator` cleanly marks today's trips as `DEPARTED`, displays a helpful banner *"No more buses today — Next bus tomorrow at 06:30 AM"*, and never crashes with `NoSuchElementException`.
4. **Demo-Ready Seed Schedule (Any Hour of Day):** `seed_routes.json` covers 4 Vamanjoor-corridor routes with trips spaced across **06:00 AM – 10:30 PM** so at least one active or imminent bus is available during morning, afternoon, or evening live presentations.
5. **OSMdroid Blank Grey Tiles Prevention:** `RouteSyncApplication` configures `Configuration.getInstance().userAgentValue = packageName` and sets an explicit app-private `osmdroidTileCache` directory before any `MapView` is instantiated (zero `WRITE_EXTERNAL_STORAGE` permission needed!).
6. **Map Pan vs. List Scroll Conflict:** Inside `ExpandableTransitMap.kt`, an `OnTouchListener` on `MapView` calls `view.parent.requestDisallowInterceptTouchEvent(true)` on `ACTION_DOWN` and `ACTION_MOVE`, releasing on `ACTION_UP`/`ACTION_CANCEL` so dragging the map never scrolls the outer container.
7. **Battery-Safe Tracking Loop:** The simulated movement coroutine uses `LaunchedEffect(trackedBusId)` scoped to `Lifecycle.State.STARTED` via `repeatOnLifecycle`—the instant the user untoggles **Track** or minimizes the app, the 2-second interpolation loop cancels completely.
8. **Android 12/13/14+ Permission & Reboot Safety:** Zero permission popups on first open. When the user taps **Remind**, check `POST_NOTIFICATIONS` (API 33+) and `canScheduleExactAlarms()` (API 31+); fall back gracefully to `setAndAllowWhileIdle` if exact alarms are denied so the app never throws `SecurityException`. `BootCompletedReceiver` restores active reminders from Room after reboot.
