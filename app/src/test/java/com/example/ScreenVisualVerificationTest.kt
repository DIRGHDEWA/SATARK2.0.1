package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.ui.components.EmergencyCountdownDialog
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class ScreenVisualVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun verify_sos_countdown_screen_rendering() {
        composeTestRule.setContent {
            EmergencyCountdownDialog(
                secondsRemaining = 4,
                triggerMethod = "In-app dashboard SOS",
                onCancel = {},
                onDispatchNow = {}
            )
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/sos_countdown_verified.png")
    }
}
