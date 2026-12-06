package com.example.singwithme.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.singwithme.model.AppNavTab
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared Bottom Studio Navigation Bar:
 * - Clean 1dp top hairline divider (no 4-sided border clipping)
 * - 5 equal columns with >= 50dp touch height and single-line ellipsis safety
 * - Concentric 8dp tab pill inside full-bleed bar
 */
@Composable
fun StudioBottomNavBar(
    currentTab: AppNavTab,
    onTabSelected: (AppNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerLowest)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outlineVariant)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = StudioTokens.SpaceSM, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(StudioTokens.SpaceXS),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppNavTab.entries.filter { it.isPrimaryTab }.forEach { tab ->
                val isSelected = tab == currentTab

                val itemBgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.surfaceContainer else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )

                val itemBorderColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accentPrimary else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) colors.accentPrimary else colors.textMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium)
                )

                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(StudioTokens.RadiusElement))
                        .background(itemBgColor)
                        .border(1.dp, itemBorderColor, RoundedCornerShape(StudioTokens.RadiusElement))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(horizontal = 2.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        NavTabIcon(
                            tab = tab,
                            color = contentColor,
                            isSelected = isSelected,
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            text = tab.label.uppercase(),
                            color = contentColor,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = 0.3.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavTabIcon(
    tab: AppNavTab,
    color: Color,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (tab) {
            AppNavTab.STUDIO -> {
                val capsuleW = w * 0.32f
                val capsuleH = h * 0.44f
                val capsuleTop = h * 0.12f
                drawRoundRect(
                    color = color,
                    topLeft = Offset(cx - (capsuleW / 2f), capsuleTop),
                    size = Size(capsuleW, capsuleH),
                    cornerRadius = CornerRadius(capsuleW / 2f, capsuleW / 2f),
                    style = if (isSelected) Fill else Stroke(width = 1.8.dp.toPx())
                )
                val cradlePath = Path().apply {
                    arcTo(
                        rect = androidx.compose.ui.geometry.Rect(
                            left = cx - w * 0.28f,
                            top = h * 0.20f,
                            right = cx + w * 0.28f,
                            bottom = h * 0.68f
                        ),
                        startAngleDegrees = 0f,
                        sweepAngleDegrees = 180f,
                        forceMoveTo = true
                    )
                }
                drawPath(
                    path = cradlePath,
                    color = color,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawLine(
                    color = color,
                    start = Offset(cx, h * 0.68f),
                    end = Offset(cx, h * 0.88f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color,
                    start = Offset(cx - w * 0.20f, h * 0.88f),
                    end = Offset(cx + w * 0.20f, h * 0.88f),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            AppNavTab.TRACKS -> {
                val noteHeadRadius = w * 0.18f
                val noteHeadY = h * 0.72f
                val noteHeadX = cx - w * 0.08f
                drawCircle(
                    color = color,
                    radius = noteHeadRadius,
                    center = Offset(noteHeadX, noteHeadY)
                )
                val stemX = noteHeadX + noteHeadRadius * 0.8f
                drawLine(
                    color = color,
                    start = Offset(stemX, noteHeadY),
                    end = Offset(stemX, h * 0.18f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val flagPath = Path().apply {
                    moveTo(stemX, h * 0.18f)
                    cubicTo(
                        stemX + w * 0.22f, h * 0.22f,
                        stemX + w * 0.26f, h * 0.40f,
                        stemX + w * 0.10f, h * 0.52f
                    )
                }
                drawPath(
                    path = flagPath,
                    color = color,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            AppNavTab.TRAINER -> {
                drawCircle(
                    color = color,
                    radius = w * 0.38f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = color,
                    radius = w * 0.18f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = color,
                    radius = if (isSelected) w * 0.08f else w * 0.06f,
                    center = Offset(cx, cy),
                    style = Fill
                )
            }
            AppNavTab.RECORDS -> {
                drawCircle(
                    color = color,
                    radius = w * 0.38f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.8.dp.toPx())
                )
                drawCircle(
                    color = color,
                    radius = w * 0.20f,
                    center = Offset(cx, cy),
                    style = Fill
                )
            }
            AppNavTab.SETTINGS -> {
                val outerR = w * 0.38f
                val innerR = w * 0.18f
                val numTeeth = 6
                val gearPath = Path()
                for (i in 0 until numTeeth * 2) {
                    val angle = (i * PI / numTeeth).toFloat()
                    val r = if (i % 2 == 0) outerR else outerR * 0.80f
                    val px = cx + r * cos(angle)
                    val py = cy + r * sin(angle)
                    if (i == 0) gearPath.moveTo(px, py) else gearPath.lineTo(px, py)
                }
                gearPath.close()
                drawPath(
                    path = gearPath,
                    color = color,
                    style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = color,
                    radius = innerR,
                    center = Offset(cx, cy),
                    style = if (isSelected) Fill else Stroke(width = 1.5.dp.toPx())
                )
            }
            else -> {
                drawCircle(
                    color = color,
                    radius = w * 0.25f,
                    center = Offset(cx, cy),
                    style = if (isSelected) Fill else Stroke(width = 1.5.dp.toPx())
                )
            }
        }
    }
}
