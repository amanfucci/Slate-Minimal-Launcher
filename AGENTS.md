# Slate fork guidance

Use the fork's default branch `master` as the base for follow-up work. Keep fork-only build and release configuration separate from changes intended for upstream. See the [eight issue drafts](docs/shortcut-feature-backlog.md) for scope and acceptance checks.

## Dependencies and coordination

| Work | Dependency or coordination |
| --- | --- |
| Reorderable Shortcuts | Coordinate gesture capture with Shortcuts Transition. Preserve the existing profile-aware shortcut identity and make the persisted order available to Shortcuts Backup. |
| Change font size of Shortcuts | Reuse the library typography preferences. Independent of other backlog work. |
| Clickable Shortcut Circle | Reuse the profile-aware app picker and existing guarded launch path. Coordinate gesture capture with Shortcuts Transition and expose the persisted target to Shortcuts Backup. |
| Shortcuts Transition | Define shared horizontal gesture ownership before integrating drag reorder or the circle's tap and long press. |
| Shortcuts Backup | Coordinate the schema with Reorderable Shortcuts and Clickable Shortcut Circle. Preserve order and support importing files created before either feature. |
| Option To Expand Folders | Coordinate library row rendering with Option for High Contrast Separators. Verify both options together. |
| Option for High Contrast Separators | Coordinate inline rows and alphabet indexing with Option To Expand Folders. |
| Add Custom Button Shortcut | Reuse the Customize action and PIN gate. Coordinate bottom insets and hit areas with Shortcuts Transition and the alphabetical rail. |

Use the [README](README.md) to verify existing launcher behavior. Keep the one-finger vertical gestures, hidden-app rules, and work-profile launch boundaries covered when editing shared handlers.
