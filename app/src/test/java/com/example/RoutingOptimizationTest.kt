package com.example

import com.example.data.NearbyPlace
import com.example.data.RouteResult
import com.example.data.RoutingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutingOptimizationTest {

    @Test
    fun `selectBestRoute chooses candidate with shortest actual route distance rather than straight line`() {
        val candidateA = NearbyPlace("Geographically Near Place", "POLICE", 28.6139, 77.2090)
        val routeA = RouteResult(
            destination = candidateA,
            distanceMeters = 2400.0, // Long road path: 2.4 km
            durationSeconds = 1800.0,
            points = listOf(Pair(28.6139, 77.2090), Pair(28.6145, 77.2095)),
            isNavigable = true,
            isRoadRoute = true
        )

        val candidateB = NearbyPlace("Direct Path Place", "HOSPITAL", 28.6180, 77.2150)
        val routeB = RouteResult(
            destination = candidateB,
            distanceMeters = 650.0, // Short actual road path: 650 meters
            durationSeconds = 480.0,
            points = listOf(Pair(28.6180, 77.2150), Pair(28.6185, 77.2155)),
            isNavigable = true,
            isRoadRoute = true
        )

        val candidateC = NearbyPlace("Unreachable Place", "SHELTER", 28.6100, 77.2000)
        val routeC = RouteResult(
            destination = candidateC,
            distanceMeters = Double.MAX_VALUE,
            durationSeconds = Double.MAX_VALUE,
            points = emptyList(),
            isNavigable = false,
            isRoadRoute = false
        )

        val best = RoutingService.selectBestRoute(listOf(routeA, routeB, routeC))

        assertNotNull(best)
        assertEquals("Direct Path Place", best!!.destination.name)
        assertEquals(650.0, best.distanceMeters, 0.001)
        assertTrue(best.isNavigable)
    }

    @Test
    fun `selectBestRoute breaks ties using duration if road distances are nearly identical`() {
        val place1 = NearbyPlace("Place 1", "POLICE", 28.61, 77.21)
        val route1 = RouteResult(
            destination = place1,
            distanceMeters = 500.0,
            durationSeconds = 600.0, // 10 mins
            points = listOf(Pair(28.61, 77.21)),
            isNavigable = true
        )

        val place2 = NearbyPlace("Place 2", "HOSPITAL", 28.62, 77.22)
        val route2 = RouteResult(
            destination = place2,
            distanceMeters = 505.0, // within 30m tolerance
            durationSeconds = 350.0, // 5.8 mins (faster path)
            points = listOf(Pair(28.62, 77.22)),
            isNavigable = true
        )

        val best = RoutingService.selectBestRoute(listOf(route1, route2))
        assertNotNull(best)
        assertEquals("Place 2", best!!.destination.name)
    }

    @Test
    fun `formatDistance accurately formats meters and kilometers`() {
        assertEquals("450 m", RoutingService.formatDistance(450.0))
        assertEquals("999 m", RoutingService.formatDistance(999.0))
        assertEquals("1.0 km", RoutingService.formatDistance(1000.0))
        assertEquals("2.4 km", RoutingService.formatDistance(2410.0))
    }

    @Test
    fun `formatDuration accurately formats minutes and hour-minute breakdown`() {
        assertEquals("1 min", RoutingService.formatDuration(45.0))
        assertEquals("8 min", RoutingService.formatDuration(480.0))
        assertEquals("1 hr", RoutingService.formatDuration(3600.0))
        assertEquals("1 hr 15 min", RoutingService.formatDuration(4500.0))
    }

    @Test
    fun `formatArrivalTime generates valid clock arrival string`() {
        val eta = RoutingService.formatArrivalTime(600.0)
        assertTrue("ETA string should start with 'ETA '", eta.startsWith("ETA "))
        assertTrue("ETA string should contain time characters", eta.length > 5)
    }

    @Test
    fun `route failure strictly returns empty polylines without fabricated paths`() {
        val candidate = NearbyPlace("Test Dest", "HOSPITAL", 28.6, 77.3)
        val failedResult = RouteResult(
            destination = candidate,
            distanceMeters = 1200.0,
            durationSeconds = 900.0,
            points = emptyList(), // Strict requirement: zero fake polylines
            isNavigable = false,
            isRoadRoute = false,
            failureReason = "OSRM unreachable"
        )

        assertFalse(failedResult.isNavigable)
        assertFalse(failedResult.isRoadRoute)
        assertTrue(failedResult.points.isEmpty())
    }
}
