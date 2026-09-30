package com.example

import com.example.data.NearbyPlace
import com.example.data.RouteResult
import com.example.data.RoutingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class RoutingOptimizationTest {

    @Test
    fun `selectBestRoute chooses candidate with shortest actual route distance rather than straight line`() {
        // Candidate A is geographically closer in straight-line distance, but its actual road is long (e.g. across a river or blocked road)
        val candidateA = NearbyPlace("Geographically Near Place", "POLICE", 28.6139, 77.2090)
        val routeA = RouteResult(
            destination = candidateA,
            distanceMeters = 2400.0, // Long road path: 2.4 km
            durationSeconds = 1800.0,
            points = listOf(Pair(28.6139, 77.2090), Pair(28.6145, 77.2095)),
            isNavigable = true
        )

        // Candidate B is geographically further in straight-line distance, but has a direct short accessible path
        val candidateB = NearbyPlace("Direct Path Place", "HOSPITAL", 28.6180, 77.2150)
        val routeB = RouteResult(
            destination = candidateB,
            distanceMeters = 650.0, // Short actual road path: 650 meters
            durationSeconds = 480.0,
            points = listOf(Pair(28.6180, 77.2150), Pair(28.6185, 77.2155)),
            isNavigable = true
        )

        // Candidate C is unreachable / unnavigable
        val candidateC = NearbyPlace("Unreachable Place", "SHELTER", 28.6100, 77.2000)
        val routeC = RouteResult(
            destination = candidateC,
            distanceMeters = Double.MAX_VALUE,
            durationSeconds = Double.MAX_VALUE,
            points = emptyList(),
            isNavigable = false
        )

        val best = RoutingService.selectBestRoute(listOf(routeA, routeB, routeC))

        assertNotNull(best)
        assertEquals("Direct Path Place", best!!.destination.name)
        assertEquals(650.0, best.distanceMeters, 0.001)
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
            distanceMeters = 505.0, // within 20m tolerance
            durationSeconds = 350.0, // 5.8 mins (faster path)
            points = listOf(Pair(28.62, 77.22)),
            isNavigable = true
        )

        val best = RoutingService.selectBestRoute(listOf(route1, route2))
        assertNotNull(best)
        assertEquals("Place 2", best!!.destination.name)
    }
}
