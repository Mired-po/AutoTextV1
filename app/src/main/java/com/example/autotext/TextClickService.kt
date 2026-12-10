package com.example.autotext

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

class TextClickService : AccessibilityService() {

    companion object {
        val STEPS = listOf("Commencer", "Suivre", "Vérifier", "Suivant")
        const val INTERVAL_MS = 2500L
    }

    private val handler = Handler(Looper.getMainLooper())
    private val scanner = object : Runnable {
        override fun run() {
            scanAndTap()
            handler.postDelayed(this, INTERVAL_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Toast.makeText(this, "AutoTextV1 velona", Toast.LENGTH_SHORT).show()
        handler.removeCallbacks(scanner)
        handler.post(scanner)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        handler.removeCallbacks(scanner)
    }

    override fun onDestroy() {
        handler.removeCallbacks(scanner)
        super.onDestroy()
    }

    private fun scanAndTap() {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        windows?.mapNotNull { it.root }?.let { roots.addAll(it) }
        rootInActiveWindow?.let { roots.add(it) }

        var totalNodes = 0
        for (root in roots) {
            totalNodes += countNodes(root)
            for (label in STEPS) {
                val match = findNodeByText(root, label) ?: continue
                val rect = Rect()
                match.getBoundsInScreen(rect)
                if (!rect.isEmpty) {
                    val x = rect.exactCenterX()
                    val y = rect.exactCenterY()
                    Toast.makeText(this, "Hita: $label (${x.toInt()}, ${y.toInt()})", Toast.LENGTH_SHORT).show()
                    tap(x, y)
                    return
                }
            }
        }
        Toast.makeText(this, "Tsy hita ($totalNodes singa)", Toast.LENGTH_SHORT).show()
    }

    private fun countNodes(node: AccessibilityNodeInfo): Int {
        var count = 1
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            count += countNodes(child)
        }
        return count
    }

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

    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 80L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
