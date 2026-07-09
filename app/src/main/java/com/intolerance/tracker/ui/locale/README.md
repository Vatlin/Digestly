# Locale Feature

## Entry points
- `LocaleViewModel.kt`: `setLanguage(language: AppLanguage)` refreshes seeded assets, clears locale caches, and recreates the activity.

## Data flow
UI
  ↓
`LocaleViewModel`
  ↓
`IngredientRepository.refreshBundledLocale(...)` +
`FodmapRepository.clearLocaleCache()`
  ↓
Activity recreation to apply new locale early.

## Key invariants
- Locale changes must refresh both ingredient and FODMAP bundled content.
- Keep this feature Android-facing: it is allowed to call recreation/app-locale helpers.

