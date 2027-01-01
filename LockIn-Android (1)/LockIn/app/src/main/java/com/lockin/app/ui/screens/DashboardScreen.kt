package com.lockin.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockin.app.data.LockInState
import com.lockin.app.data.StudySessionRecord
import com.lockin.app.data.StudyTimerState
import com.lockin.app.ui.components.AccessibilityBanner
import com.lockin.app.ui.components.ActivateUnlockPassDialog
import com.lockin.app.ui.components.StatusPill
import com.lockin.app.ui.theme.BankAmber
import com.lockin.app.ui.theme.BankAmberDim
import com.lockin.app.ui.theme.BlockCoral
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.SurfaceElevated
import com.lockin.app.ui.theme.TextMuted
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary
import com.lockin.app.util.TimeFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    state: LockInState,
    timerState: StudyTimerState,
    isAccessibilityEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onNavigateToStudy: () -> Unit,
    onActivatePass: (Long) -> Unit,
    onEndPassAndRefund: () -> Unit
) {
    var showPassDialog by remember { mutableStateOf(false) }

    if (showPassDialog) {
        ActivateUnlockPassDialog(
            bankedSeconds = state.bankedScrollSeconds,
            onActivate = { seconds ->
                showPassDialog = false
                onActivatePass(seconds)
            },
            onDismiss = { showPassDialog = false }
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
                    text = "LockIn",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary
                )
                Text(
                    text = "Earn your scroll. Protect your attention.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        item {
            AccessibilityBanner(
                isEnabled = isAccessibilityEnabled,
                activeRuleCount = state.rules.activeRuleCount(),
                onOpenSettings = onOpenAccessibilitySettings
            )
        }

        // Banked scroll time hero card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                border = BorderStroke(1.dp, SurfaceBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TIME BANK",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        StatusPill(
                            label = "${state.strictSettings.studyToScrollRatio}m study = 1m scroll",
                            accent = BankAmber,
                            background = BankAmberDim
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = TimeFormatters.formatDurationShort(state.bankedScrollSeconds),
                        style = MaterialTheme.typography.displaySmall,
                        color = if (state.bankedScrollSeconds > 0L) BankAmber else TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (state.bankedScrollSeconds > 0L) {
                            "Available to spend on short unlock passes."
                        } else {
                            "Bank is empty — blocked feeds stay locked until you study."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    if (state.unlockPass.isActive) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BankAmberDim)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Unlock Pass Active",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = BankAmber
                                )
                                Text(
                                    text = if (state.unlockPass.isCurrentlyConsuming) {
                                        "Counting down on ${state.unlockPass.activeTargetName ?: "feed"}"
                                    } else {
                                        "Paused — only drains while scrolling"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = TimeFormatters.formatClock(state.unlockPass.remainingSeconds),
                                style = MaterialTheme.typography.titleLarge,
                                color = BankAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onEndPassAndRefund,
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, SurfaceBorder),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Pause & Refund Remaining to Bank", color = TextPrimary)
                        }
                    } else if (state.bankedScrollSeconds > 0L) {
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = { showPassDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, BankAmber.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = BankAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Activate Unlock Pass", color = BankAmber)
                        }
                    }
                }
            }
        }

        // Today's stats row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Schedule,
                    iconTint = FocusEmerald,
                    label = "Today",
                    value = "${state.todayStudiedMinutes} min",
                    sublabel = "focused study"
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.LocalFireDepartment,
                    iconTint = BankAmber,
                    label = "Streak",
                    value = "${state.studyStreakDays} day${if (state.studyStreakDays == 1) "" else "s"}",
                    sublabel = if (state.isTodayStudied) "kept today" else "study to extend"
                )
            }
        }

        // Primary CTA
        item {
            Button(
                onClick = onNavigateToStudy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(
                    imageVector = if (timerState.isRunning) Icons.Rounded.Timer else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (timerState.isRunning) {
                        "Studying • ${TimeFormatters.formatClock(timerState.remainingSeconds)} left"
                    } else {
                        "Start Studying"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Recent session history
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Recent Sessions",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }

        if (state.sessionHistory.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                    border = BorderStroke(1.dp, SurfaceBorder)
                ) {
                    Text(
                        text = "No study sessions logged yet. Complete your first session to start banking scroll time.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(state.sessionHistory.take(5), key = { it.id }) { record ->
                HistoryRow(record)
            }
        }
    }
}

@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    label: String,
    value: String,
    sublabel: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        border = BorderStroke(1.dp, SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun HistoryRow(record: StudySessionRecord) {
    val formatter = remember { SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceElevated)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${record.durationMinutes} min study session",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = formatter.format(Date(record.completedAtEpochMillis)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
            if (record.completed) {
                StatusPill(
                    label = "+${TimeFormatters.formatDurationShort(record.earnedScrollSeconds)}",
                    accent = FocusEmerald,
                    background = FocusEmeraldDim
                )
            } else {
                StatusPill(
                    label = "Forfeited",
                    accent = BlockCoral,
                    background = BlockCoral.copy(alpha = 0.16f)
                )
            }
        }
    }
}
