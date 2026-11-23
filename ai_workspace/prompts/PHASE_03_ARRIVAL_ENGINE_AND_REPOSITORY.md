# Phase 03: Smart Arrival Window Engine (±2.5 Min) & Repository Layer

## Objective
Implement the pure-Kotlin `± 2.5 min` arrival window calculator, status classification engine, midnight rollover logic, clean domain models, offline-first `TransitRepository`, and comprehensive JVM unit tests.

## Agents to Use
- **Primary:** `ai_workspace/agents/03_ENGINE_AND_ALARM_AGENT.md`
- **Review:** `ai_workspace/agents/07_BUILD_QA_GATEKEEPER.md`

## Exact Deliverables & Logic
1. **Domain Models (`domain/model/`):**
   - `BusStatus` enum: `DEPARTED`, `NEXT_WINDOW`, `UPCOMING`, `DELAYED`.
   - `BusTripUi`, `StopTimetableItem`, `ActiveDriverAlert`, `RouteOverview`, `StopPoint`, `NextBusSummary`.
2. **`core/util/TimeFormatUtils.kt`:**
   - Convert `minutesFromMidnight: Int` to clean 12-hour strings (`08:15 AM`), format `± 2.5 min` windows cleanly (e.g., `08:12 – 08:17 AM` using `TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS`), and compute human-readable countdown labels (`"Arriving now"`, `"In 8 min"`, `"Departed 12m ago"`).
3. **`domain/engine/ArrivalWindowCalculator.kt` (Pure Kotlin — Zero Android Imports):**
   - Given a list of trips for a route/direction, current `LocalTime` (passed as parameter for deterministic unit testing!), and active driver alerts:
     - Computes exact `± 2.5 min` window for each trip's stop arrival/departure time.
     - Assigns `BusStatus`:
       - `DELAYED` if an unexpired `ActiveDriverAlert` matches the bus.
       - `DEPARTED` if `currentSeconds > scheduledSeconds + ARRIVAL_WINDOW_HALF_SECONDS`.
       - `NEXT_WINDOW` for the single earliest non-departed trip (or currently inside the ±2.5m window).
       - `UPCOMING` for later non-departed trips.
     - **Midnight Rollover:** If ALL trips for today are `DEPARTED`, returns `isNextBusTomorrow = true` and highlights the earliest trip of the next morning (`firstTripTomorrow`) so the UI never shows a dead/broken state late at night.
4. **`data/repository/TransitRepository.kt`:**
   - Unifies `TransitDao`, `UserPrefsDao`, `StaffDao`, `AppPreferences`, and `SeedDataLoader`.
   - Exposes reactive `Flow` streams for routes, stops, trips with stop-times, Bus Stand Timetable rows for any `stopId`, and user favourites/reminders.
   - Wired cleanly into `AppContainer`.
5. **JVM Unit Tests (`app/src/test/java/com/example/routesync/domain/ArrivalWindowCalculatorTest.kt`):**
   - Test normal daytime schedule, exact window boundary (`-2.5m`, `0`, `+2.5m`), active delay override, direction filtering, and late-night `23:55` midnight rollover.

## Edge Cases to Watch Out For
- Never call `LocalTime.now()` directly inside `ArrivalWindowCalculator`—always accept `nowSeconds: Int` as an argument so unit tests are 100% deterministic.
- Handle empty trip lists gracefully without throwing `NoSuchElementException`.

## Build & Unit Test Check
```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```
All unit tests must pass (`BUILD SUCCESSFUL`).

## Phone / Emulator Verification Steps
1. Run the app on your phone/emulator; verify the debug preview summary shows the **Next Bus**, its **`± 2.5 min` arrival window**, and its live status based on your phone's current clock.
2. Temporarily change your phone's clock (or verify via the unit test report) to confirm late-night rollover shows tomorrow's first bus cleanly.
3. Commit: `git commit -m "feat(phase-03): arrival window engine, repository, and unit tests"`.
