package com.slate.launcher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal data class MindfulSession(
    val appKey: String,
    val startedElapsedMs: Long,
    val deadlineElapsedMs: Long,
    val id: String,
)

/** Main-thread scheduler. A system alarm can restore an outstanding deadline after process death. */
internal object MindfulSessions {
    private val handler = Handler(Looper.getMainLooper())
    private var callback: Runnable? = null
    private var scheduledDeadline: Long? = null
    private var scheduleInitialized = false
    private var processOnlySessions: List<MindfulSession> = emptyList()

    fun start(context: Context, target: MindfulTarget, minutes: Int) {
        val app = context.applicationContext
        reconcile(app)
        val now = SystemClock.elapsedRealtime()
        val session = MindfulSession(target.appKey, now, now + minutes * 60_000L, UUID.randomUUID().toString())
        val pending = load(app).filterNot { it.appKey == target.appKey } + session
        save(app, pending)
        MindfulExtension.invalidate(app, target.appKey)
        reconcile(app)
    }

    fun hasSession(context: Context, appKey: String): Boolean =
        load(context).any { it.appKey == appKey }

    fun cancel(context: Context, appKey: String) {
        save(context, load(context).filterNot { it.appKey == appKey })
        reconcile(context)
    }

    fun clear(context: Context) {
        save(context, emptyList())
        schedule(context, null)
    }

    fun reconcile(context: Context) {
        val app = context.applicationContext
        val prefs = MindfulPrefs(app)
        if (!prefs.active) {
            clear(app)
            return
        }
        val now = SystemClock.elapsedRealtime()
        val (expired, pending) = load(app).partition { it.deadlineElapsedMs <= now }
        if (expired.isNotEmpty()) {
            if (prefs.expiryPolicy == MindfulExpiryPolicy.EXIT_AND_BLOCK) {
                val cooldowns = MindfulCooldowns(app)
                // Record cooldowns before consuming their sessions. Reconciliation can retry using
                // the same deadline if Android kills the process between the two writes.
                expired.forEach { cooldowns.start(it.appKey, it.deadlineElapsedMs, prefs.cooldownMinutes) }
            }
            // Consume expiry first, so an alarm and the in-process callback cannot both dispatch it.
            save(app, pending)
            expired.forEach { dispatchExpiry(app, it) }
        }
        schedule(app, pending.minOfOrNull { it.deadlineElapsedMs })
    }

    private fun dispatchExpiry(context: Context, session: MindfulSession) {
        when (MindfulPrefs(context).expiryPolicy) {
            MindfulExpiryPolicy.MINDFUL_EXTENSION -> MindfulExtension.onExpiry(context, session)
            MindfulExpiryPolicy.EXIT_AND_BLOCK -> {
                val stillBlocked = MindfulCooldowns(context).remainingMinutes(session.appKey) > 0
                if (!stillBlocked || !MainActivity.returnToHomeIfFocused()) {
                    MindfulNotifier.post(context, session)
                }
            }
            MindfulExpiryPolicy.ONLY_REMIND -> MindfulNotifier.post(context, session)
        }
    }

    private fun schedule(context: Context, deadline: Long?) {
        if (scheduleInitialized && scheduledDeadline == deadline) return
        scheduleInitialized = true
        scheduledDeadline = deadline
        callback?.let(handler::removeCallbacks)
        callback = null
        val manager = context.getSystemService(AlarmManager::class.java)
        val alarm = PendingIntent.getBroadcast(
            context, 0, Intent(context, MindfulExpiryReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        if (deadline == null) {
            manager.cancel(alarm)
            return
        }
        callback = Runnable { reconcile(context) }.also {
            handler.postDelayed(it, (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0))
        }
        if (bootCount(context) != null) {
            manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, deadline, alarm)
        }
    }

    private fun bootCount(context: Context): Int? =
        runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT) }
            .getOrNull()?.takeIf { it >= 0 }

    private fun store(context: Context) =
        context.getSharedPreferences("mindful_sessions", Context.MODE_PRIVATE)

    private fun load(context: Context): List<MindfulSession> {
        val boot = bootCount(context) ?: return processOnlySessions
        val prefs = store(context)
        if (prefs.getInt("boot", -1) != boot) {
            if (prefs.contains("pending")) prefs.edit().clear().apply()
            return emptyList()
        }
        return runCatching {
            val rows = JSONArray(prefs.getString("pending", "[]"))
            List(rows.length()) { index ->
                val row = rows.getJSONObject(index)
                MindfulSession(
                    row.getString("app"), row.getLong("start"),
                    row.getLong("deadline"), row.getString("id"),
                )
            }.filter { it.startedElapsedMs <= SystemClock.elapsedRealtime() }
        }.getOrDefault(emptyList())
    }

    private fun save(context: Context, sessions: List<MindfulSession>) {
        val boot = bootCount(context)
        if (boot == null) {
            processOnlySessions = sessions
            return
        }
        val preferences = store(context)
        if (sessions.isEmpty() && !preferences.contains("pending")) return
        val rows = JSONArray()
        for (session in sessions) {
            rows.put(
                JSONObject().put("app", session.appKey).put("start", session.startedElapsedMs)
                    .put("deadline", session.deadlineElapsedMs).put("id", session.id)
            )
        }
        preferences.edit().putInt("boot", boot).putString("pending", rows.toString()).commit()
    }
}

class MindfulExpiryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MindfulSessions.reconcile(context)
    }
}
