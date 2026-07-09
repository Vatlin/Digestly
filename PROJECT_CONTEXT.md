# FODMAP Guide — Project Context for AI Assistants

> **Purpose of this document:** Provide current codebase context so another AI can work on it without re-exploring from scratch. Last updated: July 9, 2026.

Also see **`.cursorrules`** in the project root for enforced change-location rules, package-boundary constraints, and coding conventions.

---

## Executive Summary

**FODMAP Guide** is a **local-first, privacy-first Android app** for people managing food intolerances (especially IBS). Users log meals by ingredient, record symptoms, run local statistical correlation analysis to identify suspect ingredients, and follow a guided **Monash-style 3-step FODMAP protocol**.

The app is still fully offline for storage and analysis, but the current codebase also includes:
- local notifications/reminders
- CSV import/export (v2 format) and PDF export
- theme switching (`LIGHT`, `DARK`, `SYSTEM`)
- English/French localization with localized bundled assets

| Field | Value |
|-------|-------|
| Gradle project name | `FodmapGuide` |
| Display name | FODMAP Guide |
| Application ID | `com.intolerance.tracker` |
| Version | 1.0.0 (`versionCode = 1`) |
| Module structure | Single module `:app` |
| Network | **None** — no INTERNET permission |
| Notifications | Local only: WorkManager + AlarmManager + notification channels |
| Locales | English and French |
| Main Kotlin sources | ~99 files under `app/src/main/java` |

---

## What the App Does

### 1. Diary
- Chronological timeline of meals and symptom outcomes
- Log meals with one or more ingredients from the bundled database or user-created custom ingredients
- Log outcomes in combined, gas-only, or Bristol-only mode
- Gas scale is **1–3**: `Minimum`, `Average`, `Excessive`
- Meal types stored in current code: `BREAKFAST`, `LUNCH`, `DINNER`, `OTHER`
- Edit meals and edit outcomes
- One-time logging tip can intercept the add flow from the Diary FAB (handled by `AppNavigationViewModel`)

### 2. Analysis
- Ranks ingredients as **Top Suspects** and ingredient **pairs** (top 10 pairs shown on Analysis screen)
- Configurable analysis window (`1..24` hours)
- Toggle between gas and Bristol analysis (`OutcomeAnalysisType` in domain)
- **Weekly auto intensity trend** (no manual range chips); fixed Y-axis for gas (1–3) and Bristol (1–7)
- Auto-refreshes when diary meals/outcomes change
- Per-ingredient detail includes score, suspect ratio, confidence, onset histogram, baseline comparison, and monthly suspect/clear trend
- Charts use Vico with optional `ChartAxisConfig`
- Analysis detail route args are validated via `parseOutcomeAnalysisTypeOrNull` (invalid args show an error UI)

### 3. Ingredients
- Browse ~180 bundled ingredients with FODMAP traffic-light levels (`INGREDIENT_SEED_VERSION = 5`)
- Search, favorites, category filtering, low-FODMAP-only filtering
- Add custom ingredients in-app
- Ingredient detail shows category, groups, serving notes, and sources

### 4. FODMAP Protocol
- Onboarding / eligibility
- First-line advice before elimination
- Step 1 restriction workflow
- Step 2 reintroduction with 6 subgroup challenges
- Step 3 personalization with tolerance outcomes
- Food chart screen
- Education hub backed by markdown in assets
- Challenge status uses domain `ChallengeStatus` enum with safe `fromStored()` parsing

### 5. More / Settings / Data
- Theme preference: light, dark, or system
- Language preference: English or French
- Analysis thresholds and window settings
- Daily meal reminder toggle and time picker
- CSV export, CSV import (replace-existing), and PDF export
- Clear all diary data

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose + Material 3 (BOM 2024.10.01) |
| DI | Dagger Hilt 2.60 |
| Database | Room 2.8.4 via KSP |
| Preferences | DataStore Preferences 1.1.1 |
| Navigation | Navigation Compose 2.8.4 |
| Background work | WorkManager 2.10.0 + Hilt Worker + AlarmManager |
| Charts | Vico 2.0.0-alpha.28 |
| Async | Coroutines + Flow |
| Build | AGP 9.2.1, KSP 2.3.6, Detekt 1.23.7 (warn-only) |
| SDK | minSdk 26, compileSdk/targetSdk 35, JVM 17 |

