package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "danger_reports")
data class DangerReport(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val category: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val address: String,
    val timestamp: Long = System.currentTimeMillis(),
    val reporterId: String = "Anonymous Citizen",
    val severity: String = "MEDIUM", // LOW, MEDIUM, HIGH, CRITICAL
    val verificationStatus: String = "Community Verified", // Under Review, Community Verified, Official Confirmed
    val confidenceScore: Int = 85, // 0 - 100
    val upvotes: Int = 12,
    val aiSummary: String? = null,
    val isDemoData: Boolean = false
)
