# Phase 05: Favourites & Offline AlarmManager Departure Reminders

## Objective
Enable offline Favourites (quick-access saved routes/directions) and rock-solid `AlarmManager` departure notifications with polite on-demand Android 12/13/14+ permission handling and reboot persistence.

## Agents to Use
- **Primary:** `ai_workspace/agents/03_ENGINE_AND_ALARM_AGENT.md`
- **Support:** `ai_workspace/agents/04_COMPOSE_UI_AGENT.md` (Favourite star & Bell UI state)

## Exact Deliverables & Logic
1. **Favourites Feature:**
   - Add a **Star/Heart toggle** on `RouteControlBar` to bookmark the current `(routeId, direction)` into Room `FavouriteEntity`.
   - Add a compact **Saved Favourites** quick-switch chip row when at least 1 favourite exists so students jump to their daily commute in 1 tap.
2. **Offline Reminder Engine (`domain/alarm/`):**
   - `ReminderScheduler.kt`:
     - Computes trigger time (`scheduledTime - REMINDER_LEAD_MINUTES_DEFAULT`, or if within lead time, notifies 1 minute from now / warns user if already departed).
     - Uses `AlarmManager.setExactAndAllowWhileIdle` when permitted (`canScheduleExactAlarms()` on API 31+), and safely falls back to `setAndAllowWhileIdle` if exact alarms are denied—**zero `SecurityException` crashes**.
     - Persists active reminders in Room `ReminderEntity` and supports one-tap cancel.
   - `ReminderBroadcastReceiver.kt`:
     - Creates Notification Channel (`transit_reminders`) using app branding name, fires a clear departure notification (*"Bus 3B Express arriving at Vamanjoor around 08:12 – 08:17 AM"*), and marks one-shot reminders completed.
   - `BootCompletedReceiver.kt`:
     - Registered for `android.intent.action.BOOT_COMPLETED` in `AndroidManifest.xml`. Reads active future reminders from Room on `Dispatchers.IO` using `goAsync()` and re-registers them with `AlarmManager`.
3. **Manifest & Polite Permission UX:**
   - Add `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, and `SCHEDULE_EXACT_ALARM` to `AndroidManifest.xml`.
   - In `CommuterScreen`, request `POST_NOTIFICATIONS` (Android 13+) **ONLY when the user taps the Remind bell icon** on a bus card. Show a clear snackbar confirmation (*"Reminder set for 10 min before departure"* or *"Reminder cancelled"*).

## Edge Cases to Watch Out For
- Tapping **Remind** on a `DEPARTED` bus should either schedule for tomorrow's run (with clear snackbar text) or inform the user politely—never schedule an alarm in the past that fires instantaneously by mistake.
- If the user denies Notification permission, show a polite snackbar explaining notifications are needed for reminders without crashing.
- Never prompt for permissions on app startup.

## Build Check
```powershell
.\gradlew.bat :app:assembleDebug
```

## Phone / Emulator Verification Steps
1. Reinstall/launch the app and confirm **NO permission popup appears on startup**.
2. Tap the **Favourite (★)** button on a route, switch to another route, then tap your Favourite chip to jump back immediately. Force-close and reopen to verify the Favourite persists.
3. Tap the **Bell (Remind)** icon on an upcoming bus:
   - On Android 13+, verify the notification permission dialog appears *only now*. Allow it.
   - Verify the Bell turns filled/active and a snackbar confirms the reminder time.
   - Tap the Bell again to verify cancelling removes the reminder cleanly.
4. *(Optional Quick Test)* Set a reminder on a bus departing soon (or add a temporary 10-second test trigger check during dev) to verify the notification pops up even in **Airplane Mode**.
5. Commit: `git commit -m "feat(phase-05): favourites and offline alarmmanager departure reminders"`.