**Not used:** Retrofit, OkHttp, Ktor, or any HTTP client.

---

## Architecture

Layered **MVVM + repository pattern**:

```text
Compose UI
    ↓
Hilt ViewModel (StateFlow / Flow)
    ↓
Repository (@Singleton)
    ↓
DAO / Assets / DataStore / Scheduler
    ↓
Domain (pure Kotlin)
```

### Hilt Modules
- `DatabaseModule` — Room DB + all DAOs
- `DomainModule` — `CorrelationEngine`
- `WorkerModule` — `WorkManager`

### UI Root Composition
```text
MainActivity
  → FodmapGuideThemeHost (theme + ThemeViewModel)
    → FodmapGuideAppRoot (scaffold, bottom bar, deep links, logging tip)
      → AppNavHost (NavHost + composable route wiring)
```

### Startup Flow
`StartupViewModel.initialize()` delegates to `StartupInitializer`, which:
1. `IngredientRepository.ensureSeeded()`
2. `IngredientRepository.refreshBundledLocale(settingsRepository.getAppLanguage())`
3. `FodmapRepository.ensureInitialized()`
4. Computes a pure `StartupPlan` via `domain/startup/calculateStartupPlan(...)`
5. Applies plan side effects:
   - legacy meal wipe if `mealsClearVersion < 2`
   - gas-scale migration if `gas_scale_version < 1`
   - daily reminder schedule/cancel
6. `FodmapNotificationScheduler.rescheduleAll()`

`StartupInitializer` is `@ActivityRetainedScoped` and guarded by a mutex so initialization runs once per retained scope.

### Deep Links
Notification intents carry `MainActivity.EXTRA_NAV_ROUTE` and optional `EXTRA_CHALLENGE_ID`.
- `MainActivity.handleIntent()` calls `DeepLink.parse(route, challengeId)` (pure Kotlin, unit-tested)
- `FodmapGuideAppRoot` navigates from the typed `DeepLink` and then consumes it
- Step 2 deep links require `challengeId > 0`

---

## Package Structure

```text
com.intolerance.tracker/
├── MainActivity.kt
├── FodmapGuideApp.kt
├── data/
│   ├── csv/                    # DiaryCsvFormat (export/import v2)
│   ├── local/
│   ├── model/
│   ├── preferences/
│   └── repository/
├── domain/
│   ├── analysis/
│   ├── fodmap/
│   ├── model/
│   └── startup/                # StartupPlan (pure startup decisions)
├── di/
├── notification/
├── worker/
└── ui/
    ├── AppRoot.kt              # FodmapGuideAppRoot
    ├── AppNavigationViewModel.kt
    ├── add/
    ├── analysis/
    ├── common/
    ├── diary/
    ├── export/
    ├── fodmap/
    ├── locale/
    ├── more/
    ├── navigation/
    ├── organizer/
    ├── startup/
    └── theme/
```

Notable areas:
- `notification/` — local notification helpers, receivers, `FodmapReminderTime`
- `ui/locale/` — `LocaleHelper`, `ActivityRecreator`, `LocaleViewModel`
- `data/csv/DiaryCsvFormat.kt` — shared CSV section headers and v1/v2 parsing
- `data/repository/ImportRepository.kt` — CSV import (replace-existing)
- `data/repository/DailyReminderScheduler.kt` — daily reminders
- `domain/startup/StartupPlan.kt` — unit-testable startup decision logic

---

## Package Boundaries (Phase 3)

Enforced in `.cursorrules` and tested by `UiCrossFeatureImportTest`:

| Package | Allowed | Forbidden |
|---------|---------|-----------|
| `ui/<feature>/*` | Compose screens, UI state, small UI mappers | Room DAOs, SQL, scheduling/orchestration |
| `data/local/dao/*` | Room `@Dao` + SQL | Compose / Android UI types |
| `data/repository/*` | DAO coordination, domain engines, assets | Compose UI types |
| `domain/*` | Pure Kotlin logic | Android, Compose, Room, Context |

**Cross-feature UI rule:** `ui/<feature-A>/*` must not import `ui/<feature-B>/*`.

