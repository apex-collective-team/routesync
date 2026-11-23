# Phase 06: Single-Screen Expandable OSMdroid Map & Interactive Stop Pins

## Objective
Integrate a lightweight, single-screen OSMdroid OpenStreetMap view anchored above the bus list with smooth 40% ↔ 88% expand/collapse animation, zero blank grey tiles, conflict-free touch panning, and clickable bus stop pins that open the Bus Stand Timetable bottom sheet.

## Agents to Use
- **Primary:** `ai_workspace/agents/05_OSMDROID_MAP_AGENT.md`
- **Support:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md` (integrate into `CommuterScreen`)

## Exact Deliverables & Logic
1. **OSMdroid Global Init (`RouteSyncApplication.kt`):**
   - Configure `Configuration.getInstance().userAgentValue = packageName`.
   - Point `osmdroidBasePath` and `osmdroidTileCache` to `File(cacheDir, "osmdroid")` so tiles cache reliably inside app-private storage with **zero storage permission prompts**.
2. **`ui/commuter/components/ExpandableTransitMap.kt`:**
   - Wrap `org.osmdroid.views.MapView` inside Compose `AndroidView`.
   - Set tile source to `TileSourceFactory.MAPNIK`, enable multi-touch controls, center smoothly on `TransitConfig.DEFAULT_MAP_LAT / LNG` (or auto-fit the selected route's stops).
   - **Smooth Expand/Collapse Animation:** Use `animateFloatAsState` switching container height fraction between `TransitConfig.MAP_COLLAPSED_HEIGHT_FRACTION` (`0.40f`) and `TransitConfig.MAP_EXPANDED_HEIGHT_FRACTION` (`0.88f`) when tapping a floating **Expand / Collapse** `FloatingActionButton` / `IconButton` overlaid in the top-right corner of the map.
   - **Touch Conflict Fix:** Add `setOnTouchListener` calling `v.parent.requestDisallowInterceptTouchEvent(true)` on `ACTION_DOWN`/`ACTION_MOVE` and `false` on `ACTION_UP`/`ACTION_CANCEL`.
   - **Lifecycle Safety:** Use `DisposableEffect(lifecycleOwner)` to forward `ON_RESUME -> mapView.onResume()`, `ON_PAUSE -> mapView.onPause()`, and `onDispose -> mapView.onDetach()`.
3. **Interactive Bus Stop Pins:**
   - Render a clean vector `Marker` for every stop on the active route.
   - Tapping any stop pin invokes `onStopSelected(stop)` -> immediately opens the **Bus Stand Timetable `ModalBottomSheet`** built in Phase 04!
   - Changing routes smoothly pans/zooms the map camera to frame the newly selected route's stops.

## Edge Cases to Watch Out For
- Switching routes or expanding/collapsing the map MUST NOT recreate the `MapView` instance (re-use the remembered `MapView` and only update overlays inside the `update` block).
- In Airplane Mode, previously viewed corridor map tiles load from `cacheDir/osmdroid` cleanly, and stop pins remain 100% clickable even if uncached tiles are offline.
- Never request `ACCESS_FINE_LOCATION` or GPS permissions—this app is zero-GPS-drain by design.

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Open the app with internet ON for 10 seconds and confirm real **Vamanjoor / Mangalore OpenStreetMap tiles** load sharply (no blank grey grid).
2. Pan and pinch-zoom the map—confirm it moves smoothly without accidentally scrolling the bus list below.
3. Tap the **Expand** button on the map—verify it glides smoothly from ~40% split-view up to ~88% full-screen, and collapses back cleanly.
4. Tap any **Bus Stop Pin** on the map—verify the **Bus Stand Timetable** bottom sheet pops up showing all buses passing through that stand.
5. Switch between routes (e.g., R1 to R3) and confirm the stop pins update and the camera re-centers cleanly.
6. Turn **ON Airplane Mode** and relaunch—confirm cached tiles and all clickable stop pins still work with zero crashes.
7. Commit: `git commit -m "feat(phase-06): expandable single-screen osmdroid map and clickable stop pins"`.
