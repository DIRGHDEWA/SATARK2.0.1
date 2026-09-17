package com.example.ui.components

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.navigation.Screen


data class BottomBarItem(
    val screen: Screen,
    val icon: ImageVector,
    val label: String
)

/**
 * Floating modern bottom navigation bar conforming to SATARK design directives:
 * - 4 distinct navigation tabs: Safety Hub, Map, Reports, AI Assistant.
 * - Large elevated floating SOS button at the center with holographic iridescent glow and SATARK shield emblem.
 * - Smooth press animations (scale + glow) with immediate SOS emergency dispatch.
 * - Elevated capsule shape with navigation safe insets and active tab highlight.
 */
@Composable
fun FloatingBottomBar(
    currentRoute: String?,
    onNavigate: (Screen) -> Unit,
    onSosClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leftItems = listOf(
        BottomBarItem(Screen.Dashboard, Icons.Default.Shield, "Safety Hub"),
        BottomBarItem(Screen.Map, Icons.Default.Map, "Map")
    )

    val rightItems = listOf(
        BottomBarItem(Screen.Community, Icons.Default.Warning, "Reports"),
        BottomBarItem(Screen.Assistant, Icons.Default.AutoAwesome, "AI Assistant")
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp, top = 4.dp)
            .testTag("floating_bottom_navigation_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = LocalSatarkColors.current.surface,
            border = BorderStroke(1.dp, LocalSatarkColors.current.border),
            shadowElevation = 12.dp,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left 2 Navigation Tabs (Safety Hub, Map)
                leftItems.forEach { item ->
                    NavTabItem(
                        item = item,
                        isSelected = currentRoute == item.screen.route,
                        onClick = { onNavigate(item.screen) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Center SOS Button with Holographic Iridescent Glow Ring
                CentralSosButton(
                    onSosClick = onSosClick,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                // Right 2 Navigation Tabs (Reports, AI Assistant)
                rightItems.forEach { item ->
                    NavTabItem(
                        item = item,
                        isSelected = currentRoute == item.screen.route,
                        onClick = { onNavigate(item.screen) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabItem(
    item: BottomBarItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBg by animateColorAsState(
        targetValue = if (isSelected) LocalSatarkColors.current.primaryLight else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "nav_pill_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = if (isSelected) LocalSatarkColors.current.primary else LocalSatarkColors.current.tertiaryText,
        animationSpec = tween(durationMillis = 200),
        label = "nav_content_color"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "nav_icon_scale"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = LocalSatarkColors.current.primary.copy(alpha = 0.15f)),
                onClick = onClick
            )
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(pillBg)
                .padding(horizontal = 14.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = contentColor,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer(scaleX = iconScale, scaleY = iconScale)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.label,
            fontSize = 10.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CentralSosButton(
    onSosClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sos_scale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 0.65f,
        animationSpec = tween(durationMillis = 150),
        label = "sos_glow"
    )

    // Holographic iridescent glow gradient (Subtle halo)
    val holographicGradient = Brush.radialGradient(
        colors = listOf(
            LocalSatarkColors.current.primary.copy(alpha = 0.50f * glowAlpha),
            LocalSatarkColors.current.danger.copy(alpha = 0.30f * glowAlpha),
            Color.Transparent
        )
    )

    Box(
        modifier = modifier
            .size(90.dp)
            .testTag("center_floating_sos_container"),
        contentAlignment = Alignment.Center
    ) {
        // Holographic Concentric Glow Aura
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(holographicGradient)
        )
        
        // Raised Central SOS Button Container
        Surface(
            shape = CircleShape,
            color = LocalSatarkColors.current.surface,
            border = BorderStroke(2.dp, LocalSatarkColors.current.border),
            shadowElevation = 12.dp,
            tonalElevation = 6.dp,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = LocalSatarkColors.current.danger.copy(alpha = 0.25f)),
                    onClick = onSosClick
                )
                .testTag("center_floating_sos_button")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Uploaded SATARK Logo
                // The user must upload the image to app/src/main/res/drawable/satark_logo.png
                val logoId = context.resources.getIdentifier("satark_logo", "drawable", context.packageName)
                if (logoId != 0) {
                    Image(
                        painter = painterResource(id = logoId),
                        contentDescription = "SATARK SOS Emergency Button",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(4.dp)
                    )
                } else {
                    // Fallback if the logo is not yet uploaded
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(LocalSatarkColors.current.surfaceSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "UPLOAD\nLOGO",
                            color = LocalSatarkColors.current.primaryText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}