**Shared UI allowlist:** `ui/common/*`, `ui/theme/*`, `ui/navigation/*`, `ui/locale/*` may be imported from any feature package.

**File size targets:** UI files ≤ 250 lines; non-UI core logic ≤ 350 lines.

---

## AI Change-Location Rules

| Concern | Location |
|---------|----------|
| Route constants | `ui/navigation/Routes.kt` only |
| NavHost composable wiring | `ui/navigation/AppNavHost.kt` |
| Root scaffold / bottom bar / deep-link navigation | `ui/AppRoot.kt` (`FodmapGuideAppRoot`) |
| Intent extras → typed deep link | `MainActivity.kt` calls `DeepLink.parse(...)` |
| Pure deep-link / route-arg parsing helpers | `ui/navigation/DeepLink.kt`, `RouteArgParsing.kt` |
| Startup orchestration | `ui/startup/StartupInitializer.kt` (+ `StartupViewModel`) |
| Startup decision logic (no side effects) | `domain/startup/StartupPlan.kt` |
| Reminder scheduling | `DailyReminderScheduler`, `FodmapNotificationScheduler`, `notification/`, `worker/` |

---

## Navigation

### Bottom Bar
| Tab | Route |
|-----|-------|
| Diary | `diary` |
| Analysis | `analysis` |
| Ingredients | `ingredients` |
| FODMAP | `fodmap` |
| More | `more` |

`TopLevelRoute.Add` exists but is not shown in the bottom bar; the add flow is entered from Diary.

### Routes
| Route | Screen |
|-------|--------|
| `diary` | Diary timeline |
| `analysis` | Suspect rankings + trends + pair suspects |
| `analysis/{ingredientId}/{outcomeType}` | Ingredient analysis detail |
| `add` | Choose meal vs outcome logging |
| `log_meal` | Log meal |
| `edit_meal/{mealId}` | Edit meal |
| `log_outcome` | Log outcome |
| `edit_outcome/{outcomeId}` | Edit outcome |
| `ingredients` | Ingredient browser |
| `ingredients/detail/{externalId}` | Ingredient detail |
| `ingredients/add_custom` | Add custom ingredient |
| `fodmap` | FODMAP hub |
| `fodmap/onboarding` | Onboarding |
| `fodmap/education` | Education |
| `fodmap/step1` | Step 1 |
| `fodmap/step2` | Step 2 |
| `fodmap/step3` | Step 3 |
| `fodmap/food_chart` | Food chart |
| `more` | More |
| `settings` | Settings |
| `export` | Export/import |

---

## Database Schema

**Database file:** `intolerance_tracker.db`  
**Room version:** `2`  
**Schema export:** enabled (`app/schemas/...`)

### Tables

#### `ingredients`
- `id`, `externalId`, `name`, `synonyms`, `category`, `fodmapLevel`, `fodmapGroups`, `servingNote`, `sources`, `confidence`, `isCustom`, `isFavorite`

#### `meal_events`
- `id`, `occurredAt`, `mealType`, `notes`

Current `MealType` values:
- `BREAKFAST`
- `LUNCH`
- `DINNER`
- `OTHER`

Legacy `SNACK` and `DRINK` values are mapped to `OTHER` when read.

#### `meal_ingredients`
- composite PK: `mealId`, `ingredientId`
- also stores `quantityNote`

#### `outcome_events`
- `id`, `occurredAt`, `gasLevel`, `bristolType`, `logMode`, `notes`
- `gasLevel` uses the 1–3 scale in current logic
- `logMode`: `COMBINED`, `GAS_ONLY`, `BRISTOL_ONLY`

#### `fodmap_progress`
- single-row table (`id = 1`)
- stores current step, onboarding flags, per-subgroup tolerances, and `lastRetestReminderAt`

`FodmapStep`:
- `NOT_STARTED`
- `FIRST_LINE`
- `STEP1_RESTRICTION`
- `STEP2_REINTRODUCTION`
- `STEP3_PERSONALIZATION`
- `EXITED`

`FodmapTolerance`:
- `UNKNOWN`
- `TOLERATED`
- `LIMIT`
- `AVOID`

