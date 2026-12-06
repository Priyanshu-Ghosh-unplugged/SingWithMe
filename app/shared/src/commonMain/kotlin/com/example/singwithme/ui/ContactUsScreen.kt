package com.example.singwithme.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val CONTACT_EMAIL = "2006priyanshughosh@gmail.com"
private const val GITHUB_REPO_URL = "https://github.com/Priyanshu-Ghosh-unplugged/SingWithMe"
private const val APP_VERSION = "1.0.0"

@Composable
fun ContactUsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToFaq: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SingTheme.colors
    val uriHandler = LocalUriHandler.current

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
                    text = "VIEW FAQ",
                    onClick = onNavigateToFaq,
                    size = StudioButtonSize.MD,
                    variant = StudioButtonVariant.SECONDARY
                )
            }
        )

        // --- Screen Banner ---
        StudioCard(padding = StudioTokens.SpaceLG) {
            Text(
                text = "CONTACT & SUPPORT",
                color = colors.accentPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 0.6.sp
            )
            Text(
                text = "For technical support, bug reports, feature feedback, or project inquiries, reach out directly using the details below.",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }

        // --- Direct Contact & Project Details ---
        SelectionContainer {
            StudioCard(padding = StudioTokens.SpaceLG) {
                Text(
                    text = "DEVELOPER & PROJECT DETAILS",
                    style = StudioTokens.SectionTitleStyle,
                    color = colors.accentPrimary
                )

                // Email Card
                ContactDetailRow(
                    label = "EMAIL",
                    value = CONTACT_EMAIL,
                    description = "Direct inquiries, feedback, and technical support",
                    actionLabel = "SEND EMAIL",
                    onActionClick = {
                        runCatching { uriHandler.openUri("mailto:$CONTACT_EMAIL") }
                    }
                )

                // GitHub Card
                ContactDetailRow(
                    label = "GITHUB",
                    value = GITHUB_REPO_URL,
                    description = "Source code, documentation, and issue tracking",
                    actionLabel = "OPEN GITHUB",
                    onActionClick = {
                        runCatching { uriHandler.openUri(GITHUB_REPO_URL) }
                    }
                )

                // Version Card
                val versionShape = RoundedCornerShape(StudioTokens.RadiusElement)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(versionShape)
                        .background(colors.surfaceContainer)
                        .border(1.dp, colors.outlineVariant, versionShape)
                        .padding(StudioTokens.SpaceMD),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = StudioTokens.SpaceSM),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "VERSION",
                            color = colors.outline,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "SingWithMe v$APP_VERSION",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    StudioBadge(
                        text = APP_VERSION,
                        containerColor = colors.accentPrimary.copy(alpha = 0.14f),
                        contentColor = colors.accentPrimary,
                        borderColor = colors.accentPrimary.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactDetailRow(
    label: String,
    value: String,
    description: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val colors = SingTheme.colors
    val shape = RoundedCornerShape(StudioTokens.RadiusElement)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(StudioTokens.SpaceMD),
        verticalArrangement = Arrangement.spacedBy(StudioTokens.SpaceSM)
    ) {
        StudioResponsiveHeaderRow(
            leading = {
                Text(
                    text = label,
                    color = colors.outline,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
            },
            trailing = {
                StudioButton(
                    text = actionLabel,
                    onClick = onActionClick,
                    size = StudioButtonSize.SM,
                    variant = StudioButtonVariant.OUTLINE,
                    accentOverride = colors.accentPrimary
                )
            }
        )

        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 18.sp
        )

        Text(
            text = description,
            color = colors.textSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}
