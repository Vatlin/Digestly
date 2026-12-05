# Audit report — Digestly / FODMAP Guide (com.intolerance.tracker)

Date: 2026-11-02 (supersedes the 2026-10-30 report). Read-only review of the working tree, including uncommitted changes (v1.0.4, versionCode 5). Nothing was built or run. Three parallel reviewers covered: re-verification of the previous report, the uncommitted diff, and areas not covered before. Every High/Medium below was re-read in code. Line numbers are approximate; "unverified" items were not confirmed. Paths are relative to `app/src/main/java/com/intolerance/tracker/` unless they start with `app/`, `store/` or a root file.

## Resolution status (after the fix batches, 2026-11-02)

Seven batches were applied, one commit each (see `git log`). Nothing was built or run: the code was changed by reading only. First build in Android Studio will generate `app/schemas/.../4.json` (DB v4); commit it, `MigrationTest` needs it.

| Finding | Status | Where |
|---|---|---|
| N0 untracked build files | fixed | commit "track build-critical sources"; `app/release/`, `scripts/__pycache__/` ignored |
| N11 the personal notes file | fixed going forward | untracked + ignored. It is still in the already-pushed git history (history was not rewritten) |
| `CONTACT_EMAIL` placeholders | fixed | `store/` now uses digestly.public504@passmail.net |
| N3 corrupt DataStore crash / meals wipe | fixed | `ReplaceFileCorruptionHandler`; the "clear meals" startup step is removed |
| N4 + M2 silent link loss | fixed | alias loading throws on a bad asset; drops are logged; 5 retired ids listed as `intentionalDrops`; `AliasAssetTest` checks all 183 released ids |
| M3 externalId uniqueness | fixed | DB v4, `MIGRATION_3_4` dedupes, unique index + `ingredientId` index |
| N1 Step 2 reminders stop | fixed | planner falls back to next 08:00; tests updated |
| N2 empty board "complete" | fixed | `isComplete` needs subgroups; button disabled while loading; navigation only after `startStep3()` returns true |
| N5 double save / crash | fixed | `isSaving` guard, failure snackbar, result via state |
| N6 process-death state | fixed | drafts in `SavedStateHandle` (edits reload from the DB) |
| N7 dates in French | fixed | `DatePatterns` (+ `DatePatternsTest`); 12/24h follows the system |
| N8 plurals | fixed | `<plurals>` EN one/other, FR one/many/other; import/export summaries reworded count-neutral |
| N9 contrast | fixed | success `#187050` (5.31:1), warning `#9A5800` (4.89:1), stool `#7D6232` (5.03:1) on `#F0F0F0` |
| N10 chart a11y | fixed | text summary on all three chart types |
| M7 unsigned release | fixed | `packageRelease`/`packageReleaseBundle` fail without `keystore.properties` |
| M12 `toTimestamp` default | fixed | now required |
| M13 `runBlocking` at start | fixed | theme/language come from a SharedPreferences cache; the first launch after updating starts with defaults and switches once DataStore is read (no blocking, no `runBlocking` left in `main`) |
| M14 night splash | fixed | `values-night` splash is dark ONLY when the effective night mode is night. The effective mode comes from the in-app theme via `applyThemeMode` (`AppCompatDelegate` + `UiModeManager`). Do not "fix" the splash by editing the night/light colors; see `.cursor/rules/ui-design.mdc` "Splash and theme". |
| M16 / file sizes | fixed | five UI files split; no UI file over 250, no other over 350 |
| Low items | fixed | `valueOf` guards, resume-aware notification hint, private lock-screen notification, `CancellationException` rethrow, progress-only CSV import, transactions in `FodmapRepository`, PDF close + wrapping + recent exports kept, formula-guard round trip, FR food-chart BOM (+ `AssetEncodingTest`), emoji / Bristol / date-field a11y, FR `cd_bristol_type`, `TIME_SET` reschedule, launcher accent resource, Vico keep-all rule removed, `push-release.ps1` hardened |

