package com.lockin.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lockin.app.ui.theme.BankAmber
import com.lockin.app.ui.theme.BankAmberDim
import com.lockin.app.ui.theme.BlockCoral
import com.lockin.app.ui.theme.BlockCoralDim
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceBorder
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.SurfaceElevated
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.ui.theme.TextSecondary
import com.lockin.app.util.TimeFormatters
import kotlinx.coroutines.delay

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    background: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = background,
        shape = RoundedCornerShape(999.dp)
    ) {
        Text(
            text = label,
            color = accent,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AccessibilityBanner(
    isEnabled: Boolean,
    activeRuleCount: Int,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isEnabled) SurfaceDark else BlockCoralDim
    val borderColor = if (isEnabled) FocusEmerald.copy(alpha = 0.35f) else BlockCoral.copy(alpha = 0.6f)
    val iconTint = if (isEnabled) FocusEmerald else BlockCoral

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isEnabled) FocusEmeraldDim else BlockCoral.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isEnabled) Icons.Rounded.Shield else Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnabled) "Protection Active" else "Accessibility Required",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isEnabled) {
                        "$activeRuleCount active blocking rule${if (activeRuleCount == 1) "" else "s"} guarding your feeds."
                    } else {
                        "Enable LockIn Focus Guard in Settings so it can intercept Reels, TikTok, and Shorts."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            if (!isEnabled) {
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlockCoral,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Enable")
                }
            }
        }
    }
}

/**
 * Friction dialog enforced whenever the user tries to turn off an active block rule
 * or relax strict mode settings. Requires waiting out the cooldown timer and
 * (optionally) typing the confirmation phrase verbatim.
 */
@Composable
fun StrictFrictionDialog(
    actionTitle: String,
    actionDescription: String,
    cooldownSeconds: Int,
    requirePhrase: Boolean,
    confirmationPhrase: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var secondsLeft by remember(cooldownSeconds) { mutableIntStateOf(cooldownSeconds.coerceAtLeast(1)) }
    var typedPhrase by remember { mutableStateOf("") }

    LaunchedEffect(cooldownSeconds) {
        secondsLeft = cooldownSeconds.coerceAtLeast(1)
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    val cooldownComplete = secondsLeft <= 0
    val phraseMatches = !requirePhrase ||
        typedPhrase.trim().equals(confirmationPhrase.trim(), ignoreCase = true)
    val canConfirm = cooldownComplete && phraseMatches

    val progress = if (cooldownSeconds > 0) {
        (cooldownSeconds - secondsLeft).toFloat() / cooldownSeconds.toFloat()
    } else 1f

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = BankAmber
            )
        },
        title = {
            Text(
                text = actionTitle,
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = actionDescription,
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceDark)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (cooldownComplete) "Cooldown complete" else "Pause & reconsider",
                            color = if (cooldownComplete) FocusEmerald else BankAmber,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = if (cooldownComplete) "Ready" else "${secondsLeft}s",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = if (cooldownComplete) FocusEmerald else BankAmber,
                        trackColor = SurfaceBorder
                    )
                }

                if (requirePhrase) {
                    Text(
                        text = "Type this phrase to confirm:",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        color = BankAmberDim,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = confirmationPhrase,
                            color = BankAmber,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedTextField(
                        value = typedPhrase,
                        onValueChange = { typedPhrase = it },
                        placeholder = { Text("Enter confirmation phrase") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FocusEmerald,
                            unfocusedBorderColor = SurfaceBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = BlockCoral,
                    contentColor = ObsidianBg,
                    disabledContainerColor = SurfaceBorder,
                    disabledContentColor = TextSecondary
                )
            ) {
                Text(if (cooldownComplete) "Confirm Change" else "Wait ${secondsLeft}s")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Stay Locked In", color = FocusEmerald)
            }
        }
    )
}

@Composable
fun ActivateUnlockPassDialog(
    bankedSeconds: Long,
    onActivate: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val presetMinutes = listOf(2, 5, 10).filter { it * 60L <= bankedSeconds }
    val allRemainingLabel = TimeFormatters.formatDurationShort(bankedSeconds)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Text(
                text = "Activate Scroll Pass",
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "You have $allRemainingLabel banked. Your pass counts down only while you are actively viewing a blocked feed or app.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                presetMinutes.forEach { mins ->
                    OutlinedButton(
                        onClick = { onActivate(mins * 60L) },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BankAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Use $mins min pass", color = BankAmber)
                    }
                }
                Button(
                    onClick = { onActivate(bankedSeconds) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BankAmber,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Use all ($allRemainingLabel)")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
