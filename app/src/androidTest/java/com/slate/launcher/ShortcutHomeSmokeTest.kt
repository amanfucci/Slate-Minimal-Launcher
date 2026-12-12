package com.slate.launcher

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShortcutHomeSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val packageName = context.packageName
    private val device = UiDevice.getInstance(instrumentation)
    private val timeout = 10_000L

    @Test
    fun settingsShortcutsSwipeAndHome() {
        // A live seconds clock emits events more often than the shell UI dump's idle window.
        Configurator.getInstance().setWaitForIdleTimeout(200)
        device.setCompressedLayoutHierarchy(false)
        context.getSharedPreferences("slate_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("onboarding_complete", true)
            .putInt("guided_tour_version_seen", 1)
            .putInt("guided_tour_step_index", -1)
            .commit()
        val devicePrefs = context.getSharedPreferences("slate_device_prefs", Context.MODE_PRIVATE)
        devicePrefs.edit().remove("shortcut_home_enabled").remove("shortcut_home_apps").commit()
        device.executeShellCommand("cmd package set-home-activity $packageName/com.slate.launcher.MainActivity")
        device.pressHome()
        view("appFlowLayout")

        openSettings()
        view("switchShortcutHome").click()
        device.pressHome()
        view("shortcutClock")
        view("shortcutDate")
        view("shortcutDialer")
        view("shortcutCamera")

        try {
            device.executeShellCommand("dumpsys battery unplug")
            device.executeShellCommand("dumpsys battery set level 57")
            device.executeShellCommand("dumpsys battery set status ${BatteryManager.BATTERY_STATUS_DISCHARGING}")
            expectBattery("Battery at 57%")
            device.executeShellCommand("dumpsys battery set ac 1")
            device.executeShellCommand("dumpsys battery set status ${BatteryManager.BATTERY_STATUS_CHARGING}")
            expectBattery("Charging, 57%")
        } finally {
            device.executeShellCommand("dumpsys battery reset")
        }

        swipe(left = true)
        val library = view("appFlowLayout")
        val app = library.findObjects(By.longClickable(true)).first { !it.text.isNullOrBlank() }
        val label = requireNotNull(app.text)
        app.longClick()
        text("Add to shortcut home").click()

        swipe(left = false)
        view("shortcutClock")
        text(label)
        assertTrue(devicePrefs.getString("shortcut_home_apps", "").orEmpty().isNotBlank())
        swipe(left = true)
        view("appFlowLayout")
        device.pressHome()
        view("shortcutClock")
        text(label).longClick()
        text("Remove from shortcut home").click()
        view("shortcutEmpty")

        openSettings()
        view("switchShortcutHome").click()
        device.pressHome()
        view("appFlowLayout")
    }

    @Test
    fun shortcutBackupPreservesOrderAndSkipsPrivateIds() {
        val prefs = PreferencesManager(context)
        val first = "com.test.first/com.test.first.Main"
        val second = "com.test.second/com.test.second.Main"
        val work = "com.test.work@10/com.test.work.Main"
        val hidden = "com.test.hidden/com.test.hidden.Main"
        val originalApps = prefs.shortcutHomeApps
        val originalTarget = prefs.shortcutCircleApp
        val originalEnabled = prefs.shortcutHomeEnabled
        val originalHidden = prefs.hiddenApps
        try {
            prefs.hiddenApps = setOf("com.test.hidden")
            prefs.shortcutHomeEnabled = true
            prefs.shortcutHomeApps = listOf(second, work, first, hidden)
            prefs.shortcutCircleApp = first
            val manager = BackupManager(prefs)
            val backup = manager.toJson()
            assertTrue(!backup.contains(work) && !backup.contains(hidden))
            prefs.shortcutHomeApps = emptyList()
            prefs.shortcutCircleApp = null
            prefs.shortcutHomeEnabled = false
            manager.applyNonPrivate(manager.parse(backup))
            org.junit.Assert.assertEquals(listOf(second, first), prefs.shortcutHomeApps)
            org.junit.Assert.assertEquals(first, prefs.shortcutCircleApp)
            assertTrue(prefs.shortcutHomeEnabled)
            manager.applyNonPrivate(manager.parse("""{"version":1}"""))
            org.junit.Assert.assertEquals(listOf(second, first), prefs.shortcutHomeApps)
            org.junit.Assert.assertEquals(first, prefs.shortcutCircleApp)
            assertTrue(prefs.shortcutHomeEnabled)
        } finally {
            prefs.shortcutHomeApps = originalApps
            prefs.shortcutCircleApp = originalTarget
            prefs.shortcutHomeEnabled = originalEnabled
            prefs.hiddenApps = originalHidden
        }
    }

    private fun expectBattery(description: String) {
        val selector = By.res(packageName, "shortcutBattery").desc(description)
        assertTrue(
            "Expected $description. View: ${view("shortcutBattery").contentDescription}." +
                "\nBattery service: ${device.executeShellCommand("dumpsys battery")}",
            device.wait(Until.hasObject(selector), timeout)
        )
    }

    private fun openSettings() {
        val intent = Intent(context, SettingsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        view("settingsScrollView")
        val switches = UiScrollable(UiSelector().resourceId("$packageName:id/settingsScrollView"))
        switches.scrollIntoView(UiSelector().resourceId("$packageName:id/switchShortcutHome"))
    }

    private fun view(id: String) = requireNotNull(device.wait(Until.findObject(By.res(packageName, id)), timeout)) {
        "Missing view $id in ${device.currentPackageName}"
    }

    private fun text(label: String) = requireNotNull(device.wait(Until.findObject(By.text(label)), timeout)) {
        "Missing text $label in ${device.currentPackageName}"
    }

    private fun swipe(left: Boolean) {
        val near = device.displayWidth / 5
        val far = device.displayWidth * 4 / 5
        val y = device.displayHeight / 2
        device.swipe(if (left) far else near, y, if (left) near else far, y, 35)
    }
}