### Not done or not verified
- **Nothing here was built or run.** `:app:detekt` is the only task executed (it passes with no findings and no baseline). Run `testDebugUnitTest` and `connectedDebugAndroidTest` in Android Studio; the instrumented tests (`IngredientReseedTest`, `LogViewModelsTest`, `ImportRepositoryTest`, `FodmapProgramTest`, `ChartAccessibilityTest`, `MigrationTest`) have never been executed and may need small fixes.
- **detekt** is strict (`ignoreFailures = false`). It was tuned rather than only fixed: Compose functions are exempt from LongMethod / LongParameterList / CyclomaticComplexMethod, `ReturnCount` allows 4 (guard clauses excluded), `TooManyFunctions` allows 35 per class, tests are excluded from complexity rules. Real extractions: CSV section writers, `PdfTextWriter`, import helpers, reseed link helpers.
- **Needs a release smoke test:** the R8 build after removing the Vico keep rule, and the new signing guard.
- **Git history:** the personal notes file was untracked but left in the already-pushed history on purpose (no rewrite).
- **Still open from the Low list:** `daysInStep` counts 24h blocks; Android 16 JobScheduler quotas for `DailyReminderWorker` unverified; verbatim book prose in assets unverified; the FODMAP alarm test relies on the Step 2 board having no time-gated doses.
- The sections below are the original findings, kept for reference.

## Verified OK
- No INTERNET permission; only `MainActivity` exported; `allowBackup="false"`; `file_paths.xml` limited to `cache-path exports/`; no `Log.*`/`println` anywhere.
- Destructive migration fallback removed; `MIGRATION_1_2` + `MIGRATION_2_3` match exported schemas 1→2→3; `MigrationTest` migrates 1→3.
- Reseed (orphan cleanup, delete, insert, favourites, remap) runs in one `withTransaction`; seed version written after commit. CSV import parses fully before a single delete+insert transaction.
- CSV: quote-aware record splitting, `% | ;` escaping, formula-injection guard, all with tests.
- `ChallengeStatus` → `ChallengeResult` + `ChallengeBoard`: no stale references; old stored values (`PENDING/SCHEDULED/SKIPPED`) normalised at startup; tolerances unchanged for every state old builds could produce.
- Correlation engine matches `analysis-domain.mdc` (only qualifying outcomes exclude; null Bristol never qualifies; no zero-width bands; empty data → INSUFFICIENT).
- Assets: 204 ingredient ids identical EN/FR; all 126 food-chart ids and all 27 alias targets resolve; seed version 19→20 for the content change.
- Strings: 518 keys EN and FR, format args match, FR non-breaking spaces before `: ; ! ?`.
- Layering: no forbidden `ui/<A>`→`ui/<B>` imports; no `!!` in `ui/`.
- targetSdk 36: edge-to-edge + `imePadding`, predictive back enabled, no orientation locks, inexact alarms.
- Docs refreshed (seed version not hard-coded, 204 ingredients, Digestly name, SDK values).

