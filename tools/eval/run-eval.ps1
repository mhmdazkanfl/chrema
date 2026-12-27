param(
    [Parameter(Mandatory = $true)]
    [string]$Tag,

    [string]$CompareWith = "",

    [switch]$SkipGradle,

    [switch]$RunDeviceBench
)

$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = (Resolve-Path (Join-Path $scriptDir "..\..")).Path
$resultsDir = Join-Path $scriptDir "results"
if (-not (Test-Path $resultsDir)) {
    New-Item -ItemType Directory -Path $resultsDir -Force | Out-Null
}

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

function Count-PatternInText {
    param(
        [string]$Text,
        [string]$Pattern,
        [System.Text.RegularExpressions.RegexOptions]$Options = [System.Text.RegularExpressions.RegexOptions]::None
    )
    return ([regex]::Matches($Text, $Pattern, $Options)).Count
}

Write-Host "=== Chrema Eval: Tag=$Tag (Root: $repoRoot) ==="

$srcRoot = Join-Path $repoRoot "app\src\main\java\com\example\chrema"
$ktFiles = Get-ChildItem -Path $srcRoot -Recurse -Filter "*.kt" | Sort-Object FullName
$resDrawables = Get-ChildItem -Path (Join-Path $repoRoot "app\src\main\res\drawable") -Filter "ic_*.xml" | Where-Object { $_.Name -notlike "ic_launcher_*" }

# =====================================================================
# Pillar 1: Build, Compiler Warnings, Android Lint, APK Hygiene & Guardrails
# =====================================================================
Write-Host "[Pillar 1] Build, Compiler, Lint, APK & Guardrails..."

$compilerWarningCount = -1
$compilerWarnings = @()
$lintErrors = -1
$lintWarnings = -1
$lintById = [ordered]@{}
$apkBytes = 0
$dexCount = 0
$dexTotalBytes = 0
$gradleSucceeded = $true

if (-not $SkipGradle) {
    Push-Location $repoRoot
    try {
        $prevEap = $ErrorActionPreference
        $ErrorActionPreference = "Continue"

        Write-Host "  Running :app:compileReleaseKotlin -Pchrema.composeMetrics=true --rerun-tasks..."
        $compileOut = & .\gradlew.bat :app:compileReleaseKotlin "-Pchrema.composeMetrics=true" --rerun-tasks --console=plain 2>&1
        $compileExit = $LASTEXITCODE
        $ErrorActionPreference = $prevEap

        $compileLines = @($compileOut | ForEach-Object { "$_" })
        $compilerWarnings = @($compileLines | Where-Object { $_ -match '^w:\s' })
        $compilerWarningCount = $compilerWarnings.Count
        if ($compileExit -ne 0) {
            Write-Warning "compileReleaseKotlin exited with $compileExit"
            $gradleSucceeded = $false
        }

        $ErrorActionPreference = "Continue"
        Write-Host "  Running :app:lintDebug :app:assembleRelease..."
        $buildOut = & .\gradlew.bat :app:lintDebug :app:assembleRelease --console=plain 2>&1
        $buildExit = $LASTEXITCODE
        $ErrorActionPreference = $prevEap
        if ($buildExit -ne 0) {
            Write-Warning "lintDebug / assembleRelease exited with $buildExit"
            $gradleSucceeded = $false
        }
    } finally {
        Pop-Location
    }
}

