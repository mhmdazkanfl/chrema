# Chrema Eval Comparison: `baseline` -> `after`

| Pillar | Metric | baseline | after | Delta |
|---|---|---|---|---|
| P1 | compilerWarnings | 0 | 0 | 0 |
| P1 | lintErrors | 0 | 0 | 0 |
| P1 | lintWarnings | 15 | 0 | -15 |
| P1 | apkBytes | 4048499 | 4144979 | +96480 |
| P1 | dexTotalBytes | 3372936 | 3466884 | +93948 |
| P2 | skippablePercent | 74.56 | 76.66 | +2.1 |
| P2 | nonSkippableRestartable | 246 | 193 | -53 |
| P2 | inferredUnstableClasses | 40 | 21 | -19 |
| P2 | inferredUncertainClasses | 1 | 10 | +9 |
| P2 | knownUnstableArguments | 352 | 94 | -258 |
| P2 | unknownStableArguments | 160 | 272 | +112 |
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
| P4 | tnumUsages | 80 | 70 | -10 |
| P4 | duplicatePositiveCurrencyTransform | 7 | 0 | -7 |
| P5 | fileCount | 76 | 129 | +53 |
| P5 | totalLoc | 27046 | 25867 | -1179 |
| P5 | maxFileLoc | 2150 | 498 | -1652 |
| P5 | p90FileLoc | 819 | 378 | -441 |
| P5 | medianFileLoc | 215.5 | 201 | -14.5 |
| P5 | meanFileLoc | 355.9 | 200.5 | -155.4 |
| P5 | filesOver350Loc | 26 | 17 | -9 |
| P5 | filesOver500Loc | 18 | 0 | -18 |
| P5 | filesOver1000Loc | 7 | 0 | -7 |
| P5 | maxFunctionLoc | 771 | 315 | -456 |
| P5 | crossFeatureImports | 8 | 0 | -8 |
| P5 | total10TaskTokens | 148106 | 35390 | -112716 |
| P5 | avgTaskTokens | 14810.6 | 3539 | -11271.6 |
| P5 | hasArchitectureMap | False | True |  |

