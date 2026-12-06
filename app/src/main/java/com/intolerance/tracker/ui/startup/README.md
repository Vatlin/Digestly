# Startup Feature

## Entry points
- `StartupViewModel.kt`: `StartupViewModel.initialize()` + `StartupState`.

## Data flow (idempotent init)
Initialization should orchestrate, in order:
- ingredient seeding + localized bundled refresh
- FODMAP DB initialization
- legacy migrations (meal wipe if required; gas-scale migration)
- reminder scheduling restore/cancel
- FODMAP scheduler reschedule

## Key invariants
- Initialization must be safe across recomposition and only run once per app start.
- Keep orchestration centralized here (or in a dedicated initializer extracted from it).
- Avoid blocking operations; use coroutines via `viewModelScope`.
- Fresh install sets `language_prompt_pending`; the language step itself lives in `ui/onboarding`.
- `AppIntroRule.kt`: when the first-launch slides (`ui/onboarding`) are shown.
