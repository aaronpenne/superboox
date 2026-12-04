package com.superboox.quickaccess

import android.accessibilityservice.AccessibilityService
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * BOOX's prompt for a locked note: a small pop-up asking for a numeric PIN. While a note is
 * opening, SuperBoox holds a still of the old screen over everything ([OpeningCover]) and
 * waits for the note's editor. A locked note shows this prompt instead, so without spotting
 * it the still stays on top (hiding the prompt) until the open gives up.
 */
object PinPrompt {
    /** What the check needs from a view, so the rule can be tested without a device. */
    data class Node(
        val text: String,
        val isPassword: Boolean = false,
        val inputType: Int = 0,
    )

    private const val NUMBER_PASSWORD = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD

    /** Why these views look like a PIN prompt, or null if they don't. */
    fun match(nodes: Sequence<Node>): String? {
        val digits = HashSet<Char>()
        for (n in nodes) {
            if (n.isPassword) return "password field"
            if (n.inputType and (InputType.TYPE_MASK_CLASS or InputType.TYPE_MASK_VARIATION) ==
                NUMBER_PASSWORD
            ) {
                return "number password field"
            }
            val t = n.text.trim()
            if (t.length == 1 && t[0] in '0'..'9') digits += t[0]
        }
        // A keypad: every digit as its own key. Page numbers and dates never show all ten alone.
        return if (digits.size == 10) "digit keypad" else null
    }

    /** Looks at every window on screen except SuperBoox's own; returns what matched, for the log. */
    fun find(service: AccessibilityService): String? {
        val windows = runCatching { service.windows }.getOrNull() ?: return null
        for (w in windows) {
            // A keyboard's number row shows every digit too; the prompt's own field is in BOOX's window.
            if (w.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue
            val root = w.root ?: continue
            val pkg = root.packageName?.toString()
            if (pkg == service.packageName) continue
            val why = match(walk(root)) ?: continue
            return "$why in $pkg (window type ${w.type})"
        }
        return null
    }

    private fun walk(root: AccessibilityNodeInfo): Sequence<Node> =
        sequence {
            val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
            var visited = 0
            while (queue.isNotEmpty() && visited < MAX_NODES) {
                val n = queue.removeFirst()
                visited++
                yield(Node((n.text ?: n.contentDescription)?.toString().orEmpty(), n.isPassword, n.inputType))
                for (i in 0 until n.childCount) n.getChild(i)?.let(queue::add)
            }
        }

    private const val MAX_NODES = 1_500
}
