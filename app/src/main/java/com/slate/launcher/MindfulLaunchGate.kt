package com.slate.launcher

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatButton
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import java.util.WeakHashMap
import kotlin.math.roundToInt

internal object MindfulLaunchGate {
    private val activeDialogs = WeakHashMap<FragmentActivity, Dialog>()
    private val observedActivities = WeakHashMap<FragmentActivity, Unit>()

    /** A true result means Slate handled the gesture, including showing a prompt or notice. */
    fun request(activity: FragmentActivity, target: MindfulTarget, launch: () -> Boolean): Boolean {
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return false
        if (hasPrompt(activity)) return true
        val prefs = MindfulPrefs(activity)
        if (prefs.active) MindfulSessions.reconcile(activity)
        if (!prefs.active || !prefs.appliesTo(target)) return launch()
        if (showCooldownIfNeeded(activity, target)) return true

        if (!MindfulNotifier.isAvailable(activity)) {
            showNotificationsRequired(activity)
            return true
        }

        val delaySeconds = prefs.launchDelaySeconds
        if (prefs.launchDelayEnabled && delaySeconds > 0) {
            showLaunchCountdown(activity, target, delaySeconds, launch)
        } else {
            showDurationPicker(activity, target, launch)
        }
        return true
    }

    fun hasPrompt(activity: FragmentActivity): Boolean = activeDialogs[activity]?.isShowing == true

    fun completeApprovedLaunch(
        activity: FragmentActivity,
        target: MindfulTarget,
        minutes: Int,
        launch: () -> Boolean,
    ): Boolean {
        if (!activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) return false
        val prefs = MindfulPrefs(activity)
        if (!prefs.active || !prefs.appliesTo(target)) return false
        MindfulSessions.reconcile(activity)
        if (showCooldownIfNeeded(activity, target)) return false
        if (!MindfulNotifier.isAvailable(activity)) {
            showNotificationsRequired(activity)
            return false
        }
        if (!launch()) return false
        MindfulSessions.start(activity, target, minutes)
        return true
    }

    private fun showCooldownIfNeeded(activity: FragmentActivity, target: MindfulTarget): Boolean {
        val minutes = MindfulCooldowns(activity).remainingMinutes(target.appKey)
        if (minutes == 0) return false
        val message = activity.resources.getQuantityString(R.plurals.mindful_app_blocked, minutes, minutes)
        val dialog = SlateListDialog(
            context = activity,
            title = message,
            items = listOf(activity.getString(R.string.mindful_go_back)),
            bgColor = PreferencesManager(activity).backgroundColor,
        ) { _, _ -> }
        dialog.show()
        trackDialog(activity, dialog)
        return true
    }

    private fun showNotificationsRequired(activity: FragmentActivity) {
        val dialog = AlertDialog.Builder(activity)
            .setTitle(R.string.mindful_settings_title)
            .setMessage(R.string.mindful_notifications_required)
            .setPositiveButton(R.string.mindful_notification_settings) { _, _ ->
                activity.startActivity(MindfulNotifier.settingsIntent(activity))
            }
            .setNegativeButton(R.string.mindful_prompt_close, null)
            .show()
        trackDialog(activity, dialog)
    }

    private fun showLaunchCountdown(
        activity: FragmentActivity,
        target: MindfulTarget,
        seconds: Int,
        launch: () -> Boolean,
    ) {
        lateinit var countdown: Dialog
        countdown = MindfulCountdownDialog.show(
            activity,
            target.displayName,
            activity.getString(R.string.mindful_launch_confirmation),
            seconds,
            onElapsed = {
                if (activeDialogs[activity] === countdown &&
                    activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
                ) {
                    showDurationPicker(activity, target, launch)
                }
            },
            onCancel = {
                if (activeDialogs[activity] === countdown) activeDialogs.remove(activity)
            },
        )
        trackDialog(activity, countdown)
    }

    private fun showDurationPicker(
        activity: FragmentActivity,
        target: MindfulTarget,
        launch: () -> Boolean,
    ) {
        trackDialog(
            activity,
            MindfulDurationDialog.show(activity, target.displayName) { minutes ->
                completeApprovedLaunch(activity, target, minutes, launch)
            },
        )
    }

    fun dismiss(activity: FragmentActivity) {
        activeDialogs.remove(activity)?.dismiss()
    }

    private fun trackDialog(activity: FragmentActivity, dialog: Dialog) {
        activeDialogs[activity] = dialog
        if (observedActivities.put(activity, Unit) != null) return
        activity.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                dismiss(activity)
                observedActivities.remove(activity)
                owner.lifecycle.removeObserver(this)
            }
        })
    }
}

internal object MindfulDurationDialog {
    fun show(
        activity: FragmentActivity,
        appName: String,
        onCancel: () -> Unit = {},
        onSelected: (Int) -> Unit,
    ): Dialog {
        val prefs = PreferencesManager(activity)
        val background = MainActivity.parseColorSafe(prefs.backgroundColor)
        val light = MainActivity.isColorLight(background)
        val text = if (light) Color.BLACK else Color.WHITE
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(activity.dp(20), activity.dp(20), activity.dp(20), activity.dp(12))
        }
        panel.addView(TextView(activity).apply {
            setTextColor(text)
            textSize = 14f
            this.text = appName
        })
        panel.addView(TextView(activity).apply {
            setTextColor(text)
            textSize = 20f
            this.text = context.getString(R.string.mindful_prompt_duration, appName)
            setPadding(0, activity.dp(8), 0, activity.dp(16))
        })

        val row = LinearLayout(activity)
        panel.addView(row, LinearLayout.LayoutParams(-1, -2))
        val close = durationButton(activity, R.string.mindful_prompt_close, text)
        panel.addView(close, LinearLayout.LayoutParams(-1, -2).apply { topMargin = activity.dp(8) })

        var selected = false
        val dialog = AlertDialog.Builder(activity).setView(panel).create()
        for (minutes in listOf(5, 10, 15)) {
            row.addView(AppCompatButton(activity).apply {
                this.text = context.getString(R.string.mindful_prompt_minutes, minutes)
                isAllCaps = false
                gravity = Gravity.CENTER
                setTextColor(text)
                backgroundTintList = ColorStateList.valueOf(if (light) 0xFFE1E1E1.toInt() else 0xFF363636.toInt())
                setOnClickListener {
                    selected = true
                    dialog.dismiss()
                    onSelected(minutes)
                }
            }, LinearLayout.LayoutParams(0, -2, 1f).apply {
                marginStart = activity.dp(2)
                marginEnd = activity.dp(2)
            })
        }
        close.setOnClickListener { dialog.dismiss() }
        dialog.setOnDismissListener { if (!selected) onCancel() }
        dialog.setCanceledOnTouchOutside(true)
        dialog.show()
        dialog.window?.apply {
            setBackgroundDrawable(android.graphics.drawable.GradientDrawable().apply {
                setColor(background)
                cornerRadius = activity.dp(20).toFloat()
                setStroke(activity.dp(1), if (light) 0xFF565656.toInt() else 0xFFAAAAAA.toInt())
            })
            setLayout(
                minOf((activity.resources.displayMetrics.widthPixels * .91f).roundToInt(), activity.dp(460)),
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
        }
        return dialog
    }

    private fun durationButton(context: Context, label: Int, textColor: Int) =
        AppCompatButton(context).apply {
            setText(label)
            isAllCaps = false
            setTextColor(textColor)
            backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
        }

    private fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
}
