package com.example.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class BluffConversationScript(
    val id: String,
    val profileName: String,
    val relation: String,
    val phoneFormatted: String,
    val lines: List<String>
)

class BluffCallManager(
    private val context: Context,
    private val scope: CoroutineScope
) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val audioManager: AudioManager? = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var toneGenerator: ToneGenerator? = null
    private var toneJob: Job? = null
    private var vibrationJob: Job? = null
    private var scheduledCallJob: Job? = null

    private val _isScheduled = MutableStateFlow(false)
    val isScheduled: StateFlow<Boolean> = _isScheduled.asStateFlow()

    private val _secondsUntilCall = MutableStateFlow(0)
    val secondsUntilCall: StateFlow<Int> = _secondsUntilCall.asStateFlow()

    private val _isCallIncoming = MutableStateFlow(false)
    val isCallIncoming: StateFlow<Boolean> = _isCallIncoming.asStateFlow()

    private val _isCallAnswered = MutableStateFlow(false)
    val isCallAnswered: StateFlow<Boolean> = _isCallAnswered.asStateFlow()

    private val _activeScript = MutableStateFlow(getDefaultScript("Dad (Family)"))
    val activeScript: StateFlow<BluffConversationScript> = _activeScript.asStateFlow()

    private val _currentScriptIndex = MutableStateFlow(0)
    val currentScriptIndex: StateFlow<Int> = _currentScriptIndex.asStateFlow()

    private val _callDurationSeconds = MutableStateFlow(0)
    val callDurationSeconds: StateFlow<Int> = _callDurationSeconds.asStateFlow()

    private var callTimerJob: Job? = null

    val availableScripts: List<BluffConversationScript> = listOf(
        getDefaultScript("Dad (Family)", "Parent"),
        getDefaultScript("Mom (Home)", "Parent"),
        getDefaultScript("Boss (Office Lead)", "Work"),
        getDefaultScript("Ayush (Friend / Car Waiting)", "Friend"),
        getDefaultScript("Inspector Sharma (Patrol PCR)", "Police Control")
    )

    fun selectScript(script: BluffConversationScript) {
        _activeScript.value = script
        _currentScriptIndex.value = 0
    }

    fun scheduleCall(delaySeconds: Int) {
        scheduleBluffCall(delaySeconds, _activeScript.value.profileName, _activeScript.value.relation)
    }

    fun scheduleBluffCall(
        delaySeconds: Int,
        callerName: String = "Dad (Family)",
        relation: String = "Parent"
    ) {
        cancelScheduled()
        _activeScript.value = getDefaultScript(callerName, relation)
        _currentScriptIndex.value = 0
        _callDurationSeconds.value = 0

        if (delaySeconds <= 0) {
            triggerIncomingCall()
            return
        }

        _isScheduled.value = true
        _secondsUntilCall.value = delaySeconds

        scheduledCallJob = scope.launch {
            for (i in delaySeconds downTo 1) {
                _secondsUntilCall.value = i
                delay(1000)
            }
            _isScheduled.value = false
            triggerIncomingCall()
        }
    }

    fun triggerIncomingCall() {
        _isCallIncoming.value = true
        _isCallAnswered.value = false
        _currentScriptIndex.value = 0
        _callDurationSeconds.value = 0
        startRingtoneAndVibration()
    }

    fun answerCall() {
        stopRingtoneAndVibration()
        _isCallIncoming.value = false
        _isCallAnswered.value = true
        _callDurationSeconds.value = 0

        // Start call duration timer
        callTimerJob?.cancel()
        callTimerJob = scope.launch {
            while (_isCallAnswered.value) {
                delay(1000)
                _callDurationSeconds.value++
            }
        }
    }

    fun advanceScript() {
        val total = _activeScript.value.lines.size
        if (_currentScriptIndex.value < total - 1) {
            _currentScriptIndex.value++
        }
    }

    fun endCall() {
        stopRingtoneAndVibration()
        callTimerJob?.cancel()
        _isCallIncoming.value = false
        _isCallAnswered.value = false
        _callDurationSeconds.value = 0
        _currentScriptIndex.value = 0
    }

    fun cancelScheduled() {
        scheduledCallJob?.cancel()
        _isScheduled.value = false
        _secondsUntilCall.value = 0
    }

    private fun startRingtoneAndVibration() {
        stopRingtoneAndVibration()

        // 1. Request Audio Focus for incoming call ringtone
        requestAudioFocus()

        // 2. Start continuous audio ringtone loop
        playContinuousRingtone()

        // 3. Start synchronized rhythmic phone vibration loop
        startContinuousVibration()
    }

    private fun requestAudioFocus() {
        try {
            audioManager?.let { am ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val playbackAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()

                    val afr = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(playbackAttributes)
                        .setAcceptsDelayedFocusGain(false)
                        .setOnAudioFocusChangeListener { /* handle transient focus change if needed */ }
                        .build()

                    audioFocusRequest = afr
                    am.requestAudioFocus(afr)
                } else {
                    @Suppress("DEPRECATION")
                    am.requestAudioFocus(
                        null,
                        AudioManager.STREAM_RING,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                    )
                }
            }
        } catch (e: Exception) {
            // Audio focus request failure shouldn't crash app
        }
    }

    private fun abandonAudioFocus() {
        try {
            audioManager?.let { am ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                    audioFocusRequest = null
                } else {
                    @Suppress("DEPRECATION")
                    am.abandonAudioFocus(null)
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun playContinuousRingtone() {
        var ringtoneUri: Uri? = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        if (ringtoneUri == null) {
            ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        }
        if (ringtoneUri == null) {
            ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        var playerStarted = false

        if (ringtoneUri != null) {
            try {
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(context, ringtoneUri)
                    val attributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setLegacyStreamType(AudioManager.STREAM_RING)
                        .build()
                    setAudioAttributes(attributes)
                    isLooping = true
                    prepare()
                    start()
                }
                playerStarted = true
            } catch (e: Exception) {
                mediaPlayer?.release()
                mediaPlayer = null
                playerStarted = false
            }
        }

        // Secondary fallback: Ringtone object with looping if supported
        if (!playerStarted && ringtoneUri != null) {
            try {
                fallbackRingtone = RingtoneManager.getRingtone(context, ringtoneUri)?.apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        isLooping = true
                    }
                    val attributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    audioAttributes = attributes
                    play()
                }
                if (fallbackRingtone != null && fallbackRingtone?.isPlaying == true) {
                    playerStarted = true
                }
            } catch (e: Exception) {
                fallbackRingtone = null
                playerStarted = false
            }
        }

        // Tertiary fallback: ToneGenerator pulse loop
        if (!playerStarted) {
            toneJob?.cancel()
            toneJob = scope.launch {
                try {
                    toneGenerator = ToneGenerator(AudioManager.STREAM_RING, 85)
                } catch (e: Exception) {
                    toneGenerator = null
                }
                while (_isCallIncoming.value) {
                    try {
                        toneGenerator?.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1500)
                    } catch (e: Exception) {
                        // Ignore
                    }
                    delay(2500)
                }
            }
        }
    }

    private fun startContinuousVibration() {
        val vibrationPattern = longArrayOf(0, 1000, 1000)
        vibrationJob?.cancel()
        vibrationJob = scope.launch {
            while (_isCallIncoming.value) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator?.vibrate(VibrationEffect.createWaveform(vibrationPattern, -1))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator?.vibrate(vibrationPattern, -1)
                    }
                } catch (e: Exception) {
                    // Ignore vibration errors
                }
                delay(2000)
            }
        }
    }

    private fun stopRingtoneAndVibration() {
        toneJob?.cancel()
        toneJob = null

        vibrationJob?.cancel()
        vibrationJob = null

        try {
            if (mediaPlayer != null) {
                if (mediaPlayer?.isPlaying == true) {
                    mediaPlayer?.stop()
                }
                mediaPlayer?.reset()
                mediaPlayer?.release()
                mediaPlayer = null
            }
        } catch (e: Exception) {
            mediaPlayer = null
        }

        try {
            if (fallbackRingtone != null) {
                if (fallbackRingtone?.isPlaying == true) {
                    fallbackRingtone?.stop()
                }
                fallbackRingtone = null
            }
        } catch (e: Exception) {
            fallbackRingtone = null
        }

        try {
            toneGenerator?.stopTone()
            toneGenerator?.release()
            toneGenerator = null
        } catch (e: Exception) {
            toneGenerator = null
        }

        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            // Ignore
        }

        abandonAudioFocus()
    }

    private fun getDefaultScript(name: String, relation: String = "Family"): BluffConversationScript {
        val lines = when {
            name.contains("Mom", ignoreCase = true) -> listOf(
                "Beta, where have you reached? Did you leave the premises?",
                "Okay, Papa and I are just turning into the main avenue.",
                "Stay right under the streetlight in front of the gate. Do not go into the alley.",
                "Keep the call running, we will be there in literally 2 minutes.",
                "I see the main gate security light now. Look toward the left."
            )
            name.contains("Boss", ignoreCase = true) || name.contains("Office", ignoreCase = true) -> listOf(
                "Hi, where are you right now? We need you on the emergency review call.",
                "I have the cab dispatch tracking your location. Are you on the main road?",
                "Do not wait around in the dark. Walk straight to the pick-up spot.",
                "Keep this line connected until the company car arrives.",
                "Driver says he is 100 meters away with hazards flashing."
            )
            name.contains("Friend", ignoreCase = true) || name.contains("Ayush", ignoreCase = true) -> listOf(
                "Hey bro! Where are you? I've been waiting near the auto stand for 5 minutes.",
                "I have the car started and headlights on high beam.",
                "Just walk straight toward the crossing, don't stop for anyone.",
                "I can see someone walking in a jacket, is that you? Keep moving this way.",
                "Alright hop in the front seat quickly."
            )
            name.contains("Inspector", ignoreCase = true) || name.contains("Police", ignoreCase = true) -> listOf(
                "Sector Control Room. Officer Sharma on line. What is your present coordinate?",
                "PCR Patrol Van 6 is turning onto College link road right now with beacons active.",
                "Maintain line connectivity. The officers have visual on the intersection.",
                "Stay stationary near the public booth until the van halts in front of you."
            )
            else -> listOf(
                "Beta, where are you right now? Did you exit the premises?",
                "I'm parked right across the road with the hazard indicators flashing.",
                "Don't take the dark shortcut. Stay on the illuminated main road.",
                "Keep talking to me so I know you're safe until you reach the passenger door.",
                "I'm honking twice right now, can you hear me?"
            )
        }

        return BluffConversationScript(
            id = "script_${name.hashCode()}",
            profileName = name,
            relation = relation,
            phoneFormatted = "+91 98765 43210",
            lines = lines
        )
    }
}
