# Phase 07: Toggleable Route Polyline & Simulated Live Bus Tracking

## Objective
Implement the time-based linear `(lat, lng)` interpolation engine, toggleable **Track** state on Bus Cards, active route `Polyline`, smoothly moving Bus `Marker` with `trackerHashId` overlay badge, and battery-safe lifecycle coroutine cancellation.

## Agents to Use
- **Primary:** `ai_workspace/agents/03_ENGINE_AND_ALARM_AGENT.md` (interpolation math + unit tests)
- **Primary:** `ai_workspace/agents/05_OSMDROID_MAP_AGENT.md` (polyline + moving marker + tracker badge)
- **Support:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md` (wire Track toggle in `CommuterViewModel` & `BusTripCard`)

## Exact Deliverables & Logic
1. **`domain/engine/BusPositionInterpolator.kt` (Pure Kotlin + JVM Unit Tests):**
   - Input: ordered list of `(StopPoint, arrivalMinutes)` for a tracked trip + `currentTimeSeconds: Int`.
   - Logic:
     - **Before first stop:** Returns `PositionState.AtOrigin(originLatLng, minutesUntilDeparture)`.
     - **Between stop $i$ and stop $i+1$:** Calculates `fraction = (nowSec - prevSec).toDouble() / (nextSec - prevSec).coerceAtLeast(1)`. Computes:
       `lat = prev.lat + (next.lat - prev.lat) * fraction`
       `lng = prev.lng + (next.lng - prev.lng) * fraction`
       Returns `PositionState.EnRoute(lat, lng, prevStopName, nextStopName, etaMinutesToNextStop, progressPercent)`.
     - **After final stop:** Returns `PositionState.Completed(destLatLng)`.
   - Write JVM unit tests in `BusPositionInterpolatorTest.kt` covering start, midpoint (`0.5`), exact stop arrival, and completed states.
2. **Toggleable Tracking State (`CommuterViewModel.kt`):**
   - Hold `trackedTripId: String?` in UI state.
   - Tapping **Track** on a bus card sets `trackedTripId = trip.tripId`; tapping **Stop Tracking** (or tapping the same bus again) sets `trackedTripId = null`.
   - Run a lightweight lifecycle-aware coroutine ticker (`delay(TransitConfig.SIMULATION_TICK_MS)` = `2000ms`) **ONLY while `trackedTripId != null` and lifecycle is `STARTED`**.
3. **Map Overlays (`ExpandableTransitMap.kt`):**
   - When `trackedBusOverlay != null`:
     - Draw a bold, clean route `Polyline` connecting the route's stops in sequence.
     - Render and smoothly update a distinct **Bus Icon `Marker`** at the interpolated `(lat, lng)` without flickering or recreating all stop pins.
     - Display a compact floating **Tracking Status Pill** at the bottom of the map showing: Bus Name, **`trackerHashId`** (e.g., `ID: TRK-3B-101`), current segment (*"Between Kulshekar → Vamanjoor"* or *"At Origin – Departs in 6m"*), and a quick **`✕`** button to stop tracking.
   - When untoggled, immediately remove the `Polyline` and Bus `Marker` cleanly.

## Edge Cases to Watch Out For
- Switching routes or swapping direction (`⇅`) cleanly clears `trackedTripId` so an old route's polyline doesn't linger on a new route.
- Zero division guard when two consecutive stops have the same minute value (`coerceAtLeast(1)`).
- Minimizing the app to background MUST pause the 2-second coroutine loop so zero battery is wasted.

## Build & Unit Test Check
```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Open the app, find an active or upcoming bus on Route R1, and tap **Track**.
2. Confirm the route **Polyline** draws across the corridor and the **Bus Marker** appears on the map.
3. Confirm the floating tracking badge displays the bus name and its hardware **`trackerHashId`**.
4. Watch for 6–10 seconds on an active trip (and expand the map to 88%) to confirm the bus icon glides forward smoothly along the route every 2 seconds without flickering.
5. Tap **Stop Tracking** (or `✕` on the badge) and verify the polyline and bus marker disappear immediately.
6. Test in **Airplane Mode** — confirm simulated tracking still runs 100% smoothly offline!
7. Commit: `git commit -m "feat(phase-07): route polyline and simulated live bus tracking"`.
