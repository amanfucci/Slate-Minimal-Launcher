package com.slate.launcher

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class MindfulScreenshotCapture : MindfulSmokeFixture() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val prefs by lazy { context.getSharedPreferences("mindful_reminders", Context.MODE_PRIVATE) }

    @Test
    fun captureIntegratedMindfulScreens() {
        val target = configureSelectedApp()
        prefs.edit()
            .putBoolean("launch_delay_enabled", true)
            .putInt("launch_delay_seconds", 10)
            .putInt("extension_delay_seconds", 10)
            .commit()
        context.startActivity(
            Intent(context, MindfulReminderActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        find(By.text("When time is over"))
        find(By.text("Only remind").checked(true))
        capture("mindful-settings-remind")
        selectPolicy("Mindful extension delay")
        find(By.textContains("Extension delay duration"))
        capture("mindful-settings-extension")
        selectPolicy("Exit and block for 5 min")
        find(By.text("Block duration in minutes"))
        capture("mindful-settings-block")
        device.pressHome()
        find(By.res(launcherPackage, "appFlowLayout"))

        prefs.edit().putString("expiry_policy", "MINDFUL_EXTENSION").commit()
        val picker = By.text("How much time do you want to spend on ${target.label} now?")
        val currentApp = By.pkg(target.packageName).depth(0)
        findLibraryApp(target.label).click()
        find(By.text("Are you sure you want to open this app?"))
        SystemClock.sleep(1_100)
        capture("mindful-launch-countdown")
        find(picker)
        capture("mindful-session-picker")
        find(duration(5)).click()
        assertTrue(device.wait(Until.hasObject(currentApp), timeout))
        expireSession(target.packageName)

        device.openNotification()
        val extensionAction = By.text(Pattern.compile("Choose more time", Pattern.CASE_INSENSITIVE))
        if (device.wait(Until.findObject(extensionAction), 700) == null) {
            val bounds = find(By.text("App time is up")).visibleBounds
            device.swipe(bounds.centerX(), bounds.centerY(), bounds.centerX(), bounds.centerY() + 180, 15)
        }
        find(extensionAction)
        capture("mindful-extension-notification")
        find(extensionAction).click()
        find(By.text("Are you sure you want to continue?"))
        SystemClock.sleep(1_100)
        capture("mindful-extension-countdown")
        find(picker)
        find(By.text(Pattern.compile("Close", Pattern.CASE_INSENSITIVE))).click()
        find(By.res(launcherPackage, "appFlowLayout"))

        prefs.edit()
            .putString("expiry_policy", "EXIT_AND_BLOCK")
            .putBoolean("launch_delay_enabled", false)
            .commit()
        findLibraryApp(target.label).click()
        find(picker)
        find(duration(5)).click()
        assertTrue(device.wait(Until.hasObject(currentApp), timeout))
        expireSession(target.packageName)
        device.openNotification()
        find(By.text("App time is up")).click()
        find(By.res(launcherPackage, "appFlowLayout"))
        findLibraryApp(target.label).click()
        find(By.text(Pattern.compile("App is blocked for 5 minutes", Pattern.CASE_INSENSITIVE)))
        capture("mindful-blocked-dialog")
    }

    private fun selectPolicy(title: String) {
        find(By.text(title).checkable(true))
        val root = instrumentation.uiAutomation.rootInActiveWindow
        val radio = requireNotNull(root.findAccessibilityNodeInfosByText(title).firstOrNull {
            it.isCheckable && it.text?.toString() == title
        })
        assertTrue(radio.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK))
        find(By.text(title).checked(true))
    }

    private fun capture(name: String) {
        SystemClock.sleep(250)
        val directory = File(context.filesDir, "mindful-screenshots").apply { mkdirs() }
        val image = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        File(directory, "$name.png").outputStream().use { output ->
            assertTrue(image.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        image.recycle()
    }
}
