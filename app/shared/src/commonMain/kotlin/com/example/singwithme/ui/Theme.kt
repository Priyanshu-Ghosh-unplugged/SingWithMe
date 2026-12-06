package com.example.singwithme.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Design System Tokens aligned with Meta Astryx, Impeccable, and UI/UX Pro Max:
 * - Strict 4dp spacing rhythm (4, 8, 12, 16, 20, 24dp)
 * - Concentric shape radii: r_inner = r_outer - gap (4 -> 8 -> 12 -> 16dp)
 * - Fixed control height tiers (SM=32dp, MD=38dp, LG=44dp) for vertical rhythm & >=44dp touch accessibility
 * - Geometric type roles with tabular monospace numerals ("tnum") to prevent live telemetry jitter
 */
object StudioTokens {
    // 4dp Spacing Scale
    val SpaceXS = 4.dp
    val SpaceSM = 8.dp
    val SpaceMD = 12.dp
    val SpaceLG = 16.dp
    val SpaceXL = 20.dp
    val Space2XL = 24.dp

    // Concentric Corner Radius Scale
    val RadiusInner = 4.dp
    val RadiusElement = 8.dp
    val RadiusContainer = 12.dp
    val RadiusDialog = 16.dp

    // Consistent Button & Interactive Control Height Tiers
    val ControlHeightSM = 32.dp
    val ControlHeightMD = 38.dp
    val ControlHeightLG = 44.dp
    val MinTouchTarget = 44.dp

    // Typography Helpers
    val LabelStyle = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )

    val SectionTitleStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.8.sp
    )

    val TelemetryValueStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
}

/**
 * Complete Semantic Color Palette for SingWithMe.
 * Complies with UI/UX Pro Max, Meta Astryx, and Impeccable craft floor standards:
 * - Professional DAW aesthetic (Ableton Live / BandLab)
 * - Warm Parchment / Cream Light Mode & Midnight Studio Slate Dark Mode
 * - WCAG AA contrast >= 4.5:1 for foreground/background pairs
 */
data class SingColorPalette(
    val isDark: Boolean,
    // Base backgrounds
    val background: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    // Material 3 / Tailwind surface container hierarchy
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    // Borders & Outlines
    val outline: Color,
    val outlineVariant: Color,
    val borderSubtle: Color,
    val borderFocus: Color,
    val borderStrong: Color,
    // Typography / Content
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textOnAccent: Color,
    // Accents
    val accentPrimary: Color,
    val accentPrimaryContainer: Color,
    val accentPrimaryGlow: Color,
    val accentSecondary: Color,
    val accentSecondaryContainer: Color,
    val accentSecondaryGlow: Color,
    val accentTertiary: Color,
    val accentTertiaryContainer: Color,
    val onTertiaryContainer: Color,
    // Success / Safe
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    // Alerts & Warnings
    val warningAmber: Color,
    val warningRed: Color,
    val warningRedGlow: Color,
    // Metering
    val meterGreen: Color,
    val meterYellow: Color,
    val meterRed: Color,
    // Waveform & Visualizer
    val waveformBg: Color,
    val waveformGrid: Color,
    val waveformGradientStart: Color,
    val waveformGradientMid: Color,
    val waveformGradientEnd: Color,
    val waveformInput: Color,
    val waveformInputGlow: Color,
    val waveformOutput: Color,
    val waveformOutputGlow: Color,
    // Hardware Knob & Fader accents
    val knobTrack: Color,
    val knobIndicator: Color,
    val knobCap: Color
)

/**
 * Dark Mode: SingWithMe Pro Studio Hardware Console (#0E131E)
 */
val DarkSingPalette = SingColorPalette(
    isDark = true,
    background = Color(0xFF0E131E),
    surface = Color(0xFF0E131E),
    surfaceCard = Color(0xFF171B27),
    surfaceElevated = Color(0xFF252A36),
    surfaceSubtle = Color(0xFF1B1F2B),
    surfaceContainerLowest = Color(0xFF090E19),
    surfaceContainerLow = Color(0xFF171B27),
    surfaceContainer = Color(0xFF1B1F2B),
    surfaceContainerHigh = Color(0xFF252A36),
    surfaceContainerHighest = Color(0xFF303541),
    outline = Color(0xFF9499A8),
    outlineVariant = Color(0xFF424754),
    borderSubtle = Color(0xFF424754),
    borderFocus = Color(0xFF8C909F),
    borderStrong = Color(0xFFADC6FF),
    textPrimary = Color(0xFFE6EAF7),
    textSecondary = Color(0xFFC2C6D6),
    textMuted = Color(0xFF9499A8),
    textOnAccent = Color(0xFF001C46),
    accentPrimary = Color(0xFFADC6FF),
    accentPrimaryContainer = Color(0xFF4D8EFF),
    accentPrimaryGlow = Color(0x444D8EFF),
    accentSecondary = Color(0xFFFFB690),
    accentSecondaryContainer = Color(0xFFEC6A06),
    accentSecondaryGlow = Color(0x44EC6A06),
    accentTertiary = Color(0xFFFFB3B6),
    accentTertiaryContainer = Color(0xFFFF5168),
    onTertiaryContainer = Color(0xFF3D000B),
    success = Color(0xFF10B981),
    onSuccess = Color(0xFF032318),
    successContainer = Color(0xFF064E3B),
    onSuccessContainer = Color(0xFFA7F3D0),
    warningAmber = Color(0xFFFFB690),
    warningRed = Color(0xFFFF5168),
    warningRedGlow = Color(0x66FF5168),
    meterGreen = Color(0xFF10B981),
    meterYellow = Color(0xFFEC6A06),
    meterRed = Color(0xFFFF5168),
    waveformBg = Color(0xFF090E19),
    waveformGrid = Color(0xFF1B1F2B),
    waveformGradientStart = Color(0xFF00E5FF), // Cyan
    waveformGradientMid = Color(0xFF3B82F6),   // Royal Blue
    waveformGradientEnd = Color(0xFFA855F7),   // Purple
    waveformInput = Color(0xFFADC6FF),
    waveformInputGlow = Color(0x444D8EFF),
    waveformOutput = Color(0xFFFFB690),
    waveformOutputGlow = Color(0x44EC6A06),
    knobTrack = Color(0xFF252A36),
    knobIndicator = Color(0xFF4D8EFF),
    knobCap = Color(0xFF1B1F2B)
)

