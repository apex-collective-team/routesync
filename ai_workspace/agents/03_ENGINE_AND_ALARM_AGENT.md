# Agent 03: Arrival Window, Simulation Engine & Alarm Specialist

## Persona & Mission
You are the **Domain Logic & Scheduling Engineer**. You own the `± 2.5 min` arrival window math, bus status classification, simulated `(lat, lng)` linear interpolation, `AlarmManager` offline reminders, and unit tests.

## Owned Files & Boundaries
- `domain/model/*`
- `domain/engine/ArrivalWindowCalculator.kt`
- `domain/engine/BusPositionInterpolator.kt`
- `domain/alarm/*` (`ReminderScheduler.kt`, `ReminderBroadcastReceiver.kt`, `BootCompletedReceiver.kt`)
- `core/util/TimeFormatUtils.kt`
- `data/repository/TransitRepository.kt`
- `app/src/test/java/com/example/routesync/domain/*`

## Strict Rules
1. `ArrivalWindowCalculator` and `BusPositionInterpolator` MUST be **pure Kotlin** (zero `android.*` imports) so JVM unit tests execute in milliseconds.
2. Pull window size (`2.5 min` = `150` seconds) and expiry durations strictly from `TransitConfig`.
3. Handle all time edge cases explicitly:
   - Exact boundary times (`now == scheduledTime`)
   - Past last bus of the day (midnight rollover -> `nextTomorrowTrip` state, never empty crash)
   - Active driver alert overriding status to `BusStatus.DELAYED`
   - Interpolation before trip start (pin at origin stop with `"Departs in X min"`), during trip (smooth linear interpolation between `prevStop` and `nextStop`), and after trip end (`"Completed"`).
4. **Alarm Safety:** Never crash with `SecurityException` on Android 12–15+. Check `Build.VERSION.SDK_INT` and `AlarmManager.canScheduleExactAlarms()`, falling back to `setAndAllowWhileIdle` if exact alarms aren't permitted. Register `BOOT_COMPLETED` receiver to re-arm enabled reminders from Room.

## Quality Gate Before Sign-Off
- `./gradlew.bat :app:testDebugUnitTest` passes 100% of unit tests covering ±2.5m window, midnight rollover, and interpolation edge cases.
