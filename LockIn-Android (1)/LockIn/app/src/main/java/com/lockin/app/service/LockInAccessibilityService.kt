package com.lockin.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.PowerManager
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import com.lockin.app.LockInApplication
import com.lockin.app.detector.AppDetector
import com.lockin.app.detector.InstagramDetector
import com.lockin.app.detector.TikTokDetector
import com.lockin.app.detector.YouTubeDetector
import com.lockin.app.ui.BlockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Monitors foreground windows for Instagram, TikTok, and YouTube.
 *
 * Enforcement behavior ("kinda strict"):
 * - When a blocked feed/app is detected and no unlock pass is active:
 *   navigates back (`GLOBAL_ACTION_BACK`) and displays [BlockActivity].
 * - When an unlock pass IS active:
 *   allows access and deducts 1 second per second ONLY while actively using
 *   a blocked feed/app. Leaving the app or locking the screen pauses deduction.
 */
class LockInAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val detectors: List<AppDetector> = listOf(
        InstagramDetector,
        TikTokDetector,
        YouTubeDetector
    )

    private var lastBlockTimestampMs: Long = 0L
    private var activeBlockedTargetName: String? = null
    private var activeBlockedPackage: String? = null
    private var passTickerJob: Job? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onDestroy() {
        isConnected = false
        stopPassTicker()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onInterrupt() {
        stopPassTicker()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val packageName = event.packageName?.toString() ?: return
        val repository = LockInApplication.instance.repository

        // Ignore LockIn's own windows so the block screen never loops on itself.
        if (packageName == this.packageName) {
            stopPassTicker()
            return
        }

        val matchingDetector = detectors.firstOrNull { packageName in it.supportedPackages }
        if (matchingDetector == null) {
            // User moved away to a non-monitored app (home screen, messaging, study app, etc.).
            stopPassTicker()
            return
        }

        val state = repository.state.value
        val result = matchingDetector.detect(
            packageName = packageName,
            className = event.className?.toString(),
            root = rootInActiveWindow,
            rules = state.rules
        )

        if (result == null) {
            // User is inside a monitored app (e.g., YouTube Subscriptions or IG DMs) that is NOT blocked.
            stopPassTicker()
            return
        }

        // A blocked target is currently on screen!
        if (state.unlockPass.isActive && state.unlockPass.remainingSeconds > 0L) {
            startPassTicker(
                packageName = packageName,
                targetDisplayName = "${result.matchedTarget.appName} • ${result.matchedTarget.title}"
            )
            return
        }

        // No active unlock pass -> enforce block immediately with short debounce.
        stopPassTicker()
        val now = SystemClock.elapsedRealtime()
        if (now - lastBlockTimestampMs < BLOCK_DEBOUNCE_MS) return
        lastBlockTimestampMs = now

        if (result.shouldNavigateBack) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }

        val blockIntent = Intent(this, BlockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(BlockActivity.EXTRA_APP_NAME, result.matchedTarget.appName)
            putExtra(BlockActivity.EXTRA_RULE_TITLE, result.matchedTarget.title)
            putExtra(BlockActivity.EXTRA_REASON, result.reason)
        }
        startActivity(blockIntent)
    }

    private fun startPassTicker(packageName: String, targetDisplayName: String) {
        activeBlockedPackage = packageName
        activeBlockedTargetName = targetDisplayName
        if (passTickerJob?.isActive == true) return

        val repository = LockInApplication.instance.repository
        passTickerJob = serviceScope.launch {
            while (isActive) {
                if (!isScreenInteractive()) {
                    repository.setConsumingStatus(false, null)
                    delay(1000L)
                    continue
                }

                val label = activeBlockedTargetName ?: "Blocked feed"
                val stillValid = repository.consumeUnlockPassSecond(label)
                if (!stillValid) {
                    // Pass expired right while scrolling -> immediately enforce block!
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    val blockIntent = Intent(
                        this@LockInAccessibilityService,
                        BlockActivity::class.java
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        putExtra(BlockActivity.EXTRA_APP_NAME, label.substringBefore(" •"))
                        putExtra(BlockActivity.EXTRA_RULE_TITLE, label.substringAfter(" •", "Scroll Feed"))
                        putExtra(BlockActivity.EXTRA_REASON, "Your unlock pass has expired.")
                    }
                    startActivity(blockIntent)
                    stopPassTicker()
                    break
                }
                delay(1000L)
            }
        }
    }

    private fun stopPassTicker() {
        passTickerJob?.cancel()
        passTickerJob = null
        activeBlockedPackage = null
        activeBlockedTargetName = null
        LockInApplication.instance.repository.setConsumingStatus(false, null)
    }

    private fun isScreenInteractive(): Boolean {
        val powerManager = getSystemService(PowerManager::class.java) ?: return true
        return powerManager.isInteractive
    }

    companion object {
        private const val BLOCK_DEBOUNCE_MS = 900L

        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
