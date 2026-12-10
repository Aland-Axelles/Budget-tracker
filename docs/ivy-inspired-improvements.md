# Folio 4.1 — clarity

Reference: https://github.com/Ivy-Apps/ivy-wallet (README, AccountsState, HomeState, SettingsState, CategoriesScreenState, AccountBalanceUseCase and BackupDataUseCase). Folio implements the following independently; no Ivy source is copied.

- Account exclusion affects available totals, not income/expense reports.
- Reconciliation adjusts opening funds, preserving transactions.
- Configurable cycle day 1–31 (clamped for shorter months).
- Dashboard and wallet summary privacy toggle (not an app lock).
- Currency-specific activity filters for account, category, type and selected cycle.
- CSV export now includes all currencies; JSON export additionally contains wallets, transfers, category budgets, custom categories and settings. JSON is plaintext and restore is not yet implemented.
- Original adaptive launcher icon.
- Unit tests for wallet calculations and date boundaries.

Existing package ID and database migrations are preserved. Planned payments, loans, full backup restore and account/category rename or reorder remain future improvements.
