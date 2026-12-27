# Chrema Architecture Guide

Concise map for navigating `com.example.chrema` with minimal context reads.

## Layer & Dependency Rules
- Unidirectional dependencies: `feature/*` -> `ui/`, `data/`, `core/`, `navigation/`.
- **Zero cross-feature imports**: features never import from sibling `feature/*` packages. Shared UI lives in `ui/components/` or `ui/chart/`; shared formatting lives in `core/format/`.
- Navigation 3 entry builders live in each feature's root package (`AccountsNavigation.kt`, `TransactionsNavigation.kt`, `BudgetsNavigation.kt`) so `ui/ChremaApp.kt` wires routes without reaching into subpackages.
- Room DB schema version is `8`; do not alter entities or schema version without an explicit migration plan.
- No test source files (`app/src/test` and `app/src/androidTest` remain empty for now).

## Package Map (`app/src/main/java/com/example/chrema/`)
- `MainActivity.kt`, `ChremaApplication.kt`, `AppContainer.kt` (`SHARING_STOP_TIMEOUT_MILLIS`, `chremaViewModelFactory`)
- `core/format/`
  - `CurrencyFormatter.kt` — `ThreadLocal`-cached currency & percent formatters (`formatCurrency`, `formatSignedCurrency`, `formatSignedPercent`, `formatWholePercent`)
  - `CurrencyInputFormatter.kt` — `CurrencyInputFormatters`, `rememberCurrencyInputFormatters`, `parseCurrencyInput`, `BigDecimal.toCurrencyInputString`
  - `DateFormatterCache.kt` — `ConcurrentHashMap`-backed date formatters & `rememberAppLocale()` (`LocalLocale.current.platformLocale`)
- `data/local/` — Room entities, DAOs (`COLLATE NOCASE ASC`, SQL projections), DB, relation models
- `data/repository/` — `AccountModels.kt`, `TransactionModels.kt` (`TransactionRecord.localDate`), `BudgetModels.kt`, and repositories (`.distinctUntilChanged().flowOn(Dispatchers.Default)`)
- `navigation/` — `ChremaNavKey.kt`, `NavigationState.kt`, `Navigator.kt` (Nav3 multi-stack)
- `ui/`
  - `ChremaApp.kt`, `ChremaNavigationBar.kt`, `ChremaTopAppBar.kt`, `ChremaEmptyState.kt`, `ChremaPeriodPicker.kt`, `PeriodDateFilter.kt`, `DropdownOptionsScrollColumn.kt`
  - `theme/` — `Color.kt`, `Theme.kt` (`ChremaExtendedColors` incl. `warning*`), `Shape.kt` (`ChremaShapes`, `ChremaTileShapes`), `Spacing.kt` (`@Immutable ChremaSpacing`), `Type.kt`
  - `chart/` — `ChartScrubModifier.kt` (`NO_SCRUB_INDEX`, `chartScrubPointerInput`), `LineChartPrimitives.kt`
  - `components/` — `ChremaDialogs.kt`, `ChremaFormComponents.kt`, `ChremaPeriodNavigatorBar.kt`, `ChremaPlaceholderScreen.kt`, `ChremaScrollStateExt.kt`, `ChremaSortSplitButton.kt`, `ChremaTransactionRow.kt`, `ChremaEmptyStateBadge.kt`, `ChremaEmptyStatePreviews.kt`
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
  - `form/` — `AddBudgetScreen.kt`, `AddBudgetViewModel.kt`, `AddBudgetUiState.kt`, `BudgetFormSections.kt`, `BudgetResetSchedulePickers.kt`

## Performance Contracts
- Compose compiler stability config: `app/compose_compiler_config.conf` marks `java.time.*`, `java.math.BigDecimal`, and `java.util.Locale` as stable.
- ViewModel pipelines: combine heavy transforms with `.flowOn(Dispatchers.Default)` and split fast UI toggles from expensive calculations. Collect in Compose with `collectAsStateWithLifecycle()`.
- Charts: draw with `Spacer` + `Modifier.drawWithCache` (no raw `Canvas(`), reuse `ui/chart/` primitives, and avoid `BoxWithConstraints` (use `LocalWindowInfo.current.containerSize` or draw constraints).
- Animations: use `Modifier.graphicsLayer` for rotation/alpha/translation (never `.rotate(`). Wrap dynamic corner radii via `ChremaTileShapes.topRounded(...)`.
- Lists: every `LazyColumn` `item`/`items`/`itemsIndexed` call declares `key` and `contentType`. Track scroll chrome via `rememberIsScrolledState()`.
- Formatting: use `rememberAppLocale()` (never `LocalConfiguration.current`) and cached formatters in `core/format/`.

## Material 3 Expressive Conventions
- Action FAB: `SmallExtendedFloatingActionButton` + `Modifier.animateFloatingActionButton(...)` (no outer `AnimatedVisibility`).
- Segmented controls / button rows: `ButtonGroup` + `animateWidth` (hoist `stringResource()` calls above `ButtonGroupScope`). Note: `FilledTonalButton` takes `ButtonShapes`, not `ToggleButtonShapes`.
- Sort control: reuse `ChremaSortSplitButton`.
- Loading & progress: `LoadingIndicator` for screen loading; `LinearWavyProgressIndicator` (via `BudgetPaceProgressBar`) with `waveSpeed = 0.dp` when inactive/0%/100%.
- List cards & grouped settings: `SegmentedListItem` with `ListItemDefaults.segmentedShapes(index, count)`.
- Shapes: define all `RoundedCornerShape` instances in `ui/theme/Shape.kt` (`ChremaShapes`, `ChremaTileShapes`).
- Icons & currency: Material Symbols Rounded (`20dp`, `viewport 960`, weight 300, grade 0); never add `material-icons-extended`; apply `fontFeatureSettings = "tnum"` on numeric/monetary readouts.

## Verification & Eval
Run the repeatable 5-pillar eval (build/warnings/lint/APK, Compose compiler stability metrics, runtime perf audit, M3 Expressive audit, agent navigability & 10-task token cost):
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Tag after -CompareWith baseline
```
Opt-in Compose compiler metrics flag for Gradle: `"-Pchrema.composeMetrics=true"`.