#### `challenge_sessions`
- `id`, `fodmapSubgroup`, `dayNumber`, `sequenceDay`, `scheduledAt`, `completedAt`, `status`, `challengeFood`, `portionText`, `gasLevel`, `bristolType`, `symptomNotes`

`ChallengeStatus` (domain enum, mirrored in `ChallengeStatusSql` for Room queries):
- `PENDING`
- `SCHEDULED`
- `COMPLETED`
- `STOPPED`
- `SKIPPED`

---

## Domain Logic

### CorrelationEngine
Core suspect-ingredient algorithm. It measures **association**, not causation.

For each ingredient:
1. Find meals containing the ingredient in the selected date range
2. Search for qualifying outcomes within `windowHours`
3. Count suspect vs clear exposures
4. Compute `suspectRatio`
5. Compute score as `ratio * ln(total + 1) * 100`, clamped `0..100`
6. Derive confidence from exposure count

Current configurable thresholds:
- Gas: `gasLevel >= gasThreshold`, default `2`
- Bristol: `bristolType >= bristolThreshold`, default `5`

`SuspectResult` includes:
- `score`
- `suspectRatio`
- `confidence` and `confidencePercent`
- `averageOnsetHours`
- `onsetHistogram`
- `excludedCount`
- `baselineComparison`

Also present in the engine:
- ingredient-pair analysis via `analyzePairs(...)` — surfaced in `AnalysisScreen` (top 10)
- trend helpers via `CorrelationTrendEngine`
- `monthsForAllRange(...)` capped to 24 months

### FodmapPhaseManager
Pure gating rules:
- start Step 1 only after onboarding + eligibility + first-line completion
- proceed to Step 2 after at least 14 days with improvement
- exit Step 1 after 42 days without improvement
- proceed to Step 3 after all subgroup challenges complete

### FodmapToleranceDeriver
Derives subgroup tolerance from challenge completion status:
- day-1 stop => usually `AVOID`
- later stop / partial completion => usually `LIMIT`
- full completion => `TOLERATED`

### FodmapSubgroupGroups
Maps FODMAP subgroups to ingredient group tags used in filtering.

### GasSeverity
Current gas model:
- `1 = Minimum`
- `2 = Average`
- `3 = Excessive`

Includes migration helper from the older 1–10 scale.

### StartupPlan
Pure function `calculateStartupPlan(...)` decides:
- whether to clear legacy meals
- whether to run gas-scale migration
- whether to schedule or cancel daily reminders (and at what time)

---

## DataStore Preferences

`SettingsRepository` currently stores:

| Key | Default | Notes |
|-----|---------|-------|
| `analysis_window_hours` | 24 | `1..24` |
| `gas_threshold` | 2 | `1..3` |
| `bristol_threshold` | 5 | `1..7` |
| `date_range_filter` | `ALL` | `ALL`, `THREE_MONTHS`, `SIX_MONTHS`, `TWELVE_MONTHS` |
| `onboarding_shown` | false | UI flag |
| `diary_logging_tip_shown` | false | one-time tip |
| `last_analysis_update` | — | timestamp |
| `ingredient_seed_version` | 0 | seed migration |
| `meals_clear_version` | 0 | legacy meal wipe flag (migrates from `meals_wiped_v1`) |
| `theme_mode` | `SYSTEM` | `LIGHT`, `DARK`, `SYSTEM` |
| `app_language` | `ENGLISH` | `ENGLISH`, `FRENCH` |
| `daily_reminders_enabled` | false | daily meal reminders |
| `daily_reminder_hour` | 20 | 24h clock |
| `daily_reminder_minute` | 0 | |
| `gas_scale_version` | 0 | migration flag |

Important constants:
- `REQUIRED_MEALS_CLEAR_VERSION = 2`
- `REQUIRED_GAS_SCALE_VERSION = 1`
- `DEFAULT_DAILY_REMINDER_HOUR = 20`
- `DEFAULT_DAILY_REMINDER_MINUTE = 0`
- `IngredientRepository.INGREDIENT_SEED_VERSION = 5`

Enum parsing uses validated `parseOrNull` helpers (`DateRangeFilter`, `ThemeMode`, `AppLanguage`, `OutcomeAnalysisType`, `ChallengeStatus.fromStored`) — do not call raw `valueOf()` on untrusted strings.

