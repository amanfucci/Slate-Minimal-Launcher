package com.slate.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutOrderTest {
    @Test
    fun movesInBothDirectionsWithUnavailableSlotsUndisturbed() {
        val original = listOf("a", "missing", "b", "work", "c")
        val visible = setOf("a", "b", "c")
        val moved = moveVisibleShortcut(original, visible, "a", "c")
        assertEquals(listOf("b", "missing", "c", "work", "a"), moved)
        assertEquals(original, moveVisibleShortcut(moved, visible, "a", "b"))
    }

    @Test
    fun ignoresUnknownAndUnavailableEndpoints() {
        val original = listOf("a", "b")
        assertEquals(original, moveVisibleShortcut(original, setOf("a"), "a", "b"))
        assertEquals(original, moveVisibleShortcut(original, setOf("a", "b"), "c", "a"))
    }
}
