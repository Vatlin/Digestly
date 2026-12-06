# Onboarding Feature

## Entry points
- `LanguageSelectScreen.kt`: first-launch language step (`LanguageOption.kt` rows). Preselects the device
  language and previews its own text in the tapped language. `AppRoot` shows it instead of the app shell.
- `AppIntroScreen.kt`: first-launch slides, one per main tab. `AppRoot` shows it instead of the app shell.

## Data flow
Fresh install -> `StartupInitializer` sets `app_intro_pending` -> `LanguageSelectScreen` -> Continue -> `shouldShowAppIntro(...)` ->
Skip / Get started -> `StartupViewModel.finishAppIntro()`.

## Key invariants
- Existing installs never get the flag, so an update does not show the intro.
- Slides follow the bottom bar (`AppIntroSlide.kt`); More is left out.
- The bar stays visible and highlights the current slide's tab. Tapping a tab only changes slide.
