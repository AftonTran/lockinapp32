package com.lockin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.lockin.app.data.StrictSettings
import com.lockin.app.ui.components.StrictFrictionDialog
import com.lockin.app.ui.theme.BankAmber
import com.lockin.app.ui.theme.BankAmberDim
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.TextMuted
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strictSettings: StrictSettings,
    onUpdateRatio: (Int) -> Unit,
    onUpdateCooldown: (Int) -> Unit,
    onUpdateRequirePhrase: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenBatterySettings: () -> Unit
) {
    var pendingRelaxAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    pendingRelaxAction?.let { (label, action) ->
        StrictFrictionDialog(
            actionTitle = "Relax Strict Setting?",
            actionDescription = label,
            cooldownSeconds = strictSettings.cooldownSeconds,
            requirePhrase = strictSettings.requireConfirmationPhrase,
            confirmationPhrase = strictSettings.confirmationPhrase,
            onConfirm = {
                action()
                pendingRelaxAction = null
            },
            onDismiss = { pendingRelaxAction = null }
        )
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
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Tune your exchange rate, friction strength, and setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Study-to-scroll exchange rate
        item {
            SettingsCard(
                title = "Study-to-Scroll Exchange Rate",
                description = "25 min study currently earns ${25 / strictSettings.studyToScrollRatio} min ${(25 * 60 / strictSettings.studyToScrollRatio) % 60}s scroll."
            ) {
                val ratios = listOf(2, 3, 5, 10, 15)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ratios.forEach { ratio ->
                        FilterChip(
                            selected = strictSettings.studyToScrollRatio == ratio,
                            onClick = {
                                if (ratio < strictSettings.studyToScrollRatio) {
                                    pendingRelaxAction = Pair(
                                        "Lowering the exchange rate from ${strictSettings.studyToScrollRatio}:1 to $ratio:1 makes scroll time easier to earn."
                                    ) { onUpdateRatio(ratio) }
                                } else {
                                    onUpdateRatio(ratio)
                                }
                            },
                            label = { Text("${ratio}m : 1m") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BankAmberDim,
                                selectedLabelColor = BankAmber,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = strictSettings.studyToScrollRatio == ratio,
                                borderColor = SurfaceBorder,
                                selectedBorderColor = BankAmber
                            )
                        )
                    }
                }
            }
        }

        // Strict cooldown duration
        item {
            SettingsCard(
                title = "Strict Mode Cooldown",
                description = "Wait timer required before disabling any active block rule or relaxing strict settings."
            ) {
                val cooldowns = listOf(15, 30, 60, 90, 120)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cooldowns.forEach { secs ->
                        FilterChip(
                            selected = strictSettings.cooldownSeconds == secs,
                            onClick = {
                                if (secs < strictSettings.cooldownSeconds) {
                                    pendingRelaxAction = Pair(
                                        "Shortening the cooldown from ${strictSettings.cooldownSeconds}s to ${secs}s reduces friction."
                                    ) { onUpdateCooldown(secs) }
                                } else {
                                    onUpdateCooldown(secs)
                                }
                            },
                            label = { Text("${secs}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FocusEmeraldDim,
                                selectedLabelColor = FocusEmerald,
                                containerColor = ObsidianBg,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = strictSettings.cooldownSeconds == secs,
                                borderColor = SurfaceBorder,
                                selectedBorderColor = FocusEmerald
                            )
                        )
                    }
                }
            }
        }

        // Confirmation phrase toggle
        item {
            SettingsCard(
                title = "Require Confirmation Phrase",
                description = "Phrase: \"${strictSettings.confirmationPhrase}\""
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strictSettings.requireConfirmationPhrase) "Enabled" else "Disabled",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary
                    )
                    Switch(
                        checked = strictSettings.requireConfirmationPhrase,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                onUpdateRequirePhrase(true)
                            } else {
                                pendingRelaxAction = Pair(
                                    "Turning off the confirmation phrase makes bypassing blocks easier."
                                ) { onUpdateRequirePhrase(false) }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = FocusEmerald,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = SurfaceBorder
                        )
                    )
                }
            }
        }

        // Setup guide card
        item {
            SettingsCard(
                title = "Phone Setup Instructions",
                description = "Complete these two steps so LockIn works reliably in the background."
            ) {
                Text(
                    text = "1. Open Accessibility Settings → Installed apps → LockIn Focus Guard → Turn ON.\n" +
                        "2. On Android 13+, if restricted: App Info → ⋮ (top right) → Allow restricted settings.\n" +
                        "3. Set battery usage to Unrestricted so Android doesn't kill the timer or blocker.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onOpenAccessibilitySettings,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Open Accessibility Settings")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenBatterySettings,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, SurfaceBorder),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Battery Optimization Settings", color = TextPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tip: App UI view IDs can change after updates. Edit InstagramDetector.kt, TikTokDetector.kt, or YouTubeDetector.kt if a feed stops triggering.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
