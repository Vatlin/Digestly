# Diary Feature

## Entry points
- `DiaryScreen.kt`: timeline UI (Compose)
- `DiaryViewModel.kt`: `DiaryUiState` composition + user actions (delete)
- `LogMealScreen.kt`: meal logging + editing UI
- `LogOutcomeScreen.kt`: symptom/outcome logging + editing UI
- `LogScreenComponents.kt`: shared log-screen UI helpers (e.g. `CompactDateTimeField`)
- `LogViewModels.kt`: meal/outcome logging + editing state

## Data flow (offline-first)
Compose UI
  ↓
`DiaryViewModel` / log view models
  ↓
`DiaryRepository` (data orchestration)
  ↓
Room DAOs (`MealDao`, `OutcomeDao`)

## Key invariants
- Timeline items are derived from `DiaryViewModel` by combining:
  - `DiaryRepository.meals` (ordered by `occurredAt DESC`)
  - `DiaryRepository.outcomes` (ordered by `occurredAt DESC`)
- Meal ingredient display is resolved via meal ingredient links; avoid moving that work into Composables.

## AI editing guidance
- If changing the timeline composition, do it in `DiaryViewModel.buildTimeline(...)` and/or add bulk repository/DAO methods to avoid N+1 query patterns.
- Keep `*State` data classes small and stable (annotated for Compose stability).

