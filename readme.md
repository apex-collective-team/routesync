# RouteSync

An offline-first Android transit assistant built with **Kotlin** and **Jetpack Compose (Material 3)** for daily commuters along the Vamanjoor corridor and connecting city routes.

---

## Core Architecture

- **100% Offline-First Local Core (Room SQLite + Device Clock):**
  All routes, stops (`lat`, `lng`), buses (`trackerHashId`), trips, and stop-by-stop timetables live locally in Room (`app/src/main/assets/seed_routes.json` seeds on first launch). The app starts immediately in Airplane Mode with zero network dependency.
- **Zero-Login Commuter Flow:**
  Commuters launch straight into live bus schedules, `± 2.5 min` Smart Arrival Windows, one-tap Direction Swap (`⇅`), Favourites, `AlarmManager` departure reminders, Tap-a-Stop Bus Stand Timetables, and an expandable OSMdroid map (`40% ↔ 88%`) with simulated live tracking.
- **Optional Firebase Firestore Layer:**
  - Startup 1-read `meta/schedule_meta.scheduleVersion` check (updates catalog via `replaceTransitCatalog` without touching `favourites` or `reminders`).
  - Real-time 90-minute auto-expiring Driver emergency alerts (`driver_alerts`).
  - Bus Admin timetable editor & Super Admin fleet/staff governance.

---

## Tech Stack

- **AGP:** `9.4.1` | **Kotlin:** `2.4.21` | **KSP:** `2.3.12`
- **UI:** Jetpack Compose BOM `2026.11.01` (Material 3), Navigation Compose `2.10.2`
- **Local Storage:** Room `2.8.0`, DataStore Preferences `1.3.0`
- **Maps:** OSMdroid `6.1.20` (app-private tile cache, no storage permissions)
- **Cloud:** Firebase BoM `35.2.0` (`firebase-firestore`, Google Services `4.6.0`)
- **DI:** Manual constructor injection via `core/di/AppContainer.kt`

---

## Setup & Build

1. **Firebase Config (Required to Build):**
   Create a Firebase project with Cloud Firestore enabled, register Android package `com.apex.routesync`, and place the downloaded file at:
   `app/google-services.json` *(gitignored)*.
2. **Run Unit Tests & Build Debug APK:**
   ```powershell
   .\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
   ```

---

## White-Label Customization

| Item | File |
| :--- | :--- |
| App name & UI labels | `app/src/main/res/values/strings.xml` |
| App icon / brand mark | `app/src/main/res/drawable/ic_brand_logo.xml` & `res/mipmap-anydpi/` |
| Tagline, corridor title & share copy | `app/src/main/java/com/example/routesync/core/config/AppBranding.kt` |
| Brand & status pill colors | `app/src/main/java/com/example/routesync/ui/theme/Color.kt` |
| Arrival window, alert expiry, map defaults | `app/src/main/java/com/example/routesync/core/config/TransitConfig.kt` |

---

## Demo Staff Credentials (`seed_routes.json`)

| Role | Login Identifier | PIN |
| :--- | :--- | :--- |
| **Driver** (`bus_01` — City Liner 3B) | Bus Number: `KA-19-F-1201` | `1234` |
| **Bus Admin** | Staff ID: `ADM001` | `4321` |
| **Super Admin** | Admin ID: `SUP001` | `9999` |

---

## 2-Phone Live Demo Checklist

1. **Offline Resilience (Device 2 in Airplane Mode):**
   Launch app (verify **Offline** pill in top bar) → Swap direction (`⇅`) → Tap a stop pin on the map → Show **Bus Stand Timetable** → Toggle **Track** → Expand map to `88%` to show the moving bus & `trackerHashId`.
2. **Live Driver Alert (Internet ON):**
   Device 1 (**Driver Portal**) taps **Traffic Delay** → Device 2 displays the red alert banner and switches the bus pill to **Delayed**.
3. **Live Bus Admin Sync:**
   Device 1 (**Bus Admin**) edits a stop time and taps **Save & Publish** → Device 2 syncs (on launch or via top-bar **Sync**) and reflects the updated time in both Bus Cards and Bus Stand Timetables while keeping Favourites intact.
4. **Super Admin Governance:**
   Device 1 (**Super Admin**) demonstrates Fleet Registry (`trackerHashId`), Staff management, and **Sync Local Seed to Cloud**.