## Status of the 2026-10-30 findings
| id | status | note |
|---|---|---|
| H1 destructive migration | fixed | `MigrationTest` is schema-only (no rows asserted, no standalone 2→3). |
| H2 reseed transaction | fixed | Legacy `recoverOrphanLinksFromV5Order` still runs outside the transaction (minor). |
| H3 import transaction | fixed | |
| H4 stale docs | fixed | |
| M1 favourites on reseed | fixed | Not carried through aliases (no impact for current ids). |
| M2 silent link drops | **partial** | 5 ids shipped in v1.0.1–1.0.3 (`nutritional_yeast`, `stevia`, `psyllium_husk`, `couscous_gluten_free`, `cream`) have no alias → links deleted silently. See N4. |
| M3 externalId uniqueness | **partial** | UUID custom ids done; no unique index on `externalId`. |
| M4 / M5 CSV | fixed | |
| M6 backup | fixed | |
| M7 signing | **partial** | Missing keys fail fast, but a missing `keystore.properties` still yields an unsigned release (`app/build.gradle.kts:31,46`). |
| M8 push script | fixed | Remaining nits in Low. |
| M9 same-day reminders | **partial** | See N1. |
| M10 notification permission | fixed | |
| M11 analysis semantics | fixed | |
| M12 `toTimestamp = Long.MAX_VALUE` | **partial** | Documented only; production caller passes `now`. |
| M13 `runBlocking` in `onCreate` | open | `FodmapGuideApp.kt:50`. |
| M14 night splash | open | `app/src/main/res/values-night/themes.xml:9,11` use `window_background_light`. |
| M15 tests | partial | See "Tests to add". `FodmapReminderTimeTest.kt` was deleted. |
| M16 file sizes | partial / regressed | `ExportScreen`, `LogViewModels`, `FodmapRepository` now OK; `ui/fodmap/FodmapStep1Screen.kt` grew to 317 (limit 250). |
| Low items | mostly fixed | Still open: PDF text not wrapped (`ExportRepository.kt:163`); gas 1..3 not range-checked on import (`ImportRepository.kt:253`); size cap applied after `readText()`; no `TIME_SET` receiver; `daysInStep` is 24h blocks; `#FFFF6B5A` in launcher foregrounds; UI files over 250: `BristolStoolChart` 287, `AppNavHost` 272, `AnalysisDetailCards` 265, `DiaryParts` 255; `CONTACT_EMAIL` placeholder in `store/play-store-listing.md:52,54` and `store/privacy-policy/index.html:43,71`. |

## New findings

### High
| # | Where | Issue | Fix |
|---|---|---|---|
| N0 | `git status` | 19 new files the build needs are **untracked**: `data/repository/FodmapRepositoryHelpers.kt`, `domain/analysis/AnalysisContext.kt`, `OutcomeMatching.kt`, `domain/fodmap/ChallengeBoard.kt`, `ChallengeReminderPlanner.kt`, `domain/model/BristolScale.kt`, `ui/analysis/AnalysisGroupListSection.kt`, `ui/common/NotificationSettingsLink.kt`, `ui/diary/LogOutcomeViewModel.kt`, `ui/export/ExportViewModel.kt`, `ui/more/ContactSheet.kt`, 4 drawables (`ic_launcher_monochrome`, `ic_launcher_round_foreground`, `ic_launcher_round_monochrome`, `ic_splash_icon`), and tests (`MigrationTest`, `AliasAssetTest`, `ChallengeBoardTest`, `ChallengeReminderPlannerTest`, `StringParityTest`). A clean checkout / CI will not compile. | Commit them with the change set. Add `app/release/` (signed aab/apk + mapping.txt) and `scripts/__pycache__/` to `.gitignore`. |

