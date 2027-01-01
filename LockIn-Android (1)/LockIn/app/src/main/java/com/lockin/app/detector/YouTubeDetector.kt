package com.lockin.app.detector

import android.view.accessibility.AccessibilityNodeInfo
import com.lockin.app.data.BlockRulesState
import com.lockin.app.data.BlockTarget

/**
 * Selector heuristics for YouTube (`com.google.android.youtube`).
 *
 * Updating selectors after a YouTube update:
 * - YouTube changes resource IDs occasionally; inspect with Layout Inspector or
 *   `adb shell uiautomator dump` and update the sets below.
 */
object YouTubeDetector : AppDetector {

    const val PACKAGE_YOUTUBE = "com.google.android.youtube"

    override val supportedPackages: Set<String> = setOf(PACKAGE_YOUTUBE)

    // --- Shorts Selectors ---
    private val SHORTS_VIEW_IDS = setOf(
        "com.google.android.youtube:id/reel_player_page_container",
        "com.google.android.youtube:id/reel_watch_fragment_root",
        "com.google.android.youtube:id/reel_recycler",
        "com.google.android.youtube:id/shorts_player_container",
        "com.google.android.youtube:id/reel_player_overlay_container"
    )
    private val SHORTS_ID_SUBSTRINGS = setOf(
        "reel_player",
        "reel_watch",
        "shorts_player",
        "reel_pivot",
        "shorts_shelf"
    )
    private val SHORTS_TAB_LABELS = setOf("shorts")
    private val SHORTS_SHELF_MARKERS = setOf("shorts", "remix this short")

    // --- Home Feed Selectors ---
    private val HOME_TAB_LABELS = setOf("home")
    private val HOME_FEED_ID_SUBSTRINGS = setOf(
        "results",
        "home_feed",
        "pivot_bar"
    )
    private val SAFE_TAB_LABELS = setOf("subscriptions", "you", "library", "search")

    // --- Comments Selectors ---
    private val COMMENTS_VIEW_IDS = setOf(
        "com.google.android.youtube:id/engagement_panel_content",
        "com.google.android.youtube:id/comments_container",
        "com.google.android.youtube:id/comment_composer"
    )
    private val COMMENTS_ID_SUBSTRINGS = setOf(
        "comments_list",
        "comment_composer",
        "engagement_panel_comments"
    )
    private val COMMENTS_HEADER_PHRASES = setOf(
        "comments",
        "add a comment"
    )

    override fun detect(
        packageName: String,
        className: String?,
        root: AccessibilityNodeInfo?,
        rules: BlockRulesState
    ): DetectionResult? {
        if (packageName != PACKAGE_YOUTUBE) return null

        // 1. YouTube Shorts tab, full-screen player, or Shorts shelf.
        if (rules.youtubeShorts) {
            val isShortsClass = className?.contains("ReelWatch", ignoreCase = true) == true ||
                className?.contains("Shorts", ignoreCase = true) == true
            val isShortsId = NodeScanner.hasAnyViewId(root, SHORTS_VIEW_IDS) ||
                NodeScanner.hasViewIdSubstring(root, SHORTS_ID_SUBSTRINGS)
            val isShortsTabSelected = NodeScanner.hasSelectedTab(root, SHORTS_TAB_LABELS)

            if (isShortsClass || isShortsId || isShortsTabSelected) {
                return DetectionResult(
                    matchedTarget = BlockTarget.YOUTUBE_SHORTS,
                    reason = "YouTube Shorts detected",
                    shouldNavigateBack = true
                )
            }
        }

        // 2. Comments engagement panel.
        if (rules.youtubeComments) {
            val hasCommentsId = NodeScanner.hasAnyViewId(root, COMMENTS_VIEW_IDS) ||
                NodeScanner.hasViewIdSubstring(root, COMMENTS_ID_SUBSTRINGS)
            val hasCommentsHeader = hasCommentsId &&
                NodeScanner.hasAnyTextOrDescription(root, COMMENTS_HEADER_PHRASES)

            if (hasCommentsHeader || NodeScanner.hasViewIdSubstring(root, setOf("comment_composer"))) {
                return DetectionResult(
                    matchedTarget = BlockTarget.YOUTUBE_COMMENTS,
                    reason = "YouTube Comments panel detected",
                    shouldNavigateBack = true
                )
            }
        }

        // 3. Home feed recommendations (keeps Subscriptions, Library, and Search open).
        if (rules.youtubeHomeFeed) {
            val onSafeTab = NodeScanner.hasSelectedTab(root, SAFE_TAB_LABELS)
            val onHomeTab = NodeScanner.hasSelectedTab(root, HOME_TAB_LABELS)
            if (!onSafeTab && onHomeTab && NodeScanner.hasViewIdSubstring(root, HOME_FEED_ID_SUBSTRINGS)) {
                return DetectionResult(
                    matchedTarget = BlockTarget.YOUTUBE_HOME_FEED,
                    reason = "YouTube Home feed detected",
                    shouldNavigateBack = true
                )
            }
        }

        return null
    }
}
