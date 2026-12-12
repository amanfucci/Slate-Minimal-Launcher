package com.slate.launcher

import android.content.Intent
import android.graphics.Bitmap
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
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class SlateClassicCapture {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val appPackage = context.packageName
    private val prefs = PreferencesManager(context)
    private val output = File(context.cacheDir, "classic-capture").apply { mkdirs() }
    private lateinit var shortcuts: List<AppInfo>
    private var folderNames = emptyList<String>()

    @Test
    fun captureLauncherAndSettings() {
        Configurator.getInstance().setWaitForIdleTimeout(250)
        device.setCompressedLayoutHierarchy(false)
        prefs.onboardingComplete = true
        prefs.guidedTourSeenVersion = 1
        prefs.guidedTourStepIndex = -1
        prefs.batteryBannerDismissedPermanently = true
        prefs.hideStatusBar = true
        prefs.backgroundColor = "#000000"
        prefs.appTextColor = "#FFFFFF"
        prefs.homescreenView = PreferencesManager.VIEW_LIST
        prefs.highContrastSeparators = true
        prefs.alphabeticalFastScroll = true
        prefs.sortByUsage = false
        prefs.inlineFolders = true
        prefs.maxFontSize = 25
        val apps = AppRepository(context, prefs).getAllApps(true).distinctBy { it.key }
        shortcuts = apps.filter { it.name != "Settings" }.take(5)
        check(shortcuts.size >= 3)
        prefs.shortcutHomeApps = shortcuts.map { it.homeShortcutKey }
        prefs.shortcutCircleApp = shortcuts.first().homeShortcutKey
        prefs.shortcutHomeEnabled = true
        val folderApps = apps.filter { it !in shortcuts }.take(2)
        folderNames = folderApps.map { it.name }
        val folder = FolderStore.createEmpty(prefs, "Daily tools")
        FolderStore.addAppsToFolder(prefs, folder.id, folderApps.map { it.key })
        prefs.pinFolder(folder.id)
        device.executeShellCommand("cmd package set-home-activity $appPackage/com.slate.launcher.MainActivity")
        device.executeShellCommand("settings put system time_12_24 24")

        attempt("shortcut-home") {
            home()
            find(res("shortcutClock"))
            find(By.text(shortcuts.first().name))
            save("01-shortcut-home")
        }
        attempt("shortcut-reorder") {
            home()
            find(By.text(shortcuts.first().name)).longClick()
            find(By.text("Reorder shortcuts")).click()
            find(By.text("Done reordering"))
            save("02-shortcut-reorder")
            find(By.text("Done reordering")).click()
        }
        attempt("clock-circle-picker") {
            home()
            find(res("shortcutCircle")).longClick()
            find(By.text("Clear clock shortcut"))
            save("03-clock-shortcut-picker")
            device.pressBack()
        }
        attempt("matching-larger-shortcut-font") {
            settings()
            prefs.maxFontSize = 33
            home()
            find(By.text(shortcuts.first().name))
            save("04-shortcuts-large-font")
            library()
            save("05-library-large-font")
            settings()
            prefs.maxFontSize = 25
        }
        attempt("library-and-customize") {
            library()
            find(res("libraryCustomizeButton"))
            save("06-library-separators-rail-customize")
            find(res("libraryCustomizeButton")).click()
            find(res("settingsScrollView"))
            save("07-customize-settings")
        }
        attempt("inline-folder") {
            library()
            find(By.desc("Daily tools")).click()
            find(By.text(folderNames.first()))
            save("08-folder-expanded-inline")
        }
        attempt("focused-folder") {
            settings()
            prefs.inlineFolders = false
            library()
            find(By.textStartsWith("Daily tools")).click()
            find(By.text(folderNames.first()))
            save("09-folder-focused-view")
            device.pressBack()
            settings()
            prefs.inlineFolders = true
        }
        attempt("library-search") {
            settings()
            prefs.searchEnabled = true
            prefs.showSearchBarOnHome = true
            library()
            val search = find(res("searchInput"))
            search.click()
            search.text = shortcuts.first().name.take(3)
            find(By.text(shortcuts.first().name))
            save("10-library-search")
            device.pressBack()
            settings()
            prefs.showSearchBarOnHome = false
        }
        attempt("widget-strip") {
            settings()
            prefs.quickStripEnabled = true
            prefs.quickStripDividerEnabled = true
            library()
            save("11-library-quick-toggles")
            section("Quick toggles")
            save("12-quick-toggles-settings")
            scrollTo("Choose widgets").click()
            find(By.text(Pattern.compile("(?i)Choose widgets")))
            save("13-choose-widgets")
            device.pressBack()
        }
        for ((target, file) in listOf(
            "Text Size" to "14-text-size-settings",
            "Typography" to "15-typography-settings",
            "Colors" to "16-color-theme-settings",
            "Gestures" to "17-gestures-settings",
            "Backup" to "18-backup-settings",
            "Security" to "19-security-settings",
            "App shortcuts" to "20-pinned-app-shortcut-settings",
            "High-contrast separators" to "21-library-options",
        )) {
            attempt(file) {
                section(target)
                save(file)
            }
        }
        attempt("backup-file-picker") {
            section("Export settings")
            scrollTo("Export settings").click()
            find(By.text(Pattern.compile("(?i)Save")))
            save("22-backup-export-picker")
            device.pressBack()
        }
        attempt("light-library") {
            settings()
            prefs.backgroundColor = "#F2F2F2"
            prefs.appTextColor = "#1A1A1A"
            library()
            save("23-library-light-theme")
        }
        attempt("flow-library") {
            settings()
            prefs.backgroundColor = "#101A28"
            prefs.appTextColor = "#C7D6E4"
            prefs.homescreenView = PreferencesManager.VIEW_FLOW
            prefs.highContrastSeparators = false
            prefs.minFontSize = 25
            prefs.maxFontSize = 39
            library()
            save("24-library-flow-theme")
        }
    }

    private fun res(id: String) = By.res(appPackage, id)

    private fun find(selector: BySelector) = requireNotNull(device.wait(Until.findObject(selector), 5000)) {
        "Missing $selector in ${device.currentPackageName}"
    }

    private fun home() {
        device.pressHome()
        find(res("shortcutClock"))
    }

    private fun library() {
        home()
        find(res("shortcutLibrary")).click()
        find(res("appFlowLayout"))
    }

    private fun settings() {
        context.startActivity(Intent(context, SettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        })
        find(res("settingsScrollView"))
    }

    private fun section(name: String) {
        library()
        find(res("libraryCustomizeButton")).click()
        find(res("settingsScrollView"))
        scrollTo(name)
    }

    private fun scrollTo(name: String): androidx.test.uiautomator.UiObject2 {
        val expression = "(?i)${Pattern.quote(name)}"
        val selector = By.text(Pattern.compile(expression))
        device.findObject(selector)?.let { return it }
        val scroll = UiScrollable(UiSelector().resourceId("$appPackage:id/settingsScrollView"))
        scroll.setMaxSearchSwipes(32)
        scroll.scrollIntoView(UiSelector().textMatches(expression))
        return find(selector)
    }

    private fun save(name: String) {
        SystemClock.sleep(350)
        val image = checkNotNull(instrumentation.uiAutomation.takeScreenshot())
        try {
            FileOutputStream(File(output, "$name.png")).use {
                check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            image.recycle()
        }
    }

    private fun attempt(name: String, capture: () -> Unit) {
        runCatching(capture).onFailure { error ->
            File(output, "capture-notes.txt").appendText("$name: ${error.message}\n")
        }
    }
}
