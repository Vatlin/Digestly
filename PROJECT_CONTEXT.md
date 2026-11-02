# Digestly (FODMAP Guide) — Project Context Index

> Short index for AI assistants. Last updated: July 16, 2026.  
> Always-on rules live in `.cursor/rules/` — do not paste encyclopedia content into every chat.

## Executive summary

**Digestly** (FODMAP Guide, `com.intolerance.tracker`) is a local-first Android app for food intolerance tracking (especially IBS): diary logging, local correlation analysis, 204 bundled ingredients, and a Monash-style 3-step FODMAP protocol. Offline only (no INTERNET). Locales: English + French.

| Field | Value |
|-------|-------|
| Module | Single `:app` |
| Stack | Kotlin 2.2.10, Compose, Hilt 2.60, Room 2.8.4, DataStore, WorkManager |
| Gas scale | **1–3** (Minimum / Average / Excessive) |
| Analysis | Physiological min–max time bands (gas + per-Bristol-type); outcome-primary attribution |

## Always-on Cursor rules

- [`.cursor/rules/core-constraints.mdc`](.cursor/rules/core-constraints.mdc) — architecture, change-locations, Phase 3, safety
- [`.cursor/rules/workflow.mdc`](.cursor/rules/workflow.mdc) — edit in Cursor; build/install in Android Studio

## Agent-requestable topic rules (fetch when relevant)

- [`.cursor/rules/project-map.mdc`](.cursor/rules/project-map.mdc) — packages, where to edit
- [`.cursor/rules/analysis-domain.mdc`](.cursor/rules/analysis-domain.mdc) — correlation, bands, trends
- [`.cursor/rules/fodmap-domain.mdc`](.cursor/rules/fodmap-domain.mdc) — protocol, challenges, education
- [`.cursor/rules/data-schema.mdc`](.cursor/rules/data-schema.mdc) — Room, DataStore, CSV
- [`.cursor/rules/navigation-notifications.mdc`](.cursor/rules/navigation-notifications.mdc) — routes, deep links, reminders

## Feature READMEs (in-tree, stay indexed)

- `app/.../ui/analysis/README.md`, `ui/diary/`, `ui/fodmap/`, `ui/organizer/`, `ui/more/`, `ui/export/`, `ui/locale/`, `ui/startup/`, `ui/add/`
- `app/.../data/repository/README.md`

## Common tasks → start here

| Task | Look first |
|------|------------|
| Add a screen | `Routes.kt`, `AppNavHost.kt`, screen + ViewModel |
| Analysis logic | `domain/analysis/*`, `AnalysisRepository` |
| Analysis bands UI | `AnalysisBandSettingsSection`, `SettingsRepository` |
| FODMAP phases | `FodmapPhaseManager`, `FodmapRepository` |
| Reminders | `DailyReminderScheduler`, `FodmapNotificationScheduler`, `notification/` |
| CSV | `DiaryCsvFormat`, `ExportRepository`, `ImportRepository` |
| DB schema | `AppDatabase.kt`, entities, bump Room version |
| Startup migration | `StartupPlan.kt`, `StartupInitializer.kt` |

## Medical disclaimer

Educational use only — not medical advice. Correlation ≠ causation. Consult a dietitian or clinician.
