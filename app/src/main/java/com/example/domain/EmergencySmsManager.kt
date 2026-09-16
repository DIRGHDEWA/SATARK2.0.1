package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telephony.SmsManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.EmergencyContact
import com.example.data.repository.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class SmsDispatchResult {
    data class Success(
        val recipientCount: Int,
        val recipientsNames: String,
        val mapsUrl: String,
        val messagePreview: String
    ) : SmsDispatchResult()

    data class FallbackIntent(
        val intent: Intent,
        val recipientsNames: String,
        val reason: String,
        val messagePreview: String
    ) : SmsDispatchResult()

    data class NoContacts(
        val reason: String = "No emergency contacts configured. Please add guardians in Settings."
    ) : SmsDispatchResult()

    data class Failure(
        val errorMessage: String
    ) : SmsDispatchResult()
}

class EmergencySmsManager(private val context: Context) {

    fun hasSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.SEND_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Cleans and validates phone numbers.
     * Supports standard 10-digit Indian mobile numbers, numbers with +91 or country codes,
     * and international E.164 formats.
     */
    fun sanitizeAndValidatePhoneNumber(raw: String): String? {
        val digitsAndPlus = raw.trim().replace(Regex("[^0-9+]"), "")
        if (digitsAndPlus.isBlank()) return null

        // If 10 digits without prefix (e.g. 9876543210), valid
        if (digitsAndPlus.matches(Regex("^[6-9]\\d{9}$"))) {
            return "+91$digitsAndPlus"
        }

        // If starts with + and has 8 to 15 digits
        if (digitsAndPlus.matches(Regex("^\\+[1-9]\\d{7,14}$"))) {
            return digitsAndPlus
        }

        // If starts with 0 and has 11 digits (e.g. 09876543210)
        if (digitsAndPlus.matches(Regex("^0[6-9]\\d{9}$"))) {
            return "+91${digitsAndPlus.substring(1)}"
        }

        // Generic fallback for any number with at least 7 digits
        val onlyDigits = digitsAndPlus.replace("+", "")
        if (onlyDigits.length in 7..15) {
            return digitsAndPlus
        }

        return null
    }

    /**
     * Builds the emergency SMS text according to user preferences and location.
     */
    fun buildEmergencySmsMessage(
        location: EmergencyLocation?,
        userProfile: UserProfile,
        includeLocationLink: Boolean = true,
        includeMedicalInfo: Boolean = true,
        includeUserName: Boolean = true,
        isTestDrill: Boolean = false
    ): String {
        val timeStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date())

        if (isTestDrill) {
            val mapsPart = if (location != null && includeLocationLink) {
                "\nLocation Test: ${location.mapsUrl}"
            } else ""
            return "[TEST DRILL — NOT A REAL EMERGENCY]\n" +
                    "SATARK Personal Safety Drill from ${userProfile.fullName}.\n" +
                    "Status: Shake + Hardware Button trigger verified.$mapsPart\n" +
                    "Timestamp: $timeStr"
        }

        val locationPart = if (location != null && includeLocationLink) {
            "My current location is:\n${location.mapsUrl}\n(GPS: ${location.readableCoordinates})"
        } else {
            "Location unavailable at dispatch. Attempting live beacon."
        }

        val userPart = if (includeUserName && userProfile.fullName.isNotBlank()) {
            "User: ${userProfile.fullName} (${userProfile.phoneNumber})"
        } else ""

        val medicalPart = if (includeMedicalInfo && (userProfile.bloodGroup.isNotBlank() || userProfile.medicalNotes.isNotBlank())) {
            val bg = if (userProfile.bloodGroup.isNotBlank()) "Blood: ${userProfile.bloodGroup}" else ""
            val med = if (userProfile.medicalNotes.isNotBlank()) "Med: ${userProfile.medicalNotes}" else ""
            listOf(bg, med).filter { it.isNotBlank() }.joinToString(" • ")
        } else ""

        val details = listOf(userPart, medicalPart).filter { it.isNotBlank() }.joinToString("\n")
        val detailsSection = if (details.isNotBlank()) "\n$details" else ""

        return "EMERGENCY ALERT — SATARK SOS ACTIVATED.\n" +
                "I may need immediate help.\n" +
                "$locationPart$detailsSection\n" +
                "Time: $timeStr.\n" +
                "Please contact me or call emergency services (112) if necessary."
    }

    /**
     * Automatically dispatches emergency SMS to the designated emergency contacts.
     */
    fun sendEmergencySms(
        contacts: List<EmergencyContact>,
        messageText: String,
        mapsUrl: String = ""
    ): SmsDispatchResult {
        if (contacts.isEmpty()) {
            return SmsDispatchResult.NoContacts()
        }

        // Filter valid contacts
        val validRecipients = contacts.mapNotNull { contact ->
            val cleanPhone = sanitizeAndValidatePhoneNumber(contact.phone)
            if (cleanPhone != null) contact to cleanPhone else null
        }

        if (validRecipients.isEmpty()) {
            return SmsDispatchResult.Failure("Configured contact phone numbers are invalid.")
        }

        val namesStr = validRecipients.joinToString(", ") { it.first.name }
        val phoneNumbers = validRecipients.map { it.second }

        // Check SEND_SMS permission
        if (!hasSmsPermission()) {
            // Build fallback intent for 1-tap user confirmation
            val intent = createSmsFallbackIntent(phoneNumbers, messageText)
            return SmsDispatchResult.FallbackIntent(
                intent = intent,
                recipientsNames = namesStr,
                reason = "SEND_SMS permission not granted. Automated background dispatch requires permission.",
                messagePreview = messageText
            )
        }

        return try {
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java) ?: @Suppress("DEPRECATION") SmsManager.getDefault()
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }

            for ((_, phone) in validRecipients) {
                val parts = smsManager.divideMessage(messageText)
                smsManager.sendMultipartTextMessage(
                    phone,
                    null,
                    parts,
                    null,
                    null
                )
            }

            SmsDispatchResult.Success(
                recipientCount = validRecipients.size,
                recipientsNames = namesStr,
                mapsUrl = mapsUrl,
                messagePreview = messageText
            )
        } catch (e: Exception) {
            // If direct sending fails (e.g. security exception or hardware limitation), provide fallback
            val intent = createSmsFallbackIntent(phoneNumbers, messageText)
            SmsDispatchResult.FallbackIntent(
                intent = intent,
                recipientsNames = namesStr,
                reason = "Direct SMS failed (${e.localizedMessage ?: "Unknown"}). Use 1-Tap Composer.",
                messagePreview = messageText
            )
        }
    }

    /**
     * Creates an Android ACTION_SENDTO intent pre-populated with emergency recipients and text.
     */
    fun createSmsFallbackIntent(phoneNumbers: List<String>, messageText: String): Intent {
        val uriString = if (phoneNumbers.size == 1) {
            "smsto:${phoneNumbers.first()}"
        } else {
            "smsto:${phoneNumbers.joinToString(";")}"
        }
        return Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(uriString)
            putExtra("sms_body", messageText)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
    }
}
