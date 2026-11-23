# Phase 04: Commuter UI — Route Selector, Direction Swap, Bus Cards & Stop Timetable

## Objective
Build the complete Zero-Login `CommuterScreen` (leaving a clean reserved top slot for the Phase 06 map), featuring Route selection, One-Tap Direction Swap (`⇅`), color-coded Bus Trip Cards with `± 2.5 min` windows, WhatsApp/Native Share, the Tap-a-Stop **Bus Stand Timetable `ModalBottomSheet`**, and the subtle Staff Portal entry button.

## Agents to Use
- **Primary:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md`
- **Support:** `ai_workspace/agents/01_LEAD_ARCHITECT.md` (navigation route wiring)

## Exact Deliverables & Logic
1. **`ui/commuter/CommuterViewModel.kt`:**
   - Exposes `StateFlow<CommuterUiState>` combining selected route, direction (`TO_CAMPUS` / `FROM_CAMPUS`), live 15-second clock ticker (so arrival windows stay fresh while open), computed `List<BusTripUi>`, `NextBusSummary`, selected stop timetable sheet state, and saved last route/direction in `AppPreferences`.
2. **`ui/commuter/components/RouteControlBar.kt`:**
   - Clean Route selector (dropdown or horizontally scrollable chips for the 4 corridors).
   - **One-Tap Direction Swap (`⇅`)** `IconButton` clearly displaying `Origin → Destination` and flipping instantaneously between morning (`TO_CAMPUS`) and evening (`FROM_CAMPUS`).
   - Horizontal **Stop Chips** row so commuters can tap any stop name right now to open its Bus Stand Timetable (these same stops will also become map pins in Phase 06).
3. **`ui/commuter/components/BusTripCard.kt`:**
   - Displays Bus Display Name & Number, **Arrival Window (`± 2.5 min`)**, countdown text, and **Color-Coded Status Pill** (*Departed* Grey, *Next Window* Blue, *Delayed* Red, *Upcoming* Neutral).
   - Action row: **Track** button (shows clean snackbar `"Map tracking unlocks in Phase 07"` or toggles tracked state cleanly), **Remind** bell icon (wired in Phase 05), and **Share** icon button.
4. **`core/util/ShareUtils.kt`:**
   - Uses `AppBranding.formatShareMessage(...)` and fires `Intent.ACTION_SEND` (`text/plain`) wrapped in `Intent.createChooser(...)` so students can share bus timings to WhatsApp in 2 taps.
5. **`ui/commuter/components/StopTimetableBottomSheet.kt`:**
   - Material 3 `ModalBottomSheet` showing a read-only **Bus Stand Timetable** of *every* bus passing through the selected stop across all routes, ordered chronologically with `± 2.5 min` windows and status pills.
6. **Top Bar & Staff Entry (`CommuterScreen.kt`):**
   - Displays `ic_brand_logo` + `stringResource(R.string.app_name)` on the left, and a clean subtle Shield/Person icon on the right navigating to a stub `StaffLoginScreen` (fully wired in Phases 08–09).

## Edge Cases to Watch Out For
- Auto-scroll or highlight the `NEXT_WINDOW` bus so commuters don't have to scroll past 10 morning `DEPARTED` buses at 5:00 PM.
- Late-night state: display a clean *"Last bus departed — Next bus tomorrow at HH:mm"* card instead of a blank screen.
- Zero login prompts or permission dialogs on launch.

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Open the app in **Airplane Mode** — verify it opens straight into the Commuter screen (Zero-Login).
2. Switch between all 4 Vamanjoor corridor routes and confirm the bus list updates immediately.
3. Tap the **Direction Swap (`⇅`)** button and verify the origin/destination and schedules flip instantly.
4. Tap a **Stop Chip** (e.g., *Vamanjoor* or *Kulshekar*) and verify the **Bus Stand Timetable** bottom sheet opens showing every bus passing through that stop.
5. Tap the **Share** icon on a bus card and verify Android's Share Sheet opens with a clean formatted timing message.
6. Close and reopen the app — confirm it remembers your last selected route and direction.
7. Commit: `git commit -m "feat(phase-04): commuter ui, direction swap, bus cards, and stop timetable"`.
