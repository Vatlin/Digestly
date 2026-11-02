param(
    [ValidateSet("patch", "minor", "major")][string]$Bump = "patch",
    [string]$Note = "release"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

# Runs a native command and stops the script when it fails (PowerShell does not do that by itself).
function Invoke-Checked {
    param([scriptblock]$Command, [string]$Failure)
    & $Command
    if ($LASTEXITCODE -ne 0) { throw $Failure }
}

if ((git rev-parse --abbrev-ref HEAD) -ne "main") { throw "Not on main" }
if (git status --porcelain --untracked-files=no) { throw "Working tree not clean: commit or stash first" }

# Refuse to release from a branch that is behind the remote.
Invoke-Checked { git fetch origin main } "git fetch failed"
$behind = [int](git rev-list --count HEAD..origin/main)
if ($behind -gt 0) { throw "main is $behind commit(s) behind origin/main: pull first" }

$gradle = Join-Path $root "app\build.gradle.kts"
$content = Get-Content $gradle -Raw

$current = [version]([regex]::Match($content, 'versionName = "([^"]+)"').Groups[1].Value)
# A two-part version such as 1.0 reports Build as -1.
$currentBuild = [Math]::Max($current.Build, 0)
$newVersion = switch ($Bump) {
    "major" { [version]::new($current.Major + 1, 0, 0) }
    "minor" { [version]::new($current.Major, $current.Minor + 1, 0) }
    default { [version]::new($current.Major, $current.Minor, $currentBuild + 1) }
}

$tag = "v$newVersion"
if (git tag --list $tag) { throw "Tag $tag already exists" }

$newCode = [int]([regex]::Match($content, 'versionCode = (\d+)').Groups[1].Value) + 1
$content = $content -replace 'versionCode = \d+', "versionCode = $newCode"
$content = $content -replace 'versionName = "[^"]+"', "versionName = `"$newVersion`""
Set-Content $gradle $content -NoNewline

# Test and build first: if either fails, undo the version bump and stop before anything is committed.
try {
    Invoke-Checked { & .\gradlew.bat :app:testDebugUnitTest } "Unit tests failed"
    Invoke-Checked { & .\gradlew.bat :app:bundleRelease } "Build failed"
} catch {
    git checkout -- app/build.gradle.kts
    throw "$($_.Exception.Message), version bump reverted"
}

# Stage only the version bump, never the whole tree.
Invoke-Checked { git add app/build.gradle.kts } "git add failed"
Invoke-Checked { git commit -m "chore(release): $tag - $Note" } "git commit failed"
Invoke-Checked { git tag -a $tag -m "Release $tag" } "git tag failed"
Invoke-Checked { git push origin main } "git push (main) failed"
Invoke-Checked { git push origin $tag } "git push (tag) failed"
Write-Host "Done: $tag"
