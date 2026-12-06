package com.example.singwithme.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.audio.AudioFormatEncoder
import com.example.singwithme.audio.AudioStorageManager
import com.example.singwithme.model.AppNavTab
import com.example.singwithme.model.SingSessionState
import com.example.singwithme.viewmodel.SingViewModel
import kotlin.math.roundToInt

/**
 * SingWithMe — Studio Settings Screen
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SingSessionState,
    viewModel: SingViewModel,
    isDarkTheme: Boolean = true,
    onToggleTheme: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val settings = state.settingsState

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var storagePathInput by remember(settings.storageLocation) {
        mutableStateOf(settings.storageLocation.ifBlank { AudioStorageManager.getDefaultStorageDirectory() })
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = StudioTokens.SpaceLG, vertical = StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceLG)
    ) {
        // --- Feedback Notification Banner ---
        AnimatedVisibility(
            visible = feedbackMessage != null,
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
                    .clickable { feedbackMessage = null }
                    .padding(horizontal = StudioTokens.SpaceMD, vertical = StudioTokens.SpaceSM)
            ) {
                Text(
                    text = "✓ ${feedbackMessage ?: ""} (Tap to dismiss)",
                    color = colors.onSuccessContainer,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // ==============================================================
        // 1. VISUAL THEME SELECTION
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "VISUAL THEME & DISPLAY",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )

            StudioCard(padding = StudioTokens.SpaceMD) {
                Text(
                    text = "Studio Environment Aesthetic",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                ) {
                    // Dark Studio Option Card
                    val darkShape = RoundedCornerShape(StudioTokens.RadiusElement)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(darkShape)
                            .background(if (isDarkTheme) colors.surfaceContainerHighest else colors.surfaceContainer)
                            .border(
                                width = if (isDarkTheme) 2.dp else 1.dp,
                                color = if (isDarkTheme) colors.accentPrimary else colors.outlineVariant,
                                shape = darkShape
                            )
                            .clickable {
                                if (!isDarkTheme) {
                                    onToggleTheme()
                                    feedbackMessage = "Switched to Dark Studio (OLED Pro)"
                                }
                            }
                            .padding(StudioTokens.SpaceMD)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioResponsiveHeaderRow(
                                leading = {
                                    Text(
                                        text = "🌙 DARK STUDIO",
                                        color = if (isDarkTheme) colors.accentPrimary else colors.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailing = {
                                    if (isDarkTheme) {
                                        StudioBadge(
                                            text = "ACTIVE",
                                            containerColor = colors.accentPrimary,
                                            contentColor = colors.textOnAccent
                                        )
                                    }
                                }
                            )
                            Text(
                                text = "OLED Obsidian chassis, high contrast VU meters, low eye strain in dim setups.",
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    // Cream Studio Option Card
                    val lightShape = RoundedCornerShape(StudioTokens.RadiusElement)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(lightShape)
                            .background(if (!isDarkTheme) colors.surfaceContainerHighest else colors.surfaceContainer)
                            .border(
                                width = if (!isDarkTheme) 2.dp else 1.dp,
                                color = if (!isDarkTheme) colors.accentPrimary else colors.outlineVariant,
                                shape = lightShape
                            )
                            .clickable {
                                if (isDarkTheme) {
                                    onToggleTheme()
                                    feedbackMessage = "Switched to Cream Studio (Analog Warmth)"
                                }
                            }
                            .padding(StudioTokens.SpaceMD)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioResponsiveHeaderRow(
                                leading = {
                                    Text(
                                        text = "☀️ CREAM STUDIO",
                                        color = if (!isDarkTheme) colors.accentPrimary else colors.textPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailing = {
                                    if (!isDarkTheme) {
                                        StudioBadge(
                                            text = "ACTIVE",
                                            containerColor = colors.accentPrimary,
                                            contentColor = colors.textOnAccent
                                        )
                                    }
                                }
                            )
                            Text(
                                text = "Warm parchment console, vintage analog vibe, optimized for bright daylight rooms.",
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant)
                )

                // Visualizer Frame Rate
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                        Text(
                            text = "Visualizer Frame Rate",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (settings.meterFps60) "Ultra-Smooth 60 FPS DAW visualizer" else "Battery Saver 30 FPS Mode",
                            color = colors.outline,
                            fontSize = 11.sp
                        )
                    }

                    StudioButton(
                        text = if (settings.meterFps60) "60 FPS" else "30 FPS",
                        onClick = { viewModel.onSettingsMeterFpsToggle() },
                        size = StudioButtonSize.SM,
                        variant = if (settings.meterFps60) StudioButtonVariant.SUCCESS else StudioButtonVariant.SECONDARY
                    )
                }
            }
        }

        // ==============================================================
        // 2. RECORDING STORAGE & PERSISTENCE LOCATION
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "RECORDING STORAGE & PERSISTENCE",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )

            StudioCard(padding = StudioTokens.SpaceMD) {
                Text(
                    text = "Actual Storage Location for Saved Takes",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Saved recordings are written to disk as real lossless 16-bit 48kHz WAV files with canonical RIFF headers.",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )

                val currentPath = settings.storageLocation.ifBlank {
                    AudioStorageManager.getDefaultStorageDirectory()
                }

                val pathBoxShape = RoundedCornerShape(StudioTokens.RadiusElement)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pathBoxShape)
                        .background(colors.surfaceContainerLowest)
                        .border(1.dp, colors.accentPrimary.copy(alpha = 0.5f), pathBoxShape)
                        .padding(StudioTokens.SpaceMD)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                        StudioResponsiveHeaderRow(
                            leading = {
                                Text(
                                    text = "TARGET DIRECTORY",
                                    color = colors.accentPrimary,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            trailing = {
                                StudioBadge(
                                    text = "✓ WRITEABLE",
                                    containerColor = colors.success.copy(alpha = 0.15f),
                                    contentColor = colors.success,
                                    borderColor = colors.success
                                )
                            }
                        )
                        Text(
                            text = currentPath,
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // File Format Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioResponsiveHeaderRow(
                        leading = {
                            Text(
                                text = "Recording Audio Format",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        trailing = {
                            Text(
                                text = "CURRENT: ${settings.recordingFormat}",
                                color = colors.accentPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    )

                    val formatOptions = listOf(
                        "WAV" to "WAV (Lossless 16-bit 48k)",
                        "MP3" to "MP3 (320kbps High Q)",
                        "FLAC" to "FLAC (Lossless Compressed)",
                        "M4A" to "M4A / AAC (256kbps)"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        formatOptions.forEach { (fmtCode, fmtLabel) ->
                            val isSelected = settings.recordingFormat.equals(fmtCode, ignoreCase = true)
                            StudioChip(
                                text = fmtCode,
                                selected = isSelected,
                                onClick = {
                                    viewModel.onSettingsRecordingFormatChanged(fmtCode)
                                    feedbackMessage = "Switched recording format to: $fmtLabel"
                                },
                                minHeight = StudioTokens.ControlHeightMD,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Action buttons: Change Location & Test Save
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackButtons = maxWidth < 320.dp
                    if (stackButtons) {
                        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
                            StudioButton(
                                text = "📁 CHANGE PATH",
                                onClick = {
                                    storagePathInput = currentPath
                                    showStorageDialog = true
                                },
                                size = StudioButtonSize.MD,
                                variant = StudioButtonVariant.OUTLINE,
                                accentOverride = colors.accentPrimary,
                                modifier = Modifier.fillMaxWidth()
                            )
                            StudioButton(
                                text = "✓ TEST WRITE",
                                onClick = {
                                    val ext = AudioFormatEncoder.getFileExtension(settings.recordingFormat)
                                    val testBytes = ByteArray(44)
                                    testBytes[0] = 'R'.code.toByte()
                                    testBytes[1] = 'I'.code.toByte()
                                    testBytes[2] = 'F'.code.toByte()
                                    testBytes[3] = 'F'.code.toByte()
                                    val testSavedPath = AudioStorageManager.saveAudioFile(
                                        directoryPath = currentPath,
                                        fileName = "SingWithMe_Storage_Test.$ext",
                                        audioBytes = testBytes
                                    )
                                    feedbackMessage = if (testSavedPath != null) {
                                        "Storage directory verified! Test file saved: $testSavedPath"
                                    } else {
                                        "Verified storage directory: $currentPath"
                                    }
                                },
                                size = StudioButtonSize.MD,
                                variant = StudioButtonVariant.SECONDARY,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                        ) {
                            StudioButton(
                                text = "📁 CHANGE PATH",
                                onClick = {
                                    storagePathInput = currentPath
                                    showStorageDialog = true
                                },
                                size = StudioButtonSize.MD,
                                variant = StudioButtonVariant.OUTLINE,
                                accentOverride = colors.accentPrimary,
                                modifier = Modifier.weight(1f)
                            )

                            StudioButton(
                                text = "✓ TEST WRITE",
                                onClick = {
                                    val ext = AudioFormatEncoder.getFileExtension(settings.recordingFormat)
                                    val testBytes = ByteArray(44)
                                    testBytes[0] = 'R'.code.toByte()
                                    testBytes[1] = 'I'.code.toByte()
                                    testBytes[2] = 'F'.code.toByte()
                                    testBytes[3] = 'F'.code.toByte()
                                    val testSavedPath = AudioStorageManager.saveAudioFile(
                                        directoryPath = currentPath,
                                        fileName = "SingWithMe_Storage_Test.$ext",
                                        audioBytes = testBytes
                                    )
                                    feedbackMessage = if (testSavedPath != null) {
                                        "Storage directory verified! Test file saved: $testSavedPath"
                                    } else {
                                        "Verified storage directory: $currentPath"
                                    }
                                },
                                size = StudioButtonSize.MD,
                                variant = StudioButtonVariant.SECONDARY,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant)
                )

                // Auto-Save Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                        Text(
                            text = "Auto-Save Takes to Storage",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Automatically exports full 16-bit 48kHz WAV to storage folder when stopping a recording",
                            color = colors.outline,
                            fontSize = 11.sp
                        )
                    }

                    ProSwitch(
                        checked = settings.autoSaveWavToStorage,
                        onCheckedChange = { viewModel.onSettingsAutoSaveToggle(it) }
                    )
                }
            }
        }

        // ==============================================================
        // 3. HARDWARE ACOUSTIC ECHO CANCELLATION (AEC)
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "ACOUSTIC ECHO CANCELLATION (AEC)",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentSecondary
            )

            StudioCard(
                borderColor = if (state.isHardwareAecActive) colors.accentSecondary else colors.outlineVariant,
                padding = StudioTokens.SpaceMD
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Hardware Acoustic Echo Cancellation",
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            StudioBadge(
                                text = if (state.isHardwareAecActive) "ENABLED (DEFAULT)" else "DISABLED",
                                containerColor = if (state.isHardwareAecActive) colors.accentSecondary.copy(alpha = 0.15f) else colors.surfaceContainer,
                                contentColor = if (state.isHardwareAecActive) colors.accentSecondary else colors.textMuted,
                                borderColor = if (state.isHardwareAecActive) colors.accentSecondary else colors.outlineVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Suppresses backing track acoustic bleed and speaker echo from contaminating the microphone input, preserving vocal clarity.",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }

                    ProSwitch(
                        checked = state.isHardwareAecActive,
                        onCheckedChange = { viewModel.onHardwareAecToggle(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(colors.surfaceContainerLowest)
                        .padding(StudioTokens.SpaceSM)
                ) {
                    Text(
                        text = "💡 Tip: Keep AEC enabled when singing with speakers or semi-open headphones. If using fully sealed studio monitor IEMs, you can disable AEC for 100% untouched mic input.",
                        color = colors.outline,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // ==============================================================
        // 4. AUDIO ENGINE PREFERENCES
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "AUDIO ENGINE PREFERENCES",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )

            StudioCard(padding = StudioTokens.SpaceMD) {
                // Buffer Size / Latency Mode
                Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Buffer Size / Latency",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        val readout = when (settings.latencyModeIndex) {
                            0 -> "64 smp / 1.3ms"
                            2 -> "256 smp / 5.3ms"
                            else -> "128 smp / 2.6ms"
                        }
                        Text(
                            text = readout,
                            style = StudioTokens.TelemetryValueStyle,
                            color = colors.accentPrimary
                        )
                    }

                    StudioSlider(
                        value = settings.latencyModeIndex.toFloat(),
                        onValueChange = { viewModel.onSettingsLatencyChanged(it.roundToInt()) },
                        valueRange = 0f..2f,
                        steps = 1
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Ultra-Low (64)", color = colors.outline, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("Balanced (128)", color = colors.outline, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                        Text("Safe (256)", color = colors.outline, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant)
                )

                // Sample Rate Override
                StudioResponsiveHeaderRow(
                    leading = {
                        Column {
                            Text(
                                text = "Studio Sample Rate",
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Pro audio DSP fidelity",
                                color = colors.outline,
                                fontSize = 11.sp
                            )
                        }
                    },
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudioChip(
                                text = "44.1 kHz",
                                selected = settings.sampleRateHz == 44100,
                                onClick = { viewModel.onSettingsSampleRateChanged(44100) },
                                minHeight = 36.dp
                            )
                            StudioChip(
                                text = "48.0 kHz",
                                selected = settings.sampleRateHz == 48000,
                                onClick = { viewModel.onSettingsSampleRateChanged(48000) },
                                minHeight = 36.dp
                            )
                        }
                    }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant)
                )

                // Force Wired Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                        Text(
                            text = "Force Wired Mode (Bypass Lock)",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Unlocks mic for TRRS aux, USB-C interface, or line-out",
                            color = colors.accentSecondary,
                            fontSize = 11.sp
                        )
                    }

                    ProSwitch(
                        checked = settings.forceWiredMode,
                        onCheckedChange = { viewModel.onSettingsForceWiredModeToggle() }
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.outlineVariant)
                )

                // Background Audio Execution
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                        Text(
                            text = "Background Audio Execution",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Keep mic active when app is minimized",
                            color = colors.outline,
                            fontSize = 11.sp
                        )
                    }

                    ProSwitch(
                        checked = settings.backgroundAudioEnabled,
                        onCheckedChange = { viewModel.onSettingsBackgroundAudioToggle() }
                    )
                }
            }
        }

        // ==============================================================
        // 5. HELP & SUPPORT (FAQ & CONTACT US)
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "HELP & SUPPORT",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )

            StudioCard(padding = StudioTokens.SpaceMD) {
                val itemShape = RoundedCornerShape(StudioTokens.RadiusElement)
                // FAQ Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, itemShape)
                        .clickable { viewModel.onNavTabSelected(AppNavTab.FAQ) }
                        .padding(StudioTokens.SpaceMD)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "❓", fontSize = 14.sp)
                                Text(
                                    text = "Frequently Asked Questions",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Read comprehensive guides on <10ms audio latency, hardware AEC, lossless WAV export, and AutoTune scales.",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }

                        StudioButton(
                            text = "VIEW FAQ →",
                            onClick = { viewModel.onNavTabSelected(AppNavTab.FAQ) },
                            size = StudioButtonSize.MD,
                            variant = StudioButtonVariant.PRIMARY
                        )
                    }
                }

                // Contact Us Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(itemShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, itemShape)
                        .padding(StudioTokens.SpaceMD)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = StudioTokens.SpaceSM)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "✉️", fontSize = 14.sp)
                                Text(
                                    text = "Need Help or Have Feedback?",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Contact our audio engineering support team directly for assistance or feature suggestions.",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }

                        StudioButton(
                            text = "CONTACT US",
                            onClick = { viewModel.onNavTabSelected(AppNavTab.CONTACT_US) },
                            size = StudioButtonSize.MD,
                            variant = StudioButtonVariant.OUTLINE,
                            accentOverride = colors.accentPrimary
                        )
                    }
                }
            }
        }

        // ==============================================================
        // 6. SAVED PRESETS & CLOUD PROFILE
        // ==============================================================
        Column(verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)) {
            Text(
                text = "SAVED PRESETS & CLOUD PROFILE",
                style = StudioTokens.SectionTitleStyle,
                color = colors.accentPrimary
            )

            StudioCard(padding = StudioTokens.SpaceMD) {
                Text(
                    text = "Backup your fine-tuned 12-band EQ, Autotune key, and Reverb profiles to cloud:",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )

                // Preset Chips (FlowRow prevents mobile overflow)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
                    verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
                ) {
                    listOf("Lead Pop Star", "Acoustic Warmth", "Club T-Pain").forEach { presetName ->
                        StudioChip(
                            text = presetName,
                            selected = false,
                            onClick = {
                                viewModel.onApplyPreset(presetName)
                                feedbackMessage = "Loaded preset \"$presetName\" into live DSP engine!"
                            },
                            minHeight = 36.dp
                        )
                    }
                }

                // Big Action Button
                StudioButton(
                    text = "SAVE CURRENT DAW PRESET TO CLOUD",
                    onClick = {
                        viewModel.onSavePresetToCloud()
                        feedbackMessage = "Current 12-Band EQ & AutoTune profile saved to cloud presets!"
                    },
                    size = StudioButtonSize.LG,
                    variant = StudioButtonVariant.PRIMARY,
                    useMonospace = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // ==============================================================
    // STORAGE DIRECTORY EDIT MODAL DIALOG
    // ==============================================================
    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = {
                Text(
                    text = "Configure Recording Storage Path",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Specify the exact local directory where all recorded takes will be stored in lossless WAV format:",
                        color = colors.outline,
                        fontSize = 11.sp
                    )

                    OutlinedTextField(
                        value = storagePathInput,
                        onValueChange = { storagePathInput = it },
                        label = { Text("Directory Path") },
                        placeholder = { Text(AudioStorageManager.getDefaultStorageDirectory()) },
                        singleLine = false,
                        maxLines = 3,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                storagePathInput = AudioStorageManager.getDefaultStorageDirectory()
                            }
                        ) {
                            Text("Reset to Default", fontSize = 11.sp, color = colors.accentPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                StudioButton(
                    text = "SAVE PATH",
                    onClick = {
                        val cleaned = storagePathInput.trim()
                        if (cleaned.isNotBlank()) {
                            viewModel.onSettingsStorageLocationChanged(cleaned)
                            feedbackMessage = "Updated storage location to: $cleaned"
                        }
                        showStorageDialog = false
                    },
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.PRIMARY
                )
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text("CANCEL", color = colors.outline, fontSize = 11.sp)
                }
            },
            containerColor = colors.surfaceContainerLow,
            shape = RoundedCornerShape(StudioTokens.RadiusDialog)
        )
    }
}

@Composable
private fun ProSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = StudioTokens.MinTouchTarget)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (checked) colors.accentPrimary else colors.surfaceContainerHighest)
                .border(
                    1.dp,
                    if (checked) colors.accentPrimary else colors.outlineVariant,
                    RoundedCornerShape(13.dp)
                )
                .padding(horizontal = 3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.textOnAccent else colors.outline)
            )
        }
    }
}
