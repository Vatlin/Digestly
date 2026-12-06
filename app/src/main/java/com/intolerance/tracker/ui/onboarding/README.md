# Onboarding Feature

## Entry points
- `AppIntroScreen.kt`: first-launch slides, one per main tab. `AppRoot` shows it instead of the app shell.

## Data flow
Fresh install -> `StartupInitializer` sets `app_intro_pending` -> language prompt -> `shouldShowAppIntro(...)` ->
Skip / Get started -> `StartupViewModel.finishAppIntro()`.

## Key invariants
- Existing installs never get the flag, so an update does not show the intro.
- Slides follow the bottom bar (`AppIntroSlide.kt`); More is left out.
