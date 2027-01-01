package com.lockin.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lockin.app.LockInApplication
import com.lockin.app.service.StudyTimerService
import com.lockin.app.ui.screens.BlockRulesScreen
import com.lockin.app.ui.screens.DashboardScreen
import com.lockin.app.ui.screens.SettingsScreen
import com.lockin.app.ui.screens.StudyTimerScreen
import com.lockin.app.ui.theme.FocusEmerald
import com.lockin.app.ui.theme.FocusEmeraldDim
import com.lockin.app.ui.theme.ObsidianBg
import com.lockin.app.ui.theme.SurfaceDark
import com.lockin.app.ui.theme.TextMuted
import com.lockin.app.ui.theme.TextPrimary
import com.lockin.app.util.AccessibilityUtils
import kotlinx.coroutines.launch

enum class LockInRoute(val route: String, val label: String, val icon: ImageVector) {
    HOME("home", "Home", Icons.Rounded.Home),
    STUDY("study", "Study", Icons.Rounded.Timer),
    RULES("rules", "Rules", Icons.Rounded.Shield),
    SETTINGS("settings", "Settings", Icons.Rounded.Settings)
}

@Composable
fun LockInApp(initialRoute: String? = null) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val repository = remember { LockInApplication.instance.repository }

    val state by repository.state.collectAsState()
    val timerState by StudyTimerService.timerState.collectAsState()

    var isAccessibilityEnabled by remember {
        mutableStateOf(AccessibilityUtils.isAccessibilityServiceEnabled(context))
    }

    // Re-check AccessibilityService status whenever user returns from Settings.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAccessibilityEnabled = AccessibilityUtils.isAccessibilityServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val startDestination = initialRoute
        ?.takeIf { candidate -> LockInRoute.entries.any { it.route == candidate } }
        ?: LockInRoute.HOME.route

    Scaffold(
        containerColor = ObsidianBg,
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                LockInRoute.entries.forEach { dest ->
                    val selected = currentRoute == dest.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(imageVector = dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = FocusEmerald,
                            selectedTextColor = TextPrimary,
                            indicatorColor = FocusEmeraldDim,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(LockInRoute.HOME.route) {
                DashboardScreen(
                    state = state,
                    timerState = timerState,
                    isAccessibilityEnabled = isAccessibilityEnabled,
                    onOpenAccessibilitySettings = {
                        AccessibilityUtils.openAccessibilitySettings(context)
                    },
                    onNavigateToStudy = {
                        navController.navigate(LockInRoute.STUDY.route) {
                            launchSingleTop = true
                        }
                    },
                    onActivatePass = { seconds ->
                        scope.launch { repository.startUnlockPass(seconds) }
                    },
                    onEndPassAndRefund = {
                        scope.launch { repository.endUnlockPassAndRefundRemaining() }
                    }
                )
            }

            composable(LockInRoute.STUDY.route) {
                StudyTimerScreen(
                    studyToScrollRatio = state.strictSettings.studyToScrollRatio,
                    timerState = timerState,
                    onStartStudy = { minutes ->
                        StudyTimerService.start(context, minutes)
                    },
                    onGiveUpStudy = {
                        StudyTimerService.cancel(context)
                    },
                    onDismissBanner = {
                        StudyTimerService.clearBanner()
                    }
                )
            }

            composable(LockInRoute.RULES.route) {
                BlockRulesScreen(
                    rules = state.rules,
                    strictSettings = state.strictSettings,
                    onToggleRule = { target, enabled ->
                        scope.launch { repository.setBlockRule(target, enabled) }
                    }
                )
            }

            composable(LockInRoute.SETTINGS.route) {
                SettingsScreen(
                    strictSettings = state.strictSettings,
                    onUpdateRatio = { ratio ->
                        scope.launch { repository.updateStrictSettings(studyToScrollRatio = ratio) }
                    },
                    onUpdateCooldown = { seconds ->
                        scope.launch { repository.updateStrictSettings(cooldownSeconds = seconds) }
                    },
                    onUpdateRequirePhrase = { require ->
                        scope.launch {
                            repository.updateStrictSettings(requireConfirmationPhrase = require)
                        }
                    },
                    onOpenAccessibilitySettings = {
                        AccessibilityUtils.openAccessibilitySettings(context)
                    },
                    onOpenBatterySettings = {
                        AccessibilityUtils.openBatteryOptimizationSettings(context)
                    }
                )
            }
        }
    }
}
