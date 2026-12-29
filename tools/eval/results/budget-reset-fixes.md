# Chrema Eval Report: `budget-reset-fixes`

- Timestamp: `2026-12-29T14:39:14.1321618+07:00`

## Pillar 1: Build, Compiler, Lint & APK Hygiene
| Metric | Value |
|---|---|
| Gradle build succeeded | True |
| Kotlin compiler warnings | 0 |
| Android Lint errors | 0 |
| Android Lint warnings | 0 |
| Release APK bytes | 4185995 |
| DEX count / total bytes | 1 / 3498756 |
| Test files (must be 0) | 0 |
| material-icons-extended (must be False) | False |
| Non-compliant icons (of 50) | 0 |

## Pillar 2: Compose Compiler Stability & Skippability
| Metric | Value |
|---|---|
| Total composables | 872 |
| Restartable composables | 844 |
| Skippable composables | 652 |
| Non-skippable restartable | 192 |
| Skippable % | 77.25% |
| Total / Certainly stable classes | 160 / 0 |
| Inferred unstable / uncertain classes | 21 / 10 |
| Known unstable / unknown arguments | 104 / 287 |
| Unstable param lines (composables.txt) | 0 |

## Pillar 3: Compose Runtime Perf & Threading (Static)
| Metric | Value |
|---|---|
| rawCanvasCallsInCharts | 0 |
| boxWithConstraintsCount | 0 |
| lazyItemsMissingContentType | 0 |
| uncachedNumberFormatCalls | 0 |
| uncachedDateTimeFormatterCalls | 0 |
| viewModelsMissingFlowOnDefault | 0 |
| localConfigurationOverSubscriptions | 0 |
| nonLifecycleCollectAsState | 0 |
| compositionPhaseModifierRotate | 0 |
| onSizeChangedStateWrites | 0 |

## Pillar 4: Material 3 Expressive & Design Consistency
| Metric | Value |
|---|---|
| baselineExtendedFabCount | 0 |
| nonButtonGroupToggleRows | 0 |
| hardcodedRoundedCornerShapes | 0 |
| hardcodedTonalElevation6dp | 0 |
| duplicateViewModelFactoryBoilerplate | 0 |
| duplicatePlaceholderScreens | 0 |
| screensWithLoadingIndicator | 12 |
| tnumUsages | 71 |
| duplicatePositiveCurrencyTransform | 0 |

## Pillar 5: AI Agent Navigability & Token Efficiency
| Metric | Value |
|---|---|
| Kotlin file count | 131 |
| Total LOC | 27403 |
| Max / P90 / Median / Mean file LOC | 522 / 389 / 206 / 209.2 |
| Files > 350 / > 500 / > 1000 LOC | 22 / 2 / 0 |
| Max function LOC (approx) | 361 |
| Cross-feature imports | 0 |
| 10-task total / avg est. tokens | 37108 / 3710.8 |
| Architecture map linked in AGENTS.md | True |

### 10 Canonical Task Token Costs
| Task | Est. Tokens | File |
|---|---|---|
| `net_worth_canvas` | 5061 | `app/src/main/java/com/example/chrema/feature/home/NetWorthChartCanvas.kt` |
| `net_worth_series_math` | 3298 | `app/src/main/java/com/example/chrema/feature/home/NetWorthSeriesCalculator.kt` |
| `transactions_list_screen` | 5772 | `app/src/main/java/com/example/chrema/feature/transactions/list/TransactionsScreen.kt` |
| `transactions_sort_control` | 3360 | `app/src/main/java/com/example/chrema/ui/components/ChremaSortSplitButton.kt` |
| `transactions_filter_sheet` | 4150 | `app/src/main/java/com/example/chrema/feature/transactions/filter/TransactionFilterSheet.kt` |
| `add_tx_type_bar` | 2341 | `app/src/main/java/com/example/chrema/feature/transactions/editor/TransactionAmountSection.kt` |
| `budgets_list_screen` | 4974 | `app/src/main/java/com/example/chrema/feature/budgets/list/BudgetsScreen.kt` |
| `budget_pace_canvas` | 3050 | `app/src/main/java/com/example/chrema/feature/budgets/components/BudgetPaceChartCanvas.kt` |
| `budget_rollover_math` | 1617 | `app/src/main/java/com/example/chrema/feature/budgets/analytics/BudgetRolloverCalculator.kt` |
| `budget_reset_pickers` | 3485 | `app/src/main/java/com/example/chrema/feature/budgets/form/BudgetResetSchedulePickers.kt` |

