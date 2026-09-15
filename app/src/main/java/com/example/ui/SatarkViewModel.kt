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
import com.example.domain.BluffCallManager
import com.example.domain.SensorFusionManager
import com.example.domain.ShakeDetector
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val activeThreats: StateFlow<List<ActiveThreatItem>> = threatsRepo.threats
    val bluffCallManager = BluffCallManager(application, viewModelScope)

    // Data streams
    val reports: StateFlow<List<DangerReport>> = repository.allReports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val safePlaces: StateFlow<List<SafePlace>> = repository.allSafePlaces
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contacts: StateFlow<List<EmergencyContact>> = repository.allEmergencyContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSosEvents: StateFlow<List<SosEvent>> = repository.allSosEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentRiskScore: StateFlow<SafetyRiskScore> = sensorFusionManager.currentRiskScore
    val activeSimulationPreset: StateFlow<String?> = sensorFusionManager.activeSimulationPreset

    // Active Threat Inspector
    private val _inspectedThreat = MutableStateFlow<ActiveThreatItem?>(null)
    val inspectedThreat: StateFlow<ActiveThreatItem?> = _inspectedThreat.asStateFlow()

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
                    triggerHapticPulse(60) // subtle feedback acknowledging shake received, awaiting button
                }
            }
            "BUTTON_ONLY" -> {
                // Shaking alone does not trigger SOS in BUTTON_ONLY mode
            }
        }
    }

    /**
     * Handles hardware Volume Up key events.
     * Returns true if the key event should be consumed/intercepted, false to allow normal volume handling.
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
                // When waiting for shake or pressing volume, don't hijack normal volume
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
                // Button does not activate SOS in SHAKE_ONLY mode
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
        _isCountingDown.value = false
        _showSosDialog.value = true
        triggerHapticPulse(500)

        // Log dispatched SOS event
        viewModelScope.launch {
            repository.addSosEvent(
                SosEvent(
                    activationMethod = activationMethod,
                    latitude = 28.6139,
                    longitude = 77.2090,
                    mapsUrl = "https://maps.google.com/?q=28.6139,77.2090",
                    deliveryStatus = "Emergency Broadcast Active",
                    contactsNotifiedCount = contacts.value.size.coerceAtLeast(1),
                    wasCancelled = false,
                    notes = "SOS alert dispatched. Location beacon active."
                )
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
        _inspectedThreat.value = threat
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
            val reply = geminiService.askSafetyAssistant(query)
            val aiMsg = ChatMessage(sender = "AI", message = reply)
            _chatMessages.value = _chatMessages.value + aiMsg
            _isChatLoading.value = false
        }
    }

    fun openSosDialog() {
        _showSosDialog.value = true
    }

    fun closeSosDialog() {
        _showSosDialog.value = false
    }

    fun triggerFakeCall(callerName: String = "Dad (Family)") {
        _fakeCallCallerName.value = callerName
        _isFakeCallActive.value = true
    }

    fun dismissFakeCall() {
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
