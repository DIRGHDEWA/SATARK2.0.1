package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SosSettings(
    val shakeSosEnabled: Boolean = true,
    val shakeSensitivity: String = "Medium", // "Low", "Medium", "High"
    val requiredShakes: Int = 3,
    val volumeUpSosEnabled: Boolean = true,
    val volumePressCount: Int = 3,
    val activationMode: String = "SHAKE_AND_BUTTON", // "SHAKE_AND_BUTTON", "SHAKE_ONLY", "BUTTON_ONLY"
    val hardwareSosButton: String = "VOLUME_UP", // "VOLUME_UP", "POWER_BUTTON"
    val comboWindowMs: Long = 3000L, // 3-second correlation window
    val countdownEnabled: Boolean = true,
    val countdownDurationSeconds: Int = 5, // 5, 10, 15
    val vibrationFeedback: Boolean = true,
    val emergencySiren: Boolean = true,
    val autoShareLocation: Boolean = true,
    val autoSmsBroadcast: Boolean = true,
    val includeMedicalInfo: Boolean = true,
    val preferredActivationMethod: String = "Shake + Hardware Button",
    val bluffCallerName: String = "Dad (Family)",
    val bluffCallerRelationship: String = "Parent",
    val bluffDelaySeconds: Int = 10,
    val bluffConversationType: String = "Family Check-in"
)

class SosSettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("satark_sos_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<SosSettings> = _settings.asStateFlow()

    private fun loadSettings(): SosSettings {
        return SosSettings(
            shakeSosEnabled = prefs.getBoolean("shake_sos_enabled", true),
            shakeSensitivity = prefs.getString("shake_sensitivity", "Medium") ?: "Medium",
            requiredShakes = prefs.getInt("required_shakes", 3),
            volumeUpSosEnabled = prefs.getBoolean("volume_up_sos_enabled", true),
            volumePressCount = prefs.getInt("volume_press_count", 3),
            activationMode = prefs.getString("sos_activation_mode", "SHAKE_AND_BUTTON") ?: "SHAKE_AND_BUTTON",
            hardwareSosButton = prefs.getString("hardware_sos_button", "VOLUME_UP") ?: "VOLUME_UP",
            comboWindowMs = prefs.getLong("combo_window_ms", 3000L),
            countdownEnabled = prefs.getBoolean("countdown_enabled", true),
            countdownDurationSeconds = prefs.getInt("countdown_duration_seconds", 5),
            vibrationFeedback = prefs.getBoolean("vibration_feedback", true),
            emergencySiren = prefs.getBoolean("emergency_siren", true),
            autoShareLocation = prefs.getBoolean("auto_share_location", true),
            autoSmsBroadcast = prefs.getBoolean("auto_sms_broadcast", true),
            includeMedicalInfo = prefs.getBoolean("include_medical_info", true),
            preferredActivationMethod = prefs.getString("preferred_activation_method", "Shake + Hardware Button") ?: "Shake + Hardware Button",
            bluffCallerName = prefs.getString("bluff_caller_name", "Dad (Family)") ?: "Dad (Family)",
            bluffCallerRelationship = prefs.getString("bluff_caller_relationship", "Parent") ?: "Parent",
            bluffDelaySeconds = prefs.getInt("bluff_delay_seconds", 10),
            bluffConversationType = prefs.getString("bluff_conversation_type", "Family Check-in") ?: "Family Check-in"
        )
    }

    fun updateSettings(transform: (SosSettings) -> SosSettings) {
        val updated = transform(_settings.value)
        prefs.edit().apply {
            putBoolean("shake_sos_enabled", updated.shakeSosEnabled)
            putString("shake_sensitivity", updated.shakeSensitivity)
            putInt("required_shakes", updated.requiredShakes)
            putBoolean("volume_up_sos_enabled", updated.volumeUpSosEnabled)
            putInt("volume_press_count", updated.volumePressCount)
            putString("sos_activation_mode", updated.activationMode)
            putString("hardware_sos_button", updated.hardwareSosButton)
            putLong("combo_window_ms", updated.comboWindowMs)
            putBoolean("countdown_enabled", updated.countdownEnabled)
            putInt("countdown_duration_seconds", updated.countdownDurationSeconds)
            putBoolean("vibration_feedback", updated.vibrationFeedback)
            putBoolean("emergency_siren", updated.emergencySiren)
            putBoolean("auto_share_location", updated.autoShareLocation)
            putBoolean("auto_sms_broadcast", updated.autoSmsBroadcast)
            putBoolean("include_medical_info", updated.includeMedicalInfo)
            putString("preferred_activation_method", updated.preferredActivationMethod)
            putString("bluff_caller_name", updated.bluffCallerName)
            putString("bluff_caller_relationship", updated.bluffCallerRelationship)
            putInt("bluff_delay_seconds", updated.bluffDelaySeconds)
            putString("bluff_conversation_type", updated.bluffConversationType)
            apply()
        }
        _settings.value = updated
    }
}
