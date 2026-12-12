package com.slate.launcher

import android.app.NotificationManager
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
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class MindfulExtensionNotificationSmokeTest : MindfulSmokeFixture() {
    @Test
    fun backgroundExpiryOffersAnExplicitExtensionAndCanBeDeclined() {
        val target = configureSelectedApp {
            find(By.text("Mindful extension delay").checkable(true)).click()
            find(By.textContains("Extension delay duration"))
        }
        val countdown = By.text("Are you sure you want to continue?")
        val picker = By.text("How much time do you want to spend on ${target.label} now?")
        val sessionStore = context.getSharedPreferences("mindful_sessions", Context.MODE_PRIVATE)
        val requests = context.getSharedPreferences("mindful_extension_requests", Context.MODE_PRIVATE)
        val notifications = context.getSystemService(NotificationManager::class.java)

        fun launch() {
            findLibraryApp(target.label).click()
            find(picker)
            find(duration(5)).click()
            assertTrue(device.wait(Until.hasObject(By.pkg(target.packageName).depth(0)), timeout))
        }

        fun expireAndChooseMoreTime() {
            expireSession(target.packageName)
            assertEquals("Expiry must not launch Slate from the background", target.packageName, device.currentPackageName)
            val notice = notifications.activeNotifications.single().notification
            assertEquals("Choose more time", notice.actions.single().title.toString())
            assertTrue("Only one pending expiry action can name this app", requests.contains(target.packageName))
            device.openNotification()
            val action = By.text(Pattern.compile("Choose more time", Pattern.CASE_INSENSITIVE))
            val collapsed = device.wait(Until.findObject(action), 500)
            if (collapsed == null) {
                val bounds = find(By.text("App time is up")).visibleBounds
                device.swipe(bounds.centerX(), bounds.centerY(), bounds.centerX(), bounds.centerY() + 180, 15)
            }
            find(action).click()
            find(countdown)
            assertFalse("The extension action is consumed once", requests.contains(target.packageName))
            assertFalse("Duration choices wait for the full extension countdown", device.hasObject(picker))
            assertEquals("The countdown does not start a session", 0, JSONArray(sessionStore.getString("pending", "[]")).length())
        }

        launch()
        expireAndChooseMoreTime()
        find(By.res(launcherPackage, "mindfulCountdownClose")).click()
        assertTrue(device.wait(Until.gone(countdown), timeout))
        find(By.res(launcherPackage, "appFlowLayout"))
        assertEquals("Declining does not create another session", 0, JSONArray(sessionStore.getString("pending", "[]")).length())

        launch()
        expireAndChooseMoreTime()
        find(picker)
        assertEquals("Finishing the countdown does not start a session", 0, JSONArray(sessionStore.getString("pending", "[]")).length())
        find(duration(15)).click()
        assertTrue(device.wait(Until.hasObject(By.pkg(target.packageName).depth(0)), timeout))
        val extended = JSONArray(sessionStore.getString("pending", "[]")).getJSONObject(0)
        assertEquals(target.packageName, extended.getString("app"))
        assertEquals(900_000L, extended.getLong("deadline") - extended.getLong("start"))
    }
}
