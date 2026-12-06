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
    val category: String,
    val icon: String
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
                icon = "⚡",
                question = "How do I achieve ultra-low (<5ms) monitoring latency?",
                answer = "Use wired headphones (3.5mm jack or USB-C DAC interface). Bluetooth audio has an inherent hardware compression latency (40-150ms). For real-time live singing feedback without delay, connect wired headphones or an external audio interface and select the 'Ultra-Low (64 samples / 1.3ms)' buffer size in Settings."
            ),
            FaqItem(
                category = "HARDWARE AEC",
                icon = "🛡️",
                question = "What is Hardware AEC and why is it on by default?",
                answer = "Hardware Acoustic Echo Cancellation (AEC) uses your device's built-in digital signal processor to cancel out speaker audio bleeding into the microphone. It prevents acoustic feedback howl and howling loops. SingWithMe keeps AEC on by default for safety, but you can toggle it in Settings if using isolated closed-back studio monitors."
            ),
            FaqItem(
                category = "STORAGE & RECORDINGS",
                icon = "💾",
                question = "Where are my recordings saved and what format is used?",
                answer = "All takes are saved as studio-grade 16-bit 48kHz uncompressed canonical PCM WAV files. On Android, they are saved directly into your device's Music/SingWithMe directory and immediately indexed in your media player. On Desktop, they are saved to ~/Music/SingWithMe. You can customize the storage directory anytime in Settings."
            ),
            FaqItem(
                category = "AUTOTUNE & SCALES",
                icon = "🎛️",
                question = "How do I set the key and scale for accurate pitch correction?",
                answer = "In the Studio tab, look at the Auto-Tune rack. Select the root key (e.g., C, D#, G) and scale (Major, Minor, Pentatonic, or Chromatic) of the track you are singing. Adjust 'Amount' for subtle pitch assistance (40-60%) or crank it to 100% with high speed for modern robotic pop/trap vocal effects."
            ),
            FaqItem(
                category = "TRAINER & RIYAAZ",
                icon = "🎯",
                question = "How does the pitch monitor track my voice?",
                answer = "The Trainer screen runs an ultra-precise YIN pitch detection algorithm in real time. As you sing into the microphone, a glowing dot moves vertically according to your fundamental pitch in Hz/MIDI and leaves a trail. Match the moving dot inside the glowing note blocks to achieve 100% accuracy score!"
            ),
            FaqItem(
                category = "HARD-LOCK PROTECTION",
                icon = "🔒",
                question = "Why does the mic say 'HARD-LOCKED: CONNECT HEADPHONES'?",
                answer = "To protect your hearing and prevent destructive feedback shrieking, SingWithMe automatically locks the live microphone when the built-in phone speakers are active. Connect headphones, Bluetooth earphones, or an auxiliary cable, or enable 'Force Wired Mode' in Settings to unlock the mic."
            )
        )
    }

    var expandedIndices by remember { mutableStateOf(setOf(0, 1)) }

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
                    text = "✉️ CONTACT US",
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
            Text(
                text = "FREQUENTLY ASKED QUESTIONS",
                color = colors.accentPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Everything you need to know about DSP audio latency, pitch tracking, hardware AEC, and lossless recording storage.",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        // --- FAQ Accordion Items ---
        faqList.forEachIndexed { index, item ->
            val isExpanded = expandedIndices.contains(index)
            val shape = RoundedCornerShape(StudioTokens.RadiusContainer)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(colors.surfaceContainerLow)
                    .border(
                        1.dp,
                        if (isExpanded) colors.accentPrimary.copy(alpha = 0.55f) else colors.outlineVariant,
                        shape
                    )
                    .clickable {
                        expandedIndices = if (isExpanded) {
                            expandedIndices - index
                        } else {
                            expandedIndices + index
                        }
                    }
                    .padding(StudioTokens.SpaceMD)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                        ) {
                            Text(text = item.icon, fontSize = 15.sp)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.category,
                                    color = colors.outline,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = item.question,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 17.sp
                                )
                            }
                        }

                        Text(
                            text = if (isExpanded) "▲" else "▼",
                            color = colors.accentPrimary,
                            fontSize = 12.sp
                        )
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(colors.outlineVariant)
                            )
                            Spacer(modifier = Modifier.height(StudioTokens.SpaceSM))
                            Text(
                                text = item.answer,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 18.sp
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
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceMD)
            ) {
                Text(
                    text = "Did not find what you were looking for?",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                StudioButton(
                    text = "GET IN TOUCH WITH THE STUDIO TEAM",
                    onClick = onNavigateToContact,
                    size = StudioButtonSize.LG,
                    variant = StudioButtonVariant.PRIMARY,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
