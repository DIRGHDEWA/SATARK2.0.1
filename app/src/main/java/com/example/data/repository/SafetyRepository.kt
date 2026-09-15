package com.example.data.repository

import com.example.data.local.SatarkDao
import com.example.data.model.CoordinatePoint
import com.example.data.model.DangerReport
import com.example.data.model.EmergencyContact
import com.example.data.model.RouteOption
import com.example.data.model.RouteVerdict
import com.example.data.model.SafePlace
import com.example.data.model.SosEvent
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class SafetyRepository(private val dao: SatarkDao) {

    val allReports: Flow<List<DangerReport>> = dao.getAllReports()
    val allSafePlaces: Flow<List<SafePlace>> = dao.getAllSafePlaces()
    val allEmergencyContacts: Flow<List<EmergencyContact>> = dao.getAllContacts()
    val allSosEvents: Flow<List<SosEvent>> = dao.getAllSosEvents()

    suspend fun addReport(report: DangerReport): Long = dao.insertReport(report)
    suspend fun upvoteReport(id: Int) = dao.upvoteReport(id)
    suspend fun deleteReport(id: Int) = dao.deleteReport(id)

    suspend fun addContact(contact: EmergencyContact): Long = dao.insertContact(contact)
    suspend fun updateContact(contact: EmergencyContact) = dao.updateContact(contact)
    suspend fun deleteContact(contact: EmergencyContact) = dao.deleteContact(contact)
    suspend fun setPrimaryContact(contactId: Int) {
        dao.clearPrimaryContacts()
        dao.setPrimaryContact(contactId)
    }

    suspend fun addSafePlace(place: SafePlace): Long = dao.insertSafePlace(place)

    suspend fun addSosEvent(event: SosEvent): Long = dao.insertSosEvent(event)
    suspend fun clearSosEvents() = dao.clearAllSosEvents()

    /**
     * Computes transparent candidate routes between start and destination
     * using the explicit safety risk formula:
     * RiskScore = (0.40 * I) + (0.25 * L) + (0.20 * T) + (0.15 * A)
     * Scaled to 0..100.
     */
    fun calculateCandidateRoutes(
        destinationQuery: String = "Central Metro Hub"
    ): List<RouteOption> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        // Time factor T: higher between 21:00 (9 PM) and 05:00 (5 AM)
        val timeRiskFactor = when (hour) {
            in 23..24, in 0..4 -> 0.85f
            in 20..22 -> 0.65f
            in 5..6 -> 0.40f
            else -> 0.15f
        }

        // Route 1: Arterial Main Road (Recommended)
        // I = 0.08, L = 0.10, T = timeRiskFactor, A = 0.12 (near police & metro)
        val r1I = 0.08f
        val r1L = 0.10f
        val r1A = 0.12f
        val r1Score = ((0.40f * r1I + 0.25f * r1L + 0.20f * timeRiskFactor + 0.15f * r1A) * 100).toInt().coerceIn(1, 100)

        // Route 2: Residential Boulevard (Moderate Caution)
        // I = 0.35, L = 0.42, T = timeRiskFactor, A = 0.40
        val r2I = 0.35f
        val r2L = 0.42f
        val r2A = 0.40f
        val r2Score = ((0.40f * r2I + 0.25f * r2L + 0.20f * timeRiskFactor + 0.15f * r2A) * 100).toInt().coerceIn(1, 100)

        // Route 3: Isolated By-lane Shortcut (High Risk - Avoid)
        // I = 0.85, L = 0.88, T = timeRiskFactor, A = 0.80
        val r3I = 0.85f
        val r3L = 0.88f
        val r3A = 0.80f
        val r3Score = ((0.40f * r3I + 0.25f * r3L + 0.20f * timeRiskFactor + 0.15f * r3A) * 100).toInt().coerceIn(1, 100)

        return listOf(
            RouteOption(
                id = "route_arterial_safe",
                title = "Primary Arterial Avenue (Recommended)",
                distanceKm = 2.4,
                durationMinutes = 16,
                incidentRisk = r1I,
                lightingRisk = r1L,
                timeRisk = timeRiskFactor,
                assistanceLackRisk = r1A,
                calculatedRiskScore = r1Score,
                verdict = RouteVerdict.RECOMMENDED_SAFE,
                description = "Follows well-lit primary dual carriageway. Passes 1 operational police outpost, 2 open convenience stores, and active streetlamps.",
                checkpoints = listOf("Main Signal Crossing", "Metro Police Station #4", "Open Commercial Plaza"),
                hazardWarnings = emptyList(),
                pathCoordinates = listOf(
                    CoordinatePoint(28.6139, 77.2090, "Start: User Location"),
                    CoordinatePoint(28.6148, 77.2105, "Well-lit Main Avenue"),
                    CoordinatePoint(28.6162, 77.2120, "Police Kiosk #4"),
                    CoordinatePoint(28.6185, 77.2135, "Commercial Hub"),
                    CoordinatePoint(28.6210, 77.2150, "Destination: $destinationQuery")
                )
            ),
            RouteOption(
                id = "route_residential_mid",
                title = "Residential Boulevard (Moderate)",
                distanceKm = 1.9,
                durationMinutes = 12,
                incidentRisk = r2I,
                lightingRisk = r2L,
                timeRisk = timeRiskFactor,
                assistanceLackRisk = r2A,
                calculatedRiskScore = r2Score,
                verdict = RouteVerdict.MODERATE_CAUTION,
                description = "Slightly shorter cut through residential colony. Moderate lighting with few blind turns. Assistance is approximately 650m away.",
                checkpoints = listOf("Colony Gate 1", "RWA Security Cabin", "Park Perimeter"),
                hazardWarnings = listOf("Intermittent dark patches after 9 PM", "Closed private shops"),
                pathCoordinates = listOf(
                    CoordinatePoint(28.6139, 77.2090, "Start: User Location"),
                    CoordinatePoint(28.6155, 77.2080, "Colony Lane A"),
                    CoordinatePoint(28.6175, 77.2095, "Community Park"),
                    CoordinatePoint(28.6210, 77.2150, "Destination: $destinationQuery")
                )
            ),
            RouteOption(
                id = "route_shortcut_high_risk",
                title = "Industrial Back-Alley Shortcut (High Risk)",
                distanceKm = 1.2,
                durationMinutes = 7,
                incidentRisk = r3I,
                lightingRisk = r3L,
                timeRisk = timeRiskFactor,
                assistanceLackRisk = r3A,
                calculatedRiskScore = r3Score,
                verdict = RouteVerdict.HIGH_RISK_AVOID,
                description = "Shortest path but heavily unlit with 2 verified harassment reports within past 24 hours. No CCTV or emergency points within 1.2 km.",
                checkpoints = emptyList(),
                hazardWarnings = listOf(
                    "2 Verified Harassment Incidents Reported Here",
                    "Complete Streetlight Blackout (300m stretch)",
                    "Isolated Terrain / Zero Foot Traffic"
                ),
                pathCoordinates = listOf(
                    CoordinatePoint(28.6139, 77.2090, "Start: User Location"),
                    CoordinatePoint(28.6150, 77.2055, "Unlit Railroad Alley"),
                    CoordinatePoint(28.6170, 77.2045, "Warehouse Boundary"),
                    CoordinatePoint(28.6210, 77.2150, "Destination: $destinationQuery")
                )
            )
        )
    }
}
