# Chrema Eval Report: `baseline`

- Timestamp: `2026-12-27T15:52:12.3499094+07:00`

## Pillar 1: Build, Compiler, Lint & APK Hygiene
| Metric | Value |
|---|---|
| Gradle build succeeded | True |
| Kotlin compiler warnings | 0 |
| Android Lint errors | 0 |
| Android Lint warnings | 15 |
| Release APK bytes | 4048499 |
| DEX count / total bytes | 1 / 3372936 |
| Test files (must be 0) | 0 |
| material-icons-extended (must be False) | False |
| Non-compliant icons (of 51) | 0 |

## Pillar 2: Compose Compiler Stability & Skippability
| Metric | Value |
|---|---|
| Total composables | 989 |
| Restartable composables | 967 |
| Skippable composables | 721 |
| Non-skippable restartable | 246 |
| Skippable % | 74.56% |
| Total / Certainly stable classes | 148 / 0 |
| Inferred unstable / uncertain classes | 40 / 1 |
| Known unstable / unknown arguments | 352 / 160 |
| Unstable param lines (composables.txt) | 98 |

## Pillar 3: Compose Runtime Perf & Threading (Static)
| Metric | Value |
|---|---|
| rawCanvasCallsInCharts | 3 |
| boxWithConstraintsCount | 2 |
| lazyItemsMissingContentType | 31 |
| uncachedNumberFormatCalls | 2 |
| uncachedDateTimeFormatterCalls | 22 |
| viewModelsMissingFlowOnDefault | 11 |
| localConfigurationOverSubscriptions | 11 |
| nonLifecycleCollectAsState | 0 |
| compositionPhaseModifierRotate | 1 |
| onSizeChangedStateWrites | 2 |

## Pillar 4: Material 3 Expressive & Design Consistency
| Metric | Value |
|---|---|
| baselineExtendedFabCount | 2 |
| nonButtonGroupToggleRows | 4 |
| hardcodedRoundedCornerShapes | 31 |
| hardcodedTonalElevation6dp | 4 |
| duplicateViewModelFactoryBoilerplate | 12 |
| duplicatePlaceholderScreens | 6 |
| screensWithLoadingIndicator | 4 |
| tnumUsages | 80 |
| duplicatePositiveCurrencyTransform | 7 |

## Pillar 5: AI Agent Navigability & Token Efficiency
| Metric | Value |
|---|---|
| Kotlin file count | 76 |
| Total LOC | 27046 |
| Max / P90 / Median / Mean file LOC | 2150 / 819 / 215.5 / 355.9 |
| Files > 350 / > 500 / > 1000 LOC | 26 / 18 / 7 |
| Max function LOC (approx) | 771 |
| Cross-feature imports | 8 |
| 10-task total / avg est. tokens | 148106 / 14810.6 |
| Architecture map linked in AGENTS.md | False |

### 10 Canonical Task Token Costs
| Task | Est. Tokens | File |
|---|---|---|
| `net_worth_canvas` | 13471 | `app/src/main/java/com/example/chrema/feature/home/NetWorthChartSection.kt` |
| `net_worth_series_math` | 13471 | `app/src/main/java/com/example/chrema/feature/home/NetWorthChartSection.kt` |
| `transactions_list_screen` | 23687 | `app/src/main/java/com/example/chrema/feature/transactions/TransactionsScreen.kt` |
| `transactions_sort_control` | 23687 | `app/src/main/java/com/example/chrema/feature/transactions/TransactionsScreen.kt` |
| `transactions_filter_sheet` | 8531 | `app/src/main/java/com/example/chrema/feature/transactions/TransactionFilters.kt` |
| `add_tx_type_bar` | 12794 | `app/src/main/java/com/example/chrema/feature/transactions/AddTransactionScreen.kt` |
| `budgets_list_screen` | 17948 | `app/src/main/java/com/example/chrema/feature/budgets/BudgetsScreen.kt` |
| `budget_pace_canvas` | 11065 | `app/src/main/java/com/example/chrema/feature/budgets/BudgetPaceChart.kt` |
| `budget_rollover_math` | 6981 | `app/src/main/java/com/example/chrema/feature/budgets/BudgetAnalytics.kt` |
| `budget_reset_pickers` | 16471 | `app/src/main/java/com/example/chrema/feature/budgets/AddBudgetScreen.kt` |

