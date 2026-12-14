param(
    [ValidateSet("none", "latest", "release")]
    [string]$Bump = "none",
    [string]$ReleaseName = ""
)

$ErrorActionPreference = "Stop"
Set-Location "D:\Projetos\syncwave"

$gradleFile = "app\build.gradle.kts"
$gradleApp = Get-Content -Path $gradleFile -Raw -Encoding UTF8
if ($gradleApp -notmatch 'com\.aistudio\.syncwave\.k7m2px') {
    $gradleApp = $gradleApp -replace 'applicationId\s*=\s*"[^"]+"', 'applicationId = "com.aistudio.syncwave.k7m2px"'
    [System.IO.File]::WriteAllText((Resolve-Path $gradleFile), $gradleApp, [System.Text.UTF8Encoding]::new($false))
    Write-Host "[OK] applicationId restaurado." -ForegroundColor Yellow
}

Get-ChildItem -Path "app\src" -Recurse -Include *.kt, *.xml | ForEach-Object {
    $text = Get-Content -Path $_.FullName -Raw -Encoding UTF8
    if ($text -match "syncwave\.app") {
        $updated = $text -replace "syncwave\.app", "syncwave-app-5d072.web.app"
        [System.IO.File]::WriteAllText($_.FullName, $updated, [System.Text.UTF8Encoding]::new($false))
    }
}

Copy-Item "C:\Users\taylo\syncwave_keys\debug.keystore" ".\debug.keystore" -Force
Copy-Item "C:\Users\taylo\syncwave_keys\google-services.json" ".\app\google-services.json" -Force

if ($Bump -ne "none") {
    if (-not (Test-Path "version.properties")) {
        "VERSION_CODE=100`r`nVERSION_NAME=1.100`r`nCHANNEL=latest" | Set-Content "version.properties" -Encoding ASCII
    }
    $props = @{}
    Get-Content "version.properties" | ForEach-Object {
        if ($_ -match "^([^=]+)=(.*)$") { $props[$Matches[1].Trim()] = $Matches[2].Trim() }
    }
    $nextCode = ([int]$props["VERSION_CODE"]) + 1
    if ($Bump -eq "latest") {
        if ($props["VERSION_NAME"] -match "^(\d+)\.(\d{3})$") {
            $nextName = "$($Matches[1]).$(([int]$Matches[2]) + 1)"
        } elseif ($props["VERSION_NAME"] -match "^(\d+)\.(\d+)$") {
            $nextName = "$($Matches[1]).$(([int]$Matches[2]) + 1)00"
        } else {
            $nextName = "1.100"
        }
    } else {
        if (-not $ReleaseName) { throw "Informe -ReleaseName (ex: compilar-sw -Bump release -ReleaseName '1.1')" }
        $nextName = $ReleaseName
    }
    "VERSION_CODE=$nextCode`r`nVERSION_NAME=$nextName`r`nCHANNEL=$Bump" | Set-Content "version.properties" -Encoding ASCII

    $gradleApp = Get-Content -Path $gradleFile -Raw -Encoding UTF8
    if ($gradleApp -notmatch "version\.properties") {
        $header = "import java.util.Properties`r`nval versionProps = Properties().apply { val f = rootProject.file(`"version.properties`"); if (f.exists()) f.inputStream().use { load(it) } }`r`nval appVersionCode = versionProps.getProperty(`"VERSION_CODE`")?.toIntOrNull() ?: 100`r`nval appVersionName = versionProps.getProperty(`"VERSION_NAME`") ?: `"1.100`"`r`n`r`n"
        $gradleApp = $header + $gradleApp
        $gradleApp = $gradleApp -replace 'versionCode\s*=\s*\d+', 'versionCode = appVersionCode'
        $gradleApp = $gradleApp -replace 'versionName\s*=\s*"[^"]+"', 'versionName = appVersionName'
        [System.IO.File]::WriteAllText((Resolve-Path $gradleFile), $gradleApp, [System.Text.UTF8Encoding]::new($false))
    }
    Write-Host "[OK] Versao atualizada para v$nextName (code $nextCode) [$Bump]" -ForegroundColor Cyan
}

$env:ANDROID_HOME = "D:\Android\Sdk"
$env:GRADLE_USER_HOME = "D:\Android\Gradle"
$env:TEMP = "D:\Android\Temp"
$env:TMP = "D:\Android\Temp"
"sdk.dir=D\:\\Android\\Sdk" | Out-File -Encoding ascii local.properties

if (Test-Path ".\gradlew.bat") {
    .\gradlew.bat compileDebugKotlin assembleDebug
} else {
    $gradleBin = (Get-ChildItem -Path "D:\Android\Gradle" -Recurse -Filter "gradle.bat" -ErrorAction SilentlyContinue | Select-Object -First 1).FullName
    & $gradleBin compileDebugKotlin assembleDebug
}

if ($LASTEXITCODE -eq 0) {
    $apk = Get-Item "app\build\outputs\apk\debug\app-debug.apk"
    if ($Bump -ne "none") {
        $outDir = "D:\Projetos\syncwave\builds\$Bump"
        New-Item -ItemType Directory -Force -Path $outDir | Out-Null
        $dest = "$outDir\SyncWave-v$nextName-$Bump.apk"
        Copy-Item $apk.FullName $dest -Force
        Write-Host "APK pronto: $dest ($([math]::Round($apk.Length/1MB, 1)) MB)" -ForegroundColor Green
        explorer $outDir
    } else {
        Write-Host "APK pronto: $($apk.LastWriteTime) ($([math]::Round($apk.Length/1MB, 1)) MB)" -ForegroundColor Green
        explorer "app\build\outputs\apk\debug"
    }
}
