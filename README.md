# Digestly (FODMAP Guide)

Local-only Android app to track meals by ingredient, log gas (**1–3**) and Bristol stool scale (1–7), run local correlation analysis with **physiological min–max time bands**, and follow an evidence-based FODMAP 3-step protocol.

## Features

- **Diary** — log meals with ingredients; combined or separate gas/Bristol entries
- **FODMAP Advisor** — eligibility check, education hub, 3-step protocol with reintroduction challenges
- **Ingredient database** — 204 curated raw ingredients with FODMAP traffic-light estimates
- **Analysis** — with-vs-without symptom rates per ingredient, per FODMAP group and per ingredient pair, labelled by evidence level (no numeric score); onset histogram; weekly share of logged days with symptoms; gas default band 3–12h; Bristol bands per stool type (types 1–2 or ≥ threshold count as symptoms)
- **Export** — CSV and PDF via Android share sheet

## Requirements

- Android Studio Ladybug (2024.2+) or newer
- JDK 17
- Android SDK 37 (compileSdk), targetSdk 36

## Build

1. Open this folder in Android Studio
2. Sync Gradle
3. Run on device/emulator (API 26+)

Or from terminal (after SDK/JDK installed):

```bash
./gradlew assembleDebug
```

Generate/regenerate ingredient database:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/generate_ingredients.ps1
```

## Architecture

- Kotlin + Jetpack Compose + Material 3
- Room (SQLite) — all user data on device. Schema version 3; migrations 1→2 and 2→3 only. No destructive fallback: a missing migration fails loudly instead of wiping the diary.
- Hilt dependency injection
- Vico charts for analysis visualizations
- No network permission — fully offline

AI assistants: see [PROJECT_CONTEXT.md](PROJECT_CONTEXT.md) and always-on rules in [`.cursor/rules/`](.cursor/rules/) (`core-constraints.mdc`, `workflow.mdc`).

## Medical disclaimer

This app is for educational purposes only. It does not provide medical advice. FODMAP ratings are estimates, not lab-tested values. Correlation analysis does not prove causation. Consult a registered dietitian or healthcare provider.

## Sources

- [Monash 3-step FODMAP Diet](https://www.monashfodmap.com/documents/5/3-step_FODMAP_Diet.pdf)
- [NICE CG61 — IBS](https://www.nice.org.uk/guidance/cg61)
- [AGA Diet in IBS update (2022)](https://www.gastrojournal.org/article/S0016-5085(21)04084-1/fulltext)
