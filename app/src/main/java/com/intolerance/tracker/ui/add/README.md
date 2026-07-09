# Add Logging Feature

## Entry points
- `AddChooserScreen.kt`: chooses between meal logging and outcome logging.
- Navigation is wired from `AppRoot.kt` using route constants in `ui/navigation/Routes.kt`.

## Data flow
UI
  ↓
navigation to `LogMealScreen` / `LogOutcomeScreen`

## Key invariants
- This package should stay “thin”: no business logic, no repository orchestration.