### Medium
- **N1** `domain/fodmap/ChallengeReminderPlanner.kt:34-37` — with no open subgroup, `restOver.takeIf { it > now } ?: return null`. Once the rest-over 08:00 passes (alarm fired, phone off, app opened in the afternoon), nothing is ever re-armed; Step 2 reminders stop until the user answers a dose by hand. Fix: fall back to `nextMorning(now, zone)` like the open-subgroup branch; add a planner test.
- **N2** `domain/fodmap/ChallengeBoard.kt:78`, `ui/fodmap/FodmapStep2Screen.kt:90,110-111,223` — `isComplete` lost the non-empty check, so an empty board (including while loading, via `challenges.orEmpty()`) is "complete". The "All challenges done" button is enabled, and it calls `startStep3()` (async) then `onProceedStep3()` immediately; the repository re-check rejects it but the user is already on Step 3 while still in Step 2. Hub CTA (`FodmapViewModel` `step2Complete`) shares this. Fix: `subgroups.isNotEmpty() &&`; disable while `loadedChallenges == null`; navigate only after `startStep3` succeeds.
- **N3** `data/preferences/SettingsRepository.kt:23` + `ui/startup/StartupInitializer.kt:55-58` — DataStore has no `corruptionHandler`; a corrupt prefs file throws in `runBlocking` at `FodmapGuideApp.kt:50` → crash on every launch. Adding `ReplaceFileCorruptionHandler` alone is unsafe: reset prefs give `mealsClearVersion = 0`, which triggers the legacy "delete all meals". Fix: add the handler **and** retire or DB-gate the legacy meals wipe.
- **N4** `data/repository/IngredientRepository.kt:141-157,107-109` — `loadExternalIdAliases` swallows every exception and returns an empty map; a missing/malformed alias asset makes the reseed delete links for all 27 renamed ids without error. Fix: let it throw (transaction aborts, seed version stays); log dropped ids; alias or allow-list the 5 ids from M2; extend `AliasAssetTest` to "every released id resolves or is allow-listed".
- **N5** `ui/diary/LogViewModels.kt:160+`, `ui/diary/LogOutcomeViewModel.kt:103-135` — `save()` has no in-flight guard and no error handling: a double tap inserts two meals/outcomes (skews analysis); a DAO exception crashes from `viewModelScope`. `AddCustomIngredientViewModel.kt:50-57` never resets `isSaving`. Fix: `isSaving` flag + disabled button, `runCatching` → snackbar, reset on failure.
- **N6** `LogViewModels.kt:46-52`, `LogOutcomeViewModel.kt:44-50`, `ui/organizer/AddCustomIngredientViewModel.kt:29` — form state lives only in `MutableStateFlow`; process death mid-entry loses a new meal/outcome/ingredient. Fix: persist small fields via `SavedStateHandle.getStateFlow`, re-resolve ingredients by id.
- **N7** Date patterns force English order in French: `ui/diary/DiaryScreen.kt:73` `"EEE, MMM d"`, `ui/diary/LogDateTimeRow.kt:48` and `ui/fodmap/FodmapStep1Screen.kt:68` `"MMM d, yyyy"`, `FodmapStep2Screen.kt:104`, `domain/analysis/CorrelationTrendEngine.kt:56`. Fix: `DateFormat.getBestDateTimePattern(locale, …)` / `ofLocalizedDate`.
- **N8** No `<plurals>` in `strings.xml` (0 found): "%1$d hours", "Imported %1$d meals", "meal(s)" etc. give "1 heures"/"1 meals". Fix: convert count strings to plurals in EN and FR.
- **N9** Contrast (reviewer-computed): `ui/theme/SemanticColors.kt:46,50,65` warning `#A86200`, success `#1B7F5C`, stoolAccent `#8A6D3B` as 12sp badge text on `surfaceContainer #F0F0F0` (`ui/common/ListRowCard.kt:47`) are ~4.2–4.35:1, below WCAG AA 4.5. Fix: darken (~`#8F5300`, `#176B4D`, `#765C30`) and re-check.
- **N10** `ui/common/ChartComponents.kt:103-115,121,173` — Vico charts expose no semantics; TalkBack users get nothing from analysis trends. Fix: `contentDescription` summary (min/max/latest).
- **N11** the personal notes file is tracked and pushed to GitHub; line 4 contains another person's Windows user path. Fix: untrack, add to `.gitignore`, consider history.

