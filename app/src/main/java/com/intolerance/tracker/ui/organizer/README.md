# Ingredients / Organizer Feature

## Entry points
- `OrganizerViewModel.kt`:
  - `IngredientBrowserState` + `IngredientBrowserViewModel` (search + filters + favorites)
- `IngredientDetailViewModel.kt`:
  - `IngredientDetailState` + `IngredientDetailViewModel`
- `AddCustomIngredientViewModel.kt`:
  - `AddCustomIngredientState` + `AddCustomIngredientViewModel`
- `IngredientDetailScreen.kt` + `IngredientDetailSections.kt` + `OrganizerScreens.kt`: Compose UI

## Data flow
Compose UI
  ↓
Feature ViewModels
  ↓
`IngredientRepository` (bundled asset seeding + favorites + custom ingredients)
  ↓
Room DAO (`IngredientDao`) + stored entities

## Key invariants
- Ingredient “externalId” is the stable identifier used by the app for navigation and linking.
- Filtering/search should remain in ViewModel/repository, not inside Composables.

## AI editing guidance
- If you change what fields are searchable/filterable, update repository query methods first, then adjust UI filtering.
- Keep state data classes stable/immutable for predictable Compose recomposition.

