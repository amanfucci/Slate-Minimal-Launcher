package com.slate.launcher

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.util.regex.Pattern

abstract class MindfulSmokeFixture {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    protected val context = instrumentation.targetContext
    protected val launcherPackage = context.packageName
    protected val device = UiDevice.getInstance(instrumentation)
    protected val timeout = 10_000L

    protected data class AppFixture(val packageName: String, val label: String)

    protected fun configureSelectedApp(configureMode: () -> Unit = {}): AppFixture {
        Configurator.getInstance().setWaitForIdleTimeout(200)
        device.setCompressedLayoutHierarchy(false)
        context.getSharedPreferences("slate_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("onboarding_complete", true)
            .putInt("guided_tour_version_seen", 1)
            .putInt("guided_tour_step_index", -1)
            .commit()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            instrumentation.uiAutomation.grantRuntimePermission(
                launcherPackage, Manifest.permission.POST_NOTIFICATIONS
            )
            assertEquals(
                PackageManager.PERMISSION_GRANTED,
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            )
        }
        device.executeShellCommand(
            "cmd package set-home-activity $launcherPackage/com.slate.launcher.MainActivity"
        )
        device.pressHome()
        find(By.res(launcherPackage, "appFlowLayout"))

        val targetIntent = requireNotNull(
            context.packageManager.getLaunchIntentForPackage("com.android.settings")
        )
        val target = requireNotNull(targetIntent.component)
        val appLabel = context.packageManager.getActivityInfo(target, 0)
            .loadLabel(context.packageManager).toString()

        context.startActivity(
            Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        find(By.res(launcherPackage, "settingsScrollView"))
        openReminderSettings()
        enableReminder()
        configureMode()
        selectApp(appLabel, target.packageName)
        device.pressHome()
        find(By.res(launcherPackage, "appFlowLayout"))

        return AppFixture(target.packageName, appLabel)
    }

    protected fun expireSession(targetPackage: String, expectNotification: Boolean = true): Long {
        val store = context.getSharedPreferences("mindful_sessions", Context.MODE_PRIVATE)
        instrumentation.waitForIdleSync()
        val sessions = JSONArray(store.getString("pending", "[]"))
        assertEquals("Duration selection should create one session", 1, sessions.length())
        val session = sessions.getJSONObject(0)
        assertEquals(targetPackage, session.getString("app"))
        assertEquals(300_000L, session.getLong("deadline") - session.getLong("start"))

        // Advance the persisted deadline without changing the app code or sleeping for five minutes.
        val deadline = SystemClock.elapsedRealtime()
        session.put("deadline", deadline)
        assertTrue(store.edit().putString("pending", sessions.toString()).commit())
        val expire = Intent().setClassName(launcherPackage, "com.slate.launcher.MindfulExpiryReceiver")
        context.sendBroadcast(expire)
        if (!expectNotification) return deadline

        val notifications = context.getSystemService(NotificationManager::class.java)
        val timeoutAt = SystemClock.elapsedRealtime() + timeout
        while (notifications.activeNotifications.isEmpty() && SystemClock.elapsedRealtime() < timeoutAt) {
            SystemClock.sleep(100)
        }
        assertEquals(1, notifications.activeNotifications.size)
        val reminder = notifications.activeNotifications.single().notification
        assertEquals("App time is up", reminder.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Expiry consumes the stored deadline", 0, JSONArray(store.getString("pending", "[]")).length())
        return deadline
    }

    private fun openReminderSettings() {
        val settings = UiScrollable(UiSelector().resourceId("$launcherPackage:id/settingsScrollView"))
        settings.scrollIntoView(UiSelector().text("In-app time reminder"))
        find(By.text("In-app time reminder")).click()
    }

    private fun enableReminder() {
        toggleSetting("In-app time reminder active")
        assertTrue(reminderPrefs().getBoolean("active", false))
    }

    private fun selectApp(appLabel: String, targetPackage: String) {
        val settings = UiScrollable(UiSelector().scrollable(true))
        val searchId = "$launcherPackage:id/mindful_settings_search"
        settings.scrollIntoView(UiSelector().resourceId(searchId))
        find(By.res(launcherPackage, "mindful_settings_search")).text = appLabel
        settings.scrollToEnd(8)
        toggleSetting(appLabel)
        assertTrue(
            "App selection was saved for $targetPackage",
            targetPackage in reminderPrefs().getStringSet("apps", emptySet()).orEmpty()
        )
    }

    private fun toggleSetting(title: String) {
        find(By.text(title).checkable(true))
        val root = instrumentation.uiAutomation.rootInActiveWindow
        val node = requireNotNull(root.findAccessibilityNodeInfosByText(title).firstOrNull {
            it.isCheckable && it.text?.toString() == title
        }) { "Missing accessibility switch for $title" }
        assertTrue("Switch received the click action", node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        find(By.text(title).checked(true))
        instrumentation.waitForIdleSync()
    }

    private fun reminderPrefs() = context.getSharedPreferences("mindful_reminders", Context.MODE_PRIVATE)

    protected fun findLibraryApp(label: String) = run {
        val scroll = UiScrollable(UiSelector().resourceId("$launcherPackage:id/scrollView"))
        scroll.scrollIntoView(UiSelector().text(label))
        find(By.text(label))
    }

    protected fun duration(minutes: Int) =
        By.text(Pattern.compile("$minutes\\s*min", Pattern.CASE_INSENSITIVE))

    protected fun find(selector: BySelector) = requireNotNull(device.wait(Until.findObject(selector), timeout)) {
        "Missing $selector in ${device.currentPackageName}"
    }
}
