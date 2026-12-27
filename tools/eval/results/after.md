# Chrema Eval Report: `after`

- Timestamp: `2026-12-27T17:47:13.5014211+07:00`

## Pillar 1: Build, Compiler, Lint & APK Hygiene
| Metric | Value |
|---|---|
| Gradle build succeeded | True |
| Kotlin compiler warnings | 0 |
| Android Lint errors | 0 |
| Android Lint warnings | 0 |
| Release APK bytes | 4144979 |
| DEX count / total bytes | 1 / 3466884 |
| Test files (must be 0) | 0 |
| material-icons-extended (must be False) | False |
| Non-compliant icons (of 50) | 0 |

## Pillar 2: Compose Compiler Stability & Skippability
| Metric | Value |
|---|---|
| Total composables | 853 |
| Restartable composables | 827 |
| Skippable composables | 634 |
| Non-skippable restartable | 193 |
| Skippable % | 76.66% |
| Total / Certainly stable classes | 159 / 0 |
| Inferred unstable / uncertain classes | 21 / 10 |
| Known unstable / unknown arguments | 94 / 272 |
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
| tnumUsages | 70 |
| duplicatePositiveCurrencyTransform | 0 |

## Pillar 5: AI Agent Navigability & Token Efficiency
| Metric | Value |
|---|---|
| Kotlin file count | 129 |
| Total LOC | 25867 |
| Max / P90 / Median / Mean file LOC | 498 / 378 / 201 / 200.5 |
| Files > 350 / > 500 / > 1000 LOC | 17 / 0 / 0 |
| Max function LOC (approx) | 315 |
| Cross-feature imports | 0 |
| 10-task total / avg est. tokens | 35390 / 3539 |
| Architecture map linked in AGENTS.md | True |

### 10 Canonical Task Token Costs
| Task | Est. Tokens | File |
|---|---|---|
| `net_worth_canvas` | 3332 | `app/src/main/java/com/example/chrema/feature/home/NetWorthChartCanvas.kt` |
| `net_worth_series_math` | 3298 | `app/src/main/java/com/example/chrema/feature/home/NetWorthSeriesCalculator.kt` |
| `transactions_list_screen` | 5772 | `app/src/main/java/com/example/chrema/feature/transactions/list/TransactionsScreen.kt` |
| `transactions_sort_control` | 3360 | `app/src/main/java/com/example/chrema/ui/components/ChremaSortSplitButton.kt` |
| `transactions_filter_sheet` | 4150 | `app/src/main/java/com/example/chrema/feature/transactions/filter/TransactionFilterSheet.kt` |
| `add_tx_type_bar` | 2341 | `app/src/main/java/com/example/chrema/feature/transactions/editor/TransactionAmountSection.kt` |
| `budgets_list_screen` | 4974 | `app/src/main/java/com/example/chrema/feature/budgets/list/BudgetsScreen.kt` |
| `budget_pace_canvas` | 3050 | `app/src/main/java/com/example/chrema/feature/budgets/components/BudgetPaceChartCanvas.kt` |
| `budget_rollover_math` | 1585 | `app/src/main/java/com/example/chrema/feature/budgets/analytics/BudgetRolloverCalculator.kt` |
| `budget_reset_pickers` | 3528 | `app/src/main/java/com/example/chrema/feature/budgets/form/BudgetResetSchedulePickers.kt` |

