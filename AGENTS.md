# Slate fork guidance

Use the fork's default branch `master` as the base for follow-up work. Keep fork-only build and release configuration separate from changes intended for upstream. Use the linked GitHub issues for scope and acceptance checks.

## Dependencies and coordination

| Work | Dependency or coordination |
| --- | --- |
| [Reorderable Shortcuts](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/3) | Coordinate gesture capture with Shortcuts Transition. Preserve the existing profile-aware shortcut identity and make the persisted order available to Shortcuts Backup. |
| [Change font size of Shortcuts](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/4) | Reuse the library typography preferences. Independent of other backlog work. |
| [Clickable Shortcut Circle](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/5) | Reuse the profile-aware app picker and existing guarded launch path. Coordinate gesture capture with Shortcuts Transition and expose the persisted target to Shortcuts Backup. |
| [Shortcuts Transition](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/6) | Define shared horizontal gesture ownership before integrating drag reorder or the circle's tap and long press. |
| [Shortcuts Backup](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/7) | Coordinate the schema with Reorderable Shortcuts and Clickable Shortcut Circle. Preserve order and support importing files created before either feature. |
| [Option To Expand Folders](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/8) | Coordinate library row rendering with Option for High Contrast Separators. Verify both options together. |
| [Option for High Contrast Separators](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/9) | Coordinate inline rows and alphabet indexing with Option To Expand Folders. |
| [Add Custom Button Shortcut](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/10) | Reuse the Customize action and PIN gate. Coordinate bottom insets and hit areas with Shortcuts Transition and the alphabetical rail. |

Use the [README](README.md) to verify existing launcher behavior. Keep the one-finger vertical gestures, hidden-app rules, and work-profile launch boundaries covered when editing shared handlers.

## Mindful app sessions

Develop the reminder first. Share one profile-aware launch gate, duration picker and session-expiry event. Keep launch countdowns and app session deadlines separate.

| Issue and feature branch | Base for implementation |
| --- | --- |
| [#21 In App Time Reminder](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/21) · `issue/21-in-app-time-reminder` | `master`. Own the gate, duration picker, timer state and expiry event. |
| [#23 Mindful Launch Delay](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/23) · `issue/23-mindful-launch-delay` | #21. Own the reusable progress countdown and use the shared duration picker. |
| [#24 Block when time is over](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/24) · `issue/24-block-when-time-is-over` | #21. Own cooldown state and the blocked-launch response. Check a running cooldown before the launch delay. |
| [#22 Mindful Extension Delay](https://github.com/amanfucci/Slate-Minimal-Launcher/issues/22) · `issue/22-mindful-extension-delay` | #23, which includes #21. Reuse its countdown UI for the expiry flow. Coordinate with #24 when combining expiry policies. |

The initial branch refs share a common planning baseline. Before coding, update each branch to include this specification and stack it on its listed implementation base, or use `master` once the prerequisite is merged.

Use one **In-app time reminder** settings screen in Slate's visual style. Include a master switch, a searchable per-app list, and a **Mindful launch delay** switch. The app-specific picker offers **5, 10, and 15 minutes** and **Close**. Back and outside taps cancel. The reference does not establish what the picker chevron expands.

Store **When time is over** as one mutually exclusive choice: **Mindful extension delay**, **Exit and block for [5] min** with editable minutes, or **Only remind**. Expiry dispatches exactly one action. Dismissing an extension declines it without starting a cooldown. A live cooldown takes precedence over a launch prompt. Verify all three modes separately.

The reference shows **Precision mode** as disabled, with its behavior unspecified. Treat **Floating progress bar** as an opt-in session display and verify platform support and permissions before enabling it. Keep it separate from the launch and extension countdown progress bars.

Use the existing profile and PIN boundaries. Verify background activity and return-to-Home behavior on Android and describe the limitations in Settings. Treat cooldown enforcement as scoped to Slate launches. [Android background activity launches](https://developer.android.com/guide/components/activities/background-starts)
