package com.lockin.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lockin.app.data.BlockRulesState
import com.lockin.app.data.BlockTarget
import com.lockin.app.data.StrictSettings
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.components.StrictFrictionDialog
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.TextMuted
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary

@Composable
fun BlockRulesScreen(
    rules: BlockRulesState,
    strictSettings: StrictSettings,
    onToggleRule: (BlockTarget, Boolean) -> Unit
) {
    var pendingDisableTarget by remember { mutableStateOf<BlockTarget?>(null) }

    pendingDisableTarget?.let { target ->
        StrictFrictionDialog(
            actionTitle = "Disable ${target.appName} Block?",
            actionDescription = "Turning off \"${target.title}\" removes protection immediately.",
            cooldownSeconds = strictSettings.cooldownSeconds,
            requirePhrase = strictSettings.requireConfirmationPhrase,
            confirmationPhrase = strictSettings.confirmationPhrase,
            onConfirm = {
                onToggleRule(target, false)
                pendingDisableTarget = null
            },
            onDismiss = { pendingDisableTarget = null }
        )
    }

    val handleToggle: (BlockTarget, Boolean) -> Unit = { target, enable ->
        if (enable) {
            onToggleRule(target, true)
        } else {
            // Turning OFF any active block requires strict-mode friction!
            pendingDisableTarget = target
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Block Rules",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Enabling a block is instant. Disabling triggers your ${strictSettings.cooldownSeconds}s strict cooldown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            AppRuleGroupCard(
                appName = "Instagram",
                subtitle = "Reels, Explore, Stories, or entire app",
                targets = listOf(
                    BlockTarget.INSTAGRAM_REELS,
                    BlockTarget.INSTAGRAM_EXPLORE,
                    BlockTarget.INSTAGRAM_STORIES,
                    BlockTarget.INSTAGRAM_ENTIRE_APP
                ),
                rules = rules,
                initiallyExpanded = true,
                onToggle = handleToggle
            )
        }

        item {
            AppRuleGroupCard(
                appName = "TikTok",
                subtitle = "Entire app or For You feed only",
                targets = listOf(
                    BlockTarget.TIKTOK_ENTIRE_APP,
                    BlockTarget.TIKTOK_FOR_YOU
                ),
                rules = rules,
                initiallyExpanded = true,
                onToggle = handleToggle
            )
        }

        item {
            AppRuleGroupCard(
                appName = "YouTube",
                subtitle = "Shorts, Home feed, and Comments",
                targets = listOf(
                    BlockTarget.YOUTUBE_SHORTS,
                    BlockTarget.YOUTUBE_HOME_FEED,
                    BlockTarget.YOUTUBE_COMMENTS
                ),
                rules = rules,
                initiallyExpanded = true,
                onToggle = handleToggle
            )
        }
    }
}

@Composable
private fun AppRuleGroupCard(
    appName: String,
    subtitle: String,
    targets: List<BlockTarget>,
    rules: BlockRulesState,
    initiallyExpanded: Boolean,
    onToggle: (BlockTarget, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val activeCount = targets.count { rules.isEnabled(it) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    label = "$activeCount/${targets.size} ON",
                    accent = if (activeCount > 0) FocusEmerald else TextMuted,
                    background = if (activeCount > 0) FocusEmeraldDim else SurfaceBorder.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = TextSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column {
                    targets.forEachIndexed { index, target ->
                        HorizontalDivider(color = SurfaceBorder, thickness = 1.dp)
                        RuleToggleRow(
                            target = target,
                            checked = rules.isEnabled(target),
                            onCheckedChange = { onToggle(target, it) }
                        )
                        if (index == targets.lastIndex) {
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleToggleRow(
    target: BlockTarget,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.bodyLarge,
                color = TextPrimary
            )
            Text(
                text = target.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = FocusEmerald,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceBorder
            )
        )
    }
}
