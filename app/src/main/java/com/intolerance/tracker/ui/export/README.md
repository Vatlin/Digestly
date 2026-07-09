# Export / Import Feature

## Entry points
- `ExportScreen.kt`: Compose UI + `ExportViewModel` usage
- `ExportRepository.kt`: CSV + PDF generation
- `ImportRepository.kt`: CSV parsing + applying to Room via repositories/DAOs
- CSV parsing tests live in `app/src/test/.../DiaryCsvTest.kt`

## Data flow (offline-first)
UI
  ↓
`ExportViewModel`
  ↓
`ExportRepository` / `ImportRepository`
  ↓
`DiaryRepository` / `Room DAOs`

## Key invariants
- Import supports warnings; do not silently ignore parse errors.
- “Replace existing” must delete the same dataset export/load expects (meals + outcomes, plus FODMAP progress if present).

## AI editing guidance
- When changing CSV format, update `DiaryCsvFormat`, import logic, export logic, and the CSV unit tests as a single cohesive change.

