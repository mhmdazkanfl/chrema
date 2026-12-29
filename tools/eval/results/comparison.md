# Chrema Eval Comparison: `baseline` -> `budget-reset-fixes`

| Pillar | Metric | baseline | budget-reset-fixes | Delta |
|---|---|---|---|---|
| P1 | compilerWarnings | 0 | 0 | 0 |
| P1 | lintErrors | 0 | 0 | 0 |
| P1 | lintWarnings | 15 | 0 | -15 |
| P1 | apkBytes | 4048499 | 4185995 | +137496 |
| P1 | dexTotalBytes | 3372936 | 3498756 | +125820 |
| P2 | skippablePercent | 74.56 | 77.25 | +2.69 |
| P2 | nonSkippableRestartable | 246 | 192 | -54 |
| P2 | inferredUnstableClasses | 40 | 21 | -19 |
| P2 | inferredUncertainClasses | 1 | 10 | +9 |
| P2 | knownUnstableArguments | 352 | 104 | -248 |
| P2 | unknownStableArguments | 160 | 287 | +127 |
| P2 | unstableParamLineCount | 98 | 0 | -98 |
| P3 | rawCanvasCallsInCharts | 3 | 0 | -3 |
| P3 | boxWithConstraintsCount | 2 | 0 | -2 |
| P3 | lazyItemsMissingContentType | 31 | 0 | -31 |
| P3 | uncachedNumberFormatCalls | 2 | 0 | -2 |
| P3 | uncachedDateTimeFormatterCalls | 22 | 0 | -22 |
| P3 | viewModelsMissingFlowOnDefault | 11 | 0 | -11 |
| P3 | localConfigurationOverSubscriptions | 11 | 0 | -11 |
| P3 | nonLifecycleCollectAsState | 0 | 0 | 0 |
| P3 | compositionPhaseModifierRotate | 1 | 0 | -1 |
| P3 | onSizeChangedStateWrites | 2 | 0 | -2 |
| P4 | baselineExtendedFabCount | 2 | 0 | -2 |
| P4 | nonButtonGroupToggleRows | 4 | 0 | -4 |
| P4 | hardcodedRoundedCornerShapes | 31 | 0 | -31 |
| P4 | hardcodedTonalElevation6dp | 4 | 0 | -4 |
| P4 | duplicateViewModelFactoryBoilerplate | 12 | 0 | -12 |
| P4 | duplicatePlaceholderScreens | 6 | 0 | -6 |
| P4 | screensWithLoadingIndicator | 4 | 12 | +8 |
| P4 | tnumUsages | 80 | 71 | -9 |
| P4 | duplicatePositiveCurrencyTransform | 7 | 0 | -7 |
| P5 | fileCount | 76 | 131 | +55 |
| P5 | totalLoc | 27046 | 27403 | +357 |
| P5 | maxFileLoc | 2150 | 522 | -1628 |
| P5 | p90FileLoc | 819 | 389 | -430 |
| P5 | medianFileLoc | 215.5 | 206 | -9.5 |
| P5 | meanFileLoc | 355.9 | 209.2 | -146.7 |
| P5 | filesOver350Loc | 26 | 22 | -4 |
| P5 | filesOver500Loc | 18 | 2 | -16 |
| P5 | filesOver1000Loc | 7 | 0 | -7 |
| P5 | maxFunctionLoc | 771 | 361 | -410 |
| P5 | crossFeatureImports | 8 | 0 | -8 |
| P5 | total10TaskTokens | 148106 | 37108 | -110998 |
| P5 | avgTaskTokens | 14810.6 | 3710.8 | -11099.8 |
| P5 | hasArchitectureMap | False | True |  |

