package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BrowserProfile
import com.example.ui.theme.FeatherDimensions
import com.example.ui.theme.FeatherShapes
import com.example.ui.theme.PrivateModePurple
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*


@Composable
fun BrowserBottomBar(
    canGoBack: Bool,
    canGoForward: Bool,
    tabCount: Int,
    onGoBack: Do,
    onGoForward: Do,
    onGoHome: Do,
    onOpenTabs: Do,
    onOpenMenu: Do,
    modifier: Mod = Mod,
    isPrivateMode: Bool = no,
    currentProfile: BrowserProfile? = null,
    onOpenProfiles: (() -> Unit)? = null,
    onNextProfile: (() -> Unit)? = null,
    onPrevProfile: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current

    val profileColor = if (isPrivateMode) {
        PrivateModePurple
    } else {
        try {
            Color(android.graphics.Color.parseColor(currentProfile?.colorHex ?: "#3B82F6"))
        } catch (e: Exception) {
            MaterialTheme.colorScheme.primary
        }
    }

    Box(
        modifier
            .maxW()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .space(16, 6),
        contentAlignment = Alignment.Center
    ) {
        // Floating Ergonomic Command Dock Pill
        Surface(
            shape = FeatherShapes.FloatingDock,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            tonalElevation = 4.dp,
            shadowElevation = 8.dp,
            border = androidx.compose.foundation.BorderStroke(
                width = 1.dp,
                color = if (isPrivateMode) {
                    PrivateModePurple.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
                }
            ),
            modifier = Mod
                .maxW()
                .h(FeatherDimensions.BottomBarHeight)
                .shadow(
                    elevation = 10.dp,
                    shape = FeatherShapes.FloatingDock,
                    ambientColor = Color(0x33000000),
                    spotColor = Color(0x40000000)
                )
        ) {
            Row(
                modifier = Mod
                    .maxS()
                    .space(x = 10),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button with tactile feedback
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onGoBack()
                    },
                    enabled = canGoBack,
                    modifier = Mod
                        .s(42)
                        .testTag("bottom_back_button")
                ) {
                    Icon(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        color = if (canGoBack) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                        size = 20
                    )
                }

                // Forward Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onGoForward()
                    },
                    enabled = canGoForward,
                    modifier = Mod
                        .s(42)
                        .testTag("bottom_forward_button")
                ) {
                    Icon(
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        color = if (canGoForward) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                        size = 20
                    )
                }

                // Home Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onGoHome()
                    },
                    modifier = Mod.s(42)
                        .testTag("bottom_home_button")
                ) {
                    Icon(
                        icon = Icons.Default.Home,
                        color = MaterialTheme.colorScheme.onSurface,
                        size = 22
                    )
                }

                // Tabs Switcher Pill with Profile Color Pip Indicator
                Box(
                    Mod.s(44)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenTabs()
                        }
                        .testTag("bottom_tabs_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPrivateMode) PrivateModePurple.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = androidx.compose.foundation.BorderStroke(
                            1.5.dp,
                            if (isPrivateMode) PrivateModePurple.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        ),
                        modifier = Mod.defaultMinSize(minWidth = 28.dp, minHeight = 28.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Mod.space(6, 3)
                        ) {
                            Text(
                                text = "$tabCount",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPrivateMode) PrivateModePurple else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Profile signature dot indicator at top-right
                            if (!isPrivateMode && currentProfile != null) {
                                Box(
                                    Mod.s(6)
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-2).dp)
                                        .clip(CircleShape)
                                        .background(profileColor)
                                )
                            }
                        }
                    }
                }

                // Menu 3-dots Button
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenMenu()
                    },
                    modifier = Mod
                        .s(42)
                        .testTag("bottom_menu_button")
                ) {
                    Icon(
                        icon = Icons.Default.MoreVert,
                        color = MaterialTheme.colorScheme.onSurface,
                        size = 22
                    )
                }
            }
        }
    }
}
