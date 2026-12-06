# Slate feature issue drafts

Copy one section per GitHub issue when Issues is enabled on this fork.

## Reorderable Shortcuts

Add a dedicated reorder mode or drag handle so dragging does not replace the existing long-press menu or accidentally switch pages. Save the resulting order using the existing profile-aware shortcut keys when a drop completes. Provide an accessible Move up / Move down action. Verify restart persistence, cancellation, and hidden or unavailable entries.

## Change font size of Shortcuts

Use the library’s existing text-size preferences and typography logic for shortcut app labels. Follow the active library layout’s applicable size setting and refresh when returning from Settings. Leave clock and date typography independent. Test supported sizes, system font scaling and long labels.

## Clickable Shortcut Circle

Make the clock and battery ring a single accessible target. Long-press opens the existing profile-aware app picker to set, change or clear its target. Tap launches the selected activity through the existing guarded launcher path. Handle an unset, hidden or unavailable target gracefully. Preserve the ring’s battery announcements and distinguish horizontal swipes from clicks.

## Shortcuts Transition

Lay out both pages and translate them with the horizontal drag so both appear as the gesture progresses. Settle to the destination or current page on release based on distance and velocity. Cancel child clicks after gesture capture, respect reduced motion, and verify vertical scroll, Android Home reset and the disabled mode.

## Shortcuts Backup

Extend the existing JSON backup with optional shortcut-home fields for the enabled setting, ordered shortcut IDs and circle target when available. Preserve local settings when older backups omit the fields, distinguish omitted fields from explicit empty lists, and validate before applying. Follow existing hidden-app and work-profile export boundaries. Test old imports, round trips, malformed input and unavailable apps.

## Option To Expand Folders

Add an optional inline library folder mode. Expand or collapse the folder in place with children directly below it, using a clear disclosure affordance and expanded state for accessibility. Keep the existing folder interaction available when off. Verify search, filtering, scroll position and Back behavior.

## Option for High Contrast Separators

Add an opt-in separator style wherever the library displays rows. Use theme-aware contrast and keep dividers decorative for accessibility. Make the alphabetical rail visually slimmer while preserving its effective touch target and indexing. Test light and dark themes, large text, and compatibility with inline folder rows.

## Add Custom Button Shortcut

Add a bottom-left **Customize** button to the library. Reuse the existing Customize destination and its PIN gate where enabled. Keep the button clear of the keyboard, navigation insets and existing quick controls. Verify TalkBack labeling and that the button does not intercept ordinary swipes.
