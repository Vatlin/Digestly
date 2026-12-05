# Locale Feature

## Entry points
- `LocaleViewModel.kt`: `setLanguage(language: AppLanguage)` refreshes seeded assets, and clears locale caches. The activity is not recreated.

## Data flow
UI
  ↓
`LocaleViewModel`
  ↓
`IngredientRepository.refreshBundledLocale(...)` +
`FodmapRepository.clearLocaleCache()`
  ↓
Compose recomposes with the new strings; `MainActivity` handles the locale configuration change itself.

## Key invariants
- Locale changes must refresh both ingredient and FODMAP bundled content.
- Keep this feature Android-facing: it is allowed to call app-locale helpers.

