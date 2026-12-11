# Releasing Digestly on F-Droid (reproducible builds)

Digestly is published on F-Droid with **reproducible builds**. F-Droid rebuilds the app from the tagged source, and compares the result with the APK the developer signed and attached to the GitHub release. When the two match, F-Droid ships the **developer-signed** APK. Users then get the same signature from every source that ships this APK, and updates keep working.

The recipe kept in this folder ([com.intolerance.tracker.yml](com.intolerance.tracker.yml)) mirrors `metadata/com.intolerance.tracker.yml` in [fdroiddata](https://gitlab.com/fdroid/fdroiddata).

## How it fits together

| Piece | Where | Role |
|---|---|---|
| Tag `vX.Y.Z` | GitHub | Exact source F-Droid builds (`UpdateCheckMode: Tags`). |
| `Digestly-X.Y.Z.apk` | GitHub release `vX.Y.Z` | Developer-signed reference APK (`Binaries:` in the recipe). |
| `AllowedAPKSigningKeys` | Recipe | SHA-256 of the F-Droid release certificate:<br>`03df40b6a2ba5d9bc79881fac3ab699c3fb3bc14ad0fa8daf79e2d14f20893f4` |
| `gradleprops: unsignedRelease` | Recipe | Builds the release without a keystore (`-PunsignedRelease`). |

F-Droid's build server compiles the unsigned APK and downloads the reference APK. It then copies the signature onto its own build with [apksigcopier](https://github.com/obfusk/apksigcopier) and checks that the signature still verifies. This only works if the two APKs are byte-for-byte identical apart from the signature.

## Signing keys

- **F-Droid / GitHub APKs** are signed with a dedicated release key (certificate `CN=vatlinch`, fingerprint above).
- **Google Play** bundles are signed with the separate Play upload key. Google re-signs them for Play.
- **Never mix them.** If the F-Droid key is lost, F-Droid users can no longer receive updates, so keep it backed up with its passwords. Don't put a real name in a key's certificate: anyone can read it in every APK.

## What makes the build reproducible

Each of these broke, or would have broken, the comparison:

1. **Same commit.** AGP embeds the git commit in `META-INF/version-control-info.textproto`. The signed APK must be built from **exactly** the tagged commit, and the recipe's `commit:` must be that same commit. A later, untagged commit of `main` never matches, even with no code changes.
2. **LF line endings.** F-Droid builds on Linux. [.gitattributes](../../.gitattributes) forces LF so that packaged assets are identical when building on Windows. Keep `core.autocrlf=false` in the local clone, and re-checkout after changing it.
3. **No dependency metadata block.** AGP adds an encrypted "Dependency metadata" entry to the APK signing block, and F-Droid's `check apk` job rejects it. `dependenciesInfo { includeInApk = false }` in [app/build.gradle.kts](../../app/build.gradle.kts) turns it off. The Play bundle keeps it.
4. **Same toolchain.** Gradle wrapper, AGP and R8 versions come from the repository, so building in Android Studio and on F-Droid gives the same dex. Don't build with a locally modified wrapper or plugin version.

## Release steps

1. **Bump the version** in `app/build.gradle.kts`: `versionName` and `versionCode`. The versionCode must not have been used on Play before.
2. **Add the changelogs**, `fastlane/metadata/android/<lang>/changelogs/<versionCode>.txt`, for `en-US` and `fr-FR`.
3. **Commit and push to `main`**, then tag that commit and push the tag:
   ```
   git tag -a vX.Y.Z -m "Digestly X.Y.Z"
   git push origin vX.Y.Z
   ```
4. **Build the signed APK** from the tag:
   - check out the tag (`git checkout vX.Y.Z`) and make sure `git status` is clean;
   - in Android Studio, go to **Build → Generate Signed App Bundle or APK → APK**, choose the **F-Droid release key**, then **release**;
   - output: `app/release/app-release.apk`.
5. **Check the APK** before publishing:
   ```
   apksigner verify --print-certs app/release/app-release.apk
   ```
   The certificate SHA-256 must be the fingerprint above. Check that the APK has no dependency metadata block; F-Droid's `check apk` job reports it as `extra signing block 'Dependency metadata'`.
6. **Publish the GitHub release** `vX.Y.Z` with the APK attached as `Digestly-X.Y.Z.apk`. The name must match the recipe's `Binaries:` pattern `v%v/Digestly-%v.apk`.
7. **Build the Play bundle** (AAB, Play upload key) for Google Play as usual, then go back to `main` (`git checkout main`).
8. **F-Droid picks the release up by itself.** `checkupdates` sees the new tag and adds a build entry to the recipe (`AutoUpdateMode: Version`), and the build server then verifies the reference APK. No merge request is needed for regular updates. Update the copy of the recipe in this folder when the fdroiddata one changes.

## Checking reproducibility locally (optional)

F-Droid's unsigned APK can be downloaded from the artifacts of the `fdroid build` job in a fdroiddata pipeline. Then:

```
pip install apksigcopier
apksigcopier compare app/release/app-release.apk --unsigned app-release-unsigned.apk
```

If `compare` cannot find `apksigner`, use `copy` instead. Copy the signature onto the unsigned APK, then check that the result is byte-for-byte identical to the signed APK:

```
apksigcopier copy app/release/app-release.apk app-release-unsigned.apk copied.apk
sha256sum copied.apk app/release/app-release.apk
```

## Troubleshooting

| Symptom in the fdroiddata pipeline | Cause | Fix |
|---|---|---|
| `fdroid rewritemeta` fails | CRLF line endings, or fields in the wrong order or spacing | Save the recipe with LF. Keep an empty line before and after `AllowedAPKSigningKeys`. |
| `check apk`: `extra signing block 'Dependency metadata'` | AGP dependency info in the signed APK | Keep `dependenciesInfo.includeInApk = false`. An already published APK can have that block removed without re-signing: the v2 signature does not cover it. |
| Reference binary does not match | Built from another commit, CRLF files, or a different toolchain | Rebuild from the exact tag, with a clean LF checkout. |
| Pipeline from the fork fails at once with no jobs | Fork has no CI runners | Ask a maintainer on the merge request to re-run the pipeline. |
