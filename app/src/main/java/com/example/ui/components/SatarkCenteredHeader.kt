package com.example.ui.components

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R


/**
 * Centered SATARK branding header with a soft holographic watermark behind the heading.
 * Conforms strictly to SATARK design directives:
 * - "SATARK" title centered horizontally at the top of the screen.
 * - Bold, modern, dark navy typography with clean letter spacing.
 * - "PROTECTION ACTIVE" indicator centered directly below the heading.
 * - Softly translucent holographic watermark derived from the SATARK icon centered on the same axis behind the text.
 * - Responsive alignment with proper status bar insets.
 * - Supports optional leading (e.g. Back button) and trailing (e.g. Settings gear) actions without shifting the centered text.
 */
@Composable
fun SatarkCenteredHeader(
    modifier: Modifier = Modifier,
    isProtectionActive: Boolean = true,
    statusText: String = "PROTECTION ACTIVE",
    subtitle: String? = null,
    statusColor: Color = LocalSatarkColors.current.success,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val displayStatus = (subtitle ?: statusText).uppercase()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("satark_centered_header"),
        contentAlignment = Alignment.Center
    ) {
        // Holographic Watermark centered behind the heading text
        Image(
            painter = painterResource(id = R.drawable.satark_app_icon_1789220447976),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(76.dp)
                .clip(CircleShape)
                .graphicsLayer(alpha = 0.16f)
                .testTag("satark_holographic_watermark")
        )

        // Centered Header Branding
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Text(
                text = "SATARK",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = LocalSatarkColors.current.primaryText,
                letterSpacing = 2.sp,
                modifier = Modifier.testTag("satark_heading_title")
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isProtectionActive) statusColor else Color(0xFF94A3B8))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = displayStatus,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isProtectionActive) statusColor else Color(0xFF94A3B8),
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.testTag("satark_protection_status_label")
                )
            }
        }

        // Optional Leading Action (e.g. Back button) - Aligned to Start
        if (leadingAction != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .testTag("satark_header_leading_action")
            ) {
                leadingAction()
            }
        }

        // Optional Trailing Action (e.g. Settings button) - Aligned to End
        if (trailingAction != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("satark_header_trailing_action")
            ) {
                trailingAction()
            }
        }
    }
}
