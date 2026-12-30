# Chrema Architecture Guide

Concise map for navigating `com.example.chrema` with minimal context reads.

## Layer & Dependency Rules
- Unidirectional dependencies: `feature/*` -> `ui/`, `data/`, `core/`, `navigation/`.
- **Zero cross-feature imports**: features never import from sibling `feature/*` packages. Shared UI lives in `ui/components/` or `ui/chart/`; shared formatting lives in `core/format/`.
- Navigation 3 entry builders live in each feature's root package (`AccountsNavigation.kt`, `TransactionsNavigation.kt`, `BudgetsNavigation.kt`, `AssetsNavigation.kt`, `LiabilitiesNavigation.kt`, `DebtsNavigation.kt`, `RecurringNavigation.kt`) so `ui/ChremaApp.kt` wires routes without reaching into subpackages.
- Room DB schema version is `12`; do not alter entities or schema version without an explicit migration plan.
- No test source files (`app/src/test` and `app/src/androidTest` remain empty for now).

## Package Map (`app/src/main/java/com/example/chrema/`)
- `MainActivity.kt`, `ChremaApplication.kt`, `AppContainer.kt` (`SHARING_STOP_TIMEOUT_MILLIS`, `chremaViewModelFactory`)
- `core/format/`
  - `CurrencyFormatter.kt` — `ThreadLocal`-cached currency & percent formatters (`formatCurrency`, `formatSignedCurrency`, `formatSignedPercent`, `formatWholePercent`, `formatAprPercent`)
  - `CurrencyInputFormatter.kt` — `CurrencyInputFormatters`, `rememberCurrencyInputFormatters`, `parseCurrencyInput`, `BigDecimal.toCurrencyInputString`
  - `DateFormatterCache.kt` — `ConcurrentHashMap`-backed date formatters & `rememberAppLocale()` (`LocalLocale.current.platformLocale`)
- `data/local/`
  - `ChremaDatabase.kt`, `ChremaTypeConverters.kt`
  - `entity/` — `AccountEntity.kt`, `AccountGroupEntity.kt`, `AssetEntity.kt`, `BudgetEntity.kt`, `DebtEntity.kt`, `LiabilityEntity.kt`, `RecurringEntity.kt`, `TransactionCategoryEntity.kt`, `TransactionEntity.kt`
  - `dao/` — `AccountDao.kt`, `AccountGroupDao.kt`, `AssetDao.kt`, `BudgetDao.kt`, `DebtDao.kt`, `LiabilityDao.kt`, `RecurringDao.kt`, `TransactionCategoryDao.kt`, `TransactionDao.kt` (`COLLATE NOCASE ASC`, SQL projections)
  - `model/` — `AccountGroupWithAccounts.kt`, `AccountWithGroup.kt`, `AssetWithValuations.kt`, `BudgetWithCategories.kt`, `DebtWithEntries.kt`, `LiabilityWithEntries.kt`, `RecurringRuleWithDetails.kt`, `TransactionWithAccounts.kt`
- `data/repository/`
  - `AccountsRepository.kt`, `AccountModels.kt`
  - `AssetsRepository.kt`, `AssetModels.kt` (`Asset.acquiredDate`, `Asset.valuedDate`, `AssetValuation.localDate`)
  - `LiabilitiesRepository.kt`, `LiabilityModels.kt` (`Liability.startedDate`, `Liability.updatedDate`, `Liability.targetPayoffDate`, `LiabilityEntry.localDate`)
  - `DebtsRepository.kt`, `DebtModels.kt` (`DebtRecord.occurredDate`, `DebtRecord.dueDate`, `DebtRecord.updatedDate`, `DebtRecord.settledDate`, `DebtEntry.localDate`)
  - `RecurringRepository.kt`, `RecurringModels.kt`, `RecurringSchedule.kt` (`RecurringRule.startDate`, `RecurringRule.nextDueDate`, `RecurringRule.endDate`, `RecurringOccurrence.scheduledDate`, `RecurringOccurrence.processedDate`)
  - `TransactionsRepository.kt`, `TransactionModels.kt` (`TransactionRecord.localDate`)
  - `BudgetsRepository.kt`, `BudgetModels.kt`
