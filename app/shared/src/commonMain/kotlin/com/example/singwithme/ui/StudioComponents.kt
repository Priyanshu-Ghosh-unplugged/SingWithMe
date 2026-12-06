package com.example.singwithme.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Astryx-aligned Design System Primitives for SingWithMe.
 *
 * Conventions enforced across every screen:
 * - Fixed control heights: SM (32dp), MD (38dp), LG (44dp)
 * - Concentric corner radii: Container (12dp) -> Element (8dp) -> Inner (4dp)
 * - Clean single-line ellipsis or graceful FlowRow wrapping (zero horizontal overflow)
 * - Distinct visual language: interactive Buttons/Chips vs non-interactive Status Badges
 */
enum class StudioButtonSize(
    val minHeight: Dp,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val fontSize: TextUnit,
    val radius: Dp
) {
    SM(32.dp, 10.dp, 6.dp, 10.sp, StudioTokens.RadiusElement),
    MD(38.dp, 12.dp, 8.dp, 11.sp, StudioTokens.RadiusElement),
    LG(44.dp, 16.dp, 10.dp, 12.sp, StudioTokens.RadiusElement)
}

enum class StudioButtonVariant {
    PRIMARY,
    SECONDARY,
    OUTLINE,
    DANGER,
    SUCCESS,
    SUBTLE
}

@Composable
fun StudioButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: StudioButtonSize = StudioButtonSize.MD,
    variant: StudioButtonVariant = StudioButtonVariant.PRIMARY,
    enabled: Boolean = true,
    useMonospace: Boolean = true,
    accentOverride: Color? = null,
    onAccentOverride: Color? = null
) {
    val colors = SingTheme.colors

    val targetBg = when (variant) {
        StudioButtonVariant.PRIMARY -> accentOverride ?: colors.accentPrimary
        StudioButtonVariant.SECONDARY -> accentOverride ?: colors.surfaceContainerHigh
        StudioButtonVariant.OUTLINE -> colors.surfaceContainer
        StudioButtonVariant.DANGER -> colors.accentTertiaryContainer
        StudioButtonVariant.SUCCESS -> colors.success
        StudioButtonVariant.SUBTLE -> colors.surfaceContainerLow
    }

    val targetBorder = when (variant) {
        StudioButtonVariant.PRIMARY -> accentOverride ?: colors.accentPrimary
        StudioButtonVariant.SECONDARY -> accentOverride ?: colors.outlineVariant
        StudioButtonVariant.OUTLINE -> accentOverride ?: colors.outlineVariant
        StudioButtonVariant.DANGER -> colors.accentTertiaryContainer
        StudioButtonVariant.SUCCESS -> colors.success
        StudioButtonVariant.SUBTLE -> colors.outlineVariant
    }

    val targetFg = when (variant) {
        StudioButtonVariant.PRIMARY -> onAccentOverride ?: colors.textOnAccent
        StudioButtonVariant.SECONDARY -> onAccentOverride ?: colors.textPrimary
        StudioButtonVariant.OUTLINE -> accentOverride ?: colors.textPrimary
        StudioButtonVariant.DANGER -> colors.onTertiaryContainer
        StudioButtonVariant.SUCCESS -> colors.onSuccess
        StudioButtonVariant.SUBTLE -> colors.textSecondary
    }

    val bg by animateColorAsState(
        targetValue = if (enabled) targetBg else colors.surfaceContainerHigh,
        animationSpec = tween(150)
    )
    val fg by animateColorAsState(
        targetValue = if (enabled) targetFg else colors.textMuted,
        animationSpec = tween(150)
    )
    val border by animateColorAsState(
        targetValue = if (enabled) targetBorder else colors.outlineVariant,
        animationSpec = tween(150)
    )

    val shape = RoundedCornerShape(size.radius)

    Box(
        modifier = modifier
            .heightIn(min = size.minHeight)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .alpha(if (enabled) 1f else 0.65f)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = size.horizontalPadding, vertical = size.verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = size.fontSize,
            fontWeight = FontWeight.Bold,
            fontFamily = if (useMonospace) FontFamily.Monospace else FontFamily.SansSerif,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
fun StudioChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
    onSelectedColor: Color? = null,
    minHeight: Dp = 34.dp
) {
    val colors = SingTheme.colors
    val activeBg = selectedColor ?: colors.accentPrimary
    val activeFg = onSelectedColor ?: colors.textOnAccent

    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else colors.surfaceContainer,
        animationSpec = tween(150)
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeFg else colors.textSecondary,
        animationSpec = tween(150)
    )
    val border by animateColorAsState(
        targetValue = if (selected) activeBg else colors.outlineVariant,
        animationSpec = tween(150)
    )

    val shape = RoundedCornerShape(StudioTokens.RadiusElement)

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Non-interactive Status Badge (visually distinct from clickable buttons/chips).
 */
@Composable
fun StudioBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null
) {
    val shape = RoundedCornerShape(StudioTokens.RadiusInner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, shape)
                else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            letterSpacing = 0.4.sp
        )
    }
}

/**
 * Concentric Studio Card Container (RadiusContainer = 12dp, inner spacing = 12dp or 16dp).
 */
@Composable
fun StudioCard(
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    borderColor: Color? = null,
    padding: Dp = StudioTokens.SpaceMD,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = SingTheme.colors
    val shape = RoundedCornerShape(StudioTokens.RadiusContainer)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor ?: colors.surfaceContainerLow)
            .border(1.dp, borderColor ?: colors.outlineVariant, shape)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM),
        content = content
    )
}

/**
 * Overflow-safe Section Header using FlowRow so titles and right-side actions never crush on 360dp screens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioResponsiveHeaderRow(
    modifier: Modifier = Modifier,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
    ) {
        Box(modifier = Modifier.align(Alignment.CenterVertically)) {
            leading()
        }
        Box(modifier = Modifier.align(Alignment.CenterVertically)) {
            trailing()
        }
    }
}

/**
 * Unobstructed Material 3 Slider ensuring full thumb & touch-target clearance (>= 38dp).
 */
@Composable
fun StudioSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    accentColor: Color? = null,
    colors: SliderColors? = null
) {
    val singColors = SingTheme.colors
    val active = accentColor ?: singColors.accentPrimary
    val sliderColors = colors ?: SliderDefaults.colors(
        thumbColor = active,
        activeTrackColor = active,
        inactiveTrackColor = singColors.surfaceContainerHighest
    )

    Slider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        steps = steps,
        enabled = enabled,
        colors = sliderColors,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = StudioTokens.ControlHeightMD)
    )
}

/**
 * Accessible Theme Mode Switch for the Top Header (Dark Studio vs Cream Studio).
 */
@Composable
fun StudioThemeToggle(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = SingTheme.colors
    val shape = RoundedCornerShape(StudioTokens.RadiusElement)
    Row(
        modifier = modifier
            .heightIn(min = StudioTokens.ControlHeightSM)
            .widthIn(min = 36.dp)
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .clickable(
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true),
                onClick = onToggleTheme
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = if (isDarkTheme) "🌙" else "☀️",
            fontSize = 12.sp
        )
        if (!compact) {
            Text(
                text = if (isDarkTheme) "DARK" else "CREAM",
                color = colors.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
