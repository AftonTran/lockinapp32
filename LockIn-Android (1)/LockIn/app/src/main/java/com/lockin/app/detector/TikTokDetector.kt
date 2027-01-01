package com.lockin.app.detector

import android.view.accessibility.AccessibilityNodeInfo
import com.lockin.app.data.BlockRulesState
import com.lockin.app.data.BlockTarget

/**
 * Selector heuristics for TikTok (`com.zhiliaoapp.musically` / `com.ss.android.ugc.trill`).
 *
 * Updating selectors after a TikTok update:
 * - TikTok frequently obfuscates resource IDs, so LockIn combines class names,
 *   known ID substrings, and selected tab content descriptions/text.
 */
object TikTokDetector : AppDetector {

    val PACKAGES_TIKTOK = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill"
    )

    override val supportedPackages: Set<String> = PACKAGES_TIKTOK

    // --- For You Feed Selectors ---
    private val FOR_YOU_SELECTED_LABELS = setOf(
        "for you",
        "fyp",
        "home"
    )
    private val FOR_YOU_ID_SUBSTRINGS = setOf(
        "feed_viewpager",
        "vertical_viewpager",
        "recommend_feed",
        "for_you"
    )
    private val NON_FEED_TAB_LABELS = setOf(
        "inbox",
        "profile",
        "messages",
        "notifications"
    )

    override fun detect(
        packageName: String,
        className: String?,
        root: AccessibilityNodeInfo?,
        rules: BlockRulesState
    ): DetectionResult? {
        if (packageName !in PACKAGES_TIKTOK) return null

        // 1. Entire app block (default ON).
        if (rules.tiktokEntireApp) {
            return DetectionResult(
                matchedTarget = BlockTarget.TIKTOK_ENTIRE_APP,
                reason = "TikTok is fully blocked",
                shouldNavigateBack = true
            )
        }

        // 2. For You feed only (leaves Inbox / Profile accessible when enabled).
        if (rules.tiktokForYouOnly) {
            val isOnNonFeedTab = NodeScanner.hasSelectedTab(root, NON_FEED_TAB_LABELS)
            if (isOnNonFeedTab) return null

            val isForYouSelected = NodeScanner.hasSelectedTab(root, FOR_YOU_SELECTED_LABELS)
            val isFeedContainerVisible = NodeScanner.hasViewIdSubstring(root, FOR_YOU_ID_SUBSTRINGS)
            val isMainActivity = className?.contains("MainActivity", ignoreCase = true) == true

            if (isForYouSelected || isFeedContainerVisible || isMainActivity) {
                return DetectionResult(
                    matchedTarget = BlockTarget.TIKTOK_FOR_YOU,
                    reason = "TikTok For You feed detected",
                    shouldNavigateBack = true
                )
            }
        }

        return null
    }
}
