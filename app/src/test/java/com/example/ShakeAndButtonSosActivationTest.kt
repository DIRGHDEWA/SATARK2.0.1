package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.ui.SatarkViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ShakeAndButtonSosActivationTest {

    private lateinit var application: Application
    private lateinit var viewModel: SatarkViewModel

    @Before
    fun setup() {
        application = ApplicationProvider.getApplicationContext()
        viewModel = SatarkViewModel(application)
    }

    @Test
    fun testDefaultSettingsAreShakeAndButtonWithVolumeUp() {
        val settings = viewModel.sosSettings.value
        assertEquals("SHAKE_AND_BUTTON", settings.activationMode)
        assertEquals("VOLUME_UP", settings.hardwareSosButton)
        assertTrue(settings.shakeSosEnabled)
        assertTrue(settings.volumeUpSosEnabled)
    }

    @Test
    fun testButtonAloneDoesNotTriggerSosInShakeAndButtonMode() {
        // Ensure in SHAKE_AND_BUTTON mode
        viewModel.updateSosSettings {
            it.copy(activationMode = "SHAKE_AND_BUTTON", hardwareSosButton = "VOLUME_UP")
        }

        // Press volume up without any shake
        val consumed = viewModel.onVolumeUpKeyPressed()

        // Button alone should NOT trigger SOS, nor consume key event
        assertFalse("Volume Up alone without shake must not consume key", consumed)
        assertFalse("SOS countdown should not be active", viewModel.isCountingDown.value)
    }

    @Test
    fun testSettingsConfigurationPersistence() {
        viewModel.updateSosSettings {
            it.copy(activationMode = "SHAKE_ONLY")
        }
        assertEquals("SHAKE_ONLY", viewModel.sosSettings.value.activationMode)

        viewModel.updateSosSettings {
            it.copy(activationMode = "BUTTON_ONLY")
        }
        assertEquals("BUTTON_ONLY", viewModel.sosSettings.value.activationMode)

        viewModel.updateSosSettings {
            it.copy(activationMode = "SHAKE_AND_BUTTON", hardwareSosButton = "POWER_BUTTON")
        }
        assertEquals("SHAKE_AND_BUTTON", viewModel.sosSettings.value.activationMode)
        assertEquals("POWER_BUTTON", viewModel.sosSettings.value.hardwareSosButton)
    }
}
