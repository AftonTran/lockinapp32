package com.lockin.app.detector

import android.view.accessibility.AccessibilityNodeInfo
import com.lockin.app.data.BlockRulesState
import com.lockin.app.data.BlockTarget

/**
 * Selector heuristics for Instagram (`com.instagram.android`).
 *
 * Updating selectors after an Instagram update:
 * 1. Connect your phone and inspect the active screen with Android Studio Layout Inspector
 *    or `adb shell uiautomator dump`.
 * 2. Update the resource-id sets below without changing the service logic.
 */
object InstagramDetector : AppDetector {

    const val PACKAGE_INSTAGRAM = "com.instagram.android"

    override val supportedPackages: Set<String> = setOf(PACKAGE_INSTAGRAM)

    // --- Reels Selectors ---
    private val REELS_VIEW_IDS = setOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/clips_viewer_container",
        "com.instagram.android:id/clips_tab",
        "com.instagram.android:id/reel_viewer_root",
        "com.instagram.android:id/clips_video_container"
    )
    private val REELS_ID_SUBSTRINGS = setOf(
        "clips_viewer",
        "clips_video",
        "clips_audio",
        "clips_ufi"
    )
    private val REELS_TAB_LABELS = setOf("reels")

    // --- Explore Selectors ---
    private val EXPLORE_VIEW_IDS = setOf(
        "com.instagram.android:id/search_bar_container",
        "com.instagram.android:id/action_bar_search_edit_text",
        "com.instagram.android:id/explore_grid_container",
        "com.instagram.android:id/discovery_grid"
    )
    private val EXPLORE_ID_SUBSTRINGS = setOf(
        "explore_grid",
        "discovery_grid",
        "search_grid"
    )
    private val EXPLORE_TAB_LABELS = setOf("search and explore", "explore")

    // --- Stories Selectors ---
    private val STORIES_VIEW_IDS = setOf(
        "com.instagram.android:id/reel_viewer_container",
        "com.instagram.android:id/reel_viewer_image_view",
        "com.instagram.android:id/reel_viewer_media_layout",
        "com.instagram.android:id/story_viewer_container"
    )
    private val STORIES_ID_SUBSTRINGS = setOf(
        "reel_viewer",
        "story_viewer",
        "stories_viewer"
    )

    override fun detect(
        packageName: String,
        className: String?,
        root: AccessibilityNodeInfo?,
        rules: BlockRulesState
    ): DetectionResult? {
        if (packageName != PACKAGE_INSTAGRAM) return null

        // 1. Entire app block takes top priority.
        if (rules.instagramEntireApp) {
            return DetectionResult(
                matchedTarget = BlockTarget.INSTAGRAM_ENTIRE_APP,
                reason = "Instagram is fully blocked",
                shouldNavigateBack = true
            )
        }

        // 2. Reels tab or full-screen player.
        if (rules.instagramReels) {
            val isReelsClass = className?.contains("clips", ignoreCase = true) == true
            val isReelsId = NodeScanner.hasAnyViewId(root, REELS_VIEW_IDS) ||
                NodeScanner.hasViewIdSubstring(root, REELS_ID_SUBSTRINGS)
            val isReelsTabSelected = NodeScanner.hasSelectedTab(root, REELS_TAB_LABELS)

            if (isReelsClass || isReelsId || isReelsTabSelected) {
                return DetectionResult(
                    matchedTarget = BlockTarget.INSTAGRAM_REELS,
                    reason = "Instagram Reels detected",
                    shouldNavigateBack = true
                )
            }
        }

        // 3. Explore / Search discovery page.
        if (rules.instagramExplore) {
            val isExploreTabSelected = NodeScanner.hasSelectedTab(root, EXPLORE_TAB_LABELS)
            val isExploreId = NodeScanner.hasAnyViewId(root, EXPLORE_VIEW_IDS) ||
                NodeScanner.hasViewIdSubstring(root, EXPLORE_ID_SUBSTRINGS)

            if (isExploreTabSelected || isExploreId) {
                return DetectionResult(
                    matchedTarget = BlockTarget.INSTAGRAM_EXPLORE,
                    reason = "Instagram Explore page detected",
                    shouldNavigateBack = true
                )
            }
        }

        // 4. Full-screen Stories viewer.
        if (rules.instagramStories) {
            val isStoryClass = className?.contains("ReelViewer", ignoreCase = true) == true ||
                className?.contains("StoryViewer", ignoreCase = true) == true
            val isStoryId = NodeScanner.hasAnyViewId(root, STORIES_VIEW_IDS) ||
                NodeScanner.hasViewIdSubstring(root, STORIES_ID_SUBSTRINGS)

            if (isStoryClass || isStoryId) {
                return DetectionResult(
                    matchedTarget = BlockTarget.INSTAGRAM_STORIES,
                    reason = "Instagram Stories viewer detected",
                    shouldNavigateBack = true
                )
            }
        }

        return null
    }
}
