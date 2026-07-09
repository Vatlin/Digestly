# Analysis Feature

## Entry points
- `AnalysisScreen.kt`: suspects list, weekly auto trend chart, filters
- `AnalysisViewModel.kt`: `AnalysisUiState`, diary-driven auto-refresh
- `AnalysisDetailScreen.kt`: per-ingredient summary
- `AnalysisViewModel.kt` (detail VM): `AnalysisDetailState`, diary-driven reload

## Data flow (local-first)
Compose UI → `AnalysisViewModel` → `AnalysisRepository` → `CorrelationEngine` / `CorrelationTrendEngine` + Room DAOs

## Key invariants
- `OutcomeAnalysisType` lives in `domain/analysis/`; parse via `parseOrNull` at nav boundaries.
- Weekly intensity trend is auto-scoped from earliest/latest outcomes (min 2 weeks).
- Analysis window + thresholds come from `SettingsRepository`.
- Diary changes debounce-refresh suspects and trends via `DiaryRepository` flows.

## Allowed imports
- `ui/common/*`, `ui/navigation/*`, `ui/theme/*`, `ui/locale/*`
- `domain/analysis/*`
- `data/repository/*` (via ViewModel only)

## Disallowed imports
- Other `ui/<feature>/*` packages
- `data/local/dao/*`, raw Room entities in composables (use repository/VM state)
- `runBlocking`

## AI editing guidance
- Keep UI dumb: sorting/filtering in VM; correlation math in domain.
- Add/update unit tests when touching `CorrelationEngine` or `CorrelationTrendEngine`.
