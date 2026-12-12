package com.slate.launcher

import android.Manifest
import android.content.res.ColorStateList
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatRadioButton
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.button.MaterialButton
import com.google.android.material.materialswitch.MaterialSwitch
import com.slate.launcher.MainActivity.Companion.isColorLight
import com.slate.launcher.MainActivity.Companion.parseColorSafe
import kotlin.math.roundToInt

class MindfulReminderActivity : AppCompatActivity() {
    private lateinit var mindfulPrefs: MindfulPrefs
    private lateinit var slatePrefs: PreferencesManager
    private lateinit var repository: AppRepository
    private lateinit var master: MaterialSwitch
    private lateinit var permissionMessage: TextView
    private lateinit var notificationSettings: MaterialButton
    private lateinit var appSearch: AppCompatEditText
    private lateinit var appRows: LinearLayout
    private var apps: List<AppInfo> = emptyList()
    private var ink: Int = Color.WHITE
    private var muted: Int = Color.LTGRAY

    private val requestNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && MindfulNotifier.isAvailable(this)) mindfulPrefs.active = true
        refreshPermissionState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mindfulPrefs = MindfulPrefs(this)
        slatePrefs = PreferencesManager(this)
        repository = AppRepository(this, slatePrefs)

        val background = parseColorSafe(slatePrefs.backgroundColor)
        val light = isColorLight(background)
        ink = if (light) Color.BLACK else Color.WHITE
        muted = if (light) Color.DKGRAY else Color.LTGRAY

        WindowCompat.setDecorFitsSystemWindows(window, false)
        val scroll = NestedScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(background)
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.ime()
            )
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        val settings = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isFocusableInTouchMode = true
            setPadding(dp(20), dp(12), dp(20), dp(24))
        }
        scroll.addView(settings, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        setContentView(scroll)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }

        val navigation = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val back = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = getString(R.string.mindful_settings_back_arrow)
            contentDescription = getString(R.string.mindful_settings_navigate_back)
            setTextColor(ink)
            strokeColor = ColorStateList.valueOf(muted)
            setOnClickListener { finish() }
        }
        navigation.addView(back, LinearLayout.LayoutParams(dp(54), dp(48)))
        navigation.addView(label(R.string.mindful_settings_title, 22f).apply {
            setPaddingRelative(dp(12), 0, 0, 0)
            ViewCompat.setAccessibilityHeading(this, true)
        })
        settings.addView(navigation)
        addDivider(settings)

        master = addToggle(settings, R.string.mindful_settings_active, mindfulPrefs.active, ::setActive)
        permissionMessage = label(R.string.mindful_settings_notification_note, 14f).apply {
            setTextColor(muted)
        }
        settings.addView(permissionMessage)
        notificationSettings = MaterialButton(this).apply {
            setText(R.string.mindful_settings_notification_button)
            setTextColor(ink)
            backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
            strokeColor = ColorStateList.valueOf(muted)
            strokeWidth = dp(1)
            setOnClickListener { startActivity(MindfulNotifier.settingsIntent(this@MindfulReminderActivity)) }
        }
        settings.addView(notificationSettings)

        renderLaunchOptions(settings)
        renderExpiryOptions(settings)

        addDivider(settings)
        settings.addView(label(R.string.mindful_settings_app_list, 20f).apply {
            ViewCompat.setAccessibilityHeading(this, true)
        })
        appSearch = AppCompatEditText(this).apply {
            id = R.id.mindful_settings_search
            setHint(R.string.gesture_search_apps)
            setTextColor(ink)
            setHintTextColor(muted)
            backgroundTintList = ColorStateList.valueOf(muted)
            setSingleLine()
            doAfterTextChanged { renderAppRows() }
        }
        settings.addView(appSearch, ViewGroup.LayoutParams.MATCH_PARENT, dp(52))
        appRows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        settings.addView(appRows)
        settings.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionState()
        repository.invalidateWorkCache()
        apps = repository.getAllApps(forceAlphabetical = true).distinctBy { it.key }
        renderAppRows()
    }

    private fun setActive(requested: Boolean) {
        if (requested == mindfulPrefs.active) return
        if (!requested || MindfulNotifier.isAvailable(this)) {
            mindfulPrefs.active = requested
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startActivity(MindfulNotifier.settingsIntent(this))
        }
        refreshPermissionState()
    }

    private fun refreshPermissionState() {
        master.isChecked = mindfulPrefs.active
        val available = MindfulNotifier.isAvailable(this)
        permissionMessage.visibility = if (available) View.GONE else View.VISIBLE
        notificationSettings.visibility = permissionMessage.visibility
    }

    private fun renderLaunchOptions(settings: LinearLayout) {
        lateinit var duration: MaterialButton
        addToggle(
            settings,
            R.string.mindful_launch_delay,
            mindfulPrefs.launchDelayEnabled
        ) { enabled ->
            mindfulPrefs.launchDelayEnabled = enabled
            duration.visibility = if (enabled) View.VISIBLE else View.GONE
        }
        duration = addDelayDuration(
            settings,
            R.string.mindful_launch_delay_duration,
            getSeconds = { mindfulPrefs.launchDelaySeconds },
            setSeconds = { mindfulPrefs.launchDelaySeconds = it }
        )
        duration.visibility = if (mindfulPrefs.launchDelayEnabled) View.VISIBLE else View.GONE
    }

    private fun addDelayDuration(
        settings: LinearLayout,
        title: Int,
        getSeconds: () -> Int,
        setSeconds: (Int) -> Unit,
        allowZero: Boolean = true,
    ): MaterialButton {
        val options = listOf(0, 3, 5, 10, 15, 30, 60).filter { allowZero || it > 0 }
        fun durationLabel(seconds: Int) =
            resources.getQuantityString(R.plurals.mindful_delay_seconds, seconds, seconds)

        val button = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
        fun updateText() {
            button.text = getString(R.string.mindful_delay_setting_value, getString(title), durationLabel(getSeconds()))
        }
        button.apply {
            minHeight = dp(48)
            isAllCaps = false
            setTextColor(ink)
            strokeColor = ColorStateList.valueOf(muted)
            updateText()
            setOnClickListener {
                SlateListDialog(
                    this@MindfulReminderActivity,
                    getString(title),
                    options.map(::durationLabel),
                    slatePrefs.backgroundColor
                ) { index, _ ->
                    setSeconds(options[index])
                    updateText()
                }.show()
            }
        }
        settings.addView(button, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        return button
    }

    private fun expiryChoices(): List<Pair<MindfulExpiryPolicy, Int>> = listOf(
        MindfulExpiryPolicy.MINDFUL_EXTENSION to R.string.mindful_extension_mode,
        MindfulExpiryPolicy.EXIT_AND_BLOCK to R.string.mindful_exit_and_block,
        MindfulExpiryPolicy.ONLY_REMIND to R.string.mindful_only_remind,
    )

    private fun renderExpiryOptions(settings: LinearLayout) {
        settings.addView(label(R.string.mindful_settings_expiry, 20f).apply {
            ViewCompat.setAccessibilityHeading(this, true)
        })
        val choices = expiryChoices()
        if (choices.size == 1) {
            settings.addView(label(choices.single().second).apply { setTextColor(muted) })
            return
        }

        val extensionChoiceId = View.generateViewId()
        val group = RadioGroup(this)
        var cooldownChoice: AppCompatRadioButton? = null
        for ((policy, title) in choices) {
            val choice = AppCompatRadioButton(this).apply {
                id = if (policy == MindfulExpiryPolicy.MINDFUL_EXTENSION) extensionChoiceId else View.generateViewId()
                minHeight = dp(48)
                setText(title)
                textSize = 16f
                setTextColor(ink)
                buttonTintList = ColorStateList.valueOf(ink)
                setPaddingRelative(dp(4), 0, dp(8), 0)
            }
            if (policy == MindfulExpiryPolicy.EXIT_AND_BLOCK) {
                cooldownChoice = choice
                choice.text = getString(title, mindfulPrefs.cooldownMinutes)
            }
            group.addView(choice)
            if (mindfulPrefs.expiryPolicy == policy) group.check(choice.id)
            choice.setOnClickListener { mindfulPrefs.expiryPolicy = policy }
        }
        settings.addView(group)
        renderExtensionOptions(settings, group.findViewById(extensionChoiceId))
        cooldownChoice?.let { choice ->
            val editor = cooldownEditor(choice)
            settings.addView(editor)
            editor.visibility = if (choice.isChecked) View.VISIBLE else View.GONE
            group.setOnCheckedChangeListener { _, checkedId ->
                editor.visibility = if (checkedId == choice.id) View.VISIBLE else View.GONE
            }
        }
    }

    private fun cooldownEditor(choice: AppCompatRadioButton) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPaddingRelative(dp(36), 0, 0, dp(8))
        val minutes = AppCompatEditText(context).apply {
            id = View.generateViewId()
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine()
            setTextColor(ink)
            backgroundTintList = ColorStateList.valueOf(muted)
            setText(mindfulPrefs.cooldownMinutes.toString())
            doAfterTextChanged { text ->
                val duration = text?.toString()?.toIntOrNull()?.takeIf { it > 0 }
                error = if (duration == null) getString(R.string.mindful_cooldown_invalid_duration) else null
                if (duration != null) {
                    mindfulPrefs.cooldownMinutes = duration
                    choice.text = getString(R.string.mindful_exit_and_block, duration)
                }
            }
        }
        addView(label(R.string.mindful_cooldown_duration, 14f).apply { labelFor = minutes.id })
        addView(minutes, LinearLayout.LayoutParams(dp(112), dp(48)))
        addView(label(R.string.mindful_cooldown_scope, 14f).apply { setTextColor(muted) })
    }

    private fun renderExtensionOptions(settings: LinearLayout, choice: AppCompatRadioButton) {
        val duration = addDelayDuration(
            settings,
            R.string.mindful_extension_length,
            getSeconds = { mindfulPrefs.extensionDelaySeconds },
            setSeconds = { mindfulPrefs.extensionDelaySeconds = it },
            allowZero = false,
        )
        val note = label(R.string.mindful_extension_limitations, 14f).apply { setTextColor(muted) }
        settings.addView(note)

        fun updateVisibility(selected: Boolean) {
            val visibility = if (selected) View.VISIBLE else View.GONE
            duration.visibility = visibility
            note.visibility = visibility
        }
        choice.setOnCheckedChangeListener { _, selected -> updateVisibility(selected) }
        updateVisibility(choice.isChecked)
    }

    private fun renderAppRows() {
        val query = appSearch.text?.toString()?.trim().orEmpty()
        val matches = apps.filter { it.name.contains(query, ignoreCase = true) }
        appRows.removeAllViews()
        for (app in matches) {
            val target = MindfulTarget(app.key, app.name)
            val workLabel = app.displayLabel(slatePrefs.workMarkerStyle)
            val title = if (app.profile != null && workLabel == app.name) {
                getString(R.string.mindful_settings_profile_app, app.name, app.profile.label)
            } else {
                workLabel
            }
            addSwitch(appRows, title, mindfulPrefs.appliesTo(target)) {
                mindfulPrefs.setAppliesTo(target, it)
            }
        }
        if (matches.isEmpty()) appRows.addView(label(R.string.mindful_settings_no_apps).apply {
            setTextColor(muted)
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        })
    }

    private fun addToggle(
        parent: LinearLayout,
        title: Int,
        checked: Boolean,
        onChanged: (Boolean) -> Unit
    ) = addSwitch(parent, getString(title), checked, onChanged)

    private fun addSwitch(
        parent: LinearLayout,
        title: String,
        checked: Boolean,
        onChanged: (Boolean) -> Unit
    ) = MaterialSwitch(this).apply {
        text = title
        textSize = 16f
        setTextColor(ink)
        switchPadding = dp(12)
        minHeight = dp(52)
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(ink, muted))
        trackTintList = ColorStateList(states, intArrayOf(muted, (muted and 0x00FFFFFF) or 0x55000000))
        isChecked = checked
        setOnCheckedChangeListener { _, selected -> onChanged(selected) }
        parent.addView(this, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    private fun label(resource: Int, size: Float = 16f) = TextView(this).apply {
        setText(resource)
        textSize = size
        setTextColor(ink)
        setPaddingRelative(0, dp(8), 0, dp(8))
    }

    private fun addDivider(parent: LinearLayout) {
        val divider = View(this).apply {
            setBackgroundColor((muted and 0x00FFFFFF) or 0x55000000)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        parent.addView(divider, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ).apply {
            topMargin = dp(12)
            bottomMargin = dp(12)
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()
}
