# Analysis Feature

## Entry points
- `AnalysisScreen.kt`: weekly symptom-day trend, top triggers (highlight cards), FODMAP groups (`AnalysisGroupListSection`), other ingredients, combinations, "How this works" sheet
- `AnalysisViewModel.kt`: `AnalysisUiState`, diary-driven auto-refresh, sort (`STRONGEST`/`MOST_DATA`), trend window (4w/12w/all)
- `AnalysisDetailScreen.kt`: verdict + with-vs-without bars, onset chart, monthly exposure chart, collapsible details
- `AnalysisDetailViewModel.kt`: `AnalysisDetailContent`, diary-driven reload
- `AnalysisSharedUi.kt`: `ExposureComparison`, `HowItWorksSheet`

## Data flow (local-first)
Compose UI → `AnalysisViewModel` → `AnalysisRepository` → `CorrelationEngine` / `CorrelationTrendEngine` + Room DAOs

## Key invariants
- `OutcomeAnalysisType` lives in `domain/analysis/`; parse via `parseOrNull` at nav boundaries.
- Results are with-vs-without comparisons per meal with an `EvidenceLevel` — no numeric score. Show evidence as text + dots (never colour alone).
- Charts in `ui/common/AnalysisComponents.kt` (`CountBarChart`, `StackedCountBarChart`) carry a TalkBack `summary`; the trend chart still uses Vico (`SafeColumnChart`).
- Analysis window + thresholds come from `SettingsRepository`.
- All user-visible text lives in `strings.xml` (EN + FR).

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