---

## CSV Format

`DiaryCsvFormat.VERSION = 2`

Sections:
- `[MEALS]`
- `[OUTCOMES]`
- `[FODMAP_PROGRESS]`

V2 adds `timestamp_epoch` columns. Legacy v1 and bilingual legacy section markers are still parsed for import compatibility.

Import uses **replace-existing** semantics (clears diary data before import).

---

## Notifications / Scheduling

There are two reminder systems:

### Daily meal reminders
- `DailyReminderScheduler` schedules a `DailyReminderWorker`
- Worker checks whether any meal has been logged today
- If none, `NotificationHelper.showDailyMealReminder()` posts a notification
- User controls this via Settings

### FODMAP reminders
- `FodmapNotificationScheduler` handles:
  - Step 1 phase reminders for days 14/21/28 via WorkManager
  - Step 2 challenge reminders via exact/fallback alarms
- `FodmapChallengeAlarmReceiver` posts challenge notifications
- `FodmapBootReceiver` reschedules reminders after boot or app update
- `FodmapNotificationHelper` creates channels and deep-links notifications into the app
- `FodmapReminderTime` computes 08:00 local trigger times for challenge reminders

Manifest permissions:
- `POST_NOTIFICATIONS`
- `RECEIVE_BOOT_COMPLETED`
- `SCHEDULE_EXACT_ALARM`
- `WAKE_LOCK`

---

## Bundled Assets

```text
app/src/main/assets/
├── ingredients.json
├── fodmap/
│   ├── challenges.json
│   ├── food_chart.json
│   └── education/
│       ├── first_line_advice.md
│       ├── portion_size.md
│       ├── substitution_vs_elimination.md
│       ├── what_are_fodmaps.md
│       ├── when_to_stop.md
│       └── why_three_steps.md
└── locales/fr/
    ├── ingredients.json
    └── fodmap/
        ├── challenges.json
        ├── food_chart.json
        └── education/...
```

The app ships localized bundled content for French, not just localized strings.

### FODMAP challenge subgroups
Defined in `FodmapSubgroupGroups.ALL_SUBGROUPS`:
- `LACTOSE`
- `EXCESS_FRUCTOSE`
- `SORBITOL`
- `MANNITOL`
- `GOS`
- `FRUCTANS`

### Regenerating ingredients
```powershell
powershell -ExecutionPolicy Bypass -File scripts/generate_ingredients.ps1
```

After regenerating bundled ingredient data, bump `INGREDIENT_SEED_VERSION` in `IngredientRepository`.

---

## Theme / Localization

### Theme
- Material 3
- User-selectable `LIGHT`, `DARK`, or `SYSTEM`
- `FodmapGuideThemeHost` reads persisted theme mode and wraps `FodmapGuideAppRoot`

### Localization
- English and French supported
- `LocaleHelper.apply()` runs asynchronously in `FodmapGuideApp.onCreate()` and triggers `ActivityRecreator.recreate()`
- English uses explicit `en-US` tag (bare `en` would clear the app locale override on non-English devices)
- Changing language in Settings refreshes localized bundled ingredient/FODMAP data and recreates the activity

---

## Build & Development

Do **not** treat this environment as the normal Android build/deploy loop. The user builds and installs from Android Studio.

### Requirements
- Android Studio Ladybug (2024.2+) or newer
- JDK 17
- Android SDK 35

### Only run Gradle when explicitly asked
Potential commands:

```bash
./gradlew test
./gradlew connectedAndroidTest
./gradlew assembleDebug
./gradlew detekt
```

Detekt is configured **warn-only** (`ignoreFailures = true`) — use for local hygiene, not CI gate yet.

### Key Config Files
| File | Role |
|------|------|
| `settings.gradle.kts` | Root project name + modules |
| `build.gradle.kts` | Plugin versions |
| `gradle/libs.versions.toml` | Dependency version catalog |
| `app/build.gradle.kts` | Android config, dependencies, Room schema export |
| `app/src/main/AndroidManifest.xml` | Activity, providers, receivers, permissions, locale config |
| `app/src/main/res/xml/file_paths.xml` | FileProvider paths |
| `app/schemas/...` | Room schema history |
| `.cursorrules` | AI-enforced architecture and change-location rules |

