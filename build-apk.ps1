param(
    [string]$Task = "assembleDebug"
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$toolchain = Join-Path $root ".toolchain"

$jdkDir = (Get-ChildItem (Join-Path $toolchain "jdk") -Directory | Select-Object -First 1).FullName
$gradleBin = (Get-ChildItem (Join-Path $toolchain "gradle") -Directory | Select-Object -First 1).FullName

$env:JAVA_HOME = $jdkDir
$env:ANDROID_HOME = Join-Path $toolchain "android-sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $toolchain "android-user"
$env:GRADLE_USER_HOME = Join-Path $toolchain "gradle-home"
$env:TEMP = Join-Path $toolchain "tmp"
$env:TMP = Join-Path $toolchain "tmp"
$env:PATH = "$jdkDir\bin;$gradleBin\bin;$env:PATH"

New-Item -ItemType Directory -Force -Path $env:ANDROID_USER_HOME, $env:GRADLE_USER_HOME, $env:TEMP | Out-Null

Write-Host "Building Map Point ($Task) using local D: toolchain..."
& "$gradleBin\bin\gradle.bat" $Task --no-daemon
