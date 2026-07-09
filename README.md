# FODMAP Guide

Local-only Android app to track meals by ingredient, log gas (1–10) and Bristol stool scale (1–7), run statistical correlation analysis (up to 24h delayed symptoms), and follow an evidence-based FODMAP 3-step protocol.

## Features

- **Diary** — log meals with ingredients; combined or separate gas/Bristol entries
- **FODMAP Advisor** — eligibility check, education hub, 3-step protocol with reintroduction challenges
- **Ingredient database** — ~150 curated raw ingredients with FODMAP traffic-light estimates
- **Analysis** — Top Suspects ranking (score, confidence, suspect ratio), onset histogram, trend charts
- **Export** — CSV and PDF via Android share sheet

## Requirements

- Android Studio Ladybug (2024.2+) or newer
- JDK 17
- Android SDK 35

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
- Room (SQLite) — all user data on device
- Hilt dependency injection
- Vico charts for analysis visualizations
- No network permission — fully offline

## Medical disclaimer

This app is for educational purposes only. It does not provide medical advice. FODMAP ratings are estimates, not lab-tested values. Correlation analysis does not prove causation. Consult a registered dietitian or healthcare provider.

## Sources

- [Monash 3-step FODMAP Diet](https://www.monashfodmap.com/documents/5/3-step_FODMAP_Diet.pdf)
- [NICE CG61 — IBS](https://www.nice.org.uk/guidance/cg61)
- [AGA Diet in IBS update (2022)](https://www.gastrojournal.org/article/S0016-5085(21)04084-1/fulltext)