- `navigation/` — `ChremaNavKey.kt`, `NavigationState.kt`, `Navigator.kt` (Nav3 multi-stack)
- `ui/`
  - `ChremaApp.kt`, `ChremaNavigationBar.kt`, `ChremaTopAppBar.kt`, `ChremaEmptyState.kt`, `ChremaPeriodPicker.kt`, `PeriodDateFilter.kt`, `DropdownOptionsScrollColumn.kt`
  - `theme/` — `Color.kt`, `Theme.kt` (`MotionScheme.expressive()`, `ChremaExtendedColors` incl. `warning*`), `Shape.kt` (`ChremaShapes`, `ChremaTileShapes`), `Spacing.kt` (`@Immutable ChremaSpacing`), `Type.kt`
  - `chart/` — `ChartScrubModifier.kt` (`NO_SCRUB_INDEX`, `chartScrubPointerInput`), `LineChartPrimitives.kt`
  - `components/` — `ChremaDialogs.kt`, `ChremaFormComponents.kt`, `ChremaPeriodNavigatorBar.kt` (`ChremaPeriodStepperHeader`, `ChremaMonthStepperHeader`), `ChremaPlaceholderScreen.kt`, `ChremaScrollStateExt.kt`, `ChremaSortSplitButton.kt`, `ChremaTransactionRow.kt`, `ChremaEmptyStateBadge.kt`, `ChremaEmptyStatePreviews.kt`
- `feature/home/`
  - `HomeScreen.kt`, `HomeViewModel.kt`, `HomeComponents.kt`, `HomePreviews.kt`
  - `ExpenseIncomeSection.kt`, `ExpenseIncomeCards.kt`
  - `NetWorthChartSection.kt`, `NetWorthChartEmptyState.kt`, `NetWorthChartControls.kt`, `NetWorthChartCanvas.kt`, `NetWorthChartMorphState.kt`, `NetWorthSeriesCalculator.kt`
- `feature/accounts/`
  - `AccountsNavigation.kt`
  - `list/` — `AccountsScreen.kt`, `AccountsViewModel.kt`, `AccountsComponents.kt`, `AccountsPreviews.kt`
  - `detail/` — `AccountDetailScreen.kt`, `AccountDetailSections.kt`, `AccountDetailViewModel.kt`
  - `form/` — `AddAccountScreen.kt`, `AddAccountViewModel.kt`
  - `groups/` — `ManageAccountGroupsScreen.kt`, `ManageAccountGroupsViewModel.kt`
- `feature/transactions/`
  - `TransactionsNavigation.kt`
  - `list/` — `TransactionsScreen.kt`, `TransactionsViewModel.kt`, `TransactionsUiState.kt`, `TransactionsTopBar.kt`, `TransactionsSummaryCard.kt`, `TransactionsFilterBar.kt`, `TransactionsEmptyStates.kt`, `TransactionsPreviews.kt`
  - `filter/` — `TransactionFilterModels.kt`, `TransactionTypeFilterBar.kt`, `TransactionFilterSheet.kt`, `TransactionFilterComponents.kt`
  - `editor/` — `AddTransactionScreen.kt`, `AddTransactionViewModel.kt`, `AddTransactionUiState.kt`, `TransactionAmountSection.kt`, `AccountPickerField.kt`, `TransactionMetadataPickers.kt`
  - `detail/` — `TransactionDetailScreen.kt`, `TransactionDetailSections.kt`, `TransactionDetailViewModel.kt`
  - `categories/` — `ManageCategoriesScreen.kt`, `ManageCategoriesViewModel.kt`, `ManageCategoriesComponents.kt`
- `feature/budgets/`
  - `BudgetsNavigation.kt`
  - `analytics/` — `BudgetAnalyticsModels.kt`, `BudgetCycleCalculator.kt`, `BudgetRolloverCalculator.kt` (`DailySpendIndex` prefix sums), `BudgetAnalyticsEngine.kt`
  - `components/` — `BudgetDisplayFormatters.kt`, `BudgetStatusTokens.kt`, `BudgetProgressIndicators.kt`, `BudgetHeroComponents.kt`, `BudgetPaceChartCanvas.kt`, `BudgetPaceChartCard.kt`, `BudgetCycleHistoryCard.kt`
  - `list/` — `BudgetsScreen.kt`, `BudgetsOverviewComponents.kt`, `BudgetsViewModel.kt`, `BudgetsUiState.kt`, `BudgetProgressCard.kt`, `UnbudgetedSpendingSection.kt`, `BudgetsPreviews.kt`
  - `detail/` — `BudgetDetailScreen.kt`, `BudgetDetailSections.kt`, `BudgetDetailViewModel.kt`, `QuickAdjustLimitSheet.kt`
  - `form/` — `AddBudgetScreen.kt`, `AddBudgetViewModel.kt`, `AddBudgetUiState.kt`, `BudgetFormSections.kt`, `BudgetResetSchedulePickers.kt`, `BudgetResetPickerSheets.kt`, `BudgetResetPickerPrimitives.kt`
