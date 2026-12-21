param(
    [string]$Version,
    [string]$Notes = "Bug fixes and improvements.",
    [switch]$SkipPublish
)

$ErrorActionPreference = "Stop"

# Auto-detect JDK 21 and Android SDK on Windows
if (-not $env:JAVA_HOME) {
    $jdk21 = "$env:USERPROFILE\.jdks\jbr-21.0.11"
    if (Test-Path $jdk21) { $env:JAVA_HOME = $jdk21 }
}
if (-not $env:ANDROID_HOME) {
    $sdk = "$env:LOCALAPPDATA\Android\Sdk"
    if (Test-Path $sdk) { $env:ANDROID_HOME = $sdk }
}

if (-not $env:JAVA_HOME) { throw "JAVA_HOME (JDK 21) not found." }
if (-not $env:ANDROID_HOME) { throw "ANDROID_HOME not found." }

# Read version from app/build.gradle.kts
$gradleFile = Join-Path $PSScriptRoot "..\app\build.gradle.kts"
$content = Get-Content $gradleFile -Raw

if ($Version) {
    $clean = $Version.TrimStart('v', 'V')
    $parts = $clean.Split('.')
    if ($parts.Count -ne 3) { throw "Version must be semver (e.g. 1.0.3)" }
    $code = ([int]$parts[0] * 10000) + ([int]$parts[1] * 100) + [int]$parts[2]
    $content = $content -replace 'val appVersionName = "[^"]+"', "val appVersionName = `"$clean`""
    $content = $content -replace 'val appVersionCode = \d+', "val appVersionCode = $code"
    Set-Content -Path $gradleFile -Value $content -NoNewline
    Write-Host "Bumped version to v$clean (versionCode=$code)"
} else {
    if ($content -match 'val appVersionName = "([^"]+)"') {
        $clean = $Matches[1]
    } else {
        throw "Could not read appVersionName from app/build.gradle.kts"
    }
}

# Ensure release signing config exists
$ksProps = Join-Path $PSScriptRoot "..\keystore.properties"
$hasEnvSigning = $env:ANDROID_KEYSTORE_PATH -and $env:ANDROID_KEYSTORE_PASSWORD -and $env:ANDROID_KEY_ALIAS -and $env:ANDROID_KEY_PASSWORD
if (-not (Test-Path $ksProps) -and -not $hasEnvSigning) {
    throw "Missing release signing keys! Create keystore.properties in repo root or set ANDROID_KEYSTORE_* env vars."
}

Write-Host "Building signed release APK for v$clean locally..."
Push-Location (Join-Path $PSScriptRoot "..")
try {
    .\gradlew.bat assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease --build-cache --parallel
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }

    $apk = "app\build\outputs\apk\release\metery-v$clean.apk"
    if (-not (Test-Path $apk)) { throw "Expected APK not found: $apk" }

    $apksigner = Get-ChildItem "$env:ANDROID_HOME\build-tools" -Recurse -Filter "apksigner.bat" | Sort-Object FullName | Select-Object -Last 1 -ExpandProperty FullName
    if (-not $apksigner) { throw "apksigner.bat not found in ANDROID_HOME\build-tools." }

    & $apksigner verify $apk
    if ($LASTEXITCODE -ne 0) { throw "APK signature verification failed!" }

    $sizeMb = [math]::Round((Get-Item $apk).Length / 1MB, 2)
    Write-Host "Signed APK ready: $apk ($sizeMb MB)"

    if (-not $SkipPublish) {
        $tag = "v$clean"
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = "Continue"
        gh release view $tag 2>&1 | Out-Null
        $exists = ($LASTEXITCODE -eq 0)
        $ErrorActionPreference = $prevEap

        if ($exists) {
            gh release upload $tag $apk --clobber
        } else {
            gh release create $tag $apk --title "Metery $tag" --notes $Notes
        }
        if ($LASTEXITCODE -ne 0) { throw "Failed to publish GitHub Release." }
        Write-Host "Published $tag to GitHub Releases!"
    }
} finally {
    Pop-Location
}
