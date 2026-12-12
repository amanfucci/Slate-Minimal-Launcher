package com.slate.launcher

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.slate.launcher.MainActivity.Companion.isColorLight
import com.slate.launcher.MainActivity.Companion.parseColorSafe
import kotlin.math.roundToInt

internal object MindfulCountdownDialog {
    fun show(
        context: Activity,
        appName: String,
        prompt: String,
        seconds: Int,
        onElapsed: () -> Unit,
        onCancel: () -> Unit = {}
    ): Dialog {
        require(seconds > 0)
        val dialog = Dialog(context, R.style.SlateDialogTheme)
        dialog.setContentView(R.layout.dialog_mindful_countdown)
        dialog.setCanceledOnTouchOutside(true)

        val background = parseColorSafe(PreferencesManager(context).backgroundColor)
        val lightBackground = isColorLight(background)
        val primary = if (lightBackground) Color.BLACK else Color.WHITE
        val secondary = if (lightBackground) Color.DKGRAY else Color.LTGRAY
        fun dp(value: Int) = (value * context.resources.displayMetrics.density).roundToInt()

        dialog.findViewById<View>(R.id.mindfulCountdownCard).background = GradientDrawable().apply {
            setColor(background)
            cornerRadius = dp(24).toFloat()
            setStroke(dp(1), secondary)
        }
        dialog.findViewById<TextView>(R.id.mindfulCountdownApp).apply {
            text = appName
            setTextColor(secondary)
        }
        dialog.findViewById<TextView>(R.id.mindfulCountdownPrompt).apply {
            text = prompt
            setTextColor(primary)
        }
        dialog.findViewById<MaterialButton>(R.id.mindfulCountdownClose).apply {
            setTextColor(primary)
            strokeColor = ColorStateList.valueOf(secondary)
            setOnClickListener { dialog.cancel() }
        }

        val progress = dialog.findViewById<LinearProgressIndicator>(R.id.mindfulCountdownProgress)
        val remainingLabel = dialog.findViewById<TextView>(R.id.mindfulCountdownRemaining)
        remainingLabel.setTextColor(secondary)
        progress.setIndicatorColor(primary)
        progress.trackColor = if (lightBackground) 0x33000000 else 0x33FFFFFF
        val durationMillis = seconds * 1_000
        progress.max = durationMillis

        dialog.show()
        dialog.window?.apply {
            val availableWidth = context.window.decorView.width.takeIf { it > 0 }
                ?: context.resources.displayMetrics.widthPixels
            setLayout(minOf(availableWidth - dp(24), dp(420)), ViewGroup.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
        }

        val handler = Handler(Looper.getMainLooper())
        var elapsed = false
        var shownSeconds = -1
        val deadline = SystemClock.elapsedRealtime() + durationMillis
        val tick = object : Runnable {
            override fun run() {
                if (!dialog.isShowing) return
                val remainingMillis = (deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0)
                progress.progress = durationMillis - remainingMillis.toInt()
                val remainingSeconds = ((remainingMillis + 999) / 1_000).toInt()
                if (shownSeconds != remainingSeconds) {
                    shownSeconds = remainingSeconds
                    remainingLabel.text = context.resources.getQuantityString(
                        R.plurals.mindful_countdown_remaining,
                        remainingSeconds,
                        remainingSeconds
                    )
                }
                if (remainingMillis == 0L) {
                    elapsed = true
                    dialog.dismiss()
                    if (!context.isFinishing && !context.isDestroyed) onElapsed() else onCancel()
                } else {
                    handler.postDelayed(this, minOf(remainingMillis, 33))
                }
            }
        }
        dialog.setOnDismissListener {
            handler.removeCallbacks(tick)
            if (!elapsed) onCancel()
        }
        handler.post(tick)
        return dialog
    }
}
