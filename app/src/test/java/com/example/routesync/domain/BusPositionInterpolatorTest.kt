package com.example.routesync.domain

import com.example.routesync.domain.engine.BusPositionInterpolator
import com.example.routesync.domain.engine.PositionState
import com.example.routesync.domain.model.RouteCoordinate
import com.example.routesync.domain.model.StopPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BusPositionInterpolatorTest {

    private fun createSampleStops(): List<StopPoint> {
        return listOf(
            StopPoint(
                stopId = "stop_01",
                name = "Statebank",
                latitude = 12.8654,
                longitude = 74.8426,
                stopOrder = 1,
                arrivalMinutes = 480 // 08:00 AM (28800s)
            ),
            StopPoint(
                stopId = "stop_02",
                name = "Mallikatta",
                latitude = 12.8750,
                longitude = 74.8550,
                stopOrder = 2,
                arrivalMinutes = 490 // 08:10 AM (29400s)
            ),
            StopPoint(
                stopId = "stop_03",
                name = "Kulshekar",
                latitude = 12.8900,
                longitude = 74.8750,
                stopOrder = 3,
                arrivalMinutes = 500 // 08:20 AM (30000s)
            ),
            StopPoint(
                stopId = "stop_04",
                name = "SJEC Campus",
                latitude = 12.9102,
                longitude = 74.8986,
                stopOrder = 4,
                arrivalMinutes = 510 // 08:30 AM (30600s)
            )
        )
    }

    @Test
    fun testEmptyStops_returnsNull() {
        val result = BusPositionInterpolator.interpolate(emptyList(), 28800)
        assertNull(result)
    }

    @Test
    fun testBeforeFirstStop_returnsAtOrigin() {
        val stops = createSampleStops()
        // Now: 07:50 AM = 470 minutes = 28200s (10 min before first stop)
        val result = BusPositionInterpolator.interpolate(stops, 28200)

        assertNotNull(result)
        assertTrue(result is PositionState.AtOrigin)
        val atOrigin = result as PositionState.AtOrigin
        assertEquals("Statebank", atOrigin.stopName)
        assertTrue(atOrigin.latitude != 0.0 && atOrigin.longitude != 0.0)
        assertEquals(stops.first().latitude, atOrigin.latitude, 0.0001)
        assertEquals(stops.first().longitude, atOrigin.longitude, 0.0001)
        assertEquals(10, atOrigin.minutesUntilDeparture)
    }

    @Test
    fun testExactStartAtFirstStop_returnsEnRouteWithZeroProgress() {
        val stops = createSampleStops()
        // Now: exactly 08:00 AM = 480 * 60 = 28800s
        val result = BusPositionInterpolator.interpolate(stops, 28800)

        assertNotNull(result)
        assertTrue(result is PositionState.EnRoute)
        val enRoute = result as PositionState.EnRoute
        assertEquals("Statebank", enRoute.prevStopName)
        assertEquals("Mallikatta", enRoute.nextStopName)
        assertEquals(12.8654, enRoute.latitude, 0.0001)
        assertEquals(74.8426, enRoute.longitude, 0.0001)
        assertEquals(10, enRoute.etaMinutesToNextStop)
        assertEquals(0.0f, enRoute.progressPercent, 0.01f)
    }

    @Test
    fun testMidpoint_returnsHalfwayCoordinatesAndProgress() {
        val stops = createSampleStops()
        // Between Stop 1 (08:00 = 28800s) and Stop 2 (08:10 = 29400s)
        // Midpoint: 08:05 AM = 485 * 60 = 29100s
        val result = BusPositionInterpolator.interpolate(stops, 29100)

        assertNotNull(result)
        assertTrue(result is PositionState.EnRoute)
        val enRoute = result as PositionState.EnRoute
        assertEquals("Statebank", enRoute.prevStopName)
        assertEquals("Mallikatta", enRoute.nextStopName)

        val expectedLat = (12.8654 + 12.8750) / 2.0
        val expectedLng = (74.8426 + 74.8550) / 2.0

        assertEquals(expectedLat, enRoute.latitude, 0.0001)
        assertEquals(expectedLng, enRoute.longitude, 0.0001)
        assertEquals(5, enRoute.etaMinutesToNextStop)
        assertEquals(50.0f, enRoute.progressPercent, 0.1f)
    }

    @Test
    fun testExactArrivalAtIntermediateStop_advancesToNextSegment() {
        val stops = createSampleStops()
        // Now: 08:10 AM = 490 * 60 = 29400s (arrival at Stop 2, Mallikatta)
        val result = BusPositionInterpolator.interpolate(stops, 29400)

        assertNotNull(result)
        assertTrue(result is PositionState.EnRoute)
        val enRoute = result as PositionState.EnRoute
        assertEquals("Mallikatta", enRoute.prevStopName)
        assertEquals("Kulshekar", enRoute.nextStopName)
        assertEquals(12.8750, enRoute.latitude, 0.0001)
        assertEquals(74.8550, enRoute.longitude, 0.0001)
        assertEquals(10, enRoute.etaMinutesToNextStop)
        assertEquals(0.0f, enRoute.progressPercent, 0.01f)
    }

    @Test
    fun testAfterFinalStop_returnsCompleted() {
        val stops = createSampleStops()
        // Now: 08:35 AM = 515 * 60 = 30900s (5 min after final stop SJEC Campus at 08:30)
        val result = BusPositionInterpolator.interpolate(stops, 30900)

        assertNotNull(result)
        assertTrue(result is PositionState.Completed)
        val completed = result as PositionState.Completed
        assertEquals("SJEC Campus", completed.destStopName)
        assertTrue(completed.latitude != 0.0 && completed.longitude != 0.0)
        assertEquals(stops.last().latitude, completed.latitude, 0.0001)
        assertEquals(stops.last().longitude, completed.longitude, 0.0001)
    }

    @Test
    fun testZeroDivisionSafety_consecutiveStopsSameMinute() {
        val stopsWithSameMinute = listOf(
            StopPoint("s1", "Stop A", 12.0, 74.0, arrivalMinutes = 500),
            StopPoint("s2", "Stop B", 12.1, 74.1, arrivalMinutes = 500),
            StopPoint("s3", "Stop C", 12.2, 74.2, arrivalMinutes = 510)
        )
        // 500 * 60 = 30000s
        val result = BusPositionInterpolator.interpolate(stopsWithSameMinute, 30000)
        assertNotNull(result)
        // Should not throw ArithmeticException and cleanly return valid state
        assertTrue(result is PositionState.EnRoute || result is PositionState.Completed)
    }

    @Test
    fun testSingleStopRoute() {
        val singleStop = listOf(
            StopPoint("s1", "Lone Stop", 12.9, 74.9, arrivalMinutes = 500)
        )
        // Before 500m (30000s) -> AtOrigin
        val before = BusPositionInterpolator.interpolate(singleStop, 29000)
        assertTrue(before is PositionState.AtOrigin)
        val atOrigin = before as PositionState.AtOrigin
        assertEquals(12.9, atOrigin.latitude, 0.0001)
        assertEquals(74.9, atOrigin.longitude, 0.0001)

        // After 500m (30000s) -> Completed
        val after = BusPositionInterpolator.interpolate(singleStop, 30000)
        assertTrue(after is PositionState.Completed)
        val completed = after as PositionState.Completed
        assertEquals(12.9, completed.latitude, 0.0001)
        assertEquals(74.9, completed.longitude, 0.0001)
    }

    @Test
    fun testZeroCoordinateStops_neverReturnsZeroCoordinates() {
        val allZeroStops = listOf(
            StopPoint("s1", "Origin", 0.0, 0.0, arrivalMinutes = 480),
            StopPoint("s2", "Dest", 0.0, 0.0, arrivalMinutes = 510)
        )
        assertNull(BusPositionInterpolator.interpolate(allZeroStops, 28200))
        assertNull(BusPositionInterpolator.interpolate(allZeroStops, 30900))

        val mixedStops = listOf(
            StopPoint("s0", "Bad", 0.0, 0.0, arrivalMinutes = 475),
            StopPoint("s1", "Statebank", 12.8654, 74.8426, arrivalMinutes = 480),
            StopPoint("s2", "SJEC Gate", 12.9102, 74.8986, arrivalMinutes = 510)
        )
        val before = BusPositionInterpolator.interpolate(mixedStops, 28200) as PositionState.AtOrigin
        assertEquals(12.8654, before.latitude, 0.0001)
        assertEquals(74.8426, before.longitude, 0.0001)

        val after = BusPositionInterpolator.interpolate(mixedStops, 30900) as PositionState.Completed
        assertEquals(12.9102, after.latitude, 0.0001)
        assertEquals(74.8986, after.longitude, 0.0001)
    }

    @Test
    fun testPartialMinuteCeilingRounding_matchesTimeFormatUtils() {
        val stops = createSampleStops()
        // 8m 10s (490s) before 08:00 AM (28800s) -> ceiling rounds to 9m
        val atOrigin = BusPositionInterpolator.interpolate(stops, 28800 - 490) as PositionState.AtOrigin
        assertEquals(9, atOrigin.minutesUntilDeparture)

        // 4m 05s (245s) before Stop 2 at 08:10 AM (29400s) -> ceiling rounds to 5m
        val enRoute = BusPositionInterpolator.interpolate(stops, 29400 - 245) as PositionState.EnRoute
        assertEquals(5, enRoute.etaMinutesToNextStop)
    }

    @Test
    fun testRoadShapeInterpolation_followsCornerWaypoint() {
        val stops = listOf(
            StopPoint("a", "Start", 12.8600, 74.8400, arrivalMinutes = 480),
            StopPoint("b", "End", 12.8700, 74.8500, arrivalMinutes = 490)
        )
        // L-shaped road: goes north first to (12.8700, 74.8400), then east to (12.8700, 74.8500)
        val shapes = mapOf(
            "a->b" to listOf(
                RouteCoordinate(12.8600, 74.8400),
                RouteCoordinate(12.8700, 74.8400),
                RouteCoordinate(12.8700, 74.8500)
            )
        )
        // At 50% (08:05 AM = 29100s), bus should be near the corner (12.8700, 74.8400), not straight-line midpoint (12.8650, 74.8450)
        val enRoute = BusPositionInterpolator.interpolate(stops, 29100, shapes) as PositionState.EnRoute
        assertTrue("Expected lat near 12.8700 along road corner, was ${enRoute.latitude}", enRoute.latitude > 12.8690)
        assertTrue("Expected lng near 74.8400 along road corner, was ${enRoute.longitude}", enRoute.longitude < 74.8410)
    }
}
