package com.example.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.CreamText
import com.example.ui.theme.DimMistText
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MistText
import com.example.ui.theme.SagePrimary

enum class WindowWidthClass {
    COMPACT,  // Phones portrait (< 600.dp)
    MEDIUM,   // Foldables / small tablets (600.dp .. 839.dp)
    EXPANDED  // Tablets / desktops (>= 840.dp)
}

/**
 * Pure window-size classification utilities so adaptive behavior is deterministic and unit-testable.
 */
object AdaptiveWindowLayout {
    const val MEDIUM_MIN_WIDTH_DP = 600f
    const val EXPANDED_MIN_WIDTH_DP = 840f

    fun classifyWidth(widthDp: Float): WindowWidthClass = when {
        widthDp >= EXPANDED_MIN_WIDTH_DP -> WindowWidthClass.EXPANDED
        widthDp >= MEDIUM_MIN_WIDTH_DP -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.COMPACT
    }

    fun usesNavigationRail(widthClass: WindowWidthClass): Boolean =
        widthClass != WindowWidthClass.COMPACT

    fun usesSupportingPane(widthClass: WindowWidthClass): Boolean =
        widthClass == WindowWidthClass.EXPANDED

    fun supportingPaneWidthDp(availableWidthDp: Float): Float {
        if (availableWidthDp < EXPANDED_MIN_WIDTH_DP) return 0f
        return (availableWidthDp * 0.40f).coerceIn(380f, 460f)
    }
}

enum class RailDestination {
    CHAT,
    NOTEBOOK,
    REFUGE,
    SETTINGS
}

/**
 * Calm editorial NavigationRail rendered on Medium and Expanded viewports (foldables/tablets).
 * Uses subtle hairline separation and generous 48.dp+ touch targets instead of heavy card chrome.
 */
@Composable
fun RemansoNavigationRail(
    activeDestination: RailDestination,
    isPinEnabled: Boolean,
    isAudioPlaying: Boolean,
    onSelectChat: () -> Unit,
    onOpenNotebook: () -> Unit,
    onOpenRefuge: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSigh: () -> Unit,
    onOpenSearch: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier,
    railWidth: Dp = 76.dp
) {
    val labelChat = stringResource(R.string.rail_chat)
    val labelNotebook = stringResource(R.string.panel_tab_notebook)
    val labelRefuge = stringResource(R.string.panel_tab_refuge)
    val labelSettings = stringResource(R.string.panel_tab_settings)
    val labelSigh = stringResource(R.string.rail_sigh)
    val labelSearch = stringResource(R.string.rail_search)
    val labelLock = stringResource(R.string.rail_lock)

    Box(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(MidnightDeep.copy(alpha = 0.52f))
            .testTag("adaptive_navigation_rail")
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Subtle breathing dot brand mark
            Box(
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(AmberAccent.copy(alpha = 0.85f))
            )

            RailItem(
                icon = Icons.Rounded.Waves,
                label = labelChat,
                isSelected = activeDestination == RailDestination.CHAT,
                accentColor = AmberAccent,
                testTag = "rail_chat_btn",
                onClick = onSelectChat
            )
            RailItem(
                icon = Icons.Rounded.AutoStories,
                label = labelNotebook,
                isSelected = activeDestination == RailDestination.NOTEBOOK,
                accentColor = AmberAccent,
                testTag = "rail_notebook_btn",
                onClick = onOpenNotebook
            )
            RailItem(
                icon = Icons.Rounded.MusicNote,
                label = labelRefuge,
                isSelected = activeDestination == RailDestination.REFUGE,
                accentColor = if (isAudioPlaying) AmberAccent else SagePrimary,
                showPulseDot = isAudioPlaying,
                testTag = "rail_refuge_btn",
                onClick = onOpenRefuge
            )
            RailItem(
                icon = Icons.Rounded.Tune,
                label = labelSettings,
                isSelected = activeDestination == RailDestination.SETTINGS,
                accentColor = AmberAccent,
                testTag = "rail_settings_btn",
                onClick = onOpenSettings
            )

            Spacer(modifier = Modifier.weight(1f))

            RailActionButton(
                icon = Icons.Rounded.Search,
                contentDesc = labelSearch,
                tint = MistText.copy(alpha = 0.85f),
                testTag = "rail_search_btn",
                onClick = onOpenSearch
            )
            RailItem(
                icon = Icons.Rounded.Waves,
                label = labelSigh,
                isSelected = false,
                accentColor = SagePrimary,
                iconTintOverride = SagePrimary,
                testTag = "rail_sigh_btn",
                onClick = onOpenSigh
            )
            if (isPinEnabled) {
                RailActionButton(
                    icon = Icons.Rounded.Lock,
                    contentDesc = labelLock,
                    tint = AmberAccent.copy(alpha = 0.85f),
                    testTag = "rail_lock_btn",
                    onClick = onLockNow
                )
            }
        }

        // Right whisper-thin hairline divider
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(0.8.dp)
                .background(MidnightBorder.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun RailItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    accentColor: Color,
    testTag: String,
    showPulseDot: Boolean = false,
    iconTintOverride: Color? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) accentColor.copy(alpha = 0.14f) else Color.Transparent)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTintOverride ?: if (isSelected) accentColor else MistText.copy(alpha = 0.78f),
                modifier = Modifier.size(21.dp)
            )
            if (showPulseDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AmberAccent)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (isSelected) CreamText else DimMistText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}
