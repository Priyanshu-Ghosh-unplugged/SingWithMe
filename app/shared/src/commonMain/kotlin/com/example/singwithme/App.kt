package com.example.singwithme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.example.singwithme.ui.DarkSingPalette
import com.example.singwithme.ui.LightSingPalette
import com.example.singwithme.ui.LocalIsDarkTheme
import com.example.singwithme.ui.LocalSingColors
import com.example.singwithme.ui.MainScreen
import com.example.singwithme.ui.SplashScreen

/**
 * Root Compose Multiplatform composable for SingWithMe shared across Android, iOS, Desktop, and Web.
 *
 * Manages theme switching (Dark Studio OLED vs. Cream Light) and transitions from the animated
 * [SplashScreen] into [MainScreen].
 *
 * @param onRequestMicrophonePermission Callback invoked on platforms requiring runtime mic permission prompts.
 * @param hasMicrophonePermission Whether microphone capture permission is currently granted.
 */
@Composable
fun App(
    onRequestMicrophonePermission: () -> Unit = {},
    hasMicrophonePermission: Boolean = true,
) {
    var showSplash by remember { mutableStateOf(value = true) }

    // Default to pro studio dark mode, matching html references, with easily switchable cream/dark mode
    var isDarkTheme by remember { mutableStateOf(true) }
    val palette = if (isDarkTheme) DarkSingPalette else LightSingPalette

    val colorScheme = if (isDarkTheme) {
        darkColorScheme(
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceCard,
            primary = palette.accentPrimary,
            secondary = palette.accentSecondary,
            tertiary = palette.accentTertiary,
            error = palette.warningRed,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.surfaceCard,
            primary = palette.accentPrimary,
            secondary = palette.accentSecondary,
            tertiary = palette.accentTertiary,
            error = palette.warningRed,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalSingColors provides palette,
        LocalIsDarkTheme provides isDarkTheme
    ) {
        MaterialTheme(colorScheme = colorScheme) {
            Crossfade(
                targetState = showSplash,
                animationSpec = tween(durationMillis = 350),
                label = "splashTransition"
            ) { isSplash ->
                if (isSplash) {
                    SplashScreen(
                        onDismiss = { showSplash = false }
                    )
                } else {
                    MainScreen(
                        onRequestMicrophonePermission = onRequestMicrophonePermission,
                        hasMicrophonePermission = hasMicrophonePermission,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = { isDarkTheme = !isDarkTheme }
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun AppPreview() {
    App()
}
