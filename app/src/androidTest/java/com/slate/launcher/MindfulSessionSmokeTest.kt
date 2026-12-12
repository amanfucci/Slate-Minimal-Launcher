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

@RunWith(AndroidJUnit4::class)
class MindfulSessionSmokeTest : MindfulSmokeFixture() {
    @Test
    fun selectedAppCanBeCancelledAndOnlyLaunchesAfterChoosingDuration() {
        val target = configureSelectedApp()
        val appLabel = target.label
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
        device.click(device.displayWidth / 2, device.displayHeight / 6)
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
}
