package com.example.routesync.core.util

import com.example.routesync.core.config.TransitConfig
import java.time.LocalTime
import java.util.Locale

object TimeFormatUtils {

    /**
     * Converts minutes from midnight (0..1439) to standard 12-hour string (e.g. "08:15 AM").
     */
    fun minutesTo12Hour(minutesFromMidnight: Int): String {
        val normalized = ((minutesFromMidnight % 1440) + 1440) % 1440
        val hour24 = normalized / 60
        val minute = normalized % 60
        val isPm = hour24 >= 12
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        val amPm = if (isPm) "PM" else "AM"
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    /**
     * Converts seconds from midnight (0..86399) to standard 12-hour string rounded to nearest minute.
     */
    fun secondsTo12Hour(secondsFromMidnight: Long): String {
        val minutes = Math.round(secondsFromMidnight / 60.0).toInt()
        return minutesTo12Hour(minutes)
    }

    /**
     * Formats the ±2.5 minute Smart Arrival Window cleanly.
     * E.g. "08:12 – 08:17 AM" or "11:58 AM – 12:03 PM".
     */
    fun formatArrivalWindow(
        scheduledMinutes: Int,
        halfWindowSeconds: Long = TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
    ): String {
        val scheduledSeconds = scheduledMinutes * 60L
        val startSeconds = scheduledSeconds - halfWindowSeconds
        val endSeconds = scheduledSeconds + halfWindowSeconds

        val startMin = ((startSeconds / 60L).toInt().let { ((it % 1440) + 1440) % 1440 })
        val endMin = ((endSeconds / 60L).toInt().let { ((it % 1440) + 1440) % 1440 })

        val startHour24 = startMin / 60
        val startM = startMin % 60
        val startIsPm = startHour24 >= 12
        val startH12 = if (startHour24 % 12 == 0) 12 else startHour24 % 12
        val startAmPm = if (startIsPm) "PM" else "AM"

        val endHour24 = endMin / 60
        val endM = endMin % 60
        val endIsPm = endHour24 >= 12
        val endH12 = if (endHour24 % 12 == 0) 12 else endHour24 % 12
        val endAmPm = if (endIsPm) "PM" else "AM"

        return if (startAmPm == endAmPm) {
            String.format(Locale.US, "%02d:%02d – %02d:%02d %s", startH12, startM, endH12, endM, endAmPm)
        } else {
            String.format(Locale.US, "%02d:%02d %s – %02d:%02d %s", startH12, startM, startAmPm, endH12, endM, endAmPm)
        }
    }

    /**
     * Unified ceiling calculation for remaining minutes from [nowSeconds] to [targetSeconds].
     * Shared across ArrivalWindowCalculator and BusPositionInterpolator so card badges and
     * map tracking pills always agree to the exact minute.
     */
    fun remainingMinutes(targetSeconds: Int, nowSeconds: Int): Int {
        return ((targetSeconds - nowSeconds + 59) / 60).coerceAtLeast(0)
    }

    /**
     * Formats a non-negative minute count compactly (e.g. "8m", "1h 15m").
     */
    fun formatDurationCompact(minutes: Int): String {
        val safeMin = minutes.coerceAtLeast(0)
        return if (safeMin < 60) {
            "${safeMin}m"
        } else {
            val h = safeMin / 60
            val m = safeMin % 60
            if (m == 0) "${h}h" else "${h}h ${m}m"
        }
    }

    /**
     * Strips parenthetical subtitles (e.g. "Statebank (Hampankatta)" -> "Statebank")
     * for crisp stop labels on cards and timetable rows.
     */
    fun shortStopName(fullName: String): String {
        return fullName.substringBefore(" (").trim()
    }

    /**
     * Computes human-readable relative countdown text.
     * E.g. "Arriving now", "In 8 min", "Departed 12m ago".
     */
    fun formatCountdown(
        scheduledMinutes: Int,
        nowSeconds: Int,
        halfWindowSeconds: Long = TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS
    ): String {
        val scheduledSeconds = scheduledMinutes * 60
        val diffSeconds = scheduledSeconds - nowSeconds

        return when {
            diffSeconds in -halfWindowSeconds..halfWindowSeconds -> "Arriving now"
            diffSeconds > halfWindowSeconds -> {
                val min = remainingMinutes(scheduledSeconds, nowSeconds)
                when {
                    min <= 1 -> "In 1 min"
                    min < 60 -> "In $min min"
                    else -> {
                        val h = min / 60
                        val m = min % 60
                        if (m == 0) "In ${h}h" else "In ${h}h ${m}m"
                    }
                }
            }
            else -> {
                val passedSec = -diffSeconds
                val passedMin = (passedSec + 30) / 60
                when {
                    passedMin <= 1 -> "Departed 1m ago"
                    passedMin < 60 -> "Departed ${passedMin}m ago"
                    else -> {
                        val h = passedMin / 60
                        val m = passedMin % 60
                        if (m == 0) "Departed ${h}h ago" else "Departed ${h}h ${m}m ago"
                    }
                }
            }
        }
    }

    /**
     * Converts a LocalTime to seconds from midnight (0..86399).
     */
    fun toSecondsFromMidnight(time: LocalTime): Int {
        return time.hour * 3600 + time.minute * 60 + time.second
    }

    /**
     * Converts a LocalTime to minutes from midnight (0..1439).
     */
    fun toMinutesFromMidnight(time: LocalTime): Int {
        return time.hour * 60 + time.minute
    }
}
