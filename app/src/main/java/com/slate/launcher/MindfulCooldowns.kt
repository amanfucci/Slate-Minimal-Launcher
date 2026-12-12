package com.slate.launcher

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

/** Profile-aware cooldown deadlines in the current Android boot's monotonic clock. */
internal class MindfulCooldowns(context: Context) {
    private val deadlines = context.getSharedPreferences("mindful_cooldowns", Context.MODE_PRIVATE)
    private val bootCount = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    init {
        if (bootCount >= 0 && deadlines.getInt(BOOT_COUNT, -1) != bootCount) {
            deadlines.edit().clear().putInt(BOOT_COUNT, bootCount).apply()
        }
    }

    fun start(appKey: String, expiryElapsed: Long, minutes: Int) {
        val deadline = expiryElapsed + minutes * MILLIS_PER_MINUTE
        if (deadline <= SystemClock.elapsedRealtime()) return

        if (bootCount >= 0) {
            deadlines.edit().putLong(appKey, deadline).commit()
        } else {
            processDeadlines[appKey] = deadline
        }
    }

    fun remainingMinutes(appKey: String): Int {
        val deadline = if (bootCount >= 0) deadlines.getLong(appKey, 0) else processDeadlines[appKey] ?: 0
        val remaining = cooldownMinutesRemaining(deadline, SystemClock.elapsedRealtime())
        if (remaining == 0 && deadline != 0L) clear(appKey)
        return remaining
    }

    fun clear(appKey: String) {
        if (bootCount >= 0) deadlines.edit().remove(appKey).apply()
        else processDeadlines.remove(appKey)
    }

    fun clear() {
        if (bootCount >= 0) deadlines.edit().clear().putInt(BOOT_COUNT, bootCount).apply()
        else processDeadlines.clear()
    }

    private companion object {
        const val BOOT_COUNT = "_boot_count"
        val processDeadlines = mutableMapOf<String, Long>()
    }
}

private const val MILLIS_PER_MINUTE = 60_000L

internal fun cooldownMinutesRemaining(deadlineElapsed: Long, nowElapsed: Long): Int {
    val remaining = deadlineElapsed - nowElapsed
    if (remaining <= 0L) return 0
    return ((remaining - 1) / MILLIS_PER_MINUTE + 1).toInt()
}
