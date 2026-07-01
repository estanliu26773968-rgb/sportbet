# Build SportBet Android debug APK (WebView shell)
# Output: dist/sportbet-app-debug.apk

param(
    [string]$LanIp = "",
    [string]$Port = "3000"
)

$ErrorActionPreference = "Stop"
$Root = Split-Path $PSScriptRoot -Parent
$ShellDir = Join-Path $Root "sportbet-android-shell"
$DistDir = Join-Path $Root "dist"

if (-not $LanIp) {
    $wlan = Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { $_.InterfaceAlias -match 'WLAN|Wi-Fi|无线' -and $_.IPAddress -notlike '169.*' } |
        Select-Object -First 1
    if ($wlan) {
        $LanIp = $wlan.IPAddress
    } else {
        $LanIp = "192.168.18.4"
    }
}

$startUrl = "http://${LanIp}:${Port}/login"
Write-Host "==> SportBet APK build" -ForegroundColor Cyan
Write-Host "    Start URL: $startUrl" -ForegroundColor DarkGray

$stringsFile = Join-Path $ShellDir "app\src\main\res\values\strings.xml"
$content = Get-Content $stringsFile -Raw -Encoding UTF8
$content = $content -replace '<string name="start_url">.*?</string>', "<string name=`"start_url`">$startUrl</string>"
Set-Content -Path $stringsFile -Value $content -Encoding UTF8 -NoNewline

$env:JAVA_HOME = if (Test-Path "D:\java\jdk1.8.0_152") { "D:\java\jdk1.8.0_152" } elseif (Test-Path "D:\java-17") { "D:\java-17" } else { $env:JAVA_HOME }
$env:ANDROID_HOME = "D:\sdk\android-sdk-windows"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME

$wrapperJar = Join-Path $ShellDir "gradle\wrapper\gradle-wrapper.jar"
if (-not (Test-Path $wrapperJar)) {
    Write-Host "==> Downloading Gradle wrapper jar..." -ForegroundColor Cyan
    $jarUrl = "https://github.com/gradle/gradle/raw/v7.5.1/gradle/wrapper/gradle-wrapper.jar"
    Invoke-WebRequest -Uri $jarUrl -OutFile $wrapperJar -UseBasicParsing -TimeoutSec 120
}

# Bootstrap Gradle distribution when services.gradle.org is slow (common in CN)
$gradleDistName = "gradle-4.10.2-bin"
$gradleCacheRoot = Join-Path $env:USERPROFILE ".gradle\wrapper\dists\$gradleDistName"
$gradleZipName = "$gradleDistName.zip"
$gradleReady = Get-ChildItem $gradleCacheRoot -Recurse -Filter "gradle.bat" -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $gradleReady) {
    Write-Host "==> Ensuring Gradle 7.5.1 distribution..." -ForegroundColor Cyan
    $hashDir = Join-Path $gradleCacheRoot "6b7q9n7q8v9x8y7z6w5v4u3t2s1r0q"
    New-Item -ItemType Directory -Force -Path $hashDir | Out-Null
    $zipPath = Join-Path $hashDir $gradleZipName
    Get-ChildItem $hashDir -Filter "*.lck" -ErrorAction SilentlyContinue | Remove-Item -Force
    Get-ChildItem $hashDir -Filter "*.part" -ErrorAction SilentlyContinue | Remove-Item -Force
    if (-not (Test-Path $zipPath)) {
        $mirrors = @(
            "https://mirrors.cloud.tencent.com/gradle/$gradleZipName",
            "https://services.gradle.org/distributions/$gradleZipName"
        )
        $downloaded = $false
        foreach ($url in $mirrors) {
            try {
                Write-Host "    Downloading from $url" -ForegroundColor DarkGray
                Invoke-WebRequest -Uri $url -OutFile $zipPath -UseBasicParsing -TimeoutSec 600
                $downloaded = $true
                break
            } catch {
                Write-Host "    Failed: $($_.Exception.Message)" -ForegroundColor DarkYellow
                if (Test-Path $zipPath) { Remove-Item $zipPath -Force }
            }
        }
        if (-not $downloaded) { throw "Could not download Gradle distribution" }
    }
}

$keystore = Join-Path $ShellDir "app\debug.keystore"
$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin\keytool.exe" } else { "keytool" }
$needKeystore = -not (Test-Path $keystore)
if (-not $needKeystore) {
    & $keytool -list -keystore $keystore -storepass android -alias androiddebugkey 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) { $needKeystore = $true }
}
if ($needKeystore) {
    Write-Host "==> Generating debug keystore..." -ForegroundColor Cyan
    if (Test-Path $keystore) { Remove-Item $keystore -Force }
    & $keytool -genkeypair -v `
        -keystore $keystore `
        -storepass android `
        -alias androiddebugkey `
        -keypass android `
        -keyalg RSA `
        -keysize 2048 `
        -validity 10000 `
        -dname "CN=SportBet Debug, OU=Dev, O=SportBet, L=Local, ST=Local, C=CN"
}

Push-Location $ShellDir
try {
    Write-Host "==> Gradle assembleDebug (first run may download dependencies)..." -ForegroundColor Cyan
    & .\gradlew.bat assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed with exit code $LASTEXITCODE" }

    $apkSrc = Join-Path $ShellDir "app\build\outputs\apk\debug\app-debug.apk"
    if (-not (Test-Path $apkSrc)) { throw "APK not found: $apkSrc" }

    New-Item -ItemType Directory -Force -Path $DistDir | Out-Null
    $apkDst = Join-Path $DistDir "sportbet-app-debug.apk"
    Copy-Item $apkSrc $apkDst -Force

    Write-Host ""
    Write-Host "BUILD SUCCESS" -ForegroundColor Green
    Write-Host "  APK: $apkDst" -ForegroundColor Green
    Write-Host ""
    Write-Host "Install (USB + USB debugging):" -ForegroundColor Yellow
    Write-Host "  adb devices" -ForegroundColor White
    Write-Host "  adb install -r `"$apkDst`"" -ForegroundColor White
}
finally {
    Pop-Location
}
