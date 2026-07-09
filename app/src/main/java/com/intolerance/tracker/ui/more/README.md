# Settings / More Feature

## Entry points
- `MoreScreen.kt`: More tab UI (appearance, language, navigation)
- `SettingsScreen.kt`: analysis settings + daily reminders UI
- `MoreViewModel.kt`: clear-diary action
- `SettingsViewModel.kt`: settings persistence + reminder scheduling

## Data flow
Compose UI
  ↓
`SettingsViewModel`
  ↓
`SettingsRepository` (DataStore Preferences)
  ↓
`DailyReminderScheduler` (WorkManager)

## Key invariants
- Daily reminder scheduling must match the time settings persisted in `SettingsRepository`.
- UI state is derived from `SettingsRepository` flows; avoid caching stale values in Composables.

## AI editing guidance
- When changing reminder behavior, update `DailyReminderScheduler` first, then adjust `SettingsViewModel`.
- Keep heavy computation out of Composables; add/extend repository helpers if needed.