- `feature/assets/`
  - `AssetsNavigation.kt`
  - `analytics/` — `AssetAnalyticsModels.kt`, `AssetAnalyticsEngine.kt`
  - `components/` — `AssetDisplayTokens.kt`, `AssetAllocationCard.kt`, `AssetValuationChartCard.kt`
  - `list/` — `AssetsScreen.kt`, `AssetsOverviewComponents.kt`, `AssetsViewModel.kt`, `AssetsUiState.kt`, `AssetsPreviews.kt`
  - `detail/` — `AssetDetailScreen.kt`, `AssetDetailSections.kt`, `AssetDetailViewModel.kt`, `AssetDetailUiState.kt`, `QuickUpdateValuationSheet.kt`
  - `form/` — `AddAssetScreen.kt`, `AddAssetFormSections.kt`, `AddAssetViewModel.kt`, `AddAssetUiState.kt`
- `feature/liabilities/`
  - `LiabilitiesNavigation.kt`
  - `analytics/` — `LiabilityAnalyticsModels.kt`, `LiabilityAnalyticsEngine.kt`
  - `components/` — `LiabilityDisplayTokens.kt`, `LiabilityAllocationCard.kt`, `LiabilityBalanceChartCard.kt`, `LiabilityPayoffStrategyCard.kt`
  - `list/` — `LiabilitiesScreen.kt`, `LiabilitiesOverviewComponents.kt`, `LiabilitiesViewModel.kt`, `LiabilitiesUiState.kt`, `LiabilitiesPreviews.kt`
  - `detail/` — `LiabilityDetailScreen.kt`, `LiabilityDetailSections.kt`, `LiabilityDetailViewModel.kt`, `LiabilityDetailUiState.kt`, `RecordPaymentSheet.kt`, `AdjustBalanceSheet.kt`
  - `form/` — `AddLiabilityScreen.kt`, `AddLiabilityFormSections.kt`, `DueDayPickerSheet.kt`, `AddLiabilityViewModel.kt`, `AddLiabilityUiState.kt`
- `feature/debts/`
  - `DebtsNavigation.kt`
  - `analytics/` — `DebtAnalyticsModels.kt`, `DebtAnalyticsEngine.kt`
  - `components/` — `DebtAccountPickerField.kt`, `DebtCounterpartyField.kt`, `DebtDisplayTokens.kt`, `DebtsOverviewCards.kt`
  - `list/` — `DebtsScreen.kt`, `DebtsViewModel.kt`, `DebtsUiState.kt`, `DebtsPreviews.kt`
  - `detail/` — `DebtDetailScreen.kt`, `DebtDetailSections.kt`, `DebtDetailViewModel.kt`, `DebtDetailUiState.kt`, `RecordSettlementSheet.kt`, `AdjustDebtSheet.kt`
  - `form/` — `AddDebtScreen.kt`, `AddDebtViewModel.kt`, `AddDebtUiState.kt`
- `feature/recurring/`
  - `RecurringNavigation.kt`
  - `analytics/` — `RecurringAnalyticsModels.kt`, `RecurringAnalyticsEngine.kt`
  - `components/` — `RecurringDisplayTokens.kt`, `RecurringOverviewCards.kt`, `RecurringCalendarSection.kt`, `RecordOccurrenceSheet.kt`
  - `list/` — `RecurringBillsScreen.kt`, `RecurringBillsViewModel.kt`, `RecurringBillsUiState.kt`, `RecurringBillsPreviews.kt`
  - `detail/` — `RecurringDetailScreen.kt`, `RecurringDetailSections.kt`, `RecurringDetailViewModel.kt`, `RecurringDetailUiState.kt`
  - `form/` — `AddRecurringScreen.kt`, `RecurringComposerHeroCard.kt`, `RecurringSchedulePickers.kt`, `RecurringAccountMenuSection.kt`, `RecurringFormSheets.kt`, `AddRecurringFormSections.kt`, `AddRecurringViewModel.kt`, `AddRecurringUiState.kt`

