package com.slate.launcher

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MindfulDelaySmokeTest : MindfulSmokeFixture() {
    @Test
    fun launchAndExtensionRequireTheirCountdownsAndDurationChoices() {
        val target = configureSelectedApp {
            find(By.text("Mindful launch delay").checkable(true)).click()
            find(By.text("Mindful extension delay").checkable(true)).click()
        }
        val confirmLaunch = By.text("Are you sure you want to open this app?")
        val confirmExtension = By.text("Are you sure you want to continue?")
        val durationPrompt = By.text("How much time do you want to spend on ${target.label} now?")

        findLibraryApp(target.label).click()
        find(confirmLaunch)
        assertFalse("The app picker must wait for the launch countdown", device.hasObject(durationPrompt))
        find(By.res(launcherPackage, "mindfulCountdownClose")).click()
        assertTrue(device.wait(Until.gone(confirmLaunch), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(target.label).click()
        find(confirmLaunch)
        find(durationPrompt)
        assertEquals(launcherPackage, device.currentPackageName)
        find(duration(5)).click()
        assertTrue(device.wait(Until.hasObject(By.pkg(target.packageName).depth(0)), timeout))

        device.pressHome()
        find(By.res(launcherPackage, "appFlowLayout"))
        expireSession(target.packageName, expectNotification = false)
        find(confirmExtension)
        assertFalse("The app picker must wait for the extension countdown", device.hasObject(durationPrompt))
        find(durationPrompt)
        find(duration(10)).click()
        assertTrue(device.wait(Until.hasObject(By.pkg(target.packageName).depth(0)), timeout))

        val sessionStore = context.getSharedPreferences("mindful_sessions", Context.MODE_PRIVATE)
        val sessions = JSONArray(sessionStore.getString("pending", "[]"))
        assertEquals(1, sessions.length())
        val extended = sessions.getJSONObject(0)
        assertEquals(target.packageName, extended.getString("app"))
        assertEquals(600_000L, extended.getLong("deadline") - extended.getLong("start"))
    }
}
