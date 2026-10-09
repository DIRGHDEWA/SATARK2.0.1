package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackendService
import com.example.data.SessionManager
import com.example.data.ai.AiClassifiedReport
import com.example.data.ai.GeminiSafetyService
import com.example.data.local.SatarkDatabase
import com.example.data.model.ActiveThreatItem
import com.example.data.model.DangerReport
import com.example.data.model.EmergencyContact
import com.example.data.model.RiskLevel
import com.example.data.model.RouteOption
import com.example.data.model.SafePlace
import com.example.data.model.SafetyRiskScore
import com.example.data.model.SosEvent
import com.example.data.repository.SafetyRepository
import com.example.data.repository.SosSettings
import com.example.data.repository.SosSettingsRepository
import com.example.data.repository.ThreatsRepository
import com.example.data.repository.UserProfile
import com.example.data.repository.UserProfileRepository
import com.example.domain.BluffCallManager
import com.example.domain.DeviceSecurityScanner
import com.example.domain.EmergencyLocation
import com.example.domain.EmergencyLocationManager
import com.example.domain.EmergencySmsManager
import com.example.domain.SensorFusionManager
import com.example.domain.ShakeDetector
import com.example.domain.SmsDispatchResult
import com.example.domain.RecipientSmsStatus
import com.example.domain.RecipientDeliveryState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class EmergencyDispatchState(
    val isDispatching: Boolean = false,
    val sosEventId: String = "",
    val location: EmergencyLocation? = null,
    val isLocationAcquired: Boolean = false,
    val locationStatusText: String = "Acquiring live GPS coordinates...",
    val smsResult: SmsDispatchResult? = null,
    val smsStatusText: String = "Preparing emergency dispatch...",
    val messageSent: String = "",
    val activationMethod: String = "",
    val timestamp: Long = 0L,
    val isAutoSmsCompleted: Boolean = false,
    val recipientsSummary: String = "",
    val directSmsSuccess: Boolean = false,
    val fallbackIntent: Intent? = null,
    val recipientStatuses: List<RecipientSmsStatus> = emptyList()
)