$lintXmlPath = Join-Path $repoRoot "app\build\reports\lint-results-debug.xml"
if (Test-Path $lintXmlPath) {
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
if (Test-Path $apkPath) {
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

# Guardrails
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
Write-Host "[Pillar 2] Compose Compiler Stability & Skippability..."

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

if (Test-Path $moduleJsonPath) {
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
}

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

# =====================================================================
# Pillar 3: Compose Runtime Performance & Threading Static Audit
# =====================================================================
Write-Host "[Pillar 3] Runtime Performance & Threading Static Audit..."

$rawCanvasCallsInCharts = 0
$boxWithConstraintsCount = 0
$lazyItemsMissingContentType = 0
$uncachedNumberFormatCalls = 0
$uncachedDateTimeFormatterCalls = 0
$viewModelsMissingFlowOnDefault = 0
$localConfigurationOverSubscriptions = 0
$nonLifecycleCollectAsState = 0
$compositionPhaseModifierRotate = 0
$onSizeChangedStateWrites = 0

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $text = Get-Content $file.FullName -Raw
    $lines = @(Get-Content $file.FullName)

    if ($rel -match '(Chart|Pace|NetWorth).*\.kt$') {
        $rawCanvasCallsInCharts += Count-PatternInText -Text $text -Pattern '\bCanvas\s*\('
    }

    $boxWithConstraintsCount += Count-PatternInText -Text $text -Pattern '\bBoxWithConstraints\s*\('

    # Check Lazy item/items/itemsIndexed/stickyHeader missing contentType
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $line = $lines[$i]
        if ($line -match '^\s*(item|items|itemsIndexed|stickyHeader)\s*\(') {
            # Collect call header until matching ')' or '{'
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
                $lazyItemsMissingContentType++
            }
        }
    }

    if ($rel -notmatch '/core/format/') {
        $uncachedNumberFormatCalls += Count-PatternInText -Text $text -Pattern 'NumberFormat\.get(Currency|Percent)Instance'
        $uncachedDateTimeFormatterCalls += Count-PatternInText -Text $text -Pattern 'DateTimeFormatter\.ofPattern'
    }

    if ($file.Name -match 'ViewModel\.kt$' -and ($text -match '\bcombine\s*\(') -and ($text -notmatch 'Dispatchers\.Default')) {
        $viewModelsMissingFlowOnDefault++
    }

    if ($rel -notmatch '/core/format/' -and $file.Name -ne 'LocaleFormatting.kt') {
        $localConfigurationOverSubscriptions += Count-PatternInText -Text $text -Pattern 'LocalConfiguration\.current'
    }

    $nonLifecycleCollectAsState += Count-PatternInText -Text $text -Pattern '\.collectAsState\s*\('
    $compositionPhaseModifierRotate += Count-PatternInText -Text $text -Pattern '\.rotate\s*\('

    if ($file.Name -in @('ChremaApp.kt', 'ChremaNavigationBar.kt')) {
        if ($text -match 'onSizeChanged') {
            $onSizeChangedStateWrites += Count-PatternInText -Text $text -Pattern 'onSizeChanged'
        }
    }
}

$pillar3 = [ordered]@{
    rawCanvasCallsInCharts = $rawCanvasCallsInCharts
    boxWithConstraintsCount = $boxWithConstraintsCount
    lazyItemsMissingContentType = $lazyItemsMissingContentType
    uncachedNumberFormatCalls = $uncachedNumberFormatCalls
    uncachedDateTimeFormatterCalls = $uncachedDateTimeFormatterCalls
    viewModelsMissingFlowOnDefault = $viewModelsMissingFlowOnDefault
    localConfigurationOverSubscriptions = $localConfigurationOverSubscriptions
    nonLifecycleCollectAsState = $nonLifecycleCollectAsState
    compositionPhaseModifierRotate = $compositionPhaseModifierRotate
    onSizeChangedStateWrites = $onSizeChangedStateWrites
}

# =====================================================================
# Pillar 4: Material 3 Expressive & Design Consistency Audit
# =====================================================================
Write-Host "[Pillar 4] Material 3 Expressive & Design Consistency..."

$baselineExtendedFabCount = 0
$nonButtonGroupToggleRows = 0
$hardcodedRoundedCornerShapes = 0
$hardcodedTonalElevation6dp = 0
$duplicateViewModelFactoryBoilerplate = 0
$duplicatePlaceholderScreens = 0
$screensWithLoadingIndicator = 0
$tnumUsages = 0
$duplicatePositiveCurrencyTransform = 0

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $text = Get-Content $file.FullName -Raw
    $lineCount = (Get-Content $file.FullName).Count

    $baselineExtendedFabCount += Count-PatternInText -Text $text -Pattern '\bExtendedFloatingActionButton\s*\('

    if (($text -match '\bFilledTonalToggleButton\s*\(') -and ($text -notmatch '\bButtonGroup\s*\(')) {
        $nonButtonGroupToggleRows++
    }

    if ($file.Name -ne 'Shape.kt') {
        $hardcodedRoundedCornerShapes += Count-PatternInText -Text $text -Pattern '\bRoundedCornerShape\s*\('
    }

    $hardcodedTonalElevation6dp += Count-PatternInText -Text $text -Pattern 'tonalElevation\s*=\s*6\.dp'

    if ($file.Name -notin @('AppContainer.kt', 'ChremaViewModelFactory.kt')) {
        $duplicateViewModelFactoryBoilerplate += Count-PatternInText -Text $text -Pattern 'viewModelFactory\s*\{'
    }

    if ($rel -match '/feature/(assets|investments|liabilities|recurring|reports|settings)/' -and $lineCount -ge 35 -and $lineCount -le 65) {
        $duplicatePlaceholderScreens++
    }

    if ($file.Name -match 'Screen\.kt$' -and ($text -match '\bLoadingIndicator\s*\(')) {
        $screensWithLoadingIndicator++
    }

    $tnumUsages += Count-PatternInText -Text $text -Pattern 'fontFeatureSettings\s*=\s*"tnum"'
    $duplicatePositiveCurrencyTransform += Count-PatternInText -Text $text -Pattern 'PositiveCurrencyInputTransformation'
}