### Low
- `ui/fodmap/FodmapViewModel.kt:90` `FodmapStep.valueOf` unguarded (scheduler/repo already guard); `LogOutcomeViewModel.kt:74` `OutcomeLogMode.valueOf` inside `onSuccess` outside `runCatching`.
- `ui/common/NotificationSettingsLink.kt:21-28` — enabled state not re-checked on `ON_RESUME`; `startActivity` unguarded.
- `notification/FodmapNotificationHelper.kt:56-60` — challenge food/portion visible on lock screen; set `VISIBILITY_PRIVATE` + public version.
- `ImportRepository.kt:65,90,106` — `runCatching` inside the transaction swallows `CancellationException`; progress-only CSV rejected as "no data"; imported progress always overwrites.
- `FodmapRepository.kt:100-114,164-189` — `startStep2` and `updateChallengeResult` not transactional (self-heals on rerun).
- `ExportRepository.kt:40,130,141-205` — each export deletes earlier exports (can break an in-progress share); `PdfDocument` not closed on exception.
- No indices on `meal_ingredients(mealId, ingredientId)` / `ingredients.externalId` — add with the M3 unique index migration.
- `DiaryCsvFormat.kt:139-140` — `unguardFormula` strips a user-typed leading `'`.
- `UTF-8 BOM` in `assets/locales/fr/fodmap/food_chart.json` (pre-existing; may break JVM parsing tests, unverified).
- A11y: date/time overlay `Box` unlabelled (`ui/diary/LogScreenComponents.kt:39-43`, unverified); emoji chip labels read aloud (`IngredientFilterBar.kt:57`, `FodmapFoodChartScreen.kt:92`); Bristol type announced twice (`SymptomPickers.kt:158-166`).
- L10n: 24h forced in `AppTimePickerDialog.kt:34` / `SettingsScreen.kt:71`; FR `cd_bristol_type` still English; `StringParityTest` checks keys only.
- Release: whole-Vico `-keep` disables shrinking for it (`app/proguard-rules.pro:18`); detekt `ignoreFailures = true` (`app/build.gradle.kts:146`); `push-release.ps1` lacks `$LASTEXITCODE` checks after commit/tag/push, existing-tag and behind-remote checks, tests before `bundleRelease`, and pushes all tags; R8 release smoke test unverified.
- `navigation/AppNavHost.kt:157-198` — `onDone` may pop a stale `navController` after recreation (unverified).
- File sizes near limit: `CorrelationEngine.kt` 333, `SettingsRepository.kt` 325, `FodmapRepository.kt` 334.
- Verbatim book prose in assets not checked (unverified).

## Recommended fix order
1. **N0** — commit the untracked sources/tests, gitignore `app/release/` and `scripts/__pycache__/` (blocks any clean build).
2. **Data safety:** N3 (corrupt prefs crash + legacy meals wipe), N4 + M2 (silent link loss), N5 (duplicate saves / crashes).
3. **FODMAP program:** N1 (reminders stop), N2 (empty board "complete" / premature navigation).
4. **Release blockers:** `CONTACT_EMAIL`, N11, M7 (fail if `keystore.properties` missing for release), M14.
5. **Quality:** N7/N8 localisation, N9/N10 accessibility, N6 process-death state, M3 unique index + indices migration.
6. Remaining Low items and file-size splits (`FodmapStep1Screen.kt` first).

## Tests to add
1. CSV export→import round trip (multi-line notes, `;`/`|`, formula chars, replace-mode rollback).
2. `IngredientRepository` reseed/remap on in-memory Room: favourites kept, aliases resolve, malformed alias asset aborts.
3. `ChallengeReminderPlanner`: rest-over morning already passed → next morning (N1); `ChallengeBoard` empty → not complete (N2).
4. `LogMealViewModel` / `LogOutcomeViewModel`: double save inserts once, error state, `SavedStateHandle` restore.
5. `FodmapNotificationScheduler`: same-day, after reboot/timezone change, notifications disabled.
6. `MigrationTest`: row preservation 1→3 and standalone 2→3.
7. `StringParityTest` extended to format args and plurals; FR date-pattern test.
8. `ImportRepository` validation: unknown enums, gas/Bristol range, oversized file.
9. `StartupInitializer` with reset prefs must not wipe meals (N3).

## How to verify (Android Studio)
- Run unit tests (`testDebugUnitTest`) and instrumented tests (`connectedDebugAndroidTest`, includes `MigrationTest`).
- Manual smoke: fresh install; upgrade install over v1.0.3 with diary data and favourites; CSV export→import round trip; dark-mode cold start; deny notifications then start Step 1/2; reach a Step 2 rest day and open the app after 08:00.