data class ChatMessage(
    val sender: String, // "USER" or "AI"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

class SatarkViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SatarkDatabase.getDatabase(application, viewModelScope)
    val repository = SafetyRepository(database.satarkDao())
    val geminiService = GeminiSafetyService()
    val sensorFusionManager = SensorFusionManager(application, viewModelScope)
    val sosSettingsRepo = SosSettingsRepository(application)
    val sosSettings: StateFlow<SosSettings> = sosSettingsRepo.settings
    val threatsRepo = ThreatsRepository()

    // Holds the real live threat data
    private val _liveCyberThreat = MutableStateFlow<ActiveThreatItem?>(null)

    // Combines the mock repository data with the real live data
    val activeThreats: StateFlow<List<ActiveThreatItem>> = kotlinx.coroutines.flow.combine(
        threatsRepo.threats,
        _liveCyberThreat
    ) { repoThreats, liveCyber ->
        val updatedList = repoThreats.toMutableList()
        if (liveCyber != null) {
            // Remove the fake static CYBER threat from the repository
            updatedList.removeAll { it.category == "CYBER" }
            // Insert the real live device audit at the top of the list
            updatedList.add(0, liveCyber)
        }
        updatedList
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val bluffCallManager = BluffCallManager(application, viewModelScope)
    val userProfileRepo = UserProfileRepository(application)
    val userProfile: StateFlow<UserProfile> = userProfileRepo.profile
    val themeRepo = com.example.data.repository.ThemeRepository(application)
    val themeMode: StateFlow<com.example.data.repository.ThemeMode> = themeRepo.themeMode

    // Authentication Session Management (DataStore)
    val authRepo = com.example.data.repository.LocalAuthRepository(application)
    val authSession: StateFlow<com.example.data.model.UserSession?> = authRepo.sessionFlow
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            null
        )

    fun logout(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepo.logout()
            onComplete()
        }
    }

    // Real Hardware & Telephony Managers
    val emergencyLocationManager = EmergencyLocationManager(application)
    val emergencySmsManager = EmergencySmsManager(application)

    // Automated Emergency Dispatch State
    private val _emergencyDispatchState = MutableStateFlow<EmergencyDispatchState?>(null)
    val emergencyDispatchState: StateFlow<EmergencyDispatchState?> = _emergencyDispatchState.asStateFlow()

    // Activation Lock & Event Debouncing (prevents duplicate SMS on repeated shakes)
    private var isSosDispatchInProgress = false
    private var lastSosExecutionTimestamp = 0L

    // Data streams
    val reports: StateFlow<List<DangerReport>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safePlaces: StateFlow<List<SafePlace>> = repository.allSafePlaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<EmergencyContact>> = repository.allEmergencyContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSosEvents: StateFlow<List<SosEvent>> = repository.allSosEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentAssessment: StateFlow<com.example.data.model.RiskAssessment> = sensorFusionManager.currentAssessment
    val currentRiskScore: StateFlow<SafetyRiskScore> = sensorFusionManager.currentRiskScore
    val activeSimulationPreset: StateFlow<String?> = sensorFusionManager.activeSimulationPreset

    // Active Threat Inspector
    private val _inspectedThreat = MutableStateFlow<ActiveThreatItem?>(null)
    val inspectedThreat: StateFlow<ActiveThreatItem?> = _inspectedThreat.asStateFlow()

    private val securityScanner = DeviceSecurityScanner(application)
    val deviceSecurityRepo = com.example.data.repository.DeviceSecurityRepository(securityScanner)

    private val _isScanningSecurity = MutableStateFlow(false)
    val isScanningSecurity: StateFlow<Boolean> = _isScanningSecurity.asStateFlow()

    // This state holds the threat currently being viewed in the dialog
    private val _selectedThreat = MutableStateFlow<ActiveThreatItem?>(null)
    val selectedThreat: StateFlow<ActiveThreatItem?> = _selectedThreat.asStateFlow()

    fun rescanCyberThreat() {
        viewModelScope.launch {
            _isScanningSecurity.value = true
            val liveThreatData = withContext(Dispatchers.IO) {
                deviceSecurityRepo.runScan()
            }
            _liveCyberThreat.value = liveThreatData
            if (_inspectedThreat.value?.category == "CYBER") {
                _inspectedThreat.value = liveThreatData
            }
            _selectedThreat.value = liveThreatData
            _isScanningSecurity.value = false
        }
    }

    // Call this when the user clicks the "Cyber Threat" button or card on the dashboard
    fun runCyberSecurityScanAndShowDialog() {
        viewModelScope.launch {
            _isScanningSecurity.value = true
            val liveThreatData = withContext(Dispatchers.IO) {
                deviceSecurityRepo.runScan()
            }
            _liveCyberThreat.value = liveThreatData
            _inspectedThreat.value = liveThreatData
            _selectedThreat.value = liveThreatData
            _isScanningSecurity.value = false
        }
    }

    fun dismissThreatDialog() {
        _selectedThreat.value = null
        _inspectedThreat.value = null
    }

    // Hardware Button & Shake Correlation Tracking
    private var lastVolumeUpTimestamp: Long = 0L
    private var volumeUpPressCount: Int = 0
    private var lastShakeDetectedTimestamp: Long = 0L
    private var lastCombinedSosTimestamp: Long = 0L

    // Shake Detector
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val shakeDetector = ShakeDetector(application) {
        if (!_isTestingShake.value) {
            handleShakeEvent()
        }
    }

    private val _isTestingShake = MutableStateFlow(false)
    val isTestingShake: StateFlow<Boolean> = _isTestingShake.asStateFlow()

    private val _testShakeCount = MutableStateFlow(0)
    val testShakeCount: StateFlow<Int> = _testShakeCount.asStateFlow()

    private val _testShakeForce = MutableStateFlow(0f)
    val testShakeForce: StateFlow<Float> = _testShakeForce.asStateFlow()

    // Emergency Countdown State
    private val _isCountingDown = MutableStateFlow(false)
    val isCountingDown: StateFlow<Boolean> = _isCountingDown.asStateFlow()
    val isSosCountdownActive: StateFlow<Boolean> = isCountingDown

    private val _countdownRemaining = MutableStateFlow(5)
    val countdownRemaining: StateFlow<Int> = _countdownRemaining.asStateFlow()
    val sosCountdownSecondsRemaining: StateFlow<Int> = countdownRemaining

    private val _activeSosTriggerMethod = MutableStateFlow("In-App Button")
    val activeSosTriggerMethod: StateFlow<String> = _activeSosTriggerMethod.asStateFlow()

    private var countdownJob: Job? = null

    init {
        // Wire up shake detector to settings
        syncShakeDetectorSettings()
        shakeDetector.onTestShakeFeedback = { count, force ->
            _testShakeCount.value = count
            _testShakeForce.value = force
        }

        loadLiveCyberThreat()
    }

    private fun loadLiveCyberThreat() {
        viewModelScope.launch {
            try {
                // Run the live device audit in the background
                val liveData = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    securityScanner.generateRealTimeThreatReport()
                }
                // Expose it to the combine block we created in step 1
                _liveCyberThreat.value = liveData
            } catch (_: Throwable) {
                // Ignore any audit error to ensure smooth app launch
            }
        }
    }

    private fun syncShakeDetectorSettings() {
        val s = sosSettings.value
        shakeDetector.isEnabled = s.shakeSosEnabled
        shakeDetector.sensitivityLevel = s.shakeSensitivity
        shakeDetector.requiredShakeCount = s.requiredShakes
    }

    fun startShakeDetection() {
        syncShakeDetectorSettings()
        shakeDetector.start()
    }

    fun stopShakeDetection() {
        shakeDetector.stop()
    }

    fun startTestShakeMode() {
        _isTestingShake.value = true
        _testShakeCount.value = 0
        _testShakeForce.value = 0f
        shakeDetector.isTestMode = true
        shakeDetector.start()
    }

    fun stopTestShakeMode() {
        _isTestingShake.value = false
        shakeDetector.isTestMode = false
        shakeDetector.start() // resume normal mode
    }

    fun runCyberSecurityScan() {
        viewModelScope.launch {
            val liveThreatData = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                securityScanner.generateRealTimeThreatReport()
            }
            // This reuses your existing architecture to open the dialog!
            inspectThreat(liveThreatData)
        }
    }

    /**
     * Handles detected physical shake motion according to configured activationMode.
     */
    private fun handleShakeEvent() {
        val settings = sosSettings.value
        if (!settings.shakeSosEnabled) return

        val now = System.currentTimeMillis()
        // Cooldown guard to avoid duplicate activations
        if (now - lastCombinedSosTimestamp < 5000L) return

        lastShakeDetectedTimestamp = now

        when (settings.activationMode) {
            "SHAKE_ONLY" -> {
                triggerEmergencySos("Shake Detection (Accelerometer)")
            }
            "SHAKE_AND_BUTTON" -> {
                // Check if configured button was pressed within correlation window
                val window = settings.comboWindowMs
                val buttonMatch = when (settings.hardwareSosButton) {
                    "VOLUME_UP" -> (now - lastVolumeUpTimestamp) <= window
                    else -> false // Power Button restriction handled gracefully
                }

                if (buttonMatch) {
                    lastCombinedSosTimestamp = now
                    // Reset timestamps to prevent duplicate triggers
                    lastShakeDetectedTimestamp = 0L
                    lastVolumeUpTimestamp = 0L
                    volumeUpPressCount = 0
                    triggerEmergencySos("Shake + ${getButtonDisplayName(settings.hardwareSosButton)} Trigger")
                } else {
                    // Button not active within window - shake alone does NOT trigger
                    triggerHapticPulse(60)
                }
            }
            "BUTTON_ONLY" -> {
                // Shaking alone does not trigger SOS in BUTTON_ONLY mode
            }
        }
    }

    /**
     * Handles hardware Volume Up key events.
     */
    fun onVolumeUpKeyPressed(): Boolean {
        val settings = sosSettings.value
        if (!settings.volumeUpSosEnabled) return false
        if (settings.hardwareSosButton != "VOLUME_UP" && settings.activationMode == "SHAKE_AND_BUTTON") {
            return false
        }

        val now = System.currentTimeMillis()
        if (now - lastCombinedSosTimestamp < 5000L) return false

        lastVolumeUpTimestamp = now

        when (settings.activationMode) {
            "SHAKE_AND_BUTTON" -> {
                // Check if shake motion occurred within correlation window
                val window = settings.comboWindowMs
                if (now - lastShakeDetectedTimestamp <= window) {
                    lastCombinedSosTimestamp = now
                    lastShakeDetectedTimestamp = 0L
                    lastVolumeUpTimestamp = 0L
                    volumeUpPressCount = 0
                    triggerEmergencySos("Shake + Volume Up Button Trigger")
                    return true
                }
                return false
            }
            "BUTTON_ONLY" -> {
                if (now - lastVolumeUpTimestamp > 2000L) {
                    volumeUpPressCount = 0
                }
                volumeUpPressCount++

                if (volumeUpPressCount >= settings.volumePressCount) {
                    volumeUpPressCount = 0
                    lastCombinedSosTimestamp = now
                    triggerEmergencySos("Volume Up Button (${settings.volumePressCount}x Rapid Press)")
                    return true
                }
                return false
            }
            "SHAKE_ONLY" -> {
                return false
            }
            else -> return false
        }
    }

    private fun getButtonDisplayName(buttonKey: String): String {
        return when (buttonKey) {
            "VOLUME_UP" -> "Volume Up"
            "POWER_BUTTON" -> "Power Button (System Limited)"
            else -> "Hardware Button"
        }
    }

    fun triggerEmergencySos(activationMethod: String = "In-App Emergency Button") {
        _activeSosTriggerMethod.value = activationMethod
        val settings = sosSettings.value

        if (settings.countdownEnabled) {
            startEmergencyCountdown(settings.countdownDurationSeconds, activationMethod)
        } else {
            confirmEmergencyDispatch(activationMethod)
        }
    }

    private fun startEmergencyCountdown(durationSeconds: Int, activationMethod: String) {
        countdownJob?.cancel()
        _isCountingDown.value = true
        _countdownRemaining.value = durationSeconds

        countdownJob = viewModelScope.launch {
            for (sec in durationSeconds downTo 1) {
                _countdownRemaining.value = sec
                triggerHapticPulse(120)
                delay(1000)
            }
            _isCountingDown.value = false
            confirmEmergencyDispatch(activationMethod)
        }
    }

    fun cancelSosCountdown() {
        countdownJob?.cancel()
        _isCountingDown.value = false
        triggerHapticPulse(300)

        // Log cancellation in SOS history
        viewModelScope.launch {
            repository.addSosEvent(
                SosEvent(
                    activationMethod = _activeSosTriggerMethod.value,
                    latitude = 28.6139,
                    longitude = 77.2090,
                    mapsUrl = "https://maps.google.com/?q=28.6139,77.2090",
                    deliveryStatus = "Cancelled by User During Countdown",
                    contactsNotifiedCount = 0,
                    wasCancelled = true,
                    notes = "Emergency alert was safely cancelled before dispatch."
                )
            )
        }
    }

    fun confirmEmergencyDispatch(activationMethod: String = _activeSosTriggerMethod.value) {
        val now = System.currentTimeMillis()
        // 15-second debounce / cooldown to strictly prevent duplicate SMS sends
        if (isSosDispatchInProgress || (now - lastSosExecutionTimestamp < 15000L)) {
            return
        }
        isSosDispatchInProgress = true
        lastSosExecutionTimestamp = now

        val sosEventId = "SOS-${UUID.randomUUID().toString().take(8).uppercase()}"

        _isCountingDown.value = false
        _showSosDialog.value = true
        triggerHapticPulse(600)

        val currentProfile = userProfile.value
        val currentSettings = sosSettings.value
        val currentContacts = contacts.value

        _emergencyDispatchState.value = EmergencyDispatchState(
            isDispatching = true,
            sosEventId = sosEventId,
            locationStatusText = "Acquiring live GPS coordinates...",
            smsStatusText = if (currentSettings.autoSmsBroadcast) "Preparing emergency SMS payload..." else "Automated Emergency SMS: OFF",
            activationMethod = activationMethod,
            timestamp = now
        )

        viewModelScope.launch {
            // 1. Immediately collect user's current location with high accuracy & fallbacks
            val loc = emergencyLocationManager.getCurrentLocation()
            val lat = loc?.latitude
            val lng = loc?.longitude
            val mapsUrl = loc?.mapsUrl ?: ""

            val locStatus = if (loc != null) {
                "GPS Attached (${loc.readableCoordinates})"
            } else {
                "Location unavailable"
            }

            // Transmit SOS event directly to MongoDB server via BackendService
            val appCtx = getApplication<Application>()
            val storedUserId = SessionManager.getUserId(appCtx)
            if (storedUserId != null && lat != null && lng != null) {
                android.util.Log.e("SATARK_DEBUG", "Dispatching SOS to backend for userId: $storedUserId at ($lat, $lng)")
                BackendService.triggerSos(
                    userId = storedUserId,
                    latitude = lat,
                    longitude = lng,
                    batteryLevel = null
                )
            } else {
                android.util.Log.e("SATARK_DEBUG", "SOS recorded locally.")
            }

            // 2. Generate comprehensive emergency message
            val emergencyMessage = emergencySmsManager.buildEmergencySmsMessage(
                location = loc,
                userProfile = currentProfile,
                includeLocationLink = currentSettings.autoShareLocation,
                includeMedicalInfo = false,
                includeUserName = true,
                isTestDrill = false
            )

            var finalSmsResult: SmsDispatchResult? = null
            var smsStatus = "Automated SMS: Disabled"
            var directSuccess = false
            var fallbackIntent: Intent? = null
            var recipientsNames = ""
            var recipientStatuses: List<RecipientSmsStatus> = emptyList()

            // 3. Automatically dispatch emergency SMS if enabled
            if (currentSettings.autoSmsBroadcast) {
                val targetContacts = currentContacts.filter { it.notifyOnSos }.ifEmpty { currentContacts }
                if (targetContacts.isEmpty()) {
                    finalSmsResult = SmsDispatchResult.NoContacts("No emergency contacts registered in Settings.")
                    smsStatus = "No emergency contacts configured to receive SMS."
                } else {
                    recipientsNames = targetContacts.joinToString(", ") { it.name }
                    val result = emergencySmsManager.sendEmergencySms(
                        contacts = targetContacts,
                        messageText = emergencyMessage,
                        mapsUrl = mapsUrl,
                        sosEventId = sosEventId
                    )
                    finalSmsResult = result

                    when (result) {
                        is SmsDispatchResult.Success -> {
                            directSuccess = true
                            recipientStatuses = result.recipientStatuses
                            smsStatus = "Emergency SMS sent to contacts (${result.recipientCount} sent)."
                        }
                        is SmsDispatchResult.FallbackIntent -> {
                            fallbackIntent = result.intent
                            recipientStatuses = result.recipientStatuses
                            smsStatus = "Direct SMS permission unavailable. System SMS composer ready."
                        }
                        is SmsDispatchResult.Failure -> {
                            recipientStatuses = result.recipientStatuses
                            smsStatus = "SMS dispatch failed: ${result.errorMessage}"
                        }
                        is SmsDispatchResult.NoContacts -> {
                            smsStatus = result.reason
                        }
                    }
                }
            }

            _emergencyDispatchState.value = EmergencyDispatchState(
                isDispatching = false,
                sosEventId = sosEventId,
                location = loc,
                isLocationAcquired = loc != null,
                locationStatusText = locStatus,
                smsResult = finalSmsResult,
                smsStatusText = smsStatus,
                messageSent = emergencyMessage,
                activationMethod = activationMethod,
                timestamp = now,
                isAutoSmsCompleted = true,
                recipientsSummary = recipientsNames,
                directSmsSuccess = directSuccess,
                fallbackIntent = fallbackIntent,
                recipientStatuses = recipientStatuses
            )

            // 4. Log real dispatched SOS event to database
            val deliveryNote = when {
                directSuccess -> "Automated direct SMS sent to $recipientsNames."
                fallbackIntent != null -> "SMS Fallback composer prepared for $recipientsNames."
                currentContacts.isEmpty() -> "No emergency contacts configured."
                else -> "SOS beacon dispatched without automated SMS."
            }

            repository.addSosEvent(
                SosEvent(
                    activationMethod = activationMethod,
                    latitude = lat ?: 28.6139,
                    longitude = lng ?: 77.2090,
                    mapsUrl = mapsUrl,
                    deliveryStatus = if (directSuccess) "Direct SMS Dispatched" else "Emergency Beacon Active",
                    contactsNotifiedCount = if (directSuccess) currentContacts.size else 0,
                    wasCancelled = false,
                    notes = "$deliveryNote $locStatus"
                )
            )

            isSosDispatchInProgress = false
        }
    }

    /**
     * Retries SMS sending specifically for failed or fallback recipients without resending
     * to recipients whose sends already succeeded.
     */
    fun retryFailedSmsRecipients() {
        val currentState = _emergencyDispatchState.value ?: return
        val failedStatuses = currentState.recipientStatuses.filter {
            it.state == RecipientDeliveryState.FAILED || it.state == RecipientDeliveryState.FALLBACK_READY
        }
        if (failedStatuses.isEmpty()) return

        val retryContacts = failedStatuses.map { it.contact }
        viewModelScope.launch {
            val result = emergencySmsManager.sendEmergencySms(
                contacts = retryContacts,
                messageText = currentState.messageSent,
                mapsUrl = currentState.location?.mapsUrl ?: "",
                sosEventId = currentState.sosEventId
            )

            val updatedStatuses = currentState.recipientStatuses.map { existing ->
                val retried = when (result) {
                    is SmsDispatchResult.Success -> result.recipientStatuses.firstOrNull { it.contact.id == existing.contact.id }
                    is SmsDispatchResult.FallbackIntent -> result.recipientStatuses.firstOrNull { it.contact.id == existing.contact.id }
                    is SmsDispatchResult.Failure -> result.recipientStatuses.firstOrNull { it.contact.id == existing.contact.id }
                    else -> null
                }
                retried ?: existing
            }

            val anySuccess = updatedStatuses.any { it.state == RecipientDeliveryState.SENT }
            val newFallbackIntent = when (result) {
                is SmsDispatchResult.FallbackIntent -> result.intent
                else -> currentState.fallbackIntent
            }

            _emergencyDispatchState.value = currentState.copy(
                recipientStatuses = updatedStatuses,
                directSmsSuccess = anySuccess,
                fallbackIntent = newFallbackIntent,
                smsStatusText = "Retry complete: ${updatedStatuses.count { it.state == RecipientDeliveryState.SENT }} sent."
            )
        }
    }

    private fun triggerHapticPulse(millis: Long) {
        try {
            if (sosSettings.value.vibrationFeedback) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(millis, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(millis)
                }
            }
        } catch (e: Exception) {
            // Ignore vibration errors
        }
    }

    fun updateSosSettings(transform: (SosSettings) -> SosSettings) {
        sosSettingsRepo.updateSettings(transform)
        syncShakeDetectorSettings()
    }

    fun inspectThreat(threat: ActiveThreatItem?) {
        if (threat?.category == "CYBER") {
            _inspectedThreat.value = _liveCyberThreat.value ?: threat
            rescanCyberThreat()
        } else {
            _inspectedThreat.value = threat
        }
    }

    fun clearInspectedThreat() {
        _inspectedThreat.value = null
    }

    fun clearSosHistory() {
        viewModelScope.launch {
            repository.clearSosEvents()
        }
    }

    // Candidate Routes
    private val _destinationQuery = MutableStateFlow("Central Metro Hub")
    val destinationQuery: StateFlow<String> = _destinationQuery.asStateFlow()

    private val _candidateRoutes = MutableStateFlow<List<RouteOption>>(
        repository.calculateCandidateRoutes("Central Metro Hub")
    )
    val candidateRoutes: StateFlow<List<RouteOption>> = _candidateRoutes.asStateFlow()

    private val _selectedRoute = MutableStateFlow<RouteOption?>(
        _candidateRoutes.value.firstOrNull()
    )
    val selectedRoute: StateFlow<RouteOption?> = _selectedRoute.asStateFlow()

    private val _aiRouteExplanation = MutableStateFlow<String?>(null)
    val aiRouteExplanation: StateFlow<String?> = _aiRouteExplanation.asStateFlow()

    private val _isExplainingRoute = MutableStateFlow(false)
    val isExplainingRoute: StateFlow<Boolean> = _isExplainingRoute.asStateFlow()

    // Community report submission state
    private val _isSubmittingReport = MutableStateFlow(false)
    val isSubmittingReport: StateFlow<Boolean> = _isSubmittingReport.asStateFlow()

    private val _aiClassification = MutableStateFlow<AiClassifiedReport?>(null)
    val aiClassification: StateFlow<AiClassifiedReport?> = _aiClassification.asStateFlow()

    private val _isClassifying = MutableStateFlow(false)
    val isClassifying: StateFlow<Boolean> = _isClassifying.asStateFlow()

    // Safety Chat Assistant
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = "AI",
                message = "Namaste! I am SATARK AI Safety Assistant. How can I assist you with safety precautions, emergency preparation, or route awareness today?"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    // SOS State
    private val _showSosDialog = MutableStateFlow(false)
    val showSosDialog: StateFlow<Boolean> = _showSosDialog.asStateFlow()

    // Fake Call State
    private val _isFakeCallActive = MutableStateFlow(false)
    val isFakeCallActive: StateFlow<Boolean> = _isFakeCallActive.asStateFlow()

    private val _fakeCallCallerName = MutableStateFlow("Dad (Family)")
    val fakeCallCallerName: StateFlow<String> = _fakeCallCallerName.asStateFlow()

    // Map Inspector State
    private val _inspectedReport = MutableStateFlow<DangerReport?>(null)
    val inspectedReport: StateFlow<DangerReport?> = _inspectedReport.asStateFlow()

    private val _inspectedSafePlace = MutableStateFlow<SafePlace?>(null)
    val inspectedSafePlace: StateFlow<SafePlace?> = _inspectedSafePlace.asStateFlow()

    fun updateDestination(dest: String) {
        _destinationQuery.value = dest
        _candidateRoutes.value = repository.calculateCandidateRoutes(dest)
        _selectedRoute.value = _candidateRoutes.value.firstOrNull()
        _aiRouteExplanation.value = null
    }

    fun selectRoute(route: RouteOption) {
        _selectedRoute.value = route
    }

    fun explainCurrentRouteWithAi() {
        val safe = _candidateRoutes.value.firstOrNull { it.verdict == com.example.data.model.RouteVerdict.RECOMMENDED_SAFE }
            ?: return
        val risky = _candidateRoutes.value.firstOrNull { it.verdict == com.example.data.model.RouteVerdict.HIGH_RISK_AVOID }
            ?: _candidateRoutes.value.last()

        viewModelScope.launch {
            _isExplainingRoute.value = true
            _aiRouteExplanation.value = geminiService.explainRouteRisk(
                safeRouteTitle = safe.title,
                safeRouteRisk = safe.calculatedRiskScore,
                highRiskTitle = risky.title,
                highRiskScore = risky.calculatedRiskScore
            )
            _isExplainingRoute.value = false
        }
    }

    fun classifyIncidentDescription(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _isClassifying.value = true
            _aiClassification.value = geminiService.classifyIncidentReport(text)
            _isClassifying.value = false
        }
    }

    fun clearClassification() {
        _aiClassification.value = null
    }

    fun submitReport(
        title: String,
        category: String,
        description: String,
        severity: String,
        address: String,
        lat: Double = 28.6145,
        lng: Double = 77.2110
    ) {
        viewModelScope.launch {
            _isSubmittingReport.value = true
            val aiSummary = _aiClassification.value?.summary
            val conf = _aiClassification.value?.confidence ?: 85

            repository.addReport(
                DangerReport(
                    title = title,
                    category = category,
                    description = description,
                    latitude = lat,
                    longitude = lng,
                    address = address,
                    severity = severity,
                    verificationStatus = "Under Review",
                    confidenceScore = conf,
                    upvotes = 1,
                    aiSummary = aiSummary,
                    isDemoData = false
                )
            )
            _isSubmittingReport.value = false
            _aiClassification.value = null
        }
    }

    fun upvoteReport(id: Int) {
        viewModelScope.launch {
            repository.upvoteReport(id)
        }
    }

    fun sendChatMessage(query: String) {
        if (query.isBlank()) return
        val userMsg = ChatMessage(sender = "USER", message = query)
        _chatMessages.value = _chatMessages.value + userMsg

        viewModelScope.launch {
            _isChatLoading.value = true
            try {
                val reply = geminiService.askSafetyAssistant(query)
                val aiMsg = ChatMessage(sender = "AI", message = reply)
                _chatMessages.value = _chatMessages.value + aiMsg
            } catch (e: Exception) {
                val aiMsg = ChatMessage(sender = "AI_ERROR", message = e.message ?: "Failed to reach AI.")
                _chatMessages.value = _chatMessages.value + aiMsg
            } finally {
                _isChatLoading.value = false
            }
        }
    }

    fun openSosDialog() {
        _showSosDialog.value = true
    }

    fun closeSosDialog() {
        _showSosDialog.value = false
        _emergencyDispatchState.value = null
    }

    fun triggerFakeCall(callerName: String = "Dad (Family)") {
        triggerFakeCall(0, callerName, "Family")
    }

    fun triggerFakeCall(delaySeconds: Int, callerName: String, relation: String = "Family") {
        _fakeCallCallerName.value = callerName
        bluffCallManager.scheduleBluffCall(delaySeconds, callerName, relation)
        if (delaySeconds <= 0) {
            _isFakeCallActive.value = true
        }
    }

    fun dismissFakeCall() {
        bluffCallManager.endCall()
        bluffCallManager.cancelScheduled()
        _isFakeCallActive.value = false
    }

    fun inspectReport(report: DangerReport?) {
        _inspectedReport.value = report
        _inspectedSafePlace.value = null
    }

    fun inspectSafePlace(place: SafePlace?) {
        _inspectedSafePlace.value = place
        _inspectedReport.value = null
    }

    fun clearInspection() {
        _inspectedReport.value = null
        _inspectedSafePlace.value = null
    }

    fun applySimulationPreset(preset: String) {
        sensorFusionManager.applySimulationPreset(preset)
    }

    fun updateUserProfile(transform: (UserProfile) -> UserProfile) {
        userProfileRepo.updateProfile(transform)
    }

    fun addEmergencyContact(name: String, phone: String, relationship: String) {
        viewModelScope.launch {
            repository.addContact(
                EmergencyContact(
                    name = name,
                    phone = phone,
                    relationship = relationship,
                    isPrimary = false,
                    notifyOnSos = true
                )
            )
        }
    }

    fun updateEmergencyContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.updateContact(contact)
        }
    }

    fun setPrimaryContact(contactId: Int) {
        viewModelScope.launch {
            repository.setPrimaryContact(contactId)
        }
    }

    fun deleteContact(contact: EmergencyContact) {
        viewModelScope.launch {
            repository.deleteContact(contact)
        }
    }

    fun triggerDialer(context: Context, number: String = "112") {
        try {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:$number")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun shareLiveLocation(context: Context, customMessage: String? = null) {
        try {
            val lat = 28.6139
            val lng = 77.2090
            val mapsUrl = "https://maps.google.com/?q=$lat,$lng"
            val text = customMessage ?: "EMERGENCY ALERT: I need immediate assistance! My current live location is: $mapsUrl (Sent via SATARK Personal Safety System)"

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(Intent.createChooser(intent, "Broadcast Live Emergency Location"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}