$pillar4 = [ordered]@{
    baselineExtendedFabCount = $baselineExtendedFabCount
    nonButtonGroupToggleRows = $nonButtonGroupToggleRows
    hardcodedRoundedCornerShapes = $hardcodedRoundedCornerShapes
    hardcodedTonalElevation6dp = $hardcodedTonalElevation6dp
    duplicateViewModelFactoryBoilerplate = $duplicateViewModelFactoryBoilerplate
    duplicatePlaceholderScreens = $duplicatePlaceholderScreens
    screensWithLoadingIndicator = $screensWithLoadingIndicator
    tnumUsages = $tnumUsages
    duplicatePositiveCurrencyTransform = $duplicatePositiveCurrencyTransform
}

# =====================================================================
# Pillar 5: AI Agent Navigability & Token Efficiency Metrics
# =====================================================================
Write-Host "[Pillar 5] AI Agent Navigability & Token Efficiency..."

$locList = @()
$totalLoc = 0
$filesOver350 = 0
$filesOver500 = 0
$filesOver1000 = 0
$maxFunctionLoc = 0
$crossFeatureImports = 0
$crossFeatureDetails = @()

$fileCache = @{}

foreach ($file in $ktFiles) {
    $rel = Get-RelativePath -BasePath $repoRoot -FullPath $file.FullName
    $lines = @(Get-Content $file.FullName)
    $raw = Get-Content $file.FullName -Raw
    $loc = $lines.Count
    $chars = $raw.Length

    $fileCache[$rel] = @{
        lines = $lines
        raw = $raw
        loc = $loc
        chars = $chars
        tokens = [int][math]::Ceiling($chars / 4.0)
    }

    $locList += [double]$loc
    $totalLoc += $loc
    if ($loc -gt 350) { $filesOver350++ }
    if ($loc -gt 500) { $filesOver500++ }
    if ($loc -gt 1000) { $filesOver1000++ }

    # Estimate max function span by brace depth tracking from fun declarations
    $funStartLine = -1
    $braceDepth = 0
    $inFunBody = $false
    for ($i = 0; $i -lt $lines.Count; $i++) {
        $l = $lines[$i]
        if (-not $inFunBody -and $l -match '^\s*(?:private\s+|internal\s+|override\s+|suspend\s+|inline\s+|open\s+)*fun\s+[A-Za-z0-9_<>.,\s]+\(') {
            $funStartLine = $i
            $braceDepth = 0
        }
        if ($funStartLine -ge 0) {
            $opens = ([regex]::Matches($l, '\{')).Count
            $closes = ([regex]::Matches($l, '\}')).Count
            if ($opens -gt 0) { $inFunBody = $true }
            $braceDepth += ($opens - $closes)
            if ($inFunBody -and $braceDepth -le 0) {
                $span = $i - $funStartLine + 1
                if ($span -gt $maxFunctionLoc) { $maxFunctionLoc = $span }
                $funStartLine = -1
                $inFunBody = $false
            }
        }
    }

    # Cross-feature import check
    if ($rel -match '/feature/([a-z0-9_]+)/') {
        $ownFeature = $Matches[1]
        $matches = [regex]::Matches($raw, 'import\s+com\.example\.chrema\.feature\.([a-z0-9_]+)\.')
        foreach ($m in $matches) {
            $targetFeature = $m.Groups[1].Value
            if ($targetFeature -ne $ownFeature) {
                $crossFeatureImports++
                $crossFeatureDetails += "$rel -> feature.$targetFeature"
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

# 10 Canonical Agent Task Token Cost Benchmark
$tasks = [ordered]@{
    "net_worth_canvas" = @('fun\s+NetWorthLineChartCanvas\s*\(')
    "net_worth_series_math" = @('fun\s+prepareNetWorthSeries\s*\(')
    "transactions_list_screen" = @('fun\s+TransactionsScreen\s*\(')
    "transactions_sort_control" = @('fun\s+TransactionsSortControl\s*\(', 'fun\s+(?:<[^>]+>\s+)?ChremaSortSplitButton\s*\(')
    "transactions_filter_sheet" = @('fun\s+TransactionFilterSheet\s*\(')
    "add_tx_type_bar" = @('fun\s+TransactionTypeSegmentedBar\s*\(')
    "budgets_list_screen" = @('fun\s+BudgetsScreen\s*\(')
    "budget_pace_canvas" = @('fun\s+BudgetPaceLineChartCanvas\s*\(')
    "budget_rollover_math" = @('fun\s+computeRollover\s*\(', 'object\s+BudgetRolloverCalculator')
    "budget_reset_pickers" = @('fun\s+WeeklyResetDayPicker\s*\(')
}

$taskTokens = [ordered]@{}
$taskFiles = [ordered]@{}
$total10TaskTokens = 0

foreach ($taskName in $tasks.Keys) {
    $patterns = $tasks[$taskName]
    $matchedRel = ""
    $matchedTokens = 0
    foreach ($pat in $patterns) {
        foreach ($rel in ($fileCache.Keys | Sort-Object)) {
            if ($fileCache[$rel].raw -match $pat) {
                $matchedRel = $rel
                $matchedTokens = $fileCache[$rel].tokens
                break
            }
        }
        if ($matchedRel -ne "") { break }
    }
    $taskTokens[$taskName] = $matchedTokens
    $taskFiles[$taskName] = $matchedRel
    $total10TaskTokens += $matchedTokens
}

$avgTaskTokens = [math]::Round($total10TaskTokens / [double]$tasks.Count, 1)

$archDocPath = Join-Path $repoRoot "docs\ARCHITECTURE.md"
$agentsMdPath = Join-Path $repoRoot "AGENTS.md"
$hasArchMap = (Test-Path $archDocPath) -and ((Get-Content $agentsMdPath -Raw) -match 'ARCHITECTURE\.md')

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
    maxFunctionLoc = $maxFunctionLoc
    crossFeatureImports = $crossFeatureImports
    crossFeatureDetails = @($crossFeatureDetails | Select-Object -First 20)
    total10TaskTokens = $total10TaskTokens
    avgTaskTokens = $avgTaskTokens
    taskTokens = $taskTokens
    taskFiles = $taskFiles
    hasArchitectureMap = [bool]$hasArchMap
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

$report = [ordered]@{
    tag = $Tag
    timestamp = (Get-Date).ToString("o")
    pillar1_build_lint_apk = $pillar1
    pillar2_compose_compiler = $pillar2
    pillar3_runtime_perf = $pillar3
    pillar4_m3_expressive = $pillar4
    pillar5_agent_navigability = $pillar5
    pillar6_device_bench = $pillar6
}

$jsonOutPath = Join-Path $resultsDir "$Tag.json"
$report | ConvertTo-Json -Depth 8 | Set-Content -Path $jsonOutPath -Encoding UTF8

# Build Markdown summary
$md = New-Object System.Text.StringBuilder
[void]$md.AppendLine("# Chrema Eval Report: ``$Tag``")
[void]$md.AppendLine("")
[void]$md.AppendLine("- Timestamp: ``$($report.timestamp)``")
[void]$md.AppendLine("")
[void]$md.AppendLine("## Pillar 1: Build, Compiler, Lint & APK Hygiene")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
[void]$md.AppendLine("| Gradle build succeeded | $($pillar1.gradleSucceeded) |")
[void]$md.AppendLine("| Kotlin compiler warnings | $($pillar1.compilerWarnings) |")
[void]$md.AppendLine("| Android Lint errors | $($pillar1.lintErrors) |")
[void]$md.AppendLine("| Android Lint warnings | $($pillar1.lintWarnings) |")
[void]$md.AppendLine("| Release APK bytes | $($pillar1.apkBytes) |")
[void]$md.AppendLine("| DEX count / total bytes | $($pillar1.dexCount) / $($pillar1.dexTotalBytes) |")
[void]$md.AppendLine("| Test files (must be 0) | $($pillar1.testFileCount) |")
[void]$md.AppendLine("| material-icons-extended (must be False) | $($pillar1.hasMaterialIconsExtended) |")
[void]$md.AppendLine("| Non-compliant icons (of $($pillar1.iconCount)) | $($pillar1.nonCompliantIconCount) |")
[void]$md.AppendLine("")
[void]$md.AppendLine("## Pillar 2: Compose Compiler Stability & Skippability")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
[void]$md.AppendLine("| Total composables | $($pillar2.totalComposables) |")
[void]$md.AppendLine("| Restartable composables | $($pillar2.restartableComposables) |")
[void]$md.AppendLine("| Skippable composables | $($pillar2.skippableComposables) |")
[void]$md.AppendLine("| Non-skippable restartable | $($pillar2.nonSkippableRestartable) |")
[void]$md.AppendLine("| Skippable % | $($pillar2.skippablePercent)% |")
[void]$md.AppendLine("| Total / Certainly stable classes | $($pillar2.totalClasses) / $($pillar2.certainlyStableClasses) |")
[void]$md.AppendLine("| Inferred unstable / uncertain classes | $($pillar2.inferredUnstableClasses) / $($pillar2.inferredUncertainClasses) |")
[void]$md.AppendLine("| Known unstable / unknown arguments | $($pillar2.knownUnstableArguments) / $($pillar2.unknownStableArguments) |")
[void]$md.AppendLine("| Unstable param lines (composables.txt) | $($pillar2.unstableParamLineCount) |")
[void]$md.AppendLine("")
[void]$md.AppendLine("## Pillar 3: Compose Runtime Perf & Threading (Static)")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
foreach ($k in $pillar3.Keys) {
    [void]$md.AppendLine("| $k | $($pillar3[$k]) |")
}
[void]$md.AppendLine("")
[void]$md.AppendLine("## Pillar 4: Material 3 Expressive & Design Consistency")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
foreach ($k in $pillar4.Keys) {
    [void]$md.AppendLine("| $k | $($pillar4[$k]) |")
}
[void]$md.AppendLine("")
[void]$md.AppendLine("## Pillar 5: AI Agent Navigability & Token Efficiency")
[void]$md.AppendLine("| Metric | Value |")
[void]$md.AppendLine("|---|---|")
[void]$md.AppendLine("| Kotlin file count | $($pillar5.fileCount) |")
[void]$md.AppendLine("| Total LOC | $($pillar5.totalLoc) |")
[void]$md.AppendLine("| Max / P90 / Median / Mean file LOC | $($pillar5.maxFileLoc) / $($pillar5.p90FileLoc) / $($pillar5.medianFileLoc) / $($pillar5.meanFileLoc) |")
[void]$md.AppendLine("| Files > 350 / > 500 / > 1000 LOC | $($pillar5.filesOver350Loc) / $($pillar5.filesOver500Loc) / $($pillar5.filesOver1000Loc) |")
[void]$md.AppendLine("| Max function LOC (approx) | $($pillar5.maxFunctionLoc) |")
[void]$md.AppendLine("| Cross-feature imports | $($pillar5.crossFeatureImports) |")
[void]$md.AppendLine("| 10-task total / avg est. tokens | $($pillar5.total10TaskTokens) / $($pillar5.avgTaskTokens) |")
[void]$md.AppendLine("| Architecture map linked in AGENTS.md | $($pillar5.hasArchitectureMap) |")
[void]$md.AppendLine("")
[void]$md.AppendLine("### 10 Canonical Task Token Costs")
[void]$md.AppendLine("| Task | Est. Tokens | File |")
[void]$md.AppendLine("|---|---|---|")
foreach ($tn in $taskTokens.Keys) {
    [void]$md.AppendLine("| ``$tn`` | $($taskTokens[$tn]) | ``$($taskFiles[$tn])`` |")
}

$mdOutPath = Join-Path $resultsDir "$Tag.md"
$md.ToString() | Set-Content -Path $mdOutPath -Encoding UTF8

# Optional comparison markdown
if ($CompareWith -ne "") {
    $baseJsonPath = Join-Path $resultsDir "$CompareWith.json"
    if (Test-Path $baseJsonPath) {
        $base = Get-Content $baseJsonPath -Raw | ConvertFrom-Json
        $cmp = New-Object System.Text.StringBuilder
        [void]$cmp.AppendLine("# Chrema Eval Comparison: ``$CompareWith`` -> ``$Tag``")
        [void]$cmp.AppendLine("")
        [void]$cmp.AppendLine("| Pillar | Metric | $CompareWith | $Tag | Delta |")
        [void]$cmp.AppendLine("|---|---|---|---|---|")

        function Add-CmpRow {
            param([string]$Pillar, [string]$Metric, $BeforeVal, $AfterVal)
            $delta = ""
            if ($null -ne $BeforeVal -and $null -ne $AfterVal -and ($BeforeVal -is [int] -or $BeforeVal -is [long] -or $BeforeVal -is [double] -or $BeforeVal -is [decimal])) {
                $d = [math]::Round(([double]$AfterVal - [double]$BeforeVal), 2)
                if ($d -gt 0) { $delta = "+$d" } else { $delta = "$d" }
            }
            [void]$cmp.AppendLine("| $Pillar | $Metric | $BeforeVal | $AfterVal | $delta |")
        }

        Add-CmpRow "P1" "compilerWarnings" $base.pillar1_build_lint_apk.compilerWarnings $pillar1.compilerWarnings
        Add-CmpRow "P1" "lintErrors" $base.pillar1_build_lint_apk.lintErrors $pillar1.lintErrors
        Add-CmpRow "P1" "lintWarnings" $base.pillar1_build_lint_apk.lintWarnings $pillar1.lintWarnings
        Add-CmpRow "P1" "apkBytes" $base.pillar1_build_lint_apk.apkBytes $pillar1.apkBytes
        Add-CmpRow "P1" "dexTotalBytes" $base.pillar1_build_lint_apk.dexTotalBytes $pillar1.dexTotalBytes
        Add-CmpRow "P2" "skippablePercent" $base.pillar2_compose_compiler.skippablePercent $pillar2.skippablePercent
        Add-CmpRow "P2" "nonSkippableRestartable" $base.pillar2_compose_compiler.nonSkippableRestartable $pillar2.nonSkippableRestartable
        Add-CmpRow "P2" "inferredUnstableClasses" $base.pillar2_compose_compiler.inferredUnstableClasses $pillar2.inferredUnstableClasses
        Add-CmpRow "P2" "inferredUncertainClasses" $base.pillar2_compose_compiler.inferredUncertainClasses $pillar2.inferredUncertainClasses
        Add-CmpRow "P2" "knownUnstableArguments" $base.pillar2_compose_compiler.knownUnstableArguments $pillar2.knownUnstableArguments
        Add-CmpRow "P2" "unknownStableArguments" $base.pillar2_compose_compiler.unknownStableArguments $pillar2.unknownStableArguments
        Add-CmpRow "P2" "unstableParamLineCount" $base.pillar2_compose_compiler.unstableParamLineCount $pillar2.unstableParamLineCount

        foreach ($k in $pillar3.Keys) {
            Add-CmpRow "P3" $k $base.pillar3_runtime_perf.$k $pillar3[$k]
        }
        foreach ($k in $pillar4.Keys) {
            Add-CmpRow "P4" $k $base.pillar4_m3_expressive.$k $pillar4[$k]
        }
        foreach ($k in @("fileCount", "totalLoc", "maxFileLoc", "p90FileLoc", "medianFileLoc", "meanFileLoc", "filesOver350Loc", "filesOver500Loc", "filesOver1000Loc", "maxFunctionLoc", "crossFeatureImports", "total10TaskTokens", "avgTaskTokens", "hasArchitectureMap")) {
            Add-CmpRow "P5" $k $base.pillar5_agent_navigability.$k $pillar5[$k]
        }

        $cmpPath = Join-Path $resultsDir "comparison.md"
        $cmp.ToString() | Set-Content -Path $cmpPath -Encoding UTF8
        Write-Host "Comparison saved to: $cmpPath"
    } else {
        Write-Warning "CompareWith file not found: $baseJsonPath"
    }
}

Write-Host "Saved JSON: $jsonOutPath"
Write-Host "Saved MD:   $mdOutPath"
Write-Host "Done."
