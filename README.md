# Slate - Minimal Android Launcher

A text-only Android home screen built for focus. No icons. No app drawers. No algorithmic feeds - just your apps, listed by name, with an optional row of quick toggles.

**Website:** [roufsyed.github.io/Slate-Minimal-Launcher](https://roufsyed.github.io/Slate-Minimal-Launcher/)

---

## Shortcut home

Enable **Shortcut home** in Slate Settings to give your favorite apps a separate landing page. Press Android Home to return to it. Swipe left or tap **App library** to open the existing app library, and swipe right to return. The pages follow your drag and settle on release. Your existing left and right gesture assignments resume when you switch Shortcut home off.

Long-press an app in the library and choose **Add to shortcut home**. Long-press it on the shortcut page or in the library to remove it. **Reorder shortcuts** opens a mode where you can long-press and drag names onto another row, or use the accessible **Move up** and **Move down** actions. Tap **Done reordering** when finished. This list is separate from pins in the main app list and stays on the device when you close or disable the page. App names and work-profile markers follow your Slate settings. Hidden and unavailable apps do not appear on the shortcut page.

The page shows the time, date, and an animated battery ring. Long-press the clock circle to choose or clear an app, then tap it to open the assigned app. Use the bottom icons to open your phone dialer or camera. If Android has no compatible handler, Slate returns to the app library.


Settings backups include the Shortcut home toggle, the ordered list of personal shortcuts, and the personal app assigned to the clock circle. Hidden and work-profile shortcuts stay on the original device. Importing an older backup preserves the current Shortcut home configuration.

Shortcut names use the library’s app text settings. The list layout uses the uniform size, and the flow layout uses the same usage-based sizing as the library.

## Inline library folders

Turn on **Expand folders inline** in Slate Settings to show a folder’s apps below its name in the library. Tap its disclosure arrow again or press Back to collapse it. Search results still open a focused folder view. With the toggle off, library folders keep opening a focused folder view.

## Library separators

Turn on **High-contrast separators** in Slate Settings to draw lines between library rows. In Flow mode the lines sit between wrapped lines of apps. The alphabetical rail uses smaller labels with the same touch area.

Tap **Customize** at the bottom of the app library to open Slate Settings. If the long-press menu lock is enabled, Slate asks for your PIN first.

## Screenshots

<table align="center" width="100%">
  <tr>
    <td><img src="screenshots/slate_home_black.jpg" width="100%" alt="Home - black theme" /></td>
    <td><img src="screenshots/slate_home_navy.jpg" width="100%" alt="Home - navy theme" /></td>
    <td><img src="screenshots/slate_home_white.jpg" width="100%" alt="Home - white theme" /></td>
    <td><img src="screenshots/slate_home_minimal_list.jpg" width="87%" alt="Home - minimal list view" /></td>
    <td><img src="screenshots/slate_settings_1.jpg" width="100%" alt="Settings - general & text size" /></td>
    <td><img src="screenshots/slate_settings_2.jpg" width="100%" alt="Settings - colors & gestures" /></td>
  </tr>
</table>

---

## Why Slate Exists

Most launchers are designed to keep you on your phone. Colorful icons trigger recognition without thought, notification badges create artificial urgency, and recommendation widgets are optimized for engagement rather than intent.

Slate removes all of that. It presents your apps as plain text - the same way a to-do list presents tasks. You open the app you meant to open, not the one that looked most appealing. Over time this creates a subtle shift: phone use becomes more deliberate and less reflexive.

---

## Features

**Appearance**
- Two homescreen layouts - Flow (apps wrap like text, sized by usage) or Minimal List (one app per line with optional side alphabetical fast-scroll)
- Fully customizable background and text colors with a live color picker
- Follow system theme - automatically switches between dark and light colors based on system dark mode
- Apply background to lockscreen - sets your lockscreen wallpaper to the launcher's solid background color for a uniform look
- Per-app color overrides - highlight only what matters
- Notification highlight - app names change color when they have a pending notification
- Typography control: font family (including Google Fonts + import your own), weight, line spacing, word spacing
- Font size scales with usage in Flow view - frequently used apps appear larger
- Hide the status bar for a true full-screen experience

**Interaction**
- Swipe up to search apps
- Configurable single-finger swipe gestures (open any app, notifications, Wi-Fi, Bluetooth, location, camera, and more)
- Double-tap to lock screen (uses accessibility service)
- Long-press an app for per-app options (pin to top, app info, hide, uninstall, move to folder, custom color, rename)
- Long-press the homescreen to access customization or manage hidden apps
- Pin apps to the top of the list regardless of sort order
- Sort apps alphabetically or by most used
- Group apps into custom folders - each folder is a text label with a `›` chevron; tap to expand inline (with a `‹ back` row), long-press the folder to rename, recolor, or delete. Apps inside a folder are hidden from the main list to reduce home-screen clutter; search still finds them globally
- Optional quick-toggles strip - a row of text widgets at the top or bottom of the home screen showing Clock, Date, Next alarm, Battery %, Time to full, Wi-Fi, Bluetooth, Mobile data, DND, Volume, Brightness, Torch, and more. Off by default; pick which widgets, where they sit, and how they look from Settings → Quick toggles
- Optional contact search - turn on Settings → Search → "Search contacts" to surface matching contacts inline with apps when you type. Read-only at search time, never stored. Tapping opens the dialer prepopulated with the contact's number. Includes a "Google contacts only" sub-toggle to skip duplicates from WhatsApp / Telegram / SIM / other sources
- Optional direct-call contact widgets - pin a contact to the quick-toggles strip for one-tap dial or text. With Direct call enabled in Settings, tapping places the call immediately; otherwise it opens the dialer

**Control**
- Lock screen rotation to portrait
- Optional persistent search bar on the home screen
- Lock the hidden apps list behind a PIN (4–8 digits, PBKDF2-hashed) with optional biometric unlock. Hidden-app launches are also excluded by default from the Android Recents (Overview) screen so the launched app doesn't leak through there, with an opt-out for people who need those apps to survive switching away
- Work-profile apps are listed alongside your own, marked with the profile name, and gathered into a folder once on first sight. Uninstall isn't offered for them — Android reserves that for your organisation
- Export and import all settings as a JSON backup. Hidden-apps list, PIN hash, and biometric setting are omitted by default - opt in via Settings → Backup → "Include hidden apps in backups". On import, the backup's PIN is verified in-memory before any hidden-apps data is written; three wrong PIN attempts refuse the entire import
- Import settings during onboarding for returning users

### In-app time reminder

Open **Settings → In-app time reminder**, turn it on, and select the apps to prompt for. Long-press an app in the library or Shortcut Home to change the same app selection. The timer starts after you pick **5**, **10**, or **15 minutes** and Android accepts the launch. **Close**, Back, or tapping outside cancels the launch.

**Only remind** posts a reminder at the end of the selected time. The timer measures elapsed time and keeps running if you switch apps. Android notification permission and the reminder channel must be enabled. Android can delay notifications while the device is idle or Slate is restricted, and restarting the device clears pending sessions. [Android notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission) · [Android alarm timing](https://developer.android.com/develop/background-work/services/alarms/schedule)

Reminders apply to launches from Slate surfaces that identify the target app, including the library, Shortcut Home, app gestures and pinned app shortcuts. System dialer, camera, contact and widget actions can open Android-selected handlers and do not start a reminder. Android may present a prompt to resume a quiet work profile before it opens the app. Slate starts no timer for that handoff. [Android LauncherApps](https://developer.android.com/reference/android/content/pm/LauncherApps)

### Mindful launch delay

In Slate Settings, open **In-app time reminder** and enable **Mindful launch delay** to add a confirmation countdown before opening a selected app. **Launch delay duration** starts at 5 seconds and offers delays from 0 to 60 seconds. Turn the switch off or choose 0 seconds to go straight to the session duration picker.

The progress bar fills as the countdown runs. Once it finishes, choose 5, 10, or 15 minutes to open the app. **Close**, Android Back, or tapping outside either prompt cancels the launch.

### Mindful extension delay

Choose **Mindful extension delay** under **When time is over**. The extension countdown starts at 5 seconds and can be set from 3 to 60 seconds. After it finishes, choose 5, 10, or 15 minutes to open the app for another session. **Close**, Android Back, or tapping outside leaves Slate on Home. A new timer starts only after the app opens.

When Slate is in the background, tap **Choose more time** on the reminder notification to open the countdown. Tapping the rest of the notification returns to Slate Home. Hidden apps and unavailable work-profile apps receive the generic reminder. [Android background activity launches](https://developer.android.com/guide/components/activities/background-starts)

---

## Exit and block when app time is over

Choose **Exit and block for 5 min** under **Customize → In-app time reminder → When time is over**. Edit the block duration to change the default. After a timed session ends, Slate blocks reopening that app through the launcher until the cooldown expires. Personal and work copies have separate cooldowns. Choose **Go Back**, press Back, or tap outside the block notice to dismiss it.

When Slate Home already has focus, expiry returns to its starting page. While another app is in front, tap the **App time is up** notification to return to Slate. If you turn off notifications during an active session, use Android Home or reopen Slate yourself. Manage notification access in **In-app time reminder** settings. The cooldown still applies to Slate launches. [Android notification permission](https://developer.android.com/develop/ui/views/notifications/notification-permission) · [Android background activity launches](https://developer.android.com/guide/components/activities/background-starts)

## Privacy

Slate does not collect, transmit, or share any data. There is no analytics, no crash reporting, and no network activity of any kind.

All preferences are stored locally using Android's `SharedPreferences`. App usage counts (for sort-by-usage) never leave the device.

The app requests only the permissions it actively uses:
- `EXPAND_STATUS_BAR` - swipe-down gesture to expand the notification panel
- `ACCESS_WIFI_STATE` / `CHANGE_WIFI_STATE` - Wi-Fi gesture toggle (Android 10+: opens the system internet panel; Android 9 and below: toggles Wi-Fi directly)
- `BLUETOOTH` / `BLUETOOTH_ADMIN` - Bluetooth gesture toggle on Android 11 and below only; not requested on Android 12+
- `QUERY_ALL_PACKAGES` - required on Android 11+ to enumerate all installed apps so they appear in the launcher
- `REQUEST_DELETE_PACKAGES` - opens the system uninstall confirmation dialog when you choose to uninstall an app from the long-press menu
- `BIND_ACCESSIBILITY_SERVICE` - declared by the optional accessibility service used solely to lock the screen on double-tap; grants no ability to read screen content or monitor usage
- `POST_NOTIFICATIONS` - allows Slate to post end-of-session reminders. Android 13 and later prompt when you enable In-app time reminder.
- `BIND_NOTIFICATION_LISTENER_SERVICE` - declared by the optional notification listener used solely to know which apps have a pending notification, enabling the notification highlight color feature; notification content is never read or stored
- `SET_WALLPAPER` - used only when the "Apply to lockscreen" toggle is enabled, to set a solid-color wallpaper on the lock screen matching the launcher's background color; never triggered without explicit user action
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` - used only to show a system dialog asking you to exempt Slate from battery optimization, so features like notification highlight and double-tap to lock continue working reliably in the background; only triggered when you tap "Fix this" on the battery restriction warning banner
- `USE_BIOMETRIC` - declared by the AndroidX Biometric library and only requested when you opt into biometric unlock for hidden apps in Settings → Security. Biometric data is handled by the OS via `BiometricPrompt`; Slate only receives a success/fail signal.
- `READ_CONTACTS` - declared but never exercised by default. Only requested at runtime when you explicitly enable "Search contacts" under Settings → Search, after an in-app consent dialog explains the contract. Contacts are queried at the moment you type a search query, filtered in memory, and discarded immediately. Never stored, indexed, or transmitted.
- `CALL_PHONE` - declared but never exercised by default. Only requested at runtime when you explicitly enable "Direct call" under Settings → Quick toggles → Direct call. With the setting off, tapping a contact shortcut opens the dialer (`ACTION_DIAL`) without placing the call.
- `READ_BASIC_PHONE_STATE` - declared as a "normal" permission (no runtime prompt) for the Mobile data quick-toggle widget on Android 13+. Reads only whether mobile data is enabled and whether a SIM is ready. On older Android the widget hides itself.

Slate also declares `<uses-feature android:name="android.hardware.telephony" android:required="false">`. Telephony hardware is explicitly marked optional so Slate can install on tablets, Chromebooks, and other devices that lack a cellular radio - without this declaration, Google Play would implicitly require telephony because of the `CALL_PHONE` permission and filter Slate off those devices.

---

## Privacy Policy

See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for the full policy.

---

## License

MIT License. See [LICENSE](LICENSE) for details.
