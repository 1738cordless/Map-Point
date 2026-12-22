$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$toolchain = Join-Path $root ".toolchain"
$jdkDir = (Get-ChildItem "$toolchain\jdk" -Directory | Select-Object -First 1).FullName
$gradleDir = (Get-ChildItem "$toolchain\gradle" -Directory | Select-Object -First 1).FullName

$env:JAVA_HOME = $jdkDir
$env:ANDROID_HOME = "$toolchain\android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = "$toolchain\android-user"
$env:GRADLE_USER_HOME = "$toolchain\gradle-home"
$env:TEMP = "$toolchain\tmp"
$env:TMP = "$toolchain\tmp"
$env:PATH = "$jdkDir\bin;$gradleDir\bin;$env:PATH"

Push-Location $root
try {
    # Close any open Map Point.exe so jpackage can overwrite the app-image cleanly
    Get-Process -Name "Map Point" -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Milliseconds 300

    & "$gradleDir\bin\gradle.bat" :desktop:createDistributable :app:assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

    $exe = Join-Path $root "desktop\build\compose\binaries\main\app\Map Point\Map Point.exe"
    $apk = Get-ChildItem (Join-Path $root "app\build\outputs\apk\debug\Map-Point.*.apk") | Select-Object -First 1
    Write-Host "`nBuilt Windows EXE: $exe" -ForegroundColor Green
    Write-Host "Built Android APK: $($apk.FullName)" -ForegroundColor Green
} finally {
    Pop-Location
}
