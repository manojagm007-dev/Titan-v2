package com.mano.titan

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TitanAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: TitanAccessibilityService? = null
    }

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }

    private fun res(ok: Boolean, what: String) = if (ok) "done: $what" else "failed: $what"

    fun doAction(a: String): String = when (a) {
        "back" -> res(performGlobalAction(GLOBAL_ACTION_BACK), "back")
        "home" -> res(performGlobalAction(GLOBAL_ACTION_HOME), "home")
        "recents" -> res(performGlobalAction(GLOBAL_ACTION_RECENTS), "recents")
        "notifications" -> res(performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS), "notifications")
        "scroll_down" -> scroll(true)
        "scroll_up" -> scroll(false)
        else -> "unknown action"
    }

    private fun scroll(forward: Boolean): String {
        val root = rootInActiveWindow ?: return "screen padikka mudiyala"
        val node = findScrollable(root) ?: return "scroll panna edhuvum illa"
        val act = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                  else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        return res(node.performAction(act), if (forward) "scroll down" else "scroll up")
    }

    private fun findScrollable(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (n.isScrollable) return n
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            val r = findScrollable(c)
            if (r != null) return r
        }
        return null
    }

    fun clickText(t: String): String {
        val root = rootInActiveWindow ?: return "screen padikka mudiyala"
        val nodes = root.findAccessibilityNodeInfosByText(t)
        if (nodes.isNullOrEmpty()) return "$t screen-la illa"
        for (n in nodes) {
            var cur: AccessibilityNodeInfo? = n
            while (cur != null) {
                if (cur.isClickable && cur.isEnabled) {
                    return res(cur.performAction(AccessibilityNodeInfo.ACTION_CLICK), "tap $t")
                }
                cur = cur.parent
            }
        }
        return "$t tap panna mudiyala"
    }

    fun typeText(t: String): String {
        val root = rootInActiveWindow ?: return "screen padikka mudiyala"
        val f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return "type panna edam focus-la illa"
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, t)
        return res(f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args), "type")
    }

    fun readScreen(): String {
        val root = rootInActiveWindow ?: return "screen padikka mudiyala"
        val sb = StringBuilder()
        collect(root, sb)
        return sb.toString().take(3000).ifBlank { "screen-la text illa" }
    }

    private fun collect(n: AccessibilityNodeInfo, sb: StringBuilder) {
        if (sb.length > 3000) return
        val t = n.text?.toString() ?: n.contentDescription?.toString()
        if (!t.isNullOrBlank()) sb.append(t).append(" | ")
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            collect(c, sb)
        }
    }
}
