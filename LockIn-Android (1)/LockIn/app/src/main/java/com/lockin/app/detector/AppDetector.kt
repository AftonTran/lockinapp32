package com.lockin.app.detector

import android.view.accessibility.AccessibilityNodeInfo
import com.lockin.app.data.BlockRulesState
import com.lockin.app.data.BlockTarget

data class DetectionResult(
    val matchedTarget: BlockTarget,
    val reason: String,
    val shouldNavigateBack: Boolean = true
)

/**
 * Contract for per-app feed detectors. Each supported app lives in its own
 * detector class so selector IDs can be updated cleanly when app updates ship.
 */
interface AppDetector {
    val supportedPackages: Set<String>

    fun detect(
        packageName: String,
        className: String?,
        root: AccessibilityNodeInfo?,
        rules: BlockRulesState
    ): DetectionResult?
}

/**
 * Bounded, null-safe accessibility node tree traversal helpers.
 * Limits depth and visited nodes to keep event handling fast and battery-friendly.
 */
object NodeScanner {

    private const val MAX_DEPTH = 14
    private const val MAX_NODES = 220

    fun hasAnyViewId(
        root: AccessibilityNodeInfo?,
        viewIds: Set<String>,
        requireVisible: Boolean = true
    ): Boolean {
        if (root == null || viewIds.isEmpty()) return false
        for (id in viewIds) {
            val matches = runCatching { root.findAccessibilityNodeInfosByViewId(id) }.getOrNull()
            if (!matches.isNullOrEmpty()) {
                val matched = if (requireVisible) matches.any { it.isVisibleToUser } else true
                if (matched) return true
            }
        }
        return false
    }

    fun hasSelectedTab(
        root: AccessibilityNodeInfo?,
        labels: Set<String>
    ): Boolean {
        if (root == null) return false
        val normalizedLabels = labels.map { it.lowercase() }.toSet()
        return findMatchingNode(root) { node ->
            val selected = node.isSelected || node.isChecked
            if (!selected) return@findMatchingNode false
            val desc = node.contentDescription?.toString()?.trim()?.lowercase()
            val text = node.text?.toString()?.trim()?.lowercase()
            (desc != null && normalizedLabels.any { desc == it || desc.startsWith("$it,") }) ||
                (text != null && normalizedLabels.any { text == it })
        } != null
    }

    fun hasAnyTextOrDescription(
        root: AccessibilityNodeInfo?,
        phrases: Set<String>,
        exactOnly: Boolean = false
    ): Boolean {
        if (root == null || phrases.isEmpty()) return false
        val normalized = phrases.map { it.lowercase() }.toSet()
        return findMatchingNode(root) { node ->
            if (!node.isVisibleToUser) return@findMatchingNode false
            val desc = node.contentDescription?.toString()?.trim()?.lowercase()
            val text = node.text?.toString()?.trim()?.lowercase()
            normalized.any { needle ->
                if (exactOnly) {
                    desc == needle || text == needle
                } else {
                    (desc != null && desc.contains(needle)) ||
                        (text != null && text.contains(needle))
                }
            }
        } != null
    }

    fun hasViewIdSubstring(
        root: AccessibilityNodeInfo?,
        substrings: Set<String>
    ): Boolean {
        if (root == null || substrings.isEmpty()) return false
        val normalized = substrings.map { it.lowercase() }.toSet()
        return findMatchingNode(root) { node ->
            val resId = node.viewIdResourceName?.lowercase() ?: return@findMatchingNode false
            node.isVisibleToUser && normalized.any { resId.contains(it) }
        } != null
    }

    private fun findMatchingNode(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++

            if (runCatching { predicate(node) }.getOrDefault(false)) {
                return node
            }

            if (depth < MAX_DEPTH) {
                val count = node.childCount
                for (i in 0 until count) {
                    val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
                    queue.add(child to (depth + 1))
                }
            }
        }
        return null
    }
}
