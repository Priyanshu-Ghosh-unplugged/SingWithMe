package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ContactUsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToFaq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    var userName by remember { mutableStateOf("") }
    var userEmail by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Audio Latency / Hardware Bug") }
    var messageText by remember { mutableStateOf("") }
    var submittedMessage by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "Audio Latency / Hardware Bug",
        "Feature Request / Suggestion",
        "Lossless WAV Storage Question",
        "General Studio Support"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
    ) {
        // --- Navigation Header ---
        StudioResponsiveHeaderRow(
            leading = {
                StudioButton(
                    text = "← BACK TO SETTINGS",
                    onClick = onNavigateBack,
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.OUTLINE,
                    accentOverride = colors.accentPrimary
                )
            },
            trailing = {
                StudioButton(
                    text = "❓ VIEW FAQ",
                    onClick = onNavigateToFaq,
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.SECONDARY
                )
            }
        )

        // --- Screen Banner ---
        StudioCard(padding = StudioTokens.SpaceLG) {
            Text(
                text = "CONTACT STUDIO SUPPORT",
                color = colors.accentPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Need help with real-time DSP, hardware AEC, or vocal stems? Send our engineering team a message.",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        // --- Feedback Notification Banner ---
        AnimatedVisibility(
            visible = submittedMessage != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val shape = RoundedCornerShape(StudioTokens.RadiusElement)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.successContainer)
                    .border(1.dp, colors.success, shape)
                    .clickable { submittedMessage = null }
                    .padding(StudioTokens.SpaceMD)
            ) {
                Text(
                    text = "✓ ${submittedMessage ?: ""} (Tap to dismiss)",
                    color = colors.onSuccessContainer,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // --- Contact Form Container ---
        StudioCard(padding = StudioTokens.SpaceLG) {
            // Category Pills
            Text(
                text = "INQUIRY TOPIC",
                style = StudioTokens.SectionTitleStyle,
                color = colors.outline
            )
            Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    val shape = RoundedCornerShape(StudioTokens.RadiusElement)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clip(shape)
                            .background(if (isSelected) colors.surfaceContainerHighest else colors.surfaceContainer)
                            .border(
                                1.dp,
                                if (isSelected) colors.accentPrimary else colors.outlineVariant,
                                shape
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = StudioTokens.SpaceMD, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = "${if (isSelected) "● " else "○ "}$cat",
                            color = if (isSelected) colors.accentPrimary else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Name Field
            OutlinedTextField(
                value = userName,
                onValueChange = { userName = it },
                label = { Text("Your Name or Producer Alias") },
                placeholder = { Text("e.g. Alex Singer") },
                singleLine = true,
                shape = RoundedCornerShape(StudioTokens.RadiusElement),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedLabelColor = colors.accentPrimary,
                    unfocusedLabelColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Email Field
            OutlinedTextField(
                value = userEmail,
                onValueChange = { userEmail = it },
                label = { Text("Email Address for Response") },
                placeholder = { Text("e.g. alex@musicstudio.com") },
                singleLine = true,
                shape = RoundedCornerShape(StudioTokens.RadiusElement),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedLabelColor = colors.accentPrimary,
                    unfocusedLabelColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Message Field
            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                label = { Text("Message / Description") },
                placeholder = { Text("Describe your setup, questions, or suggestion in detail...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(StudioTokens.RadiusElement),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accentPrimary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedLabelColor = colors.accentPrimary,
                    unfocusedLabelColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Submit Button
            StudioButton(
                text = "SUBMIT INQUIRY",
                onClick = {
                    val sender = userName.trim().ifEmpty { "Studio User" }
                    submittedMessage = "Thank you $sender! Your message regarding \"$selectedCategory\" was dispatched to SingWithMe Support."
                    messageText = ""
                },
                enabled = messageText.isNotBlank(),
                size = StudioButtonSize.LG,
                variant = StudioButtonVariant.PRIMARY,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // --- Direct Studio Coordinates Card ---
        StudioCard(
            containerColor = colors.surfaceContainerLowest,
            padding = StudioTokens.SpaceLG
        ) {
            Text(
                text = "DIRECT CHANNELS",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )
            Text(
                text = "📧 Support Email: support@singwithme.app",
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "🌐 Audio Engineering: github.com/singwithme",
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "⚡ Engine Version: SingWithMe Core 2.4 (48kHz Low-Latency DSP)",
                color = colors.outline,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
