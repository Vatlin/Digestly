param(
    [ValidateSet("patch", "minor", "major")][string]$Bump = "patch",
    [string]$Note = "release"
)

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$gradle = Join-Path $root "app\build.gradle.kts"
$content = Get-Content $gradle -Raw

$current = [version]([regex]::Match($content, 'versionName = "([^"]+)"').Groups[1].Value)
$newVersion = switch ($Bump) {
    "major" { [version]::new($current.Major + 1, 0, 0) }
    "minor" { [version]::new($current.Major, $current.Minor + 1, 0) }
    default { [version]::new($current.Major, $current.Minor, $current.Build + 1) }
}

$newCode = [int]([regex]::Match($content, 'versionCode = (\d+)').Groups[1].Value) + 1
$content = $content -replace 'versionCode = \d+', "versionCode = $newCode"
$content = $content -replace 'versionName = "[^"]+"', "versionName = `"$newVersion`""
Set-Content $gradle $content -NoNewline

$tag = "v$newVersion"
git add -A
git commit -m "chore(release): $tag - $Note"
git tag -a $tag -m "Release $tag"
git push origin main
git push origin --tags
Write-Host "Done: $tag"