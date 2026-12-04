package com.superboox.quickaccess

import org.junit.Assert.assertEquals
import org.junit.Test

class SnapshotTest {
    private var now = 0L
    private var loads = 0
    private val snap = Snapshot<Int>(2_000) { now }

    private fun get() = snap.get { ++loads }

    @Test fun reusesWithinTtl() {
        assertEquals(1, get())
        now = 1_999
        assertEquals(1, get())
        assertEquals(1, loads)
    }

    @Test fun reloadsAfterTtl() {
        get()
        now = 2_000
        assertEquals(2, get())
    }

    @Test fun clearForcesReload() {
        get()
        snap.clear()
        assertEquals(2, get())
    }

    @Test fun failedLoadIsNotKept() {
        runCatching { snap.get { error("unreadable") } }
        assertEquals(1, get())
    }
}
