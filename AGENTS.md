- Android personal finance app (`com.example.chrema`) for tracking expenses, income, budgets, and accounts.
- `minSdk = 35`, `compileSdk = 37`, `targetSdk = 37`.
- Use Jetpack Navigation 3
- Prefer Material 3 Expressive UI and components
- When using Material 3 Expressive components, prioritize their expressive variants over their baseline Material 3 counterparts. Use baseline variants only when an expressive variant is unavailable or unsuitable.
- Format monetary values with `formatCurrency()` using the device locale and apply `fontFeatureSettings = "tnum"` for tabular numerals.
- Use Google Material Symbols for the icons with this configuration:
  - Weight: 300
  - Grade: 0
  - Optical Size: 20px
  - Style: Rounded
- Do not add `material-icons-extended`.
- Write latest idiomatic Kotlin with zero compiler/lint warnings with best practices and proper conventions.
- Write latest idiomatic Android best practices and proper conventions.
- For now, do not write any test code.

## Navigation & Eval
- Architecture map, layer rules (zero cross-feature imports), package layout, Compose performance contracts, and Material 3 Expressive conventions live in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). Read it before modifying multiple files or adding a feature.
- Verify structural, performance, lint, Compose stability, and token-efficiency changes with:
  `powershell -NoProfile -ExecutionPolicy Bypass -File tools\eval\run-eval.ps1 -Tag <name> -CompareWith baseline`