---

## Testing

| Type | Location | Coverage |
|------|----------|----------|
| Unit | `domain/analysis/CorrelationEngineTest.kt` | Correlation windows, thresholds, scoring |
| Unit | `domain/fodmap/FodmapPhaseManagerTest.kt` | Phase gate rules |
| Unit | `domain/fodmap/FodmapToleranceDeriverTest.kt` | Tolerance derivation |
| Unit | `domain/model/GasSeverityTest.kt` | Gas-scale logic |
| Unit | `domain/startup/StartupPlanTest.kt` | Startup migration/reminder decisions |
| Unit | `notification/FodmapReminderTimeTest.kt` | Reminder timing |
| Unit | `data/csv/DiaryCsvTest.kt` | CSV formatting/parsing (v1 + v2) |
| Unit | `ui/navigation/DeepLinkParserTest.kt` | Deep-link + route-arg parsing |
| Unit | `rules/UiCrossFeatureImportTest.kt` | Phase 3 UI package boundary enforcement |
| Instrumented | `androidTest/.../MainActivityTest.kt` | Basic app launch smoke test |

Strength is in domain/unit coverage; UI/repository integration coverage is comparatively light.

---

## Known Gaps / Risks

1. UI/integration test coverage is still limited.
2. CSV import uses replace-existing flow rather than a richer merge workflow.
3. Exact FODMAP challenge alarms depend on platform capability/permission and may fall back on newer Android versions.
4. Some UI files exceed the 250-line target (e.g. `AnalysisScreen.kt`) — candidates for future splitting.

---

## Medical Disclaimer

This app is for **educational purposes only**. It does not provide medical advice. FODMAP ratings are estimates, not lab-tested values. Correlation analysis does not prove causation. Users should consult a registered dietitian or healthcare provider.

