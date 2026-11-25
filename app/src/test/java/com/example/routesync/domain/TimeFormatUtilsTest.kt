package com.example.routesync.domain

import com.example.routesync.core.util.TimeFormatUtils
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalTime

class TimeFormatUtilsTest {

    @Test
    fun testMinutesTo12Hour_variousTimes() {
        assertEquals("12:00 AM", TimeFormatUtils.minutesTo12Hour(0))
        assertEquals("06:15 AM", TimeFormatUtils.minutesTo12Hour(375))
        assertEquals("08:00 AM", TimeFormatUtils.minutesTo12Hour(480))
        assertEquals("11:59 AM", TimeFormatUtils.minutesTo12Hour(719))
        assertEquals("12:00 PM", TimeFormatUtils.minutesTo12Hour(720))
        assertEquals("12:01 PM", TimeFormatUtils.minutesTo12Hour(721))
        assertEquals("01:30 PM", TimeFormatUtils.minutesTo12Hour(810))
        assertEquals("10:30 PM", TimeFormatUtils.minutesTo12Hour(1350))
        assertEquals("11:59 PM", TimeFormatUtils.minutesTo12Hour(1439))
    }

    @Test
    fun testFormatArrivalWindow_sameAmPm() {
        // 08:15 AM (495m): Window 08:12 to 08:17 AM
        assertEquals("08:12 – 08:17 AM", TimeFormatUtils.formatArrivalWindow(495))
        // 06:30 PM (1110m): Window 06:27 to 06:32 PM
        assertEquals("06:27 – 06:32 PM", TimeFormatUtils.formatArrivalWindow(1110))
    }

    @Test
    fun testFormatArrivalWindow_crossAmPm() {
        // 11:58 AM (718m): Window 11:55 AM – 12:00 PM
        assertEquals("11:55 AM – 12:00 PM", TimeFormatUtils.formatArrivalWindow(718))
        // 12:01 PM (721m): Window 11:58 AM – 12:03 PM
        assertEquals("11:58 AM – 12:03 PM", TimeFormatUtils.formatArrivalWindow(721))
    }

    @Test
    fun testFormatCountdown_variousOffsets() {
        val scheduledMinutes = 480 // 08:00 AM = 28800s

        // Inside ±150s window -> "Arriving now"
        assertEquals("Arriving now", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800))
        assertEquals("Arriving now", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 - 150))
        assertEquals("Arriving now", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 + 150))

        // 8 minutes away -> "In 8 min"
        assertEquals("In 8 min", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 - 480))

        // 3 minutes away -> "In 3 min"
        assertEquals("In 3 min", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 - 180))

        // Departed 12 minutes ago -> "Departed 12m ago"
        assertEquals("Departed 12m ago", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 + 720))

        // Departed 3 minutes ago -> "Departed 3m ago"
        assertEquals("Departed 3m ago", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 + 180))

        // 2 hours 15 minutes away -> "In 2h 15m"
        assertEquals("In 2h 15m", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 - 135 * 60))

        // Departed 2 hours ago -> "Departed 2h ago"
        assertEquals("Departed 2h ago", TimeFormatUtils.formatCountdown(scheduledMinutes, 28800 + 120 * 60))
    }

    @Test
    fun testToSecondsAndMinutesFromMidnight() {
        val time = LocalTime.of(8, 15, 30)
        assertEquals(8 * 3600 + 15 * 60 + 30, TimeFormatUtils.toSecondsFromMidnight(time))
        assertEquals(8 * 60 + 15, TimeFormatUtils.toMinutesFromMidnight(time))
    }
}
