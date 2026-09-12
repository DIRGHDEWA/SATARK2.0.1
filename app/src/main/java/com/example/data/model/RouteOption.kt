package com.example.data.model

data class CoordinatePoint(
    val lat: Double,
    val lng: Double,
    val name: String = ""
)

data class RouteOption(
    val id: String,
    val title: String,
    val distanceKm: Double,
    val durationMinutes: Int,
    val incidentRisk: Float,      // I (0.0 to 1.0)
    val lightingRisk: Float,      // L (0.0 to 1.0)
    val timeRisk: Float,          // T (0.0 to 1.0)
    val assistanceLackRisk: Float,// A (0.0 to 1.0)
    val calculatedRiskScore: Int, // 0 to 100 based on 0.40*I + 0.25*L + 0.20*T + 0.15*A
    val verdict: RouteVerdict,
    val description: String,
    val checkpoints: List<String>,
    val hazardWarnings: List<String>,
    val pathCoordinates: List<CoordinatePoint>,
    val isDemoSimulation: Boolean = true
)

enum class RouteVerdict {
    RECOMMENDED_SAFE,
    MODERATE_CAUTION,
    HIGH_RISK_AVOID
}
