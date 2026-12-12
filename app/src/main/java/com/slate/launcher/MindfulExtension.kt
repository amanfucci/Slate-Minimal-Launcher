package com.slate.launcher

import android.app.Dialog
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import java.util.UUID

internal object MindfulExtension {
    private const val ACTION_EXTEND = "com.slate.launcher.action.EXTEND_MINDFUL_SESSION"
    private const val REQUESTS = "mindful_extension_requests"

    private class Prompt(var dialog: Dialog? = null)

    // Expiry, the activity lifecycle and the dialog callbacks all run on the main thread.
    private val handler = Handler(Looper.getMainLooper())
    private var foregroundHost: MainActivity? = null
    private var prompt: Prompt? = null

    fun onResume(activity: MainActivity) {
        foregroundHost = activity
        consumeNotificationAction(activity, activity.intent)
    }

    fun onNewIntent(activity: MainActivity, intent: Intent) {
        if (foregroundHost === activity) consumeNotificationAction(activity, intent)
    }

    fun onPause(activity: MainActivity) {
        if (foregroundHost !== activity) return
        foregroundHost = null
        closePrompt()
    }

    fun invalidate(context: Context, appKey: String) {
        val store = requests(context)
        val saved = store.getString(appKey, null) ?: return
        store.edit().remove(appKey).apply()
        MindfulNotifier.dismiss(context, saved.substringAfter('|'))
    }

    fun invalidateAll(context: Context) {
        requests(context).all.keys.forEach { invalidate(context, it) }
    }

    fun onExpiry(context: Context, session: MindfulSession) {
        val host = foregroundHost
        if (host?.hasWindowFocus() != true) {
            postNotification(context, session)
            return
        }
        // Reconciliation can run inside a launch tap. Let that tap finish before checking
        // whether Slate has room for a prompt, or needs a notification instead.
        handler.post {
            if (MindfulSessions.hasSession(context, session.appKey)) return@post
            val shown = foregroundHost === host && host.hasWindowFocus() && prompt == null &&
                !MindfulLaunchGate.hasPrompt(host) && showPrompt(host, session.appKey)
            if (!shown) postNotification(context, session)
        }
    }

    private fun postNotification(context: Context, session: MindfulSession) {
        if (!MindfulNotifier.isAvailable(context)) return
        val appKey = session.appKey
        val settings = MindfulPrefs(context)
        val prefs = PreferencesManager(context)
        // A private or unavailable app must not gain a launch path around the normal library.
        val target = AppRepository(context, prefs).findAvailableMindfulApp(appKey)
            ?.let { MindfulTarget(it.key, it.name) }
        if (target == null || !canExtend(settings, target)) {
            MindfulNotifier.post(context, session)
            return
        }

        invalidate(context, appKey)
        val token = "${bootCount(context)}-${UUID.randomUUID()}"
        if (!requests(context).edit().putString(appKey, "$token|${session.id}").commit()) {
            MindfulNotifier.post(context, session)
            return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_EXTEND
            data = Uri.fromParts("slate-mindful", token, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val action = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        )
        MindfulNotifier.post(
            context,
            session,
            Notification.Action.Builder(
                Icon.createWithResource(context, android.R.drawable.ic_lock_idle_alarm),
                context.getString(R.string.mindful_extension_notification_action),
                action,
            ).build(),
        )
    }

    private fun consumeNotificationAction(activity: MainActivity, intent: Intent) {
        if (intent.action != ACTION_EXTEND || intent.data?.scheme != "slate-mindful") return
        val token = intent.data?.schemeSpecificPart ?: return
        if (!token.startsWith("${bootCount(activity)}-")) return
        // MainActivity is exported. Only an opaque, recorded token can name an extension.
        val appKey = requests(activity).all.entries.firstOrNull {
            (it.value as? String)?.substringBefore('|') == token
        }?.key ?: return
        invalidate(activity, appKey)
        showPrompt(activity, appKey)
    }

    private fun showPrompt(activity: MainActivity, appKey: String): Boolean {
        if (activity.isFinishing || activity.isDestroyed) return false
        val library = activity.supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            as? AppDrawerFragment ?: return false
        val slatePrefs = PreferencesManager(activity)
        fun resolveTarget(): MindfulTarget? = library.resolveMindfulExtensionApp(appKey)?.let {
            MindfulTarget(it.key, it.displayLabel(slatePrefs.workMarkerStyle))
        }
        val target = resolveTarget() ?: return false
        val prefs = MindfulPrefs(activity)
        if (!canExtend(prefs, target) || MindfulSessions.hasSession(activity, appKey)) return false

        closePrompt()
        MindfulLaunchGate.dismiss(activity)
        library.returnToLauncherHome()
        val current = Prompt()
        prompt = current
        fun cancel() {
            if (prompt === current) prompt = null
        }

        fun showDuration() {
            if (prompt !== current || foregroundHost !== activity) return
            val currentTarget = resolveTarget()
            if (currentTarget == null || !canExtend(prefs, currentTarget)) {
                cancel()
                return
            }
            current.dialog = MindfulDurationDialog.show(
                activity, currentTarget.displayName, onCancel = ::cancel
            ) { minutes ->
                if (prompt === current && foregroundHost === activity) {
                    cancel()
                    if (canExtend(prefs, currentTarget) && !MindfulSessions.hasSession(activity, appKey)) {
                        MindfulLaunchGate.completeApprovedLaunch(activity, currentTarget, minutes) {
                            val app = library.resolveMindfulExtensionApp(appKey)
                            app != null && library.launchAppNow(app)
                        }
                    }
                }
            }
        }

        current.dialog = MindfulCountdownDialog.show(
            context = activity,
            appName = target.displayName,
            prompt = activity.getString(R.string.mindful_extension_prompt),
            seconds = prefs.extensionDelaySeconds,
            onElapsed = ::showDuration,
            onCancel = ::cancel,
        )
        return true
    }

    private fun canExtend(prefs: MindfulPrefs, target: MindfulTarget): Boolean =
        prefs.active && prefs.expiryPolicy == MindfulExpiryPolicy.MINDFUL_EXTENSION && prefs.appliesTo(target)

    private fun closePrompt() {
        val previous = prompt
        prompt = null
        previous?.dialog?.dismiss()
    }

    private fun bootCount(context: Context): Int =
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0)

    private fun requests(context: Context) = context.getSharedPreferences(REQUESTS, Context.MODE_PRIVATE)
}
