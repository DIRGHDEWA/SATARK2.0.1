package com.example.ui.screens

import com.example.ui.theme.LocalSatarkColors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ChatMessage
import com.example.ui.SatarkViewModel


/**
 * SATARK AI Safety Assistant Screen:
 * - Real-time context-aware safety assistance powered by Gemini architecture with offline fallback.
 * - Emergency safety disclaimer directing users to SOS when in imminent danger.
 * - Quick prompt chips for common personal safety situations.
 * - High-contrast Light SATARK theme with clear visual hierarchy.
 * - Dynamic emergency actions inside chat when distress signals are detected.
 */
@Composable
fun AssistantScreen(
    viewModel: SatarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val messages by viewModel.chatMessages.collectAsState()
    val isLoading by viewModel.isChatLoading.collectAsState()
    val currentRisk by viewModel.currentRiskScore.collectAsState()
    val threats by viewModel.activeThreats.collectAsState()

    var inputQuery by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val promptSuggestions = listOf(
        "Someone is following me",
        "Late-night travel precautions",
        "How is the SATARK risk score calculated?",
        "Safety precautions for solo cab rides"
    )

    LaunchedEffect(messages.size, isLoading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LocalSatarkColors.current.background)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
            .testTag("assistant_screen")
    ) {
        // Compact top bar giving maximum vertical space to chat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LocalSatarkColors.current.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = LocalSatarkColors.current.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "SATARK AI Assistant",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = LocalSatarkColors.current.primaryText
                    )
                    Text(
                        text = "Real-time Personal Safety Intelligence",
                        fontSize = 10.5.sp,
                        color = LocalSatarkColors.current.tertiaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Critical Threat Direct-to-SOS Disclaimer Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("assistant_emergency_banner"),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.danger.copy(alpha = 0.08f)),
            border = BorderStroke(1.dp, LocalSatarkColors.current.danger.copy(alpha = 0.20f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(LocalSatarkColors.current.danger.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Emergency,
                            contentDescription = null,
                            tint = LocalSatarkColors.current.danger,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "In Immediate Danger?",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = LocalSatarkColors.current.danger
                        )
                        Text(
                            text = "Do not wait for chat. Tap SOS to alert contacts & first responders.",
                            fontSize = 10.5.sp,
                            color = LocalSatarkColors.current.primaryText,
                            lineHeight = 14.sp
                        )
                    }
                }

                Button(
                    onClick = { viewModel.triggerEmergencySos("AI Assistant Screen Instant Trigger") },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.danger),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("assistant_sos_instant_button")
                ) {
                    Text("SOS NOW", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Prompt Suggestions Row
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(promptSuggestions) { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { viewModel.sendChatMessage(prompt) },
                    label = { Text(prompt, fontSize = 11.5.sp, color = LocalSatarkColors.current.primaryText) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LocalSatarkColors.current.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = LocalSatarkColors.current.surface,
                        labelColor = LocalSatarkColors.current.primaryText
                    ),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.border),
                    shape = RoundedCornerShape(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Conversation Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(messages.size) { index ->
                val msg = messages[index]
                val prevUserMsg = if (msg.sender == "AI_ERROR" && index > 0) messages[index - 1].message else null
                
                AssistantChatBubble(
                    message = msg,
                    onTriggerSos = { viewModel.triggerEmergencySos("AI Chat Danger Intent Trigger") },
                    onCallHelpline = { viewModel.triggerDialer(context, "112") },
                    onRetry = if (prevUserMsg != null) { { viewModel.sendChatMessage(prevUserMsg) } } else null
                )
            }

            if (isLoading) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = LocalSatarkColors.current.primary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Analyzing safety context with SATARK AI...",
                            fontSize = 12.sp,
                            color = LocalSatarkColors.current.tertiaryText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Field & Action Bar with Safety Clearance for Floating Bar
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.surface),
            border = BorderStroke(1.dp, LocalSatarkColors.current.border),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputQuery,
                    onValueChange = { inputQuery = it },
                    placeholder = {
                        Text(
                            "Ask safety guidance or emergency steps...",
                            fontSize = 13.sp,
                            color = LocalSatarkColors.current.tertiaryText
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("assistant_input_field"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                IconButton(
                    onClick = {
                        if (inputQuery.isNotBlank()) {
                            viewModel.sendChatMessage(inputQuery)
                            inputQuery = ""
                        }
                    },
                    enabled = inputQuery.isNotBlank() && !isLoading,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (inputQuery.isNotBlank() && !isLoading) LocalSatarkColors.current.primary else LocalSatarkColors.current.border)
                        .testTag("send_chat_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (inputQuery.isNotBlank() && !isLoading) Color.White else LocalSatarkColors.current.tertiaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Bottom space so floating navigation bar does not occlude the input field
        Spacer(modifier = Modifier.height(115.dp))
    }
}

@Composable
private fun AssistantChatBubble(
    message: ChatMessage,
    onTriggerSos: () -> Unit,
    onCallHelpline: () -> Unit,
    onRetry: (() -> Unit)? = null
) {
    val isUser = message.sender == "USER"
    val isError = message.sender == "AI_ERROR"
    val lowerText = message.message.lowercase()
    val isEmergencyQuery = !isUser && !isError && (
        lowerText.contains("follow") ||
        lowerText.contains("danger") ||
        lowerText.contains("sos") ||
        lowerText.contains("emergency") ||
        lowerText.contains("dial 112")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isError) LocalSatarkColors.current.danger.copy(alpha = 0.12f) else LocalSatarkColors.current.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isError) Icons.Default.Warning else Icons.Default.Security,
                    contentDescription = null,
                    tint = if (isError) LocalSatarkColors.current.danger else LocalSatarkColors.current.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(modifier = Modifier.widthIn(max = 310.dp)) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp
                ),
                color = when {
                    isUser -> LocalSatarkColors.current.primary
                    isError -> LocalSatarkColors.current.danger.copy(alpha = 0.1f)
                    else -> LocalSatarkColors.current.surface
                },
                border = BorderStroke(1.dp, when {
                    isUser -> LocalSatarkColors.current.primary
                    isError -> LocalSatarkColors.current.danger.copy(alpha = 0.3f)
                    else -> LocalSatarkColors.current.border
                }),
                shadowElevation = if (isUser) 2.dp else 1.dp
            ) {
                Column {
                    Text(
                        text = message.message,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (isError && onRetry != null) 4.dp else 14.dp),
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp,
                        color = when {
                            isUser -> Color.White
                            isError -> LocalSatarkColors.current.danger
                            else -> LocalSatarkColors.current.primaryText
                        }
                    )
                    if (isError && onRetry != null) {
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.danger),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                                .height(28.dp)
                        ) {
                            Text("Retry", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Embedded Emergency Action Card if immediate danger context is recognized
            if (isEmergencyQuery) {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = LocalSatarkColors.current.danger.copy(alpha = 0.08f)),
                    border = BorderStroke(1.dp, LocalSatarkColors.current.danger.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onTriggerSos,
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.danger),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text("🚨 ACTIVATE SOS", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = onCallHelpline,
                            colors = ButtonDefaults.buttonColors(containerColor = LocalSatarkColors.current.primaryText),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Icon(Icons.Default.Call, null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("DIAL 112", fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
