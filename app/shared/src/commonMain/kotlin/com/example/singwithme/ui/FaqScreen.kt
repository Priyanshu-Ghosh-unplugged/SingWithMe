package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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

data class FaqItem(
    val question: String,
    val answer: String,
    val category: String
)

@Composable
fun FaqScreen(
    onNavigateBack: () -> Unit,
    onNavigateToContact: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    val faqList = remember {
        listOf(
            FaqItem(
                category = "AUDIO LATENCY & MONITORING",
                question = "How do I achieve ultra-low (<5ms) monitoring latency?",
                answer = "Use wired headphones via a 3.5mm jack or a USB-C DAC audio interface. Bluetooth audio introduces inherent codec compression latency (40–150ms). For real-time vocal monitoring without audible delay, connect a wired headset or external audio interface and select the 'Ultra-Low (64 samples / 1.3ms)' buffer size in Settings."
            ),
            FaqItem(
                category = "HARDWARE AEC",
                question = "What is Hardware AEC and why is it enabled by default?",
                answer = "Hardware Acoustic Echo Cancellation (AEC) uses your device's built-in DSP to suppress speaker output bleeding back into the microphone, preventing acoustic feedback and howling loops. SingWithMe enables AEC by default as a safety safeguard, and you can toggle it in Settings when working with isolated closed-back studio headphones."
            ),
            FaqItem(
                category = "STORAGE & RECORDINGS",
                question = "Where are my recordings saved and what audio format is used?",
                answer = "All vocal takes are exported as studio-grade 16-bit 48kHz uncompressed PCM WAV files. On Android, recordings are stored in Music/SingWithMe and indexed in your media library. On Desktop, files are saved to ~/Music/SingWithMe. You can configure a custom storage path anytime in Settings."
            ),
            FaqItem(
                category = "AUTOTUNE & SCALES",
                question = "How do I configure key and scale for accurate pitch correction?",
                answer = "In the Studio tab, open the Auto-Tune rack and select the root key (such as C, D#, or G) and musical scale (Major, Minor, Pentatonic, or Chromatic) matching your backing track. Set 'Amount' between 40% and 60% for natural pitch stabilization, or raise it toward 100% with a fast retune speed for modern hard-tuned vocal effects."
            ),
            FaqItem(
                category = "TRAINER & RIYAAZ",
                question = "How does the pitch monitor analyze my voice?",
                answer = "The Trainer module runs a real-time YIN pitch detection algorithm on your vocal input. As you sing, the pitch indicator tracks your fundamental frequency in Hz and MIDI notes, leaving a visual contour trail. Keep the indicator aligned inside the target note blocks to maximize pitch accuracy."
            ),
            FaqItem(
                category = "HARD-LOCK PROTECTION",
                question = "Why does the microphone display 'HARD-LOCKED: CONNECT HEADPHONES'?",
                answer = "To protect your hearing and prevent destructive acoustic feedback, SingWithMe automatically locks live microphone monitoring when built-in device speakers are active. Connect wired headphones, earphones, or an auxiliary output cable, or enable 'Force Wired Mode' in Settings to override the lock."
            )
        )
    }

    var expandedIndices by remember { mutableStateOf(setOf(0, 1)) }
    val allExpanded = expandedIndices.size == faqList.size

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
                    text = "BACK TO SETTINGS",
                    onClick = onNavigateBack,
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.OUTLINE,
                    accentOverride = colors.accentPrimary
                )
            },
            trailing = {
                StudioButton(
                    text = "CONTACT US",
                    onClick = onNavigateToContact,
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.PRIMARY,
                    accentOverride = colors.accentSecondaryContainer,
                    onAccentOverride = colors.textOnAccent
                )
            }
        )

        // --- Screen Banner ---
        StudioCard(padding = StudioTokens.SpaceLG) {
            StudioResponsiveHeaderRow(
                leading = {
                    Text(
                        text = "FREQUENTLY ASKED QUESTIONS",
                        color = colors.accentPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 0.6.sp
                    )
                },
                trailing = {
                    StudioButton(
                        text = if (allExpanded) "COLLAPSE ALL" else "EXPAND ALL",
                        onClick = {
                            expandedIndices = if (allExpanded) emptySet() else faqList.indices.toSet()
                        },
                        size = StudioButtonSize.SM,
                        variant = StudioButtonVariant.SUBTLE
                    )
                }
            )
            Text(
                text = "Technical reference covering real-time DSP latency, hardware echo cancellation, pitch detection, and lossless WAV recording.",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        // --- FAQ Accordion Items ---
        faqList.forEachIndexed { index, item ->
            val isExpanded = expandedIndices.contains(index)
            val shape = RoundedCornerShape(StudioTokens.RadiusContainer)
            val itemNumber = (index + 1).toString().padStart(2, '0')

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isExpanded) colors.surfaceContainer else colors.surfaceContainerLow)
                    .border(
                        1.dp,
                        if (isExpanded) colors.accentPrimary.copy(alpha = 0.6f) else colors.outlineVariant,
                        shape
                    )
                    .clickable {
                        expandedIndices = if (isExpanded) {
                            expandedIndices - index
                        } else {
                            expandedIndices + index
                        }
                    }
                    .padding(StudioTokens.SpaceLG)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = StudioTokens.SpaceMD),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                            ) {
                                Text(
                                    text = itemNumber,
                                    color = colors.accentPrimary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = StudioTokens.TelemetryValueStyle
                                )
                                Text(
                                    text = item.category,
                                    color = colors.outline,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                            Text(
                                text = item.question,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp
                            )
                        }

                        StudioBadge(
                            text = if (isExpanded) "HIDE" else "READ",
                            containerColor = if (isExpanded) colors.accentPrimary.copy(alpha = 0.14f) else colors.surfaceContainerHigh,
                            contentColor = if (isExpanded) colors.accentPrimary else colors.textSecondary,
                            borderColor = if (isExpanded) colors.accentPrimary.copy(alpha = 0.35f) else colors.outlineVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(StudioTokens.SpaceXS))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.outlineVariant)
                            )
                            Spacer(modifier = Modifier.height(StudioTokens.SpaceMD))
                            Text(
                                text = item.answer,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
        }

        // --- Bottom Help Prompt ---
        StudioCard(
            containerColor = colors.surfaceContainerLowest,
            padding = StudioTokens.SpaceLG
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
            ) {
                Text(
                    text = "Need additional assistance?",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "View direct contact information, project repository, and current release details.",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(StudioTokens.SpaceXS))
                StudioButton(
                    text = "VIEW CONTACT DETAILS",
                    onClick = onNavigateToContact,
                    size = StudioButtonSize.LG,
                    variant = StudioButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
