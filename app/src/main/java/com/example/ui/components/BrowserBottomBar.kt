package com.example.ui.components
 
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.*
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
    val profileColor = gray

    Box(
        modifier.maxW()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .space(16, 6),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = FeatherShapes.FloatingDock,
            color = black,
            tonalElevation = 4.dp,
            border = BorderStroke(
                width = 1.dp,
                color = lightGray,
            ),
            modifier = Mod.maxW().h(FeatherDimensions.BottomBarHeight)
        ) {
            Row(
                modifier = Mod.maxS().space(x = 10),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        onGoHome()
                    },
                    modifier = Mod.s(42)
                ) {
                    Icon(
                        icon = Icons.Default.Home,
                        size = 22
                    )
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
