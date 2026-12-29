param(
    [string]$Tag = "latest",

    [string]$CompareWith = "",

    [switch]$Fast,

    [switch]$StaticOnly,

    [switch]$SkipGradle,

    [switch]$Full,

    [switch]$ForceRerun,

    [switch]$SaveSnapshot,

    [switch]$RunDeviceBench
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = (Resolve-Path (Join-Path $scriptDir "..\..")).Path
$trackedResultsDir = Join-Path $scriptDir "results"
$ephemeralResultsDir = Join-Path $repoRoot "app\build\eval"
$outputDir = if ($SaveSnapshot) { $trackedResultsDir } else { $ephemeralResultsDir }

if (-not (Test-Path $outputDir)) {
    New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
}

$runStaticOnly = $Fast -or $StaticOnly -or $SkipGradle
if ($Full -and $runStaticOnly) {
    throw "Cannot combine -Full with -Fast / -StaticOnly / -SkipGradle."
}

$mode = if ($runStaticOnly) { "fast-static" } elseif ($Full) { "full" } else { "standard" }

function Get-Percentile {
    param(
        [double[]]$Values,
        [double]$Percentile
    )
    if ($null -eq $Values -or $Values.Count -eq 0) {
        return 0
    }
    $sorted = $Values | Sort-Object
    $idx = [math]::Ceiling(($Percentile / 100.0) * $sorted.Count) - 1
    if ($idx -lt 0) { $idx = 0 }
    if ($idx -ge $sorted.Count) { $idx = $sorted.Count - 1 }
    return [math]::Round($sorted[$idx], 1)
}

function Get-Median {
    param([double[]]$Values)
    if ($null -eq $Values -or $Values.Count -eq 0) {
        return 0
    }
    $sorted = $Values | Sort-Object
    $count = $sorted.Count
    if (($count % 2) -eq 1) {
        return [math]::Round($sorted[[int][math]::Floor($count / 2)], 1)
    } else {
        $mid = [int]($count / 2)
        return [math]::Round((($sorted[$mid - 1] + $sorted[$mid]) / 2.0), 1)
    }
}

function Get-RelativePath {
    param(
        [string]$BasePath,
        [string]$FullPath
    )
    $normBase = $BasePath.TrimEnd('\', '/') + '\'
    if ($FullPath.StartsWith($normBase, [System.StringComparison]::OrdinalIgnoreCase)) {
        return $FullPath.Substring($normBase.Length).Replace('\', '/')
    }
    return $FullPath.Replace('\', '/')
}

function Find-LineMatches {
    param(
        [string]$RelPath,
        [string[]]$Lines,
        [string]$Pattern
    )
    $hits = @()
    for ($i = 0; $i -lt $Lines.Count; $i++) {
        if ($Lines[$i] -cmatch $Pattern) {
            $hits += "$RelPath`:$($i + 1)"
        }
    }
    return $hits
}

$sw = [System.Diagnostics.Stopwatch]::StartNew()
Write-Host "=== Chrema Eval: Mode=$mode Tag=$Tag (Root: $repoRoot) ==="

$srcRoot = Join-Path $repoRoot "app\src\main\java\com\example\chrema"
$ktFiles = Get-ChildItem -Path $srcRoot -Recurse -Filter "*.kt" | Sort-Object FullName
$resDrawables = Get-ChildItem -Path (Join-Path $repoRoot "app\src\main\res\drawable") -Filter "ic_*.xml" | Where-Object { $_.Name -notlike "ic_launcher_*" }

# =====================================================================
# Pillar 1: Build, Compiler Warnings, Android Lint, APK Hygiene & Guardrails
# =====================================================================
Write-Host "[Pillar 1] Build, Compiler, Lint & Guardrails..."

$compilerWarningCount = -1
$compilerWarnings = @()
$lintErrors = -1
$lintWarnings = -1
$lintById = [ordered]@{}
$apkBytes = 0
$dexCount = 0
$dexTotalBytes = 0
$gradleSucceeded = $true
$gradleRan = -not $runStaticOnly

if ($gradleRan) {
    Push-Location $repoRoot
    try {
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = "Continue"

        if ($Full) {
            $compileArgs = @(":app:compileReleaseKotlin", "-Pchrema.composeMetrics=true", "--console=plain")
            if ($ForceRerun) {
                $compileArgs += "--rerun-tasks"
            }
            Write-Host ("  Running gradlew " + ($compileArgs -join " ") + "...")
            $compileOut = & .\gradlew.bat @compileArgs 2>&1
            $compileExit = $LASTEXITCODE

            $compileLines = @($compileOut | ForEach-Object { "$_" })
            $compilerWarnings = @($compileLines | Where-Object { $_ -match '^w:\s' })
            $compilerWarningCount = $compilerWarnings.Count
            if ($compileExit -ne 0) {
                Write-Warning "compileReleaseKotlin exited with $compileExit"
                $gradleSucceeded = $false
            }

            Write-Host "  Running gradlew :app:lintDebug :app:assembleRelease --console=plain..."
            $buildOut = & .\gradlew.bat :app:lintDebug :app:assembleRelease --console=plain 2>&1
            $buildExit = $LASTEXITCODE
            if ($buildExit -ne 0) {
                Write-Warning "lintDebug / assembleRelease exited with $buildExit"
                $gradleSucceeded = $false
            }
        } else {
            Write-Host "  Running gradlew :app:assembleDebug :app:lintDebug --console=plain..."
            $buildOut = & .\gradlew.bat :app:assembleDebug :app:lintDebug --console=plain 2>&1
            $buildExit = $LASTEXITCODE
            $buildLines = @($buildOut | ForEach-Object { "$_" })
            $compilerWarnings = @($buildLines | Where-Object { $_ -match '^w:\s' })
            $compilerWarningCount = $compilerWarnings.Count
            if ($buildExit -ne 0) {
                Write-Warning "assembleDebug / lintDebug exited with $buildExit"
                $gradleSucceeded = $false
            }
        }
        $ErrorActionPreference = $prevEap
    } finally {
        Pop-Location
    }
}

$lintXmlPath = Join-Path $repoRoot "app\build\reports\lint-results-debug.xml"
if ($gradleRan -and (Test-Path $lintXmlPath)) {
    [xml]$lintDoc = Get-Content $lintXmlPath -Raw
    $issues = @()
    if ($null -ne $lintDoc.issues -and $null -ne $lintDoc.issues.issue) {
        $issues = @($lintDoc.issues.issue)
    }
    $lintErrors = @($issues | Where-Object { $_.severity -eq "Error" -or $_.severity -eq "Fatal" }).Count
    $lintWarnings = @($issues | Where-Object { $_.severity -eq "Warning" }).Count
    $grouped = $issues | Group-Object id | Sort-Object Count -Descending
    foreach ($g in $grouped) {
        $lintById[$g.Name] = $g.Count
    }
}

$apkPath = Join-Path $repoRoot "app\build\outputs\apk\release\app-release.apk"
if ($Full -and (Test-Path $apkPath)) {
    $apkBytes = (Get-Item $apkPath).Length
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [System.IO.Compression.ZipFile]::OpenRead($apkPath)
    try {
        $dexEntries = @($zip.Entries | Where-Object { $_.Name -match '^classes\d*\.dex$' })
        $dexCount = $dexEntries.Count
        foreach ($entry in $dexEntries) {
            $dexTotalBytes += $entry.Length
        }
    } finally {
        $zip.Dispose()
    }
}

# Hard Project Guardrails
$testFileCount = 0
foreach ($testDir in @("app\src\test", "app\src\androidTest")) {
    $p = Join-Path $repoRoot $testDir
    if (Test-Path $p) {
        $testFileCount += @(Get-ChildItem -Path $p -Recurse -File).Count
    }
}

$buildGradleText = Get-Content (Join-Path $repoRoot "app\build.gradle.kts") -Raw
$libsTomlText = Get-Content (Join-Path $repoRoot "gradle\libs.versions.toml") -Raw
$hasMaterialIconsExtended = ($buildGradleText -match 'material-icons-extended') -or ($libsTomlText -match 'material-icons-extended')

$nonCompliantIcons = @()
foreach ($icon in $resDrawables) {
    $iconText = Get-Content $icon.FullName -Raw
    $hasSize = ($iconText -match 'android:width="20dp"') -and ($iconText -match 'android:height="20dp"')
    $hasViewport = ($iconText -match 'android:viewportWidth="960"') -and ($iconText -match 'android:viewportHeight="960"')
    if (-not ($hasSize -and $hasViewport)) {
        $nonCompliantIcons += $icon.Name
    }
}

$pillar1 = [ordered]@{
    gradleRan = $gradleRan
    gradleSucceeded = $gradleSucceeded
    compilerWarnings = $compilerWarningCount
    compilerWarningSamples = @($compilerWarnings | Select-Object -First 10)
    lintErrors = $lintErrors
    lintWarnings = $lintWarnings
    lintById = $lintById
    apkBytes = $apkBytes
    dexCount = $dexCount
    dexTotalBytes = $dexTotalBytes
    testFileCount = $testFileCount
    hasMaterialIconsExtended = [bool]$hasMaterialIconsExtended
    iconCount = $resDrawables.Count
    nonCompliantIconCount = $nonCompliantIcons.Count
    nonCompliantIcons = $nonCompliantIcons
}

# =====================================================================
# Pillar 2: Official Compose Compiler Stability & Skippability Metrics
# =====================================================================
$composeDir = Join-Path $repoRoot "app\build\compose_compiler"
$moduleJsonPath = Join-Path $composeDir "release\app-module.json"
$composablesTxtPath = Join-Path $composeDir "app-composables.txt"
$classesTxtPath = Join-Path $composeDir "app-classes.txt"

$pillar2 = [ordered]@{
    available = $false
    totalComposables = 0
    restartableComposables = 0
    skippableComposables = 0
    nonSkippableRestartable = 0
    skippablePercent = 0.0
    totalClasses = 0
    certainlyStableClasses = 0
    inferredUnstableClasses = 0
    inferredUncertainClasses = 0
    totalArguments = 0
    knownStableArguments = 0
    knownUnstableArguments = 0
    unknownStableArguments = 0
    unstableParamLineCount = 0
    unstableProjectClasses = @()
    topUnstableComposables = @()
}

if ($Full -and (Test-Path $moduleJsonPath)) {
    Write-Host "[Pillar 2] Compose Compiler Stability & Skippability..."
    $mod = Get-Content $moduleJsonPath -Raw | ConvertFrom-Json
    $restartable = [int]$mod.restartableComposables
    $skippable = [int]$mod.skippableComposables
    $skippablePct = 0.0
    if ($restartable -gt 0) {
        $skippablePct = [math]::Round(($skippable / [double]$restartable) * 100.0, 2)
    }

    $pillar2.available = $true
    $pillar2.totalComposables = [int]$mod.totalComposables
    $pillar2.restartableComposables = $restartable
    $pillar2.skippableComposables = $skippable
    $pillar2.nonSkippableRestartable = $restartable - $skippable
    $pillar2.skippablePercent = $skippablePct
    $pillar2.totalClasses = [int]$mod.totalClasses
    $pillar2.certainlyStableClasses = [int]$mod.certainlyStableClasses
    $pillar2.inferredUnstableClasses = [int]$mod.inferredUnstableClasses
    $pillar2.inferredUncertainClasses = [int]$mod.inferredUncertainClasses
    $pillar2.totalArguments = [int]$mod.totalArguments
    $pillar2.knownStableArguments = [int]$mod.knownStableArguments
    $pillar2.knownUnstableArguments = [int]$mod.knownUnstableArguments
    $pillar2.unknownStableArguments = [int]$mod.unknownStableArguments

    if (Test-Path $composablesTxtPath) {
        $compLines = Get-Content $composablesTxtPath
        $unstableLines = @($compLines | Where-Object { $_ -match '^\s*unstable\s+' })
        $pillar2.unstableParamLineCount = $unstableLines.Count

        $currentFun = ""
        $offenders = @{}
        foreach ($line in $compLines) {
            if ($line -match '^(?:restartable\s+|skippable\s+|readonly\s+)*fun\s+([A-Za-z0-9_.]+)\(') {
                $currentFun = $Matches[1]
            } elseif ($line -match '^\s*unstable\s+' -and $currentFun -ne "") {
                if ($offenders.ContainsKey($currentFun)) {
                    $offenders[$currentFun] = $offenders[$currentFun] + 1
                } else {
                    $offenders[$currentFun] = 1
                }
            }
        }
        $topOffenders = $offenders.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 10 | ForEach-Object {
            "$($_.Key) ($($_.Value))"
        }
        $pillar2.topUnstableComposables = @($topOffenders)
    }

    if (Test-Path $classesTxtPath) {
        $classLines = Get-Content $classesTxtPath
        $unstableClasses = @()
        foreach ($line in $classLines) {
            if ($line -match '^unstable\s+class\s+([^\s{]+)') {
                $unstableClasses += $Matches[1]
            }
        }
        $pillar2.unstableProjectClasses = @($unstableClasses | Sort-Object)
    }
}

# =====================================================================
# Pillar 3: Compose Runtime Performance & Threading Static Audit
# =====================================================================
Write-Host "[Pillar 3] Runtime Performance & Threading Static Audit..."

# Hard runtime gates (always valid, zero creative downside)
$lazyMissingContentTypeHits = @()
$uncachedNumberFormatHits = @()
$uncachedDateTimeFormatterHits = @()
$localConfigurationHits = @()
$nonLifecycleCollectHits = @()

# Advisory runtime signals (context-dependent; informational only)
$rawCanvasInChartsHits = @()
$boxWithConstraintsHits = @()
$compositionPhaseRotateHits = @()

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $lines = @(Get-Content $file.FullName)

    if ($rel -match '(Chart|Pace|NetWorth).*\.kt$') {
        $rawCanvasInChartsHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\bCanvas\s*\('
    }

    $boxWithConstraintsHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\bBoxWithConstraints\s*\('

    # Check Lazy item/items/itemsIndexed/stickyHeader missing contentType
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        if ($line -match '^\s*(item|items|itemsIndexed|stickyHeader)\s*\(') {
            $buf = $line
            $j = $i
            $depth = 0
            $foundHeaderEnd = $false
            while ($j -lt $lines.Count -and ($j - $i) -lt 12) {
                if ($j -gt $i) { $buf += "`n" + $lines[$j] }
                $openCount = ([regex]::Matches($lines[$j], '\(')).Count
                $closeCount = ([regex]::Matches($lines[$j], '\)')).Count
                $depth += ($openCount - $closeCount)
                if ($depth -le 0 -and ($lines[$j] -match '\)')) {
                    $foundHeaderEnd = $true
                    break
                }
                $j++
            }
            if ($foundHeaderEnd -and ($buf -notmatch '\bcontentType\s*=')) {
                $lazyMissingContentTypeHits += "$rel`:$($i + 1)"
            }
        }
    }

    if ($rel -notmatch '/core/format/') {
        $uncachedNumberFormatHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern 'NumberFormat\.get(Currency|Percent)Instance'
        $uncachedDateTimeFormatterHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern 'DateTimeFormatter\.ofPattern'
    }

    if ($rel -notmatch '/core/format/' -and $file.Name -ne 'LocaleFormatting.kt') {
        $localConfigurationHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern 'LocalConfiguration\.current'
    }

    $nonLifecycleCollectHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\.collectAsState\s*\('
    $compositionPhaseRotateHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\.rotate\s*\('
}

$pillar3 = [ordered]@{
    lazyItemsMissingContentType = $lazyMissingContentTypeHits.Count
    uncachedNumberFormatCalls = $uncachedNumberFormatHits.Count
    uncachedDateTimeFormatterCalls = $uncachedDateTimeFormatterHits.Count
    localConfigurationOverSubscriptions = $localConfigurationHits.Count
    nonLifecycleCollectAsState = $nonLifecycleCollectHits.Count
    # Advisory signals (informational; never fail the gate)
    rawCanvasCallsInCharts = $rawCanvasInChartsHits.Count
    boxWithConstraintsCount = $boxWithConstraintsHits.Count
    compositionPhaseModifierRotate = $compositionPhaseRotateHits.Count
    details = [ordered]@{
        lazyItemsMissingContentType = @($lazyMissingContentTypeHits | Select-Object -First 15)
        uncachedNumberFormatCalls = @($uncachedNumberFormatHits | Select-Object -First 15)
        uncachedDateTimeFormatterCalls = @($uncachedDateTimeFormatterHits | Select-Object -First 15)
        localConfigurationOverSubscriptions = @($localConfigurationHits | Select-Object -First 15)
        nonLifecycleCollectAsState = @($nonLifecycleCollectHits | Select-Object -First 15)
        rawCanvasCallsInCharts = @($rawCanvasInChartsHits | Select-Object -First 15)
        boxWithConstraintsCount = @($boxWithConstraintsHits | Select-Object -First 15)
        compositionPhaseModifierRotate = @($compositionPhaseRotateHits | Select-Object -First 15)
    }
}

# =====================================================================
# Pillar 4: Material 3 Expressive & Design Consistency (Advisory)
# =====================================================================
Write-Host "[Pillar 4] Material 3 Expressive & Design Consistency (Advisory)..."

$baselineExtendedFabHits = @()
$hardcodedRoundedCornerHits = @()
$duplicateViewModelFactoryHits = @()
$screensWithLoadingIndicator = 0
$tnumUsages = 0

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $text = Get-Content $file.FullName -Raw
    $lines = @(Get-Content $file.FullName)

    $baselineExtendedFabHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\bExtendedFloatingActionButton\s*\('

    if ($file.Name -ne 'Shape.kt') {
        $hardcodedRoundedCornerHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\bRoundedCornerShape\s*\('
    }

    if ($file.Name -notin @('AppContainer.kt', 'ChremaViewModelFactory.kt')) {
        $duplicateViewModelFactoryHits += Find-LineMatches -RelPath $rel -Lines $lines -Pattern '\bviewModelFactory\s*\{'
    }

    if ($file.Name -match 'Screen\.kt$' -and ($text -match '\bLoadingIndicator\s*\(')) {
        $screensWithLoadingIndicator++
    }

    $tnumUsages += ([regex]::Matches($text, 'fontFeatureSettings\s*=\s*"tnum"')).Count
}

$pillar4 = [ordered]@{
    baselineExtendedFabCount = $baselineExtendedFabHits.Count
    hardcodedRoundedCornerShapes = $hardcodedRoundedCornerHits.Count
    duplicateViewModelFactoryBoilerplate = $duplicateViewModelFactoryHits.Count
    screensWithLoadingIndicator = $screensWithLoadingIndicator
    tnumUsages = $tnumUsages
    details = [ordered]@{
        baselineExtendedFabCount = @($baselineExtendedFabHits | Select-Object -First 15)
        hardcodedRoundedCornerShapes = @($hardcodedRoundedCornerHits | Select-Object -First 15)
        duplicateViewModelFactoryBoilerplate = @($duplicateViewModelFactoryHits | Select-Object -First 15)
    }
}

# =====================================================================
# Pillar 5: Architecture Boundaries & AI Agent Navigability
# =====================================================================
Write-Host "[Pillar 5] Architecture Boundaries & Agent Navigability..."

$locList = @()
$totalLoc = 0
$filesOver350 = 0
$filesOver500 = 0
$filesOver1000 = 0
$crossFeatureImports = 0
$crossFeatureDetails = @()
$existingFileNames = @{}

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $lines = @(Get-Content $file.FullName)
    $raw = Get-Content $file.FullName -Raw
    $loc = $lines.Count
    $existingFileNames[$file.Name] = $rel

    $locList += [double]$loc
    $totalLoc += $loc
    if ($loc -gt 350) { $filesOver350++ }
    if ($loc -gt 500) { $filesOver500++ }
    if ($loc -gt 1000) { $filesOver1000++ }

    # Hard Gate: Zero cross-feature imports
    if ($rel -match '/feature/([a-z0-9_]+)/') {
        $ownFeature = $Matches[1]
        for ($i = 0; $i -lt $lines.Count; $i++) {
            if ($lines[$i] -match '^\s*import\s+com\.example\.chrema\.feature\.([a-z0-9_]+)\.') {
                $targetFeature = $Matches[1]
                if ($targetFeature -ne $ownFeature) {
                    $crossFeatureImports++
                    $crossFeatureDetails += "$rel`:$($i + 1) -> feature.$targetFeature"
                }
            }
        }
    }
}

$maxFileLoc = 0
$meanFileLoc = 0.0
if ($locList.Count -gt 0) {
    $maxFileLoc = [int](($locList | Measure-Object -Maximum).Maximum)
    $meanFileLoc = [math]::Round(($totalLoc / [double]$locList.Count), 1)
}

$archDocPath = Join-Path $repoRoot "docs\ARCHITECTURE.md"
$agentsMdPath = Join-Path $repoRoot "AGENTS.md"
$hasArchMap = (Test-Path $archDocPath) -and ((Get-Content $agentsMdPath -Raw) -match 'ARCHITECTURE\.md')

# Architecture map drift check (advisory)
$staleArchMapRefs = @()
$unmappedKtFiles = @()
if (Test-Path $archDocPath) {
    $archText = Get-Content $archDocPath -Raw
    $mentionedKt = [regex]::Matches($archText, '`([A-Za-z0-9_]+\.kt)`') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
    foreach ($mName in $mentionedKt) {
        if (-not $existingFileNames.ContainsKey($mName)) {
            $staleArchMapRefs += $mName
        }
    }
    foreach ($file in $ktFiles) {
        if ($archText -notmatch [regex]::Escape($file.Name)) {
            $unmappedKtFiles += Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
        }
    }
}

$pillar5 = [ordered]@{
    fileCount = $ktFiles.Count
    totalLoc = $totalLoc
    maxFileLoc = $maxFileLoc
    p90FileLoc = Get-Percentile -Values $locList -Percentile 90
    medianFileLoc = Get-Median -Values $locList
    meanFileLoc = $meanFileLoc
    filesOver350Loc = $filesOver350
    filesOver500Loc = $filesOver500
    filesOver1000Loc = $filesOver1000
    crossFeatureImports = $crossFeatureImports
    crossFeatureDetails = @($crossFeatureDetails | Select-Object -First 20)
    hasArchitectureMap = [bool]$hasArchMap
    staleArchitectureMapRefs = $staleArchMapRefs.Count
    staleArchitectureMapRefList = @($staleArchMapRefs | Select-Object -First 20)
    unmappedKtFileCount = $unmappedKtFiles.Count
    unmappedKtFiles = @($unmappedKtFiles | Select-Object -First 20)
}

# =====================================================================
# Pillar 6 (Optional): Live Device Benchmark
# =====================================================================
$pillar6 = [ordered]@{
    ran = $false
    device = ""
    coldStartMedianMs = 0
    coldStartSamplesMs = @()
    totalFrames = 0
    jankyFrames = 0
    jankyPercent = 0.0
    p50FrameMs = 0
    p90FrameMs = 0
    p95FrameMs = 0
    p99FrameMs = 0
}

if ($RunDeviceBench) {
    Write-Host "[Pillar 6] Live Device Benchmark..."
    $adbLines = @(& adb devices 2>$null | Where-Object { $_ -match '\tdevice$' })
    if ($adbLines.Count -gt 0 -and (Test-Path $apkPath)) {
        $deviceId = ($adbLines[0] -split '\t')[0]
        $pillar6.device = $deviceId
        & adb -s $deviceId install -r $apkPath | Out-Null

        $coldSamples = @()
        for ($run = 1; $run -le 5; $run++) {
            $startOut = & adb -s $deviceId shell am start -W -S com.example.chrema/.MainActivity 2>&1
            $startText = ($startOut | ForEach-Object { "$_" }) -join "`n"
            if ($startText -match 'TotalTime:\s*(\d+)') {
                $coldSamples += [double]$Matches[1]
            }
            Start-Sleep -Milliseconds 1200
        }
        $pillar6.coldStartSamplesMs = $coldSamples
        $pillar6.coldStartMedianMs = Get-Median -Values $coldSamples

        & adb -s $deviceId shell dumpsys gfxinfo com.example.chrema reset | Out-Null
        Start-Sleep -Milliseconds 500
        & adb -s $deviceId shell input swipe 540 1600 540 500 350 | Out-Null
        Start-Sleep -Milliseconds 600
        & adb -s $deviceId shell input swipe 540 500 540 1600 350 | Out-Null
        Start-Sleep -Milliseconds 600
        $gfxOut = (& adb -s $deviceId shell dumpsys gfxinfo com.example.chrema 2>&1 | ForEach-Object { "$_" }) -join "`n"
        if ($gfxOut -match 'Total frames rendered:\s*(\d+)') { $pillar6.totalFrames = [int]$Matches[1] }
        if ($gfxOut -match 'Janky frames:\s*(\d+)\s*\(([\d.]+)%\)') {
            $pillar6.jankyFrames = [int]$Matches[1]
            $pillar6.jankyPercent = [double]$Matches[2]
        }
        if ($gfxOut -match '50th percentile:\s*(\d+)ms') { $pillar6.p50FrameMs = [int]$Matches[1] }
        if ($gfxOut -match '90th percentile:\s*(\d+)ms') { $pillar6.p90FrameMs = [int]$Matches[1] }
        if ($gfxOut -match '95th percentile:\s*(\d+)ms') { $pillar6.p95FrameMs = [int]$Matches[1] }
        if ($gfxOut -match '99th percentile:\s*(\d+)ms') { $pillar6.p99FrameMs = [int]$Matches[1] }
        $pillar6.ran = $true
    } else {
        Write-Host "  Skipped (no connected device or missing release APK)."
    }
}

# =====================================================================
# Gate Evaluation (Hard Gates vs Advisory)
# =====================================================================
$gateFailures = @()
if ($gradleRan -and -not $gradleSucceeded) { $gateFailures += "Gradle build failed" }
if ($gradleRan -and $compilerWarningCount -gt 0) { $gateFailures += "Kotlin compiler warnings: $compilerWarningCount" }
if ($gradleRan -and $lintErrors -gt 0) { $gateFailures += "Android Lint errors: $lintErrors" }
if ($gradleRan -and $lintWarnings -gt 0) { $gateFailures += "Android Lint warnings: $lintWarnings" }
if ($testFileCount -gt 0) { $gateFailures += "Test files present (must be 0): $testFileCount" }
if ($hasMaterialIconsExtended) { $gateFailures += "Forbidden dependency: material-icons-extended" }
if ($nonCompliantIcons.Count -gt 0) { $gateFailures += "Non-compliant Material Symbols icons: $($nonCompliantIcons -join ', ')" }
if ($crossFeatureImports -gt 0) { $gateFailures += "Cross-feature imports ($crossFeatureImports): $($crossFeatureDetails -join '; ')" }
if ($nonLifecycleCollectHits.Count -gt 0) { $gateFailures += "Non-lifecycle collectAsState ($($nonLifecycleCollectHits.Count)): $($nonLifecycleCollectHits -join ', ')" }
if ($localConfigurationHits.Count -gt 0) { $gateFailures += "LocalConfiguration.current over-subscriptions ($($localConfigurationHits.Count)): $($localConfigurationHits -join ', ')" }
if ($uncachedNumberFormatHits.Count -gt 0) { $gateFailures += "Uncached NumberFormat calls ($($uncachedNumberFormatHits.Count)): $($uncachedNumberFormatHits -join ', ')" }
if ($uncachedDateTimeFormatterHits.Count -gt 0) { $gateFailures += "Uncached DateTimeFormatter calls ($($uncachedDateTimeFormatterHits.Count)): $($uncachedDateTimeFormatterHits -join ', ')" }
if ($lazyMissingContentTypeHits.Count -gt 0) { $gateFailures += "Lazy items missing contentType ($($lazyMissingContentTypeHits.Count)): $($lazyMissingContentTypeHits -join ', ')" }

$advisories = @()
if ($rawCanvasInChartsHits.Count -gt 0) { $advisories += "rawCanvasCallsInCharts ($($rawCanvasInChartsHits.Count)): $($rawCanvasInChartsHits -join ', ')" }
if ($boxWithConstraintsHits.Count -gt 0) { $advisories += "boxWithConstraintsCount ($($boxWithConstraintsHits.Count)): $($boxWithConstraintsHits -join ', ')" }
if ($compositionPhaseRotateHits.Count -gt 0) { $advisories += "compositionPhaseModifierRotate ($($compositionPhaseRotateHits.Count)): $($compositionPhaseRotateHits -join ', ')" }
if ($baselineExtendedFabHits.Count -gt 0) { $advisories += "baselineExtendedFabCount ($($baselineExtendedFabHits.Count)): $($baselineExtendedFabHits -join ', ')" }
if ($hardcodedRoundedCornerHits.Count -gt 0) { $advisories += "hardcodedRoundedCornerShapes ($($hardcodedRoundedCornerHits.Count)): $($hardcodedRoundedCornerHits -join ', ')" }
if ($duplicateViewModelFactoryHits.Count -gt 0) { $advisories += "duplicateViewModelFactoryBoilerplate ($($duplicateViewModelFactoryHits.Count)): $($duplicateViewModelFactoryHits -join ', ')" }
if ($staleArchMapRefs.Count -gt 0) { $advisories += "staleArchitectureMapRefs ($($staleArchMapRefs.Count)): $($staleArchMapRefs -join ', ')" }
if ($unmappedKtFiles.Count -gt 0) { $advisories += "unmappedKtFiles ($($unmappedKtFiles.Count)): $(($unmappedKtFiles | Select-Object -First 8) -join ', ')" }

$passed = ($gateFailures.Count -eq 0)

$report = [ordered]@{
    tag = $Tag
    mode = $mode
    passed = $passed
    gateFailures = $gateFailures
    advisories = $advisories
    timestamp = (Get-Date).ToString("o")
    pillar1_build_lint_apk = $pillar1
    pillar2_compose_compiler = $pillar2
    pillar3_runtime_perf = $pillar3
    pillar4_m3_expressive = $pillar4
    pillar5_agent_navigability = $pillar5
    pillar6_device_bench = $pillar6
}

$jsonOutPath = Join-Path $outputDir "$Tag.json"
$report | ConvertTo-Json -Depth 8 | Set-Content -Path $jsonOutPath -Encoding UTF8

# Build Markdown summary
$md = New-Object System.Text.StringBuilder
[void]$md.AppendLine("# Chrema Eval Report: ``$Tag`` ($mode)")
[void]$md.AppendLine("")
[void]$md.AppendLine("- Timestamp: ``$($report.timestamp)``")
[void]$md.AppendLine("- Gate Status: **$(if ($passed) { 'PASS' } else { 'FAIL' })**")
[void]$md.AppendLine("")
if ($gateFailures.Count -gt 0) {
    [void]$md.AppendLine("## Hard Gate Failures")
    foreach ($f in $gateFailures) { [void]$md.AppendLine("- $f") }
    [void]$md.AppendLine("")
}
if ($advisories.Count -gt 0) {
    [void]$md.AppendLine("## Advisory Signals")
    foreach ($a in $advisories) { [void]$md.AppendLine("- $a") }
    [void]$md.AppendLine("")
}
[void]$md.AppendLine("## Pillar 1: Build, Compiler, Lint & Guardrails")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
[void]$md.AppendLine("| Gradle ran / succeeded | $($pillar1.gradleRan) / $($pillar1.gradleSucceeded) |")
[void]$md.AppendLine("| Kotlin compiler warnings | $($pillar1.compilerWarnings) |")
[void]$md.AppendLine("| Android Lint errors / warnings | $($pillar1.lintErrors) / $($pillar1.lintWarnings) |")
if ($Full) {
    [void]$md.AppendLine("| Release APK bytes | $($pillar1.apkBytes) |")
    [void]$md.AppendLine("| DEX count / total bytes | $($pillar1.dexCount) / $($pillar1.dexTotalBytes) |")
}
[void]$md.AppendLine("| Test files (must be 0) | $($pillar1.testFileCount) |")
[void]$md.AppendLine("| material-icons-extended (must be False) | $($pillar1.hasMaterialIconsExtended) |")
[void]$md.AppendLine("| Non-compliant icons (of $($pillar1.iconCount)) | $($pillar1.nonCompliantIconCount) |")
[void]$md.AppendLine("")

if ($pillar2.available) {
    [void]$md.AppendLine("## Pillar 2: Compose Compiler Stability & Skippability")
    [void]$md.AppendLine("| Metric | Value |")
    [void]$md.AppendLine("|---|---|")
    [void]$md.AppendLine("| Total / Restartable / Skippable | $($pillar2.totalComposables) / $($pillar2.restartableComposables) / $($pillar2.skippableComposables) |")
    [void]$md.AppendLine("| Skippable % | $($pillar2.skippablePercent)% |")
    [void]$md.AppendLine("| Unstable param lines (composables.txt) | $($pillar2.unstableParamLineCount) |")
    [void]$md.AppendLine("")
}

[void]$md.AppendLine("## Pillar 3 & 4: Static Performance & M3 Expressive")
[void]$md.AppendLine("| Metric | Kind | Value |")
[void]$md.AppendLine("|---|---|---|")
[void]$md.AppendLine("| lazyItemsMissingContentType | Gate | $($pillar3.lazyItemsMissingContentType) |")
[void]$md.AppendLine("| uncachedNumberFormatCalls | Gate | $($pillar3.uncachedNumberFormatCalls) |")
[void]$md.AppendLine("| uncachedDateTimeFormatterCalls | Gate | $($pillar3.uncachedDateTimeFormatterCalls) |")
[void]$md.AppendLine("| localConfigurationOverSubscriptions | Gate | $($pillar3.localConfigurationOverSubscriptions) |")
[void]$md.AppendLine("| nonLifecycleCollectAsState | Gate | $($pillar3.nonLifecycleCollectAsState) |")
[void]$md.AppendLine("| rawCanvasCallsInCharts | Advisory | $($pillar3.rawCanvasCallsInCharts) |")
[void]$md.AppendLine("| boxWithConstraintsCount | Advisory | $($pillar3.boxWithConstraintsCount) |")
[void]$md.AppendLine("| compositionPhaseModifierRotate | Advisory | $($pillar3.compositionPhaseModifierRotate) |")
[void]$md.AppendLine("| baselineExtendedFabCount | Advisory | $($pillar4.baselineExtendedFabCount) |")
[void]$md.AppendLine("| hardcodedRoundedCornerShapes | Advisory | $($pillar4.hardcodedRoundedCornerShapes) |")
[void]$md.AppendLine("| duplicateViewModelFactoryBoilerplate | Advisory | $($pillar4.duplicateViewModelFactoryBoilerplate) |")
[void]$md.AppendLine("| screensWithLoadingIndicator / tnumUsages | Info | $($pillar4.screensWithLoadingIndicator) / $($pillar4.tnumUsages) |")
[void]$md.AppendLine("")

[void]$md.AppendLine("## Pillar 5: Architecture & Navigability")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
[void]$md.AppendLine("| Kotlin files / Total LOC | $($pillar5.fileCount) / $($pillar5.totalLoc) |")
[void]$md.AppendLine("| Max / P90 / Median / Mean file LOC | $($pillar5.maxFileLoc) / $($pillar5.p90FileLoc) / $($pillar5.medianFileLoc) / $($pillar5.meanFileLoc) |")
[void]$md.AppendLine("| Files > 350 / > 500 / > 1000 LOC | $($pillar5.filesOver350Loc) / $($pillar5.filesOver500Loc) / $($pillar5.filesOver1000Loc) |")
[void]$md.AppendLine("| Cross-feature imports (Gate) | $($pillar5.crossFeatureImports) |")
[void]$md.AppendLine("| Stale / Unmapped ARCHITECTURE.md refs (Advisory) | $($pillar5.staleArchitectureMapRefs) / $($pillar5.unmappedKtFileCount) |")

$mdOutPath = Join-Path $outputDir "$Tag.md"
$md.ToString() | Set-Content -Path $mdOutPath -Encoding UTF8

# Optional comparison markdown
if ($CompareWith -ne "") {
    $baseJsonPath = Join-Path $trackedResultsDir "$CompareWith.json"
    if (-not (Test-Path $baseJsonPath)) {
        $baseJsonPath = Join-Path $ephemeralResultsDir "$CompareWith.json"
    }
    if (Test-Path $baseJsonPath) {
        $base = Get-Content $baseJsonPath -Raw | ConvertFrom-Json
        $cmp = New-Object System.Text.StringBuilder
        [void]$cmp.AppendLine("# Chrema Eval Comparison: ``$CompareWith`` -> ``$Tag`` ($mode)")
        [void]$cmp.AppendLine("")
        [void]$cmp.AppendLine("| Pillar | Metric | $CompareWith | $Tag | Delta |")
        [void]$cmp.AppendLine("|---|---|---|---|---|")

        function Add-CmpRow {
            param([string]$Pillar, [string]$Metric, $BeforeVal, $AfterVal)
            if ($null -eq $BeforeVal -or $null -eq $AfterVal) { return }
            $delta = ""
            if ($BeforeVal -is [int] -or $BeforeVal -is [long] -or $BeforeVal -is [double] -or $BeforeVal -is [decimal]) {
                $d = [math]::Round(([double]$AfterVal - [double]$BeforeVal), 2)
                if ($d -gt 0) { $delta = "+$d" } else { $delta = "$d" }
            }
            [void]$cmp.AppendLine("| $Pillar | $Metric | $BeforeVal | $AfterVal | $delta |")
        }

        if ($gradleRan) {
            Add-CmpRow "P1" "compilerWarnings" $base.pillar1_build_lint_apk.compilerWarnings $pillar1.compilerWarnings
            Add-CmpRow "P1" "lintErrors" $base.pillar1_build_lint_apk.lintErrors $pillar1.lintErrors
            Add-CmpRow "P1" "lintWarnings" $base.pillar1_build_lint_apk.lintWarnings $pillar1.lintWarnings
        }
        if ($Full) {
            Add-CmpRow "P1" "apkBytes" $base.pillar1_build_lint_apk.apkBytes $pillar1.apkBytes
            Add-CmpRow "P1" "dexTotalBytes" $base.pillar1_build_lint_apk.dexTotalBytes $pillar1.dexTotalBytes
            Add-CmpRow "P2" "skippablePercent" $base.pillar2_compose_compiler.skippablePercent $pillar2.skippablePercent
            Add-CmpRow "P2" "nonSkippableRestartable" $base.pillar2_compose_compiler.nonSkippableRestartable $pillar2.nonSkippableRestartable
            Add-CmpRow "P2" "unstableParamLineCount" $base.pillar2_compose_compiler.unstableParamLineCount $pillar2.unstableParamLineCount
        }
        foreach ($k in @("lazyItemsMissingContentType", "uncachedNumberFormatCalls", "uncachedDateTimeFormatterCalls", "localConfigurationOverSubscriptions", "nonLifecycleCollectAsState", "rawCanvasCallsInCharts", "boxWithConstraintsCount", "compositionPhaseModifierRotate")) {
            Add-CmpRow "P3" $k $base.pillar3_runtime_perf.$k $pillar3[$k]
        }
        foreach ($k in @("baselineExtendedFabCount", "hardcodedRoundedCornerShapes", "duplicateViewModelFactoryBoilerplate", "screensWithLoadingIndicator", "tnumUsages")) {
            Add-CmpRow "P4" $k $base.pillar4_m3_expressive.$k $pillar4[$k]
        }
        foreach ($k in @("fileCount", "totalLoc", "maxFileLoc", "p90FileLoc", "medianFileLoc", "filesOver350Loc", "filesOver500Loc", "crossFeatureImports")) {
            Add-CmpRow "P5" $k $base.pillar5_agent_navigability.$k $pillar5[$k]
        }

        $cmpPath = Join-Path $outputDir "comparison.md"
        $cmp.ToString() | Set-Content -Path $cmpPath -Encoding UTF8
        Write-Host ""
        Write-Host $cmp.ToString()
    } else {
        Write-Warning "CompareWith file not found: $CompareWith.json"
    }
}

$sw.Stop()
Write-Host ""
Write-Host "=== Summary ($mode, $([math]::Round($sw.Elapsed.TotalSeconds, 1))s) ==="
if ($gradleRan) {
    Write-Host "  Build/Lint: succeeded=$($pillar1.gradleSucceeded), warnings=$($pillar1.compilerWarnings), lintErrors=$($pillar1.lintErrors), lintWarnings=$($pillar1.lintWarnings)"
}
if ($pillar2.available) {
    Write-Host "  Compose:    skippable=$($pillar2.skippablePercent)% ($($pillar2.skippableComposables)/$($pillar2.restartableComposables)), unstableParams=$($pillar2.unstableParamLineCount)"
}
Write-Host "  Files/LOC:  $($pillar5.fileCount) files, $($pillar5.totalLoc) LOC (max $($pillar5.maxFileLoc), p90 $($pillar5.p90FileLoc), >500: $($pillar5.filesOver500Loc)), crossFeature=$($pillar5.crossFeatureImports)"
Write-Host "  Guardrails: icons=$($pillar1.iconCount) (nonCompliant=$($pillar1.nonCompliantIconCount)), tests=$($pillar1.testFileCount), materialIconsExtended=$($pillar1.hasMaterialIconsExtended)"

if ($advisories.Count -gt 0) {
    Write-Host "  Advisories (informational, non-blocking):"
    foreach ($a in $advisories) {
        Write-Host "    [INFO] $a"
    }
} else {
    Write-Host "  Advisories: none"
}

if ($passed) {
    Write-Host "  Result:     PASS (all hard gates clear)"
} else {
    Write-Host "  Result:     FAIL ($($gateFailures.Count) hard gate violation(s))"
    foreach ($f in $gateFailures) {
        Write-Host "    [FAIL] $f"
    }
}

Write-Host "  Report:     $(Get-RelativePath -BasePath $repoRoot -FullPath $mdOutPath)"

if (-not $passed) {
    exit 1
}
