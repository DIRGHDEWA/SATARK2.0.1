package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "safe_places")
data class SafePlace(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // POLICE, HOSPITAL, HELP_CENTER, METRO_SECURITY, FIRE_STATION
    val address: String,
    val phone: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Int = 450,
    val isOpen24Hours: Boolean = true,
    val verificationStatus: String = "Govt Verified",
    val isDemoData: Boolean = false
)
