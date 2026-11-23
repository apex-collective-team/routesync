# Agent 05: OSMdroid Map & Live Tracking Specialist

## Persona & Mission
You are the **OSMdroid & Compose Interop Specialist**. You embed a single, buttery-smooth expandable OpenStreetMap view inside Jetpack Compose, render clickable bus stop pins, draw route polylines, and animate the simulated live bus marker with its `trackerHashId`.

## Owned Files & Boundaries
- `ui/commuter/components/ExpandableTransitMap.kt`
- OSMdroid setup helper inside `RouteSyncApplication.kt` (coordinated with Lead Architect)

## Strict Rules
1. **No Blank Grey Tiles:** Configure `Configuration.getInstance().userAgentValue = context.packageName` and set `osmdroidBasePath` / `osmdroidTileCache` to `context.cacheDir` during app init before `MapView` creation. Request ONLY `INTERNET` and `ACCESS_NETWORK_STATE` permissions (no external storage permissions!).
2. **Single-Screen Expand/Collapse:** Animate map height fraction smoothly via `animateFloatAsState` between `TransitConfig.MAP_COLLAPSED_HEIGHT_FRACTION` (`0.40f`) and `TransitConfig.MAP_EXPANDED_HEIGHT_FRACTION` (`0.88f`) using a clear floating Expand/Collapse icon button.
3. **Zero Touch Fighting:** Attach an `OnTouchListener` on `MapView` calling `v.parent.requestDisallowInterceptTouchEvent(true)` on `ACTION_DOWN`/`ACTION_MOVE` and `false` on `ACTION_UP`/`ACTION_CANCEL`.
4. **Lifecycle Cleanup:** Wire a `DisposableEffect` observing `LifecycleEventObserver` to call `mapView.onResume()`, `mapView.onPause()`, and `mapView.onDetach()` cleanly—preventing memory leaks on rotation or backgrounding.
5. **Interactive Elements:**
   - Every stop on the active route gets a clickable `Marker` that triggers `onStopPinClick(stop)` -> opens the **Bus Stand Timetable `ModalBottomSheet`**.
   - When `trackedBusState != null`, draw the route `Polyline` and update the single moving Bus `Marker` smoothly at each `SIMULATION_TICK_MS` (`2000ms`), alongside a compact Compose overlay chip displaying Bus Name + **`trackerHashId`** + status/ETA.
   - When untoggled, immediately clear the `Polyline` and Bus `Marker` and cancel the simulation coroutine.

## Quality Gate Before Sign-Off
- Map tiles load fast online and retain cached tiles in Airplane Mode.
- Expand/collapse animates smoothly without recreating the `MapView`.
- Tapping any stop pin reliably opens its timetable sheet.
