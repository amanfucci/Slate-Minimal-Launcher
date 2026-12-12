package com.slate.launcher

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class MindfulSessionSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val launcherPackage = context.packageName
    private val device = UiDevice.getInstance(instrumentation)
    private val timeout = 10_000L

    @Test
    fun selectedAppCanBeCancelledAndOnlyLaunchesAfterChoosingDuration() {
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
        selectApp(appLabel)
        device.pressHome()
        find(By.res(launcherPackage, "appFlowLayout"))

        val reminderPrompt = By.text("How much time do you want to spend on $appLabel now?")
        findLibraryApp(appLabel).click()
        find(reminderPrompt)
        assertEquals(launcherPackage, device.currentPackageName)
        device.pressBack()
        assertTrue(device.wait(Until.gone(reminderPrompt), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(appLabel).click()
        find(reminderPrompt)
        find(By.text(Pattern.compile("Close", Pattern.CASE_INSENSITIVE))).click()
        assertTrue(device.wait(Until.gone(reminderPrompt), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(appLabel).click()
        find(reminderPrompt)
        device.click(2, device.displayHeight / 2)
        assertTrue(device.wait(Until.gone(reminderPrompt), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(appLabel).click()
        find(reminderPrompt)
        find(duration(10))
        find(duration(15))
        find(duration(5)).click()
        assertTrue(
            "The selected app should start once a duration is chosen",
            device.wait(Until.hasObject(By.pkg(target.packageName).depth(0)), timeout)
        )
        assertFalse(device.hasObject(reminderPrompt))
        expireSession(target.packageName)
        assertEquals(target.packageName, device.currentPackageName)
    }

    private fun expireSession(targetPackage: String) {
        val store = context.getSharedPreferences("mindful_sessions", Context.MODE_PRIVATE)
        instrumentation.waitForIdleSync()
        val sessions = JSONArray(store.getString("pending", "[]"))
        assertEquals("Duration selection should create one session", 1, sessions.length())
        val session = sessions.getJSONObject(0)
        assertEquals(targetPackage, session.getString("app"))
        assertEquals(300_000L, session.getLong("deadline") - session.getLong("start"))

        // Advance the persisted deadline without changing the app code or sleeping for five minutes.
        session.put("deadline", SystemClock.elapsedRealtime())
        assertTrue(store.edit().putString("pending", sessions.toString()).commit())
        val expire = Intent().setClassName(launcherPackage, "com.slate.launcher.MindfulExpiryReceiver")
        context.sendBroadcast(expire)

        val notifications = context.getSystemService(NotificationManager::class.java)
        val timeoutAt = SystemClock.elapsedRealtime() + timeout
        while (notifications.activeNotifications.isEmpty() && SystemClock.elapsedRealtime() < timeoutAt) {
            SystemClock.sleep(100)
        }
        assertEquals(1, notifications.activeNotifications.size)
        val reminder = notifications.activeNotifications.single().notification
        assertEquals("App time is up", reminder.extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Expiry consumes the stored deadline", 0, JSONArray(store.getString("pending", "[]")).length())
    }

    private fun openReminderSettings() {
        val settings = UiScrollable(UiSelector().resourceId("$launcherPackage:id/settingsScrollView"))
        settings.scrollIntoView(UiSelector().text("In-app time reminder"))
        find(By.text("In-app time reminder")).click()
    }

    private fun enableReminder() {
        find(By.text("In-app time reminder active")).click()
    }

    private fun selectApp(appLabel: String) {
        val search = find(By.res(launcherPackage, "mindful_settings_search"))
        search.text = appLabel
        find(By.text(appLabel).checkable(true)).click()
    }

    private fun findLibraryApp(label: String) = run {
        val scroll = UiScrollable(UiSelector().resourceId("$launcherPackage:id/scrollView"))
        scroll.scrollIntoView(UiSelector().text(label))
        find(By.text(label))
    }

    private fun duration(minutes: Int) =
        By.text(Pattern.compile("$minutes\\s*min", Pattern.CASE_INSENSITIVE))

    private fun find(selector: BySelector) = requireNotNull(device.wait(Until.findObject(selector), timeout)) {
        "Missing $selector in ${device.currentPackageName}"
    }
}
