package com.slate.launcher

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern
import android.content.Context
import android.os.SystemClock

@RunWith(AndroidJUnit4::class)
class MindfulCooldownSmokeTest : MindfulSmokeFixture() {
    @Test
    fun customCooldownBlocksSlateRelaunchesAndExpires() {
        val target = configureSelectedApp {
            find(By.text("Exit and block for 5 min")).click()
            find(By.clazz("android.widget.EditText").text("5")).text = "7"
            find(By.text("Exit and block for 7 min"))
        }
        val appLabel = target.label
        val reminderPrompt = By.text("How much time do you want to spend on $appLabel now?")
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
        val deadline = expireSession(target.packageName)
        val cooldown = context.getSharedPreferences("mindful_cooldowns", Context.MODE_PRIVATE)
        assertEquals(deadline + 7 * 60_000L, cooldown.getLong(target.packageName, -1))
        assertEquals(target.packageName, device.currentPackageName)

        // The system notification gives the user a direct return to Slate.
        device.openNotification()
        find(By.text("App time is up")).click()
        find(By.res(launcherPackage, "appFlowLayout"))
        val blocked = By.text(Pattern.compile("App is blocked for 7 minutes", Pattern.CASE_INSENSITIVE))
        findLibraryApp(appLabel).click()
        find(blocked)
        find(By.text(Pattern.compile("Go Back", Pattern.CASE_INSENSITIVE))).click()
        assertTrue(device.wait(Until.gone(blocked), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(appLabel).click()
        find(blocked)
        device.pressBack()
        assertTrue(device.wait(Until.gone(blocked), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        findLibraryApp(appLabel).click()
        find(blocked)
        device.click(device.displayWidth / 2, device.displayHeight / 6)
        assertTrue(device.wait(Until.gone(blocked), timeout))
        assertEquals(launcherPackage, device.currentPackageName)

        // Replace the real deadline with an expired one to avoid sleeping for seven minutes.
        assertTrue(cooldown.edit().putLong(target.packageName, SystemClock.elapsedRealtime() - 1).commit())
        findLibraryApp(appLabel).click()
        find(reminderPrompt)
        assertFalse(device.hasObject(blocked))
    }
}
