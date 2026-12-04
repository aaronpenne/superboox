package com.superboox.quickaccess

/**
 * Keeps the last value [get] loaded for [ttlMs], so lookups made close together share one load.
 * Callers on several threads wait for one load rather than each starting their own. A failed
 * load isn't kept.
 */
class Snapshot<T : Any>(
    private val ttlMs: Long,
    private val clock: () -> Long,
) {
    private var value: T? = null
    private var at = 0L

    @Synchronized
    fun get(load: () -> T): T {
        val now = clock()
        value?.takeIf { now - at < ttlMs }?.let { return it }
        return load().also {
            value = it
            at = clock()
        }
    }

    @Synchronized
    fun clear() {
        value = null
    }
}
