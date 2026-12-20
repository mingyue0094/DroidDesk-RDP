# 一键构建 debug APK（Windows PowerShell）
# 依赖：JDK 17、Android SDK（platforms;android-34、build-tools;34.0.0）
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..\android")

if (-not $env:JAVA_HOME)   { $env:JAVA_HOME   = "C:\Program Files\Java\jdk-17" }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" }

if ((Test-Path $env:ANDROID_HOME) -and -not (Test-Path local.properties)) {
    "sdk.dir=$($env:ANDROID_HOME -replace '\\','/')" | Set-Content -Encoding ASCII local.properties
}

if (Test-Path .\gradlew.bat) { .\gradlew.bat :app:assembleDebug --no-daemon }
else { gradle :app:assembleDebug --no-daemon }

$apk = "app\build\outputs\apk\debug\app-debug.apk"
Copy-Item $apk "..\release\DroidDesk-RDP-debug.apk" -Force
Write-Host "APK 已生成: $((Resolve-Path '..\release\DroidDesk-RDP-debug.apk').Path)"
