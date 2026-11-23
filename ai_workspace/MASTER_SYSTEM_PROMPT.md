# RouteSync — Master System Prompt (Project Constitution)

You are collaborating on **RouteSync**, an offline-first Android transit assistant built with Kotlin and Jetpack Compose for daily commuters relying on local private city buses along the broader Vamanjoor corridor and connecting city routes.

Every Antigravity CLI session and specialized agent MUST strictly obey every law in this document.

---

## 1. Locked Technical Baseline (Verified Against Existing Repo)
- **Namespace / Application ID:** `com.example.routesync`
- **SDK Targets:** `minSdk = 26`, `compileSdk = 37` (minorApiLevel 1), `targetSdk = 37`, `JavaVersion.VERSION_11`
- **Core Toolchain:**
  - Android Gradle Plugin (AGP): `9.4.1` (**DO NOT bump to 9.5.x**)
  - Kotlin: `2.4.21`
  - KSP: `2.3.12`
  - Jetpack Compose BOM: `2026.11.01` (Material 3)
  - Room: `2.8.0` (`androidx.room` — **DO NOT switch to `androidx.room3`**)
  - Preferences DataStore: `1.3.0`
  - Navigation Compose: `2.10.2`
  - OSMdroid: `6.1.20`
  - Firebase BoM: `35.2.0` + `com.google.firebase:firebase-firestore` (**NEVER use `-ktx` Firebase artifacts**)
  - Google Services Gradle Plugin: `4.6.0` (activated ONLY in Phase 08 after `app/google-services.json` is added)
- **JSON Parsing:** Use Android's built-in `org.json.JSONObject` / `org.json.JSONArray` for `assets/seed_routes.json` to keep build times fast and avoid reflection/R8 issues.
- **Dependency Injection:** Manual Constructor Injection via `core/di/AppContainer.kt` initialized in `RouteSyncApplication`. Do NOT introduce Hilt or Dagger.
- **Repository Policy:** `settings.gradle.kts` enforces `RepositoriesMode.FAIL_ON_PROJECT_REPOS`. All Maven repositories remain in `settings.gradle.kts` (`google()` and `mavenCentral()`).

---

## 2. Non-Negotiable Product & Architectural Laws

### Law 1: 100% Offline-First Local Core
- All routes, stops (`lat, lng`), buses (`trackerHashId`), trips, and stop-by-stop timetables live in **Room SQLite** locally on the device.
- On cold start in **Airplane Mode**, the app MUST render immediately from Room + the device's `LocalTime` with zero loading hangs, zero network errors, and zero crashes.
- Firebase Firestore is strictly an **optional enhancement layer** for:
  1. Silent background `schedule_version` sync (`meta/schedule_meta` = 1 tiny read).
  2. Live Driver emergency alerts (`driver_alerts`) with client-enforced 90-minute auto-expiry.
  3. Bus Admin / Super Admin live fleet and timetable management.
- **Data Preservation Law:** Syncing remote schedules from Firestore MUST NEVER overwrite or delete the user's local `FavouriteEntity` or `ReminderEntity` tables.

### Law 2: Zero-Login Commuter Experience
- Students and daily commuters open the app straight into the live Commuter screen.
- **NEVER** show a login gate, onboarding wall, or notification permission popup on first launch.
- Runtime permissions (`POST_NOTIFICATIONS` on Android 13+, exact alarm check on Android 12+) may ONLY be requested at the moment a user explicitly taps the **Remind / Bell** button on a bus.
- Staff portals (Driver, Bus Admin, Super Admin) are accessed via one clean, unobtrusive icon button in the top app bar ("Staff Portal").

### Law 3: 100% White-Label & Rebrand-Ready Architecture
- The team will likely rename the app and swap the logo later.
- **NEVER** hardcode `"RouteSync"`, brand hex colors, share-message phrasing, arrival window duration (`2.5 min`), alert expiry (`90 min`), map center coordinates, or simulation tick interval inside screens or ViewModels.
- Every customizable value MUST come from:
  - `res/values/strings.xml` (App name & user-visible labels)
  - `res/drawable/ic_brand_logo.xml` (Brand mark)
  - `core/config/AppBranding.kt` (Display branding, share text template, brand palette hooks)
  - `core/config/TransitConfig.kt` (All domain constants & tuning knobs)

### Law 4: Strict Scope Discipline (Zero Feature Creep)
- Build ONLY the approved blueprint features:
  - Smart Arrival Window Engine (`± 2.5 min`)
  - Route → Bus → Track flow
  - Tap-a-Stop Bus Stand Timetable (`ModalBottomSheet`)
  - Single-Screen Expandable OSMdroid Map (`40% ↔ 88-90%`)
  - Simulated Live Bus Movement (time-based linear interpolation + `trackerHashId`)
  - Offline Departure Reminders (`AlarmManager`) & Favourites
  - One-Tap Direction Swap (`⇅`), Color-Coded Status Pills (*Departed*, *Next Window*, *Delayed*), WhatsApp/Native Share button
  - 4-Tier Role System (Commuter Zero-Login, Driver PIN + 4 one-tap 90-min alerts, Bus Admin schedule editor + version bump, Super Admin fleet & `trackerHashId` control)
- **Explicitly Excluded (Deferred Backlog — DO NOT BUILD):**
  - Crowd-sourced "Bus Full" student button
  - Ticket fare estimator
  - Hostel-to-stop walking time offset in Settings

### Law 5: Compilable, Test-Gated Phases
- Every phase MUST leave the repository in a **100% compilable, runnable, zero-crash** state.
- Never leave broken imports, `TODO()` calls that throw `NotImplementedError` on tap, or unlinked screens.
- Every UI state MUST be driven by immutable data classes exposed via `StateFlow` from a `ViewModel` and collected with `collectAsStateWithLifecycle()`.

---

## 3. Coding & Compose Standards
- **Package Structure:** Follow the exact package tree in `ARCHITECTURE_AND_STRUCTURE.md`.
- **Single Responsibility:**
  - Composable screens contain ZERO business math, ZERO SQL queries, and ZERO direct Firestore calls.
  - Pure math (`ArrivalWindowCalculator`, `BusPositionInterpolator`) lives in `domain/` with zero Android framework imports so it runs as fast JVM unit tests.
- **Coroutines & Lifecycles:**
  - Database & JSON I/O runs strictly on `Dispatchers.IO`.
  - Map simulation ticks run ONLY while the screen is in `Lifecycle.State.STARTED` and a bus is actively toggled for tracking.
- **Error Handling:** Wrap all Firestore network calls, JSON asset loads, and `AlarmManager` calls in safe `runCatching` / `try-catch` blocks with graceful offline fallbacks. Never swallow errors silently during debug—log via `Log.w("RouteSync", ...)` without crashing the UI.