### Clinical Sources
- [Monash 3-step FODMAP Diet](https://www.monashfodmap.com/documents/5/3-step_FODMAP_Diet.pdf)
- [NICE CG61 — IBS](https://www.nice.org.uk/guidance/cg61)
- [AGA Diet in IBS update (2022)](https://www.gastrojournal.org/article/S0016-5085(21)04084-1/fulltext)

---

## Key Kotlin Source Index

### Application
- `MainActivity.kt` — single activity, intent extras → `DeepLink`
- `FodmapGuideApp.kt` — Hilt application, async locale bootstrap, WorkManager config

### Data layer
- `data/local/AppDatabase.kt` — Room DB version 2
- `data/csv/DiaryCsvFormat.kt` — CSV v2 format + legacy parsing
- `data/preferences/SettingsRepository.kt` — DataStore-backed settings
- `data/repository/IngredientRepository.kt` — seed (`INGREDIENT_SEED_VERSION = 5`), search, favorites, locale refresh, custom ingredients
- `data/repository/DiaryRepository.kt` — diary CRUD and timeline composition
- `data/repository/AnalysisRepository.kt` — analysis orchestration
- `data/repository/FodmapRepository.kt` — FODMAP workflow state + assets
- `data/repository/ExportRepository.kt` — CSV/PDF export
- `data/repository/ImportRepository.kt` — CSV import (replace-existing)
- `data/repository/DailyReminderScheduler.kt` — daily reminder scheduling
- `data/repository/FodmapNotificationScheduler.kt` — FODMAP reminder scheduling

### Domain
- `domain/analysis/CorrelationEngine.kt`
- `domain/analysis/CorrelationTrendEngine.kt` — weekly intensity trend bins
- `domain/analysis/OutcomeAnalysisType.kt` — gas/Bristol analysis mode + `parseOrNull`
- `domain/fodmap/FodmapPhaseManager.kt`
- `domain/fodmap/FodmapToleranceDeriver.kt`
- `domain/fodmap/ChallengeStatus.kt` — domain enum + `fromStored`
- `domain/fodmap/ChallengeStatusSql.kt` — Room SQL status literals
- `domain/fodmap/FodmapSubgroupGroups.kt` — subgroup list + group tag mapping
- `domain/model/GasSeverity.kt`
- `domain/startup/StartupPlan.kt` — pure startup decision logic

### Notifications / workers
- `notification/NotificationHelper.kt`
- `notification/FodmapNotificationHelper.kt`
- `notification/FodmapBootReceiver.kt`
- `notification/FodmapChallengeAlarmReceiver.kt`
- `notification/FodmapReminderTime.kt`
- `worker/DailyReminderWorker.kt`
- `worker/FodmapReminderWorker.kt`

### UI
- `ui/AppRoot.kt` — `FodmapGuideAppRoot`: scaffold, bottom bar, deep links, logging tip
- `ui/AppNavigationViewModel.kt` — one-time diary logging tip state
- `ui/navigation/AppNavHost.kt` — NavHost + composable route wiring
- `ui/navigation/Routes.kt` — route constants/helpers
- `ui/navigation/DeepLink.kt` — typed notification deep links + `parse()`
- `ui/navigation/RouteArgParsing.kt` — `parseOutcomeAnalysisTypeOrNull`
- `ui/startup/StartupViewModel.kt`, `StartupInitializer.kt` — startup orchestration
- `ui/theme/Theme.kt`, `ThemeHost.kt` (`FodmapGuideThemeHost`), `SemanticColors.kt`
- `ui/locale/LocaleHelper.kt`, `LocaleViewModel.kt`, `ActivityRecreator.kt`
- `ui/diary/*` — `DiaryScreen`, `LogMealScreen`, `LogOutcomeScreen`, `LogScreenComponents`
- `ui/analysis/*` — suspects, pairs, trends, detail
- `ui/add/AddChooserScreen.kt` — thin meal/outcome chooser
- `ui/organizer/*` — ingredient browser, detail, custom ingredient
- `ui/fodmap/*` — per-screen files + `ChallengeCard`, `Step2Timeline`
- `ui/export/ExportScreen.kt`
- `ui/more/*` — `MoreScreen`, `SettingsScreen`, separate ViewModels
- `ui/common/*` — `AppBottomBar`, `ChartComponents` (`ChartAxisConfig`), `LocalizedLabels`, selectors

---

## Coding Conventions

- Hilt throughout: `@HiltViewModel`, `@AndroidEntryPoint`, `@HiltWorker`, singleton repositories
- UI is reactive with `collectAsStateWithLifecycle()`
- Routes centralized in `Routes.kt`; NavHost wiring in `AppNavHost.kt`
- App remains offline-first and privacy-first
- Room stores enums as strings; parse with validated helpers
- ViewModels expose `StateFlow`; repositories commonly expose `Flow`
- Domain layer is Kotlin-only, Android-free, and unit-testable
- No `runBlocking` in production paths
- Prefer bulk DAO APIs over N+1 query loops

---

## Common Tasks for AI Assistants

| Task | Where to look |
|------|---------------|
| Add a screen | `ui/navigation/Routes.kt`, `ui/navigation/AppNavHost.kt`, screen + ViewModel |
| Change analysis logic | `domain/analysis/CorrelationEngine.kt`, `data/repository/AnalysisRepository.kt` |
| Change gas scale behavior | `domain/model/GasSeverity.kt`, diary/outcome UI, settings |
| Change FODMAP phase rules | `domain/fodmap/FodmapPhaseManager.kt`, `data/repository/FodmapRepository.kt` |
| Update reminders | `DailyReminderScheduler`, `FodmapNotificationScheduler`, `notification/`, `worker/` |
| Update CSV format/import/export | `data/csv/DiaryCsvFormat.kt`, `ExportRepository`, `ImportRepository`, `DiaryCsvTest` |
| Update localized bundled content | `app/src/main/assets/` and `app/src/main/assets/locales/fr/` |
| Update theme/localization | `ui/theme/`, `ui/locale/`, `SettingsRepository.kt` |
| Add ingredient fields | entity/model/repository/assets + bump `INGREDIENT_SEED_VERSION` |
| Touch DB schema | `AppDatabase.kt`, entities, `app/schemas/...` |
| Add startup migration | `domain/startup/StartupPlan.kt` + `StartupInitializer.kt` + `StartupPlanTest` |
| Add deep link | `DeepLink.kt`, `MainActivity.kt`, `FodmapGuideAppRoot`, notification helper |
