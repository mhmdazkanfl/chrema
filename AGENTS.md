# Chrema Agent Instructions

- Android personal finance app (`com.example.chrema`) for tracking expenses, income, budgets, and accounts.
- `minSdk = 35`, `compileSdk = 37`, `targetSdk = 37`, Jetpack Navigation 3, Room 3, Jetpack Compose.

## Non-Negotiable Rules
- **Material 3 Expressive**: Prioritize expressive variants and `MaterialTheme.motionScheme` springs over baseline Material 3 counterparts. Use baseline components only when an expressive variant is unavailable or genuinely unsuitable for the UX.
- **Formatting & numerals**: Format monetary and percentage values via `core/format/` (`formatCurrency()`, `formatSignedCurrency()`, etc.) using `rememberAppLocale()`, and apply `fontFeatureSettings = "tnum"` on numeric/monetary readouts.
- **Icons**: Use Google Material Symbols Rounded (`20dp`, `viewport 960`, weight 300, grade 0). Never add `material-icons-extended`.
- **Code quality**: Write latest idiomatic Kotlin and Android code with zero compiler warnings and zero Android Lint warnings/errors.
- **Layering**: Zero cross-feature imports (`feature/*` may import only from `ui/`, `data/`, `core/`, `navigation/`).
- **Tests**: Do not write test code for now (`app/src/test` and `app/src/androidTest` stay empty).

## Agent Workflow & Verification
- **Architecture map**: Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) before modifying multiple files, adding a feature, or searching for shared components/tokens. Keep its package map updated when adding, renaming, or removing `.kt` files.
- **Use IDE verification & skills**: For UI or motion changes, verify visually with Compose Previews (`render_compose_preview` / `show_in_memory_compose_preview`) and `studio_visual_lint_service_tool` where helpful. Consult relevant installed skills (`navigation-3`, `jetpack-compose-performance`, `edge-to-edge`, `adaptive`) when working in those areas.
- **Tiered checks** (`run-eval.ps1` prints a PASS/FAIL summary directly to stdout and writes ephemeral reports to `app/build/eval/`, keeping git clean):
  - *Everyday feature / bugfix*: Run `:app:assembleDebug :app:lintDebug` (via Gradle) and fast static guardrails (~1s):
    `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Fast`
  - *Major refactor / performance audit / release check*: Run full Compose stability & release eval:
    `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Full -CompareWith baseline`
    *(Pass `-SaveSnapshot -Tag <name>` only when intentionally saving a tracked benchmark in `tools/eval/results/`.)*
- **Shell hygiene**: Use `git --no-pager` for `git status`/`diff`/`log` commands in shells so output never blocks in a pager.
