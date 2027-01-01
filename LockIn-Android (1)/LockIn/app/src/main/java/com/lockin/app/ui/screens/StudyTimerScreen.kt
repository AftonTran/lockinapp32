package com.lockin.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lockin.app.data.StudyTimerState
import com.lockin.app.ui.theme.BankAmber
import com.lockin.app.ui.theme.BankAmberDim
import com.lockin.app.ui.theme.BlockCoral
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.SurfaceElevated
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary
import com.lockin.app.util.TimeFormatters

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudyTimerScreen(
    studyToScrollRatio: Int,
    timerState: StudyTimerState,
    onStartStudy: (Int) -> Unit,
    onGiveUpStudy: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val presets = listOf(15, 25, 45, 60)
    var selectedMinutes by remember { mutableIntStateOf(25) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showGiveUpDialog by remember { mutableStateOf(false) }

    val activePlannedSeconds = if (timerState.isRunning) {
        timerState.plannedDurationSeconds.coerceAtLeast(1L)
    } else {
        (selectedMinutes * 60L).coerceAtLeast(1L)
    }
    val displaySeconds = if (timerState.isRunning) {
        timerState.remainingSeconds
    } else {
        selectedMinutes * 60L
    }
    val previewEarnedSeconds = if (timerState.isRunning) {
        timerState.potentialEarnedScrollSeconds
    } else {
        (selectedMinutes * 60L) / studyToScrollRatio.coerceAtLeast(1)
    }

    val rawProgress = if (timerState.isRunning) {
        1f - (timerState.remainingSeconds.toFloat() / activePlannedSeconds.toFloat())
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "timer_progress"
    )

    if (showCustomDialog) {
        var input by remember { mutableStateOf(selectedMinutes.toString()) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Custom Duration", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 3) input = it.filter(Char::isDigit) },
                    label = { Text("Minutes (1–240)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FocusEmerald,
                        unfocusedBorderColor = SurfaceBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = input.toIntOrNull()?.coerceIn(1, 240) ?: 25
                        selectedMinutes = parsed
                        showCustomDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FocusEmerald,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showGiveUpDialog) {
        AlertDialog(
            onDismissRequest = { showGiveUpDialog = false },
            containerColor = SurfaceElevated,
            title = { Text("Give up this session?", color = TextPrimary) },
            text = {
                Text(
                    text = "Ending early forfeits the +${TimeFormatters.formatDurationShort(previewEarnedSeconds)} of unearned scroll time for this session.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGiveUpDialog = false
                        onGiveUpStudy()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlockCoral,
                        contentColor = ObsidianBg
                    )
                ) {
                    Text("Forfeit & Stop")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGiveUpDialog = false }) {
                    Text("Keep Studying", color = FocusEmerald)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Study Timer",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Runs reliably in the background with a live notification.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        if (timerState.lastCompletedBanner != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (timerState.lastCompletedBanner.contains("complete", ignoreCase = true)) {
                    FocusEmeraldDim
                } else {
                    SurfaceElevated
                },
                shape = RoundedCornerShape(14.dp),
                onClick = onDismissBanner
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timerState.lastCompletedBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Circular Countdown Ring
        Box(
            modifier = Modifier.size(250.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = SurfaceBorder,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (timerState.isRunning) FocusEmerald else FocusEmerald.copy(alpha = 0.45f),
                    startAngle = -90f,
                    sweepAngle = if (timerState.isRunning) 360f * animatedProgress else 360f * 0.04f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = TimeFormatters.formatClock(displaySeconds),
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (timerState.isRunning) "LOCKED IN" else "READY",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (timerState.isRunning) FocusEmerald else TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Live Earned Time Preview
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BankAmberDim),
            border = BorderStroke(1.dp, BankAmber.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Scroll Time You'll Earn",
                        style = MaterialTheme.typography.labelMedium,
                        color = BankAmber.copy(alpha = 0.85f)
                    )
                    Text(
                        text = "Rate: ${studyToScrollRatio}m study = 1m scroll",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Text(
                    text = "+${TimeFormatters.formatDurationShort(previewEarnedSeconds)}",
                    style = MaterialTheme.typography.titleLarge,
                    color = BankAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Duration chips
        if (!timerState.isRunning) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { mins ->
                    FilterChip(
                        selected = selectedMinutes == mins,
                        onClick = { selectedMinutes = mins },
                        label = { Text("${mins}m") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FocusEmeraldDim,
                            selectedLabelColor = FocusEmerald,
                            containerColor = SurfaceDark,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedMinutes == mins,
                            borderColor = SurfaceBorder,
                            selectedBorderColor = FocusEmerald
                        )
                    )
                }
                FilterChip(
                    selected = selectedMinutes !in presets,
                    onClick = { showCustomDialog = true },
                    label = {
                        Text(if (selectedMinutes !in presets) "${selectedMinutes}m (Custom)" else "Custom")
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FocusEmeraldDim,
                        selectedLabelColor = FocusEmerald,
                        containerColor = SurfaceDark,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selectedMinutes !in presets,
                        borderColor = SurfaceBorder,
                        selectedBorderColor = FocusEmerald
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (timerState.isRunning) {
            OutlinedButton(
                onClick = { showGiveUpDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BlockCoral.copy(alpha = 0.7f))
            ) {
                Text(
                    text = "Give Up (Forfeit Credit)",
                    style = MaterialTheme.typography.labelLarge,
                    color = BlockCoral
                )
            }
        } else {
            Button(
                onClick = { onStartStudy(selectedMinutes) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = FocusEmerald,
                    contentColor = ObsidianBg
                )
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start ${selectedMinutes}m Study Session",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
