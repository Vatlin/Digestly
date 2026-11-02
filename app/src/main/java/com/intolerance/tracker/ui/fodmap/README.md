# FODMAP Protocol Feature

## Entry points
- `FodmapHubScreen.kt`: hub + phase CTA logic (Compose)
- `FodmapOnboardingScreen.kt`: onboarding flow (Compose)
- `FodmapStep1Screen.kt`: step 1 elimination UI (Compose)
- `FodmapStep2Screen.kt`: step 2 challenge timeline + actions (Compose)
- `FodmapStep3Screen.kt`: step 3 read-only results per subgroup, styled like Step 2 (Compose)
- `FodmapFoodChartScreen.kt`: food chart UI (Compose)
- `FodmapEducationScreen.kt`: education articles UI (Compose)
- `FodmapViewModel.kt`: `FodmapHubState`, food chart resolution, and user actions
- `FodmapRepository.kt`: persistence + challenge scheduling state + asset loading
- `FodmapNotificationScheduler.kt` + `NotificationHelper.kt`: WorkManager/Alarm scheduling + notifications

## Data flow (offline-first)
Compose UI
  ↓
`FodmapViewModel` (orchestrates UI actions)
  ↓
`FodmapRepository` (state machine + derives tolerances)
  ↓
Room DAOs + local bundled assets
  ↓
platform scheduling (`FodmapNotificationScheduler`, receivers)

## Key invariants
- Step progression is gated by pure domain rules (`FodmapPhaseManager`) and persisted progress (`FodmapProgressEntity`).
- Challenge notification scheduling must be kept consistent with scheduler/receiver logic.
- Avoid adding new `runBlocking` calls in production asset paths.
- Step 3 is a read-only view of Step 2 results. Do not add manual tolerance edits; change the challenge results instead.

## AI editing guidance
- When editing step transitions or challenge queuing, prefer changing `FodmapRepository` + domain rules, then update scheduler/receivers as needed.
- When editing UI, keep heavy derivations out of Composables; add/extend repository APIs or domain helpers first.

