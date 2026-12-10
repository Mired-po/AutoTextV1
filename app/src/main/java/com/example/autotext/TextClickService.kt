package com.example.autotext

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TextClickService : AccessibilityService() {

    companion object {
        const val TARGET_TEXT = "Commencer"
        const val COOLDOWN_MS = 1500L
    }

    private var lastClickAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val now = SystemClock.uptimeMillis()
        if (now - lastClickAt < COOLDOWN_MS) return

        val root = rootInActiveWindow ?: return
        val match = findNodeByText(root, TARGET_TEXT) ?: return

        lastClickAt = now
        if (!clickClickableParent(match)) {
            val rect = Rect()
            match.getBoundsInScreen(rect)
            if (!rect.isEmpty) {
                tap(rect.exactCenterX(), rect.exactCenterY())
            }
        }
    }

    override fun onInterrupt() {}

    private fun findNodeByText(node: AccessibilityNodeInfo, target: String): AccessibilityNodeInfo? {
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if (text.contains(target, ignoreCase = true) || desc.contains(target, ignoreCase = true)) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findNodeByText(child, target)
            if (found != null) return found
        }
        return null
    }

    private fun clickClickableParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
        }
        return false
    }

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