/**
 * Light Mode: SingWithMe Pro Studio Cream & Ivory Palette (#FAF8F5)
 */
val LightSingPalette = SingColorPalette(
    isDark = false,
    background = Color(0xFFFAF8F5),
    surface = Color(0xFFFAF8F5),
    surfaceCard = Color(0xFFF3EFE6),
    surfaceElevated = Color(0xFFE6E1D8),
    surfaceSubtle = Color(0xFFEBE7DE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3EFE6),
    surfaceContainer = Color(0xFFEBE7DE),
    surfaceContainerHigh = Color(0xFFE3DEC3),
    surfaceContainerHighest = Color(0xFFDAD4C8),
    outline = Color(0xFF6B6E7A),
    outlineVariant = Color(0xFFC7C2B8),
    borderSubtle = Color(0xFFC7C2B8),
    borderFocus = Color(0xFF6B6E7A),
    borderStrong = Color(0xFF0058BE),
    textPrimary = Color(0xFF1A1B20),
    textSecondary = Color(0xFF444650),
    textMuted = Color(0xFF626570),
    textOnAccent = Color(0xFFFFFFFF),
    accentPrimary = Color(0xFF0058BE),
    accentPrimaryContainer = Color(0xFF2170E4),
    accentPrimaryGlow = Color(0x332170E4),
    accentSecondary = Color(0xFF9D4300),
    accentSecondaryContainer = Color(0xFFEA580C),
    accentSecondaryGlow = Color(0x33EA580C),
    accentTertiary = Color(0xFFBA0035),
    accentTertiaryContainer = Color(0xFFE21E49),
    onTertiaryContainer = Color(0xFFFFFFFF),
    success = Color(0xFF047857),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFD1FAE5),
    onSuccessContainer = Color(0xFF064E3B),
    warningAmber = Color(0xFFB45309),
    warningRed = Color(0xFFBA1A1A),
    warningRedGlow = Color(0x33BA1A1A),
    meterGreen = Color(0xFF047857),
    meterYellow = Color(0xFFEA580C),
    meterRed = Color(0xFFBA1A1A),
    waveformBg = Color(0xFF101420), // Crisp dark OLED scope window even in light cream studio mode
    waveformGrid = Color(0xFF1E2436),
    waveformGradientStart = Color(0xFF00E5FF),
    waveformGradientMid = Color(0xFF3B82F6),
    waveformGradientEnd = Color(0xFFA855F7),
    waveformInput = Color(0xFF0058BE),
    waveformInputGlow = Color(0x332170E4),
    waveformOutput = Color(0xFF9D4300),
    waveformOutputGlow = Color(0x33EA580C),
    knobTrack = Color(0xFFDAD4C8),
    knobIndicator = Color(0xFF2170E4),
    knobCap = Color(0xFFF3EFE6)
)

val LocalSingColors = staticCompositionLocalOf { DarkSingPalette }
val LocalIsDarkTheme = staticCompositionLocalOf { true }

object SingTheme {
    val colors: SingColorPalette
        @Composable
        get() = LocalSingColors.current

    val isDark: Boolean
        @Composable
        get() = LocalIsDarkTheme.current
}

/**
 * Backward compatibility object for legacy references.
 */
object SingColors {
    val OledBlack: Color @Composable get() = SingTheme.colors.background
    val SurfaceDark: Color @Composable get() = SingTheme.colors.surface
    val SurfaceCard: Color @Composable get() = SingTheme.colors.surfaceCard
    val SurfaceElevated: Color @Composable get() = SingTheme.colors.surfaceElevated
    val BorderSubtle: Color @Composable get() = SingTheme.colors.borderSubtle
    val BorderFocus: Color @Composable get() = SingTheme.colors.borderFocus

    val NeonCyan: Color @Composable get() = SingTheme.colors.accentPrimary
    val NeonCyanGlow: Color @Composable get() = SingTheme.colors.accentPrimaryGlow
    val NeonGreen: Color @Composable get() = SingTheme.colors.accentTertiary
    val NeonGreenGlow: Color @Composable get() = SingTheme.colors.accentTertiary.copy(alpha = 0.4f)
    val NeonMagenta: Color @Composable get() = SingTheme.colors.accentSecondary
    val NeonMagentaGlow: Color @Composable get() = SingTheme.colors.accentSecondaryGlow
    val WarningRed: Color @Composable get() = SingTheme.colors.warningRed
    val WarningRedGlow: Color @Composable get() = SingTheme.colors.warningRedGlow
    val WarningAmber: Color @Composable get() = SingTheme.colors.warningAmber

    val TextPrimary: Color @Composable get() = SingTheme.colors.textPrimary
    val TextSecondary: Color @Composable get() = SingTheme.colors.textSecondary
    val TextMuted: Color @Composable get() = SingTheme.colors.textMuted
    val MeterGreen: Color @Composable get() = SingTheme.colors.meterGreen
    val MeterYellow: Color @Composable get() = SingTheme.colors.meterYellow
    val MeterRed: Color @Composable get() = SingTheme.colors.meterRed
}