## Performance Contracts & Guidelines
### Hard Contracts (enforced by `run-eval.ps1`)
- **Compose stability**: `app/compose_compiler_config.conf` marks `java.time.*`, `java.math.BigDecimal`, and `java.util.Locale` as stable.
- **Lifecycle collection**: Always collect flows in Compose with `collectAsStateWithLifecycle()`.
- **Locale & formatting**: Use `rememberAppLocale()` (instead of `LocalConfiguration.current` which over-subscribes to unrelated config changes) and cached formatters in `core/format/`.
- **Lazy lists**: Every `LazyColumn` `item`/`items`/`itemsIndexed`/`stickyHeader` call declares both `key` and `contentType`. Track scroll chrome via `rememberIsScrolledState()`.

### Engineering Guidelines (advisory — apply with judgment)
- **ViewModel pipelines**: Run heavy transforms/aggregations on `Dispatchers.Default` via `.flowOn(Dispatchers.Default)` and split fast UI toggles from expensive calculations; trivial local state combinations don't need thread hops.
- **Charts & custom drawing**: Prefer `Spacer` + `Modifier.drawWithCache` (and `ui/chart/` primitives) when allocating `Path`/`Brush`/`TextLayoutResult` so allocations are cached across frames. Prefer `LocalWindowInfo.current.containerSize` or draw constraints over `BoxWithConstraints` when window/draw size suffices; use `BoxWithConstraints` only when composition genuinely must branch on parent-slot constraints.
- **Animations**: Defer animated rotation/alpha/translation to the draw phase via `Modifier.graphicsLayer { ... }` instead of composition-phase `.rotate()`/`.alpha()`. Use `MaterialTheme.motionScheme` (`MotionScheme.expressive()`) springs for spatial and effects motion.

## Established UI Patterns & Reusable Building Blocks
Prefer reusing existing theme tokens (`ChremaExtendedColors`, `ChremaSpacing`, `ChremaShapes`, `ChremaTileShapes`, `MaterialTheme.motionScheme`) and shared components (`ChremaTopAppBar`, `ChremaEmptyState`, `ChremaPeriodPicker`, `ChremaPeriodStepperHeader`, `ChremaSortSplitButton`, `ChremaTransactionRow`, `ChremaDialogs`, `ChremaFormComponents`, `ChremaPlaceholderScreen`, `BudgetPaceProgressBar`) before introducing new variants:
- **Action FABs**: Prefer expressive `Small`/`Medium`/`LargeExtendedFloatingActionButton` + `Modifier.animateFloatingActionButton(...)` (avoid outer `AnimatedVisibility`).
- **Button groups**: Use `ButtonGroup` + `animateWidth`; hoist `stringResource()` calls above `ButtonGroupScope`. Gotcha: `FilledTonalButton` takes `ButtonShapes`, not `ToggleButtonShapes`.
- **Loading & progress**: `LoadingIndicator` for screen loading; `LinearWavyProgressIndicator` / `CircularWavyProgressIndicator` with `waveSpeed = 0.dp` when inactive/0%/100%.
- **Grouped rows**: `SegmentedListItem` with `ListItemDefaults.segmentedShapes(index, count)`.
- **Shapes**: Prefer `MaterialTheme.shapes`, `ChremaShapes`, and `ChremaTileShapes` (`ui/theme/Shape.kt`) for shared shapes; add reusable shapes there rather than scattering duplicates.

## Verification & Eval
`tools/eval/run-eval.ps1` separates **Hard Gates** (exit code 1 on failure) from **Advisory Signals** (informational only, with `file:line` references), prints a PASS/FAIL summary to stdout, and writes ephemeral reports to gitignored `app/build/eval/`:
- Fast static guardrails (~1s, pair with `:app:assembleDebug :app:lintDebug`):
  `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Fast`
- Standard incremental build + lint + static guardrails:
  `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1`
- Full release + Compose compiler stability metrics + baseline comparison (`-Pchrema.composeMetrics=true`):
  `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Full -CompareWith baseline`
  *(Add `-SaveSnapshot -Tag <name>` only when intentionally updating tracked snapshots in `tools/eval/results/`.)*
