package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserProfile(
    val fullName: String = "Priya Sharma",
    val phoneNumber: String = "+91 98765 12345",
    val bloodGroup: String = "B+",
    val medicalNotes: String = "No critical allergies. Asthmatic (inhaler in bag).",
    val homeAddress: String = "Sector 4, Rohini, New Delhi - 110085",
    val emergencyNote: String = "University student. Please contact guardians immediately in any emergency."
)

class UserProfileRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("satark_user_profile_prefs", Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private fun loadProfile(): UserProfile {
        return UserProfile(
            fullName = prefs.getString("profile_full_name", "Priya Sharma") ?: "Priya Sharma",
            phoneNumber = prefs.getString("profile_phone_number", "+91 98765 12345") ?: "+91 98765 12345",
            bloodGroup = prefs.getString("profile_blood_group", "B+") ?: "B+",
            medicalNotes = prefs.getString("profile_medical_notes", "No critical allergies. Asthmatic (inhaler in bag).") ?: "",
            homeAddress = prefs.getString("profile_home_address", "Sector 4, Rohini, New Delhi - 110085") ?: "",
            emergencyNote = prefs.getString("profile_emergency_note", "University student. Please contact guardians immediately in any emergency.") ?: ""
        )
    }

    fun updateProfile(transform: (UserProfile) -> UserProfile) {
        val updated = transform(_profile.value)
        prefs.edit().apply {
            putString("profile_full_name", updated.fullName)
            putString("profile_phone_number", updated.phoneNumber)
            putString("profile_blood_group", updated.bloodGroup)
            putString("profile_medical_notes", updated.medicalNotes)
            putString("profile_home_address", updated.homeAddress)
            putString("profile_emergency_note", updated.emergencyNote)
            apply()
        }
        _profile.value = updated
    }
}
