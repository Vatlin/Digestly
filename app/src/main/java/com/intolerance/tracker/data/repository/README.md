# Repository layer

Orchestration between Room DAOs, domain engines, local assets, and platform schedulers. No Compose or UI types.

## Responsibilities

- Load and combine data from multiple DAOs
- Invoke pure domain engines (`CorrelationEngine`, `FodmapPhaseManager`, etc.)
- Persist side effects (settings timestamps, notification scheduling triggers)
- Expose suspend functions and `Flow` for ViewModels

## Key repositories

| Repository | Role |
|------------|------|
| `AnalysisRepository` | Ingredient/pair with-vs-without analysis, weekly symptom-day trend, monthly exposure trend |
| `DiaryRepository` | Meal/outcome CRUD, timeline ingredient resolution |
| `IngredientRepository` | Bundled + custom ingredient access |
| `FodmapRepository` | Protocol progress and challenge sessions |
| `ExportRepository` / `ImportRepository` | CSV/PDF export and import |
| `SettingsRepository` | DataStore preferences (thresholds, theme, locale) |
| `DailyReminderScheduler` / `FodmapNotificationScheduler` | Reminder orchestration |

## Allowed imports

- `data.local.dao.*`, `data.local.entity.*`
- `data.preferences.*` (preference keys only, not UI enums in domain)
- `domain.*`
- `notification.*` (schedulers only)
- Kotlin coroutines, `javax.inject`

## Disallowed imports

- `androidx.compose.*`
- `ui.*`
- Direct SQL in repositories (belongs in DAOs)

## Analysis trends

`getIntensityTrend(outcomeType)` auto-computes a weekly window from earliest/latest outcomes in the active date filter. No manual trend range parameter.
