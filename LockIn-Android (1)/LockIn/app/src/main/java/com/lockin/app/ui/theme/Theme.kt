package com.lockin.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val LockInDarkScheme = darkColorScheme(
    primary = FocusEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = FocusEmeraldDim,
    onPrimaryContainer = FocusEmerald,
    secondary = BankAmber,
    onSecondary = ObsidianBg,
    secondaryContainer = BankAmberDim,
    onSecondaryContainer = BankAmber,
    error = BlockCoral,
    onError = ObsidianBg,
    errorContainer = BlockCoralDim,
    onErrorContainer = BlockCoral,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SurfaceBorder
)

@Composable
fun LockInTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LockInDarkScheme,
        typography = LockInTypography,
        content = content
    )
}
