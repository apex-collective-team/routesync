package com.example.routesync.domain

import com.example.routesync.core.config.TransitConfig
import com.example.routesync.domain.engine.ArrivalWindowCalculator
import com.example.routesync.domain.engine.BusPositionInterpolator
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.engine.TripCalculationInput
import com.example.routesync.domain.model.ActiveDriverAlert
import com.example.routesync.domain.model.BusStatus
import com.example.routesync.domain.model.StopPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrivalWindowCalculatorTest {

    private fun createSampleTrip(
        tripId: String,
        busId: String,
        departureMinutes: Int,
        targetStopArrivalMinutes: Int = departureMinutes,
        busNumber: String = "KA-19-F-1201",
        busDisplayName: String = "City Liner 3B"
    ): TripCalculationInput {
        return TripCalculationInput(
            tripId = tripId,
            busId = busId,
            busNumber = busNumber,
            busDisplayName = busDisplayName,
            routeId = "route_01",
            routeName = "Statebank ↔ SJEC",
            routeCode = "R1",
            direction = "TO_CAMPUS",
            departureMinutes = departureMinutes,
            targetStopArrivalMinutes = targetStopArrivalMinutes,
            trackerHashId = "TRK-$busId"
        )
    }

    @Test
    fun testNormalDaytimeSchedule_nextWindowUpcomingAndDeparted() {
        // Scheduled:
        // Trip 1: 07:15 AM (435m)
        // Trip 2: 08:00 AM (480m)
        // Trip 3: 08:30 AM (510m)
        val trip1 = createSampleTrip("t1", "b1", 435)
        val trip2 = createSampleTrip("t2", "b2", 480)
        val trip3 = createSampleTrip("t3", "b3", 510)
        val trips = listOf(trip1, trip2, trip3)

        // Now: 07:58 AM = 478 * 60 = 28680 seconds
        val nowSeconds = 478 * 60

        val result = ArrivalWindowCalculator.calculate(trips, nowSeconds)

        assertEquals(3, result.trips.size)
        // Trip 1 (07:15) has departed (window ended at 07:17:30 = 26250s, now is 28680s)
        assertEquals(BusStatus.DEPARTED, result.trips[0].status)
        // Trip 2 (08:00) is the earliest upcoming -> NEXT_WINDOW
        assertEquals(BusStatus.NEXT_WINDOW, result.trips[1].status)
        // Trip 3 (08:30) is UPCOMING
        assertEquals(BusStatus.UPCOMING, result.trips[2].status)

        // Summary checks
        assertFalse(result.nextBusSummary.isNextBusTomorrow)
        assertNotNull(result.nextBusSummary.nextTrip)
        assertEquals("t2", result.nextBusSummary.nextTrip?.tripId)
        assertEquals(2, result.nextBusSummary.totalActiveBuses)
    }

    @Test
    fun testExactWindowBoundaries_halfWindow150Seconds() {
        // Scheduled: 08:00 AM = 480 minutes = 28800 seconds
        val trip = createSampleTrip("t1", "b1", 480)
        val trips = listOf(trip)
        val scheduledSeconds = 480 * 60 // 28800
        val halfWindow = TransitConfig.ARRIVAL_WINDOW_HALF_SECONDS // 150s

        // 1. Before origin departure (150s early = 07:57:30):
        // Never show "Arriving now" while AtOrigin; show "Departs in 3m"
        val atEntry = ArrivalWindowCalculator.calculate(trips, (scheduledSeconds - halfWindow).toInt())
        assertEquals(BusStatus.NEXT_WINDOW, atEntry.trips[0].status)
        assertEquals("Departs in 3m", atEntry.trips[0].countdownText)

        // 2. Exact center: scheduledSeconds = 28800s (08:00:00)
        val atCenter = ArrivalWindowCalculator.calculate(trips, scheduledSeconds)
        assertEquals(BusStatus.NEXT_WINDOW, atCenter.trips[0].status)
        assertEquals("Arriving now", atCenter.trips[0].countdownText)

        // 3. Exit boundary: scheduledSeconds + 150 = 28950s (08:02:30)
        val atExit = ArrivalWindowCalculator.calculate(trips, (scheduledSeconds + halfWindow).toInt())
        assertEquals(BusStatus.NEXT_WINDOW, atExit.trips[0].status)
        assertEquals("Arriving now", atExit.trips[0].countdownText)

        // 4. One second past exit boundary: scheduledSeconds + 151 = 28951s
        val pastExit = ArrivalWindowCalculator.calculate(trips, (scheduledSeconds + halfWindow + 1).toInt())
        assertEquals(BusStatus.DEPARTED, pastExit.trips[0].status)
    }

    @Test
    fun testActiveDriverAlertOverride_marksDelayed() {
        val trip1 = createSampleTrip("t1", "b1", 480) // 08:00 AM
        val trip2 = createSampleTrip("t2", "b2", 510) // 08:30 AM
        val trips = listOf(trip1, trip2)

        val alert = ActiveDriverAlert(
            busId = "b1",
            busNumber = "KA-19-F-1201",
            alertType = ActiveDriverAlert.TYPE_TRAFFIC_DELAY,
            label = "Heavy Traffic at Nanthoor (+15m)"
        )
        val alerts = mapOf("b1" to alert)

        // Now = 07:55 AM (28500s)
        val result = ArrivalWindowCalculator.calculate(trips, 475 * 60, alerts)

        // Trip 1 should be DELAYED due to active alert
        assertEquals(BusStatus.DELAYED, result.trips[0].status)
        assertEquals("Heavy Traffic at Nanthoor (+15m)", result.trips[0].statusLabel)

        // Trip 2 should become NEXT_WINDOW because Trip 1 is delayed
        assertEquals(BusStatus.NEXT_WINDOW, result.trips[1].status)
    }

    @Test
    fun testExpiredDriverAlert_isIgnored() {
        val trip1 = createSampleTrip("t1", "b1", 480) // 08:00 AM
        val trips = listOf(trip1)

        val expiredAlert = ActiveDriverAlert(
            busId = "b1",
            busNumber = "KA-19-F-1201",
            alertType = ActiveDriverAlert.TYPE_TRAFFIC_DELAY,
            label = "Old Alert",
            createdAtMs = System.currentTimeMillis() - 200 * 60 * 1000L,
            expiresAtMs = System.currentTimeMillis() - 10 * 60 * 1000L // Expired 10m ago
        )
        val alerts = mapOf("b1" to expiredAlert)

        val result = ArrivalWindowCalculator.calculate(trips, 475 * 60, alerts)

        // Since alert is expired, trip1 should be NEXT_WINDOW, not DELAYED
        assertEquals(BusStatus.NEXT_WINDOW, result.trips[0].status)
    }

    @Test
    fun testMidnightRollover_lateNightShowsTomorrowFirstBus() {
        // Schedule covers 06:15 AM (375m) to 22:30 PM (1350m)
        val tripMorning = createSampleTrip("t1", "b1", 375)
        val tripNight = createSampleTrip("t2", "b2", 1350)
        val trips = listOf(tripMorning, tripNight)

        // Now = 23:55 PM = 1435 minutes = 86100 seconds
        val nowSeconds = 1435 * 60

        val result = ArrivalWindowCalculator.calculate(trips, nowSeconds)

        // All trips today are DEPARTED
        assertTrue(result.trips.all { it.status == BusStatus.DEPARTED })

        // Next bus summary should rollover to tomorrow
        assertTrue(result.nextBusSummary.isNextBusTomorrow)
        assertEquals("06:15 AM", result.nextBusSummary.tomorrowFirstTripTimeFormatted)
        assertEquals("t1", result.nextBusSummary.nextTrip?.tripId)
        assertEquals(0, result.nextBusSummary.totalActiveBuses)
    }

    @Test
    fun testEmptyTripList_handlesGracefully() {
        val result = ArrivalWindowCalculator.calculate(emptyList(), 480 * 60)

        assertTrue(result.trips.isEmpty())
        assertFalse(result.nextBusSummary.isNextBusTomorrow)
        assertNull(result.nextBusSummary.nextTrip)
        assertNull(result.nextBusSummary.tomorrowFirstTripTimeFormatted)
        assertEquals(0, result.nextBusSummary.totalActiveBuses)
    }

    @Test
    fun testTargetStopArrivalMinutesUsedForCalculation() {
        // Departure at origin: 08:00 AM (480m)
        // Arrival at commuter's target stop: 08:25 AM (505m)
        val trip = createSampleTrip(
            tripId = "t1",
            busId = "b1",
            departureMinutes = 480,
            targetStopArrivalMinutes = 505
        )
        val trips = listOf(trip)

        // Now = 08:05 AM (485m = 29100s)
        // Origin has departed, bus is mid-trip (EN_ROUTE) heading toward target stop (08:25 AM = 30300s)
        val result = ArrivalWindowCalculator.calculate(trips, 485 * 60)

        assertEquals(BusStatus.EN_ROUTE, result.trips[0].status)
        assertEquals("En Route", result.trips[0].statusLabel)
        assertEquals("08:22 – 08:27 AM", result.trips[0].windowFormatted)
        assertEquals("In 20m", result.trips[0].countdownText)
    }

    @Test
    fun testMidTripStatus_noBoardingStopShowsLeftOriginInsteadOfFinalDestinationEta() {
        val stopTimes = listOf(
            StopPoint("stop_kankanady", "Kankanady Circle", 12.8655, 74.8570, stopOrder = 1, arrivalMinutes = 480),
            StopPoint("stop_vamanjoor", "Vamanjoor Junction", 12.9175, 74.9010, stopOrder = 2, arrivalMinutes = 516)
        )
        val trip = createSampleTrip(
            tripId = "t1",
            busId = "b1",
            departureMinutes = 480, // 08:00 AM
            targetStopArrivalMinutes = 480
        ).copy(stopTimes = stopTimes, targetStopId = "stop_kankanady")

        // Now = 08:15 AM (495m): mid-trip between 08:00 departure and 08:36 destination arrival
        val result = ArrivalWindowCalculator.calculate(listOf(trip), 495 * 60)
        val evaluated = result.trips.single()

        assertEquals(BusStatus.EN_ROUTE, evaluated.status)
        assertEquals("En Route", evaluated.statusLabel)
        assertEquals("Left Kankanady Circle 15m ago", evaluated.countdownText)
        assertEquals("Kankanady Circle", evaluated.originStopName)
        assertEquals("Vamanjoor Junction", evaluated.destinationStopName)
        assertEquals(516, evaluated.destinationArrivalMinutes)
        assertTrue(evaluated.isTargetOrigin)
    }

    @Test
    fun testBoardingStopAnchored_showsCountdownBeforeAndPassedAfter() {
        val stopTimes = listOf(
            StopPoint("stop_statebank", "Statebank (Hampankatta)", 12.8636, 74.8378, stopOrder = 1, arrivalMinutes = 480),
            StopPoint("stop_kulshekar", "Kulshekar Chowki", 12.8905, 74.8872, stopOrder = 2, arrivalMinutes = 500),
            StopPoint("stop_vamanjoor", "Vamanjoor Junction", 12.9175, 74.9010, stopOrder = 3, arrivalMinutes = 516)
        )
        val trip = createSampleTrip(
            tripId = "t1",
            busId = "b1",
            departureMinutes = 480,
            targetStopArrivalMinutes = 500 // 08:20 AM at Kulshekar
        ).copy(stopTimes = stopTimes, targetStopId = "stop_kulshekar")

        // Before reaching Kulshekar (08:10 AM = 490m) -> counts down to Kulshekar ("In 10m")
        val beforeStop = ArrivalWindowCalculator.calculate(listOf(trip), 490 * 60).trips.single()
        assertEquals(BusStatus.EN_ROUTE, beforeStop.status)
        assertFalse(beforeStop.isTargetOrigin)
        assertEquals("In 10m", beforeStop.countdownText)

        // After passing Kulshekar's window while still en route to Vamanjoor (08:26 AM = 506m) ->
        // flips to "Passed Kulshekar Chowki 6m ago", never counting down to Vamanjoor
        val afterStop = ArrivalWindowCalculator.calculate(listOf(trip), 506 * 60).trips.single()
        assertEquals(BusStatus.EN_ROUTE, afterStop.status)
        assertEquals("Passed Kulshekar Chowki 6m ago", afterStop.countdownText)
    }

    @Test
    fun testUnifiedMinuteRounding_matchesInterpolatorAndCalculator() {
        val stopTimes = listOf(
            StopPoint("stop_kankanady", "Kankanady Circle", 12.8655, 74.8570, stopOrder = 1, arrivalMinutes = 480),
            StopPoint("stop_vamanjoor", "Vamanjoor Junction", 12.9175, 74.9010, stopOrder = 2, arrivalMinutes = 516)
        )
        val trip = createSampleTrip(
            tripId = "t1",
            busId = "b1",
            departureMinutes = 480,
            targetStopArrivalMinutes = 480
        ).copy(stopTimes = stopTimes)

        // 8 minutes 10 seconds (490s) before 08:00 AM departure -> both engines must agree on 9m
        val nowSeconds = 480 * 60 - 490
        val calcResult = ArrivalWindowCalculator.calculate(listOf(trip), nowSeconds).trips.single()
        val posState = BusPositionInterpolator.interpolate(stopTimes, nowSeconds) as PositionState.AtOrigin

        assertEquals(9, posState.minutesUntilDeparture)
        assertEquals("Departs in 9m", calcResult.countdownText)
    }
}
