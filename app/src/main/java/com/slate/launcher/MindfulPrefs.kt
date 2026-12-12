package com.slate.launcher

import android.content.Context

internal data class MindfulTarget(
    val appKey: String,
    val displayName: String,
    val privateLabel: Boolean = false,
)

internal enum class MindfulExpiryPolicy {
    ONLY_REMIND,
}

internal class MindfulPrefs(context: Context) {
    private val store = context.getSharedPreferences("mindful_reminders", Context.MODE_PRIVATE)

    var active: Boolean
        get() = store.getBoolean("active", false)
        set(value) {
            store.edit().putBoolean("active", value).apply()
            if (!value) MindfulSessions.clear(context.applicationContext)
        }

    var expiryPolicy: MindfulExpiryPolicy
        get() = MindfulExpiryPolicy.entries
            .firstOrNull { it.name == store.getString("expiry_policy", null) }
            ?: MindfulExpiryPolicy.ONLY_REMIND
        set(value) = store.edit().putString("expiry_policy", value.name).apply()

    var launchDelayEnabled: Boolean
        get() = store.getBoolean("launch_delay_enabled", false)
        set(value) = store.edit().putBoolean("launch_delay_enabled", value).apply()

    var launchDelaySeconds: Int
        get() = store.getInt("launch_delay_seconds", 5).coerceIn(0, 60)
        set(value) = store.edit().putInt("launch_delay_seconds", value.coerceIn(0, 60)).apply()

    fun appliesTo(target: MindfulTarget): Boolean =
        target.appKey in store.getStringSet("apps", emptySet()).orEmpty()

    fun setAppliesTo(target: MindfulTarget, enabled: Boolean) {
        val apps = store.getStringSet("apps", emptySet()).orEmpty().toMutableSet()
        if (enabled) apps.add(target.appKey) else apps.remove(target.appKey)
        store.edit().putStringSet("apps", apps).apply()
        if (!enabled) MindfulSessions.cancel(context.applicationContext, target.appKey)
    }

    private val context = context.applicationContext
}
