
# Aha — Phase 2.0: Portfolio Analytics

**File:** `Aha_Portfolio_Analytics_Phase_2.0_PRD_v1.0.md`
**Product:** Aha — Personal Wealth Tracker
**Phase:** Phase 2.0 — Core Portfolio Analytics
**Document Type:** Product Requirements Document (PRD)
**Version:** 1.0
**Status:** Product Scope Locked — Pending Technical Design
**Date:** 2026-12-09
**Platform:** Native Android
**Language:** Kotlin
**UI:** Jetpack Compose
**Local Database:** Room / SQLite
**Primary Currency:** VND
**Backend:** None
**Cloud Sync:** None
**Tagline:** Understand More. Own Better.

---

# 1. Product Overview

## 1.1. Product Vision

Aha is a personal wealth management and investment analytics application.

The product is developed through three major phases:

| Phase | Product | Main Responsibility |
|---|---|---|
| Phase 1 | Personal Wealth Tracker | Build reliable personal financial data |
| Phase 2 | Portfolio Analytics | Transform financial data into useful analytical information |
| Phase 3 | AI Portfolio Analyst | Use actual financial and market data to explain, analyze and generate investment reports |

Phase 2.0 is the first implementation increment of Portfolio Analytics.

It extends Phase 1 by analyzing existing asset, account, transaction and valuation records. It must not redefine the meaning of Phase 1 data or introduce unnecessary infrastructure.

## 1.2. Product Questions

Phase 1 answers:

- What assets do I own?
- Where are they held?
- What are they currently worth?
- How has my total wealth changed?

Phase 2 answers:

- How has my investment portfolio performed?
- How much of the change comes from external contributions versus investment performance?
- Which holdings generate the most realized and unrealized profit/loss?
- How is my portfolio allocated across asset classes and individual holdings?
- Is my portfolio overly concentrated?
- How does actual allocation compare with my target allocation?
- How reliable and up-to-date is the data behind these metrics?

Phase 3 will extend these capabilities:

- What market events may affect my portfolio?
- What caused a significant portfolio movement?
- What risks or exposures should I pay attention to?
- How can the application explain changes using actual portfolio and market data?
- Can Aha generate periodic portfolio analysis reports?

Phase 3 is an architectural compatibility target, not part of Phase 2.0 implementation scope.

## 1.3. Core Product Principle

**Phase 1 creates reliable data. Phase 2 transforms data into information. Phase 3 transforms information into explainable analytical assistance.**

The system must preserve this separation.

---

# 2. Product Goals

## 2.1. Phase 2.0 Goals

Phase 2.0 must:

1. Provide a consolidated portfolio analytics dashboard.
2. Calculate cash-flow-adjusted investment gain/loss.
3. Calculate Money-Weighted Return (MWR / XIRR) when data is sufficient.
4. Analyze asset allocation by asset class and individual holding.
5. Identify portfolio concentration.
6. Analyze individual holdings using average cost basis.
7. Calculate realized and unrealized P/L for supported transactions.
8. Display valuation freshness and data completeness.
9. Allow users to define and monitor target asset allocation.
10. Export key analytics data in CSV format.
11. Work entirely offline using local data.
12. Keep financial calculations deterministic, testable and explainable.

## 2.2. Success Criteria

Phase 2.0 is successful when:

- Portfolio metrics reconcile with the underlying transactions and valuations.
- External contributions and withdrawals are separated from internal investment activity.
- Internal transfers do not distort portfolio performance.
- Users can identify the main sources of portfolio profit/loss.
- Missing or stale information is clearly disclosed.
- The application never presents an unsupported metric as a reliable result.
- Core analytics work without internet connectivity.
- Existing Phase 1 data remains intact after migration.
- The architecture can support future market data and AI integration without moving financial calculations into an LLM.

## 2.3. Non-goals

Phase 2.0 will not:

- Execute trades.
- Connect to brokerage order systems.
- Recommend securities to buy or sell.
- Predict asset prices or guarantee returns.
- Provide professional tax or accounting advice.
- Implement institutional-grade risk models.
- Implement TWR.
- Implement benchmark comparison.
- Implement multi-currency reporting or FX impact.
- Automatically retrieve stock prices or mutual fund NAV.
- Require a backend.
- Implement cloud synchronization.
- Integrate Gemini or another LLM.
- Generate AI investment reports.
- Run scheduled cloud reports.

---

# 3. Scope and Roadmap

## 3.1. Phase 2.0 — Core Analytics (MVP)

### Portfolio Performance

- Current portfolio value.
- Historical portfolio value chart.
- Period selection.
- Beginning and ending portfolio value.
- External contributions and withdrawals.
- Cash-flow-adjusted gain/loss.
- Money-Weighted Return (XIRR).

### Asset Allocation

- Allocation by asset class.
- Allocation by individual holding.
- Allocation by account.
- Actual allocation versus target allocation.
- Allocation drift.

### Portfolio Concentration

- Largest holdings.
- Top 5 holdings as a percentage of portfolio value.
- Concentration by asset class.
- Concentration by account.

### Holding Analytics

- Current quantity.
- Current market value.
- Average cost.
- Remaining cost basis.
- Unrealized P/L.
- Realized P/L.
- Transaction history.

### Data Quality

- Valuation date.
- Valuation source.
- Current, stale, missing or estimated status.
- Incomplete transaction history.
- Insufficient valuation history.
- Calculation availability status.

### Export

- Portfolio valuation history.
- Transactions and external cash flows.
- Asset allocation.
- Holding analytics.

## 3.2. Phase 2.1 — Advanced Analytics

Planned capabilities:

- Time-Weighted Return (TWR).
- Benchmark comparison.
- Maximum Drawdown.
- Volatility.
- Performance attribution.
- Contribution to return by asset.
- Income analysis.
- Sector, issuer and geography exposure.
- Multi-currency reporting.
- FX impact analysis.

These features require additional historical data, metadata and calculation methodology.

## 3.3. Phase 2.2 — Data Automation and Rules-Based Insights

Planned capabilities:

- Automated stock price and mutual fund NAV retrieval.
- Approved market data providers.
- Scheduled data refresh.
- Stale valuation alerts.
- Local market data cache.
- Rules-based observations.
- Data-source monitoring.
- Optional serverless integration when an external provider requires protected credentials.

AI-based analysis is not part of this increment.

## 3.4. Phase 3 — AI Portfolio Analyst

Phase 3 is a separate product increment.

Expected capabilities based on the product roadmap:

- AI market analysis.
- AI portfolio analysis.
- AI risk analysis.
- Explain significant portfolio changes.
- Generate reports based on actual financial and market data.
- Scheduled portfolio reports.

Phase 3 must use structured data and verified analytics produced by the application. The AI must not become the source of truth for portfolio values or financial calculations.

---

# 4. Target User and Use Cases

**Primary user:** An individual investor who tracks multiple asset types and wants to understand portfolio performance, allocation and investment results.

| ID | Use Case | Expected Outcome |
|---|---|---|
| UC-01 | Review portfolio performance | Understand portfolio performance over a selected period |
| UC-02 | Review cash flows | Separate external contributions and withdrawals from investment activity |
| UC-03 | Review XIRR | Understand annualized money-weighted return |
| UC-04 | Review asset allocation | Understand portfolio distribution |
| UC-05 | Identify concentration | Identify holdings or asset classes dominating portfolio value |
| UC-06 | Review holding performance | Understand cost basis and realized/unrealized P/L |
| UC-07 | Configure target allocation | Define target weights by asset class |
| UC-08 | Review allocation drift | Understand differences between actual and target allocation |
| UC-09 | Review data quality | Identify missing, stale or incomplete information |
| UC-10 | Export portfolio data | Export analytical information to CSV |

---

# 5. Product Principles

## 5.1. Accuracy Before Visual Presentation

Do not display a precise-looking financial metric when the underlying data is insufficient or unreliable.

## 5.2. Explainability

Every important metric must have:

- Defined calculation methodology.
- Reporting period.
- Relevant input data.
- Valuation date.
- Data quality status.

## 5.3. Separation of Source Data and Derived Data

Transactions and valuations are source data.

Portfolio values, performance metrics, allocation weights and concentration indicators are derived data.

Derived data must be reproducible from source data and calculation rules.

## 5.4. No Double Counting

Internal transfers, purchases, sales, dividends and withdrawals must be treated consistently.

Goal allocation must not create additional assets.

## 5.5. Local-first

Phase 2.0 must work offline. No backend or cloud dependency is allowed for core analytics.

## 5.6. AI Does Not Replace Financial Calculations

Financial calculations must remain deterministic and independently verifiable.

Future AI components may explain or summarize analytical results, but must not replace the underlying calculation engine.

---

# 6. Functional Requirements

## FR-01 — Portfolio Overview

The dashboard shall display:

- Current portfolio value.
- Total cost basis, when calculable.
- Total unrealized P/L.
- Realized P/L for the selected period.
- External contributions.
- External withdrawals.
- Net external contributions.
- Cash-flow-adjusted gain/loss.
- Money-weighted return (XIRR), when calculable.
- Historical portfolio value chart.
- Last valuation date.
- Overall data quality status.

The dashboard must distinguish:

- Total assets.
- Investment portfolio value.
- Net worth.

Liabilities must not be silently included in investment performance.

Phase 2.0 supports one consolidated portfolio. Multiple independent portfolios are out of scope.

## FR-02 — Reporting Period

Users can select:

- 1 month.
- 3 months.
- 6 months.
- Year to date.
- 1 year.
- All time.
- Custom date range.

Requirements:

- Display exact start and end dates.
- Apply the same period consistently to period-based metrics.
- Handle periods with incomplete historical information.
- Do not imply that annualized XIRR is the actual gain over the selected period.

## FR-03 — Transaction and Cash Flow Classification

The system must distinguish:

1. External contribution.
2. External withdrawal.
3. Internal transfer.
4. Investment activity.
5. Investment income.
6. Portfolio expenses.
7. Opening balance.
8. Data adjustment or correction.

The transaction model must provide enough information to determine the effect of each transaction on:

- Asset quantity.
- Cash balance.
- Cost basis.
- Realized P/L.
- External cash flow.
- Investment income.
- Portfolio value.

A transaction must not be classified solely by its display name if its financial meaning is different.

The detailed mapping between Phase 1 transaction types and Phase 2 analytics classifications must be completed during Technical Design.

## FR-04 — Cash-Flow-Adjusted Gain/Loss

For a selected period, show:

- Beginning portfolio value.
- Ending portfolio value.
- External contributions.
- External withdrawals.
- Net external contributions.
- Absolute portfolio value change.
- Cash-flow-adjusted investment gain/loss.

Formula:

**Net external contributions = Contributions − Withdrawals**

**Investment gain/loss = Ending value − Beginning value − Contributions + Withdrawals**

Equivalent:

**Investment gain/loss = Ending value − Beginning value − Net external contributions**

This is an absolute gain/loss value, not a percentage return.

The calculation is available only when:

- Opening and ending valuations are sufficiently complete.
- Both valuations represent the same portfolio scope.
- External cash flows are correctly classified.
- Required transaction history is available.

Otherwise, display an unavailable or incomplete-data state.

## FR-05 — Money-Weighted Return (MWR / XIRR)

Calculate XIRR using dated external cash flows and portfolio valuations.

Investor cash flow conventions:

- External contribution: negative cash flow.
- External withdrawal: positive cash flow.
- Beginning portfolio value: negative initial cash flow for the selected measurement period.
- Ending portfolio value: positive terminal cash flow.
- Internal transfers: excluded.
- Purchases and sales inside the portfolio: excluded from external cash flows.

For a period beginning with an existing portfolio, use the beginning portfolio value as the initial negative cash flow.

For a portfolio genuinely starting with zero value, the beginning value may be zero, provided the portfolio inception and transaction history are sufficiently complete.

Requirements:

- Use actual transaction dates.
- Aggregate cash flows occurring on the same date consistently.
- Include ending portfolio value on the selected end date.
- Validate dates and cash flow signs.
- Detect invalid or insufficient data.
- Detect calculation failures and ambiguous solutions.
- Do not silently select an arbitrary result when multiple valid solutions exist.

The result must be labelled:

**Money-Weighted Return (XIRR)**

The UI must explain that XIRR is annualized and accounts for the timing and size of external cash flows.

If no valid result exists, display an unavailable state with an explanation.

## FR-06 — Historical Portfolio Value

The system shall support historical portfolio valuation.

A portfolio snapshot should contain:

- Snapshot date/time.
- Portfolio value.
- Currency.
- Valuation completeness.
- Source or calculation method.
- Relevant data-quality status.
- Calculation version, where applicable.

Requirements:

- Do not create fake daily market observations from sparse manual valuations.
- Do not silently interpolate missing dates.
- Show the actual valuation dates represented by the chart.
- Clearly identify incomplete periods.
- Historical snapshots must be reproducible or traceable to their underlying source data.

Snapshots are derived records, not replacements for transactions and asset valuations.

## FR-07 — Asset Allocation

Show allocation by:

- Asset class.
- Individual holding.
- Account.

Phase 2.0 uses the Phase 1 asset taxonomy where compatible.

Examples:

- Cash and cash equivalents.
- Bank deposits.
- Gold and precious metals.
- Stocks.
- ETFs.
- Mutual funds.
- Bonds and fixed income.
- Real estate.
- Other assets.

Formula:

**Allocation weight = Holding market value / Included portfolio market value × 100**

Requirements:

- Use one consistent portfolio denominator.
- Clearly disclose which asset classes are included.
- Show unvalued assets separately or disclose their exclusion.
- Do not silently assign zero value to assets with missing valuations.
- Allocation weights must reconcile with the included portfolio value, subject to explicitly disclosed exclusions.

## FR-08 — Concentration Analysis

Show:

- Largest individual holdings.
- Top 5 holdings as a percentage of portfolio value.
- Asset-class concentration.
- Account concentration.

Sector, issuer, geography and currency exposure are not required in Phase 2.0.

Do not infer unavailable metadata.

Concentration indicators describe portfolio structure; they are not predictions of future losses.

## FR-09 — Holding Analytics

For supported holdings, show:

- Asset name.
- Asset class.
- Account.
- Quantity or units.
- Current valuation.
- Cost basis.
- Average acquisition cost.
- Unrealized P/L.
- Unrealized P/L percentage.
- Realized P/L.
- Transaction history.
- Valuation date.
- Valuation source.
- Data quality status.

### Average Cost Method

Phase 2.0 uses the average cost method for fungible holdings such as shares and fund units.

Formula:

**Average cost per unit = Remaining cost basis / Remaining units**

**Unrealized P/L = Current market value − Remaining cost basis**

**Realized P/L = Net disposal proceeds − Cost basis of disposed units**

The method must handle:

- Multiple acquisitions.
- Partial disposals.
- Full disposals.
- Fees.
- Taxes recorded as transaction costs.
- Insufficient historical acquisition information.

FIFO, tax-lot selection and jurisdiction-specific tax calculations are out of scope.

## FR-10 — Target Allocation

Users can define target allocation by asset class.

Requirements:

- Target weights must total 100% before saving.
- Actual allocation is compared with target allocation.
- Show allocation drift in percentage points.
- Allow sorting by absolute drift.
- Display an unconfigured state when no target exists.

Formula:

**Allocation drift = Actual allocation − Target allocation**

Phase 2.0 provides monitoring only.

It does not generate executable trades or imply that rebalancing is mandatory.

## FR-11 — Valuation Quality and Freshness

Every valuation used by analytics must have sufficient information to identify:

- Valuation date/time.
- Recorded or retrieved timestamp, when available.
- Source.
- Currency.
- Valuation method.
- Data quality status.

Supported source categories should include:

- Manual.
- Imported.
- Official provider.
- Estimated.

Supported status categories:

- Current.
- Stale.
- Missing.
- Estimated.
- User-confirmed.

Requirements:

- Do not display stale values as live market prices.
- Do not silently substitute estimated values for actual values.
- Define freshness rules by asset type.
- Make missing and excluded data visible.
- Ensure data quality can be checked independently of financial calculations.

Automatic market data retrieval is out of scope for Phase 2.0.

## FR-12 — Data Completeness

The application must identify conditions that make a metric unreliable or unavailable.

Examples:

- No transaction history.
- Missing opening portfolio value.
- Missing ending valuation.
- Incomplete external cash flow classification.
- Unsupported transaction type.
- Unknown cost basis.
- Missing asset class.
- Stale valuation.
- Incomplete historical records.
- Invalid XIRR cash flow series.

The UI must explain what information is missing and which metrics are affected.

## FR-13 — CSV Export

Initial export formats:

- Portfolio valuation history.
- Transactions and cash flows.
- Current asset allocation.
- Holding-level analytics.

Exports must include, when applicable:

- Currency.
- Date range.
- Calculation method.
- Valuation date.
- Data source.
- Data quality status.

CSV values must reconcile with the corresponding figures displayed in the application.

PDF reports are out of scope for Phase 2.0.

---

# 7. Business Rules and Calculation Definitions

This section is normative. Engineering and QA must use these definitions as the baseline for implementation and testing.

## 7.1. Portfolio Boundary

Phase 2.0 supports one consolidated investment portfolio.

The portfolio includes eligible assets tracked in Aha according to the agreed inclusion rules.

Liabilities are not included in portfolio performance.

Goal allocation does not create new assets and must not change total portfolio value.

The same asset must not be counted more than once because it is assigned to multiple goals or displayed in multiple views.

## 7.2. Portfolio Value

Portfolio value at time t is the sum of the market values of included assets at that time.

**Portfolio value = Sum of included asset market values**

Assets without valid valuations must be handled through an explicit data-quality policy.

The application must distinguish portfolio value from net worth.

## 7.3. External Contributions

Money entering the tracked portfolio from outside its defined boundary.

Examples:

- Adding money from an untracked bank account.
- Adding new investment capital.
- Transferring money from an external personal account into a tracked investment account.

External contributions are investor cash flows.

## 7.4. External Withdrawals

Money leaving the tracked portfolio boundary.

Examples:

- Withdrawing investment capital to an untracked personal account.
- Transferring tracked cash outside the portfolio.

External withdrawals are investor cash flows.

## 7.5. Internal Transfers

Movement of money or assets between accounts or holdings inside the tracked portfolio.

Rules:

- Internal transfers do not create contributions.
- Internal transfers do not create withdrawals.
- Internal transfers must not change total portfolio value solely because of the transfer.
- Source and destination must be linked or otherwise reconcilable.
- Transfer fees, if any, must be recorded separately.

## 7.6. Investment Activity

Purchases and sales within the portfolio are investment activity, not external contributions or withdrawals.

Examples:

- Buying shares with tracked cash.
- Selling shares and retaining proceeds in a tracked cash account.
- Moving cash between eligible asset holdings.

These activities may change holding-level quantity and cost basis but must not create artificial portfolio contributions.

## 7.7. Investment Income

Dividends and interest are investment income.

Rules:

- Income retained as tracked cash is reflected in portfolio value.
- Retained income must not be counted again as an external contribution.
- Income may be shown separately as an analytical metric when transaction data supports it.
- Income distributed outside the portfolio must be represented consistently with the portfolio boundary and withdrawal rules.

## 7.8. Fees and Taxes

Acquisition fees and transaction costs must be treated consistently in cost basis.

For supported acquisitions:

**Acquisition cost basis = Gross acquisition amount + acquisition fees + applicable transaction taxes**

For supported disposals:

**Net disposal proceeds = Gross disposal amount − disposal fees − applicable transaction taxes**

Recurring portfolio expenses paid from tracked assets reduce portfolio value and investment performance.

Tax calculations for official filing or jurisdiction-specific tax reporting are out of scope.

## 7.9. Opening Balance

Opening Balance represents the initial state of an asset when tracking begins or when historical information is imported.

Rules:

- It establishes the initial quantity or value.
- It must not automatically be classified as a new contribution occurring during the historical period.
- It must not automatically be treated as investment profit.
- If historical cost basis is unknown, the application must mark cost-basis-dependent metrics unavailable or incomplete.
- A user-confirmed opening cost basis may be recorded separately.
- For return measurement beginning at the tracking date, the opening portfolio value may serve as the initial investment cash flow in XIRR.

The application must not fabricate historical transactions or acquisition prices.

## 7.10. Adjustment and Correction

Adjustments correct recorded financial data or reflect supported changes in asset quantity/value.

Requirements:

- Preserve the distinction between a correction and investment performance.
- Record an effective date.
- Record a reason or note where supported.
- Recalculate affected derived analytics.
- Do not silently reinterpret a data correction as an external contribution.

The exact treatment of adjustment types must be specified in Technical Design.

## 7.11. Corporate Actions

Complex corporate actions such as stock splits, rights issues, mergers and spin-offs are not fully supported as dedicated workflows in Phase 2.0.

If Phase 1 contains such records, Technical Design must determine whether they can be represented safely with existing transaction types.

Unsupported corporate actions must not produce misleading cost basis or P/L results.

## 7.12. Average Cost Basis

Acquisitions increase remaining quantity and cost basis.

Disposals reduce remaining quantity and cost basis using the average cost method.

The same method must be used consistently across holding detail, portfolio reports and exports.

If the historical acquisition information is incomplete, the application must not present a precise cost-basis result as authoritative.

## 7.13. Precision and Rounding

- Use decimal-safe arithmetic in financial domain calculations.
- Do not use Float or Double as the authoritative representation of money or asset quantities.
- Preserve internal calculation precision.
- Round only for display and export according to applicable conventions.
- Define a consistent numeric storage representation during Technical Design.
- Version calculation methodologies when historical reproducibility requires it.

Kotlin `BigDecimal` is the proposed domain calculation representation.

The final Room persistence representation must be determined during Technical Design.

---

# 8. Data Requirements

Phase 2.0 depends on Phase 1 data.

The following is a logical requirement list, not a declaration of the current Phase 1 database schema.

| Data Object | Required Information |
|---|---|
| Asset | ID, name, asset class, account, currency, status |
| Account | ID, name, type, status |
| Transaction | ID, type, date, asset/account references, amount, quantity, price, fees, taxes |
| Valuation | Asset reference, valuation date, value or unit price, currency, source |
| Portfolio Snapshot | Date/time, total included value, completeness status |
| Target Allocation | Asset class, target percentage, effective date |
| Asset Metadata | Symbol, issuer, sector, geography and other available classification data |
| Analytics Result | Metric value, period, method, data quality and calculation version |

## 8.1. Source of Truth

- Phase 1 assets remain the source of truth for asset records.
- Phase 1 accounts remain the source of truth for account records.
- Transactions remain the source of truth for recorded financial events.
- Valuations remain the source of truth for recorded asset valuations.
- Phase 2 calculations consume these records.
- Snapshots and analytics results are derived data.

Phase 2 must not create duplicate authoritative asset or transaction records.

## 8.2. Transaction Model Compatibility

Phase 1's existing transaction structure must be audited before implementation.

Technical Design must verify that the model can represent:

- External contributions.
- External withdrawals.
- Internal transfers.
- Buy and sell operations.
- Investment income.
- Portfolio expenses.
- Opening balances.
- Adjustments and corrections.

A transaction may have effects on more than one financial object.

Technical Design must evaluate whether the existing model can represent these effects safely or whether a transaction-leg/posting structure is necessary.

No database redesign should be assumed before this audit.

## 8.3. Historical Data

Historical analytics require dated valuations.

If Phase 1 does not contain enough historical valuations:

- Do not fabricate historical prices.
- Do not infer missing acquisition prices.
- Do not silently create historical snapshots.
- Mark affected metrics unavailable or incomplete.
- Allow users to correct or backfill information where the product supports it.

---

# 9. Phase 3 Compatibility and Architectural Principles

Phase 2.0 must remain small, but its domain and data boundaries should support future development.

## 9.1. Separation of Responsibilities

Financial calculations must be independent from:

- Jetpack Compose.
- Android UI components.
- Room database entities.
- Network response models.
- Market data providers.
- LLM or AI providers.

## 9.2. Structured Analytics Output

Analytics results should be exposed through structured domain models.

A future Analytics Context should be able to provide:

- Metric identifier.
- Metric value.
- Currency or unit.
- Reporting period.
- Calculation method.
- Calculation version.
- Valuation timestamp.
- Source references.
- Data completeness.
- Data quality status.
- Warnings or limitations.

The exact DTO and serialization format will be specified in a later Technical Design.

Phase 2.0 only needs to keep this boundary possible. It does not need to implement an AI context service.

## 9.3. Data Provenance

The system should preserve enough information to trace an analytical result to:

- Source transactions.
- Source valuations.
- Relevant assets.
- Relevant accounts.
- Calculation methodology.
- Calculation version.

This is important for both user-facing explainability and future AI-generated explanations.

## 9.4. Historical Consistency

Portfolio scope, transaction changes and valuation changes must not silently rewrite historical results.

Where historical results are recalculated, the application should be able to identify the changed source data or calculation version.

Changes to asset inclusion or tracking status must be handled with time-aware rules where necessary.

## 9.5. Future Market Data Compatibility

Asset metadata and valuation models should not prevent future integration with external market data.

Future market data should be distinguishable from:

- Manual valuations.
- Imported values.
- Estimated values.
- User-confirmed values.

Phase 2.0 does not implement a market data provider.

## 9.6. AI Boundary

Future AI components may:

- Summarize analytics.
- Explain portfolio movements.
- Compare analytical indicators.
- Describe risks and exposures.
- Generate reports.

AI must not:

- Replace the financial calculation engine.
- Invent valuation data.
- Treat stale data as current.
- Hide incomplete data.
- Present an unsupported inference as a verified fact.

---

# 10. Technical Direction

## 10.1. Platform

| Layer | Decision |
|---|---|
| Platform | Native Android |
| Language | Kotlin |
| UI | Jetpack Compose |
| Database | Room / SQLite |
| Async | Kotlin Coroutines and Flow |
| UI State | ViewModel |
| DI | Use the project's selected dependency injection framework |
| Background Tasks | WorkManager only where required |
| Backend | None |
| Cloud Sync | None |
| Market Data API | None in Phase 2.0 |

## 10.2. Architecture Principles

Suggested logical flow:

**UI → ViewModel → Use Case → Domain Service → Repository → Room**

Requirements:

- UI must not contain financial calculation logic.
- Use Cases coordinate business operations.
- Domain services implement deterministic calculation rules.
- Repository interfaces belong at the domain/application boundary.
- Room entities and DAO implementations stay in the data layer.
- Database models must not leak into UI state.
- Calculation functions should be independently unit-testable.

## 10.3. Suggested Domain Responsibilities

These are logical responsibilities, not a mandatory Gradle module breakdown.

| Responsibility | Main Capabilities |
|---|---|
| Portfolio | Portfolio scope and aggregation |
| Transaction | Transaction semantics and cash-flow classification |
| Valuation | Valuation history and freshness |
| Performance | Adjusted P/L and XIRR |
| Cost Basis | Average cost and realized/unrealized P/L |
| Allocation | Asset allocation and drift |
| Concentration | Holding and asset-class concentration |
| Data Quality | Completeness and freshness status |
| Export | CSV generation |
| Analytics Context | Structured analytics output for future consumers |

## 10.4. Repository Abstraction

Repository interfaces should allow the domain layer to consume data without directly depending on Room.

Possible interfaces:

- AssetRepository
- AccountRepository
- TransactionRepository
- ValuationRepository
- PortfolioSnapshotRepository
- TargetAllocationRepository

The exact interface methods and module locations will be defined in Technical Design.

No remote repository implementation is required.

## 10.5. Database and Migration

Phase 2.0 must use Room/SQLite and support controlled schema migration.

Requirements:

- Preserve Phase 1 user data.
- Do not silently delete or reset user data.
- Keep migrations versioned.
- Validate migrated records.
- Provide backup and recovery guidance.
- Test migration from actual Phase 1 database versions.
- Recalculate derived data when necessary.
- Do not fabricate missing historical transactions or valuations.

The exact database changes must be determined after inspecting Phase 1's real database schema.

---

# 11. Non-Functional Requirements

## NFR-01 — Accuracy

- Financial calculations must be deterministic.
- Important formulas must have unit tests.
- Results must reconcile with underlying records.
- Unsupported data must produce a clear unavailable state.
- Rounding must not change authoritative source values.

## NFR-02 — Performance

- Dashboard target: render within 2 seconds for a typical personal portfolio on a supported mid-range device.
- Heavy calculations must not run on the main thread.
- Historical queries must support bounded date ranges.
- Avoid unnecessary repeated full transaction scans.
- Derived analytics may be cached when cache invalidation is reliable.

## NFR-03 — Offline-first

- All Phase 2.0 features must work offline.
- No network request is required for portfolio analytics.
- Local data remains available when external services are unavailable.

## NFR-04 — Privacy and Security

- Financial data remains local by default.
- No financial data is transmitted to external services.
- Do not log sensitive financial information in production.
- Backup files must be treated as sensitive.
- Follow Android platform security practices.
- No private API key or client secret is needed or allowed in the APK.

## NFR-05 — Maintainability

- Financial domain logic is separated from UI and persistence.
- Database migrations are versioned and tested.
- Calculation methodologies are documented.
- Repository abstractions prevent direct domain dependence on Room.
- Phase 2 must not create unnecessary backend or cloud infrastructure.

## NFR-06 — Reliability

- Invalid transactions must not silently corrupt analytics.
- Derived data must be recalculated when source records change.
- Transaction edits, deletions or corrections must invalidate affected analytics.
- Application recovery must preserve source financial records.

---

# 12. UX and Screen Requirements

## 12.1. Portfolio Analytics Dashboard

Main sections:

1. Portfolio summary.
2. Selected-period performance.
3. Cash-flow-adjusted gain/loss.
4. XIRR.
5. Historical portfolio value.
6. Asset allocation.
7. Portfolio concentration.
8. Data quality.

## 12.2. Holding Analytics Detail

Display:

- Current value.
- Quantity.
- Average cost.
- Remaining cost basis.
- Unrealized P/L.
- Realized P/L.
- Valuation date and source.
- Transaction history.
- Data quality warnings.

## 12.3. Target Allocation

Display:

- Asset class.
- Target allocation.
- Actual allocation.
- Drift.
- Validation status.

A clear disclaimer must indicate that target allocation is an analytical reference, not a trade recommendation.

## 12.4. Data Quality States

The application must define appropriate empty, warning and unavailable states for:

- No transaction history.
- Insufficient valuation history.
- Missing opening or ending valuation.
- Stale valuation.
- Missing cost basis.
- Unsupported transaction type.
- Invalid XIRR.
- Incomplete asset classification.
- Incomplete portfolio scope.

The UI must explain what is missing and which analytical result is affected.

---

# 13. Testing Strategy

## 13.1. Unit Tests

### Portfolio

- Portfolio value.
- Portfolio inclusion rules.
- Opening and ending value.
- Exclusion of liabilities.
- Exclusion of duplicate goal allocations.

### Transactions and Cash Flows

- External contribution.
- External withdrawal.
- Internal transfer.
- Buy and sell.
- Dividend and interest.
- Fees and taxes.
- Opening balance.
- Adjustment.
- Transaction correction and deletion.

### Performance

- Cash-flow-adjusted gain/loss.
- XIRR with regular dates.
- XIRR with irregular dates.
- XIRR with multiple cash-flow sign changes.
- Invalid dates.
- Zero cash flows.
- No valid solution.
- Calculation convergence and tolerance.

### Cost Basis

- Single acquisition.
- Multiple acquisitions.
- Partial disposal.
- Full disposal.
- Acquisition fees.
- Disposal fees.
- Missing historical cost basis.

### Allocation

- Asset-class allocation.
- Holding allocation.
- Account allocation.
- Unvalued assets.
- Target allocation validation.
- Allocation drift.

### Data Quality

- Current valuation.
- Stale valuation.
- Missing valuation.
- Estimated valuation.
- Incomplete history.

## 13.2. Integration Tests

- Room persistence.
- Repository behavior.
- Portfolio aggregation.
- Transaction updates.
- Valuation history.
- Recalculation after source changes.
- Database migration from Phase 1.
- CSV reconciliation.
- Offline operation.

## 13.3. Financial Reference Tests

Important financial calculations must be tested against independently verified reference cases.

Test data should include:

- Starting portfolio value.
- Dated external cash flows.
- Ending valuation.
- Asset purchases and disposals.
- Fees.
- Income.
- Partial disposals.
- Missing valuations.

The expected results and calculation methodology must be stored with the test cases.

## 13.4. Manual QA Scenarios

1. User adds money to the portfolio without buying an asset.
2. User transfers cash between tracked accounts.
3. User buys a stock using tracked cash.
4. User sells part of a stock holding.
5. User receives a dividend and retains it as cash.
6. User withdraws money outside the portfolio.
7. User records an opening balance with unknown cost basis.
8. User corrects an old transaction.
9. A holding has a stale valuation.
10. An asset has no valuation for the selected period.
11. Portfolio history is incomplete.
12. User exports analytics and reconciles them with the application.

---

# 14. Risks and Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Phase 1 transaction model is insufficient | Incorrect cash flow and P/L | Audit transaction model before implementation |
| Historical valuations are incomplete | Misleading performance | Data completeness checks and unavailable states |
| Internal transfers are misclassified | Distorted returns | Explicit transaction mapping and reconciliation |
| Opening balance is treated as contribution | Incorrect XIRR and profit | Define tracking inception and opening value rules |
| Cost basis is incomplete | Incorrect holding P/L | Clearly mark unknown cost basis |
| Transaction correction changes historical results | Inconsistent reports | Recalculation and source-data traceability |
| Stale valuations appear current | Misleading portfolio value | Valuation freshness indicators |
| Data model is tightly coupled to UI | Expensive Phase 3 changes | Domain/UI/data separation |
| AI later consumes raw inconsistent data | Misleading AI explanations | Structured Analytics Context and provenance |
| Scope expands prematurely | Delayed MVP | Keep advanced analytics and AI out of Phase 2.0 |

---

# 15. Dependencies and Implementation Gates

Before implementing Phase 2.0, the following must be completed:

1. Confirm the actual Phase 1 database schema.
2. Confirm the actual Phase 1 transaction model.
3. Map Phase 1 transaction types to Phase 2 financial semantics.
4. Verify historical valuation availability.
5. Verify whether cash is represented as an asset, account balance or another structure.
6. Define opening balance and adjustment treatment.
7. Confirm how Phase 1 edits and deletes transactions.
8. Define migration and data validation requirements.
9. Create the Technical Design.
10. Prepare verified financial reference test cases.

A feature must not be implemented using guessed database fields or assumed transaction behavior.

If Phase 1 data cannot support a metric, the metric must be marked unavailable until the data model or user records are corrected.

---

# 16. Delivery Plan

| Milestone | Deliverables |
|---|---|
| M0 — Phase 1 Audit | Database schema and transaction model review |
| M1 — Technical Design | ERD, migration plan, domain models, module boundaries and Use Cases |
| M2 — Domain Foundation | Portfolio scope, transaction classification and calculation services |
| M3 — Performance Analytics | Adjusted P/L, XIRR and historical value |
| M4 — Holding Analytics | Average cost, realized and unrealized P/L |
| M5 — Allocation Analytics | Asset allocation, concentration and target allocation |
| M6 — Data Quality and Export | Freshness, completeness and CSV export |
| M7 — Quality Assurance | Financial tests, migration tests, offline and regression testing |
| M8 — Release | Phase 2.0 MVP |

---

# 17. Definition of Done

Phase 2.0 is ready for release when:

- Portfolio scope is explicitly defined.
- Phase 1 data migration has been tested using actual database versions.
- Transaction classifications are documented and tested.
- External cash flows are distinguished from internal activities.
- Opening balances do not create artificial investment profit.
- Cash-flow-adjusted gain/loss reconciles with reference calculations.
- XIRR is correct for supported cases.
- Invalid or insufficient XIRR data produces an unavailable state.
- Average cost and P/L calculations reconcile with reference cases.
- Allocation weights reconcile with included portfolio value.
- Concentration metrics use valid data.
- Target allocation validation works.
- Stale and missing valuations are disclosed.
- CSV exports reconcile with application data.
- Core functionality works offline.
- Migration preserves Phase 1 data.
- Financial calculation tests pass.
- No private API key or client secret is embedded in the application.
- Domain logic is independent from Compose and Room implementation.
- Phase 3 compatibility principles are respected.

---

# 18. Glossary

| Term | Meaning |
|---|---|
| Portfolio Value | Value of assets included in the investment portfolio |
| Net Worth | Total assets minus liabilities |
| External Contribution | Money entering the tracked portfolio |
| External Withdrawal | Money leaving the tracked portfolio |
| Internal Transfer | Movement between holdings/accounts within the portfolio |
| Cost Basis | Acquisition cost of currently held units |
| Average Cost | Average acquisition cost per unit |
| Unrealized P/L | Profit or loss on assets still held |
| Realized P/L | Profit or loss recognized from disposals |
| MWR | Money-Weighted Return |
| XIRR | Annualized money-weighted return using dated cash flows |
| TWR | Time-Weighted Return |
| Allocation | Distribution of portfolio value across categories or holdings |
| Concentration | Degree to which portfolio value is dominated by a limited number of holdings or categories |
| Allocation Drift | Difference between actual and target allocation |
| Valuation Freshness | How recent and reliable a recorded valuation is |
| Data Provenance | Information describing the origin and history of data |
| Analytics Context | Structured analytical information prepared for downstream consumers, including a future AI layer |

---

# 19. Open Questions

## OQ-01 — Phase 1 Database and Transaction Model Audit

### Objective

Đối chiếu PRD Phase 2.0 với cấu trúc database và transaction model thực tế của Phase 1 Aha.

Mục tiêu của việc đối chiếu:

- Xác định mức độ tương thích giữa dữ liệu Phase 1 và các yêu cầu Phase 2.0.
- Xác định các khoảng trống dữ liệu.
- Xác định transaction types chưa đáp ứng được yêu cầu phân tích.
- Kiểm tra cách biểu diễn cash balance, asset quantity, cost basis và internal transfer.
- Xác định khả năng tái sử dụng database hiện tại.
- Xác định những thay đổi cần thiết để không làm mất dữ liệu Phase 1.
- Đánh giá khả năng mở rộng sang Phase 3 — AI Portfolio Analyst.

### Required Follow-up Deliverable

Sau khi hoàn thành audit, lập tài liệu riêng:

**`Aha_Portfolio_Analytics_Phase_2.0_Technical_Design_v1.0.md`**

Tài liệu Technical Design phải bao gồm:

### 1. ERD (Entity Relationship Diagram)

- Entity hiện tại của Phase 1.
- Entity cần bổ sung cho Phase 2.
- Quan hệ và cardinality.
- Source data và derived data.
- Transaction relationship và transfer relationship.

### 2. Database Schema & Migration

- Đối chiếu schema hiện tại với schema mục tiêu.
- Room Entities.
- Primary keys và foreign keys.
- Indexes và constraints.
- Database migration strategy.
- Data migration và backfill strategy.
- Backup, rollback và migration testing.
- Bảo toàn dữ liệu Phase 1.

### 3. Kotlin Domain Models

- Domain entities.
- Value objects.
- Enums và sealed types.
- Transaction classification.
- Financial calculation models.
- Mapping giữa Room Entities và Domain Models.
- Quy tắc sử dụng BigDecimal và persistence precision.

### 4. Module Boundaries

- App layer.
- Core/common layer.
- Data layer.
- Domain layer.
- Portfolio feature.
- Performance feature.
- Allocation feature.
- Cost basis feature.
- Valuation and data quality feature.
- Export feature.
- Dependency graph và nguyên tắc dependency direction.

### 5. Repository Interfaces

- AssetRepository.
- AccountRepository.
- TransactionRepository.
- ValuationRepository.
- PortfolioSnapshotRepository.
- TargetAllocationRepository.
- Các interface bổ sung nếu cần thiết.

### 6. Use Cases

- GetPortfolioOverview.
- GetPortfolioPerformance.
- CalculateCashFlowAdjustedPnL.
- CalculateXirr.
- GetPortfolioHistory.
- GetAssetAllocation.
- GetPortfolioConcentration.
- GetHoldingAnalytics.
- CalculateAverageCost.
- CalculateRealizedPnL.
- CalculateUnrealizedPnL.
- GetAllocationDrift.
- GetPortfolioDataQuality.
- ExportPortfolioAnalytics.

### 7. Analytics Calculation Design

- Công thức và thuật toán.
- Input/output contracts.
- Error and unavailable states.
- Calculation versioning.
- Reference test cases.
- Recalculation and cache invalidation.

### Completion Criteria

Technical Design chỉ được xem là hoàn thành khi:

- Mọi yêu cầu dữ liệu Phase 2.0 được ánh xạ tới entity hoặc nguồn dữ liệu cụ thể.
- Mọi transaction type được ánh xạ tới các financial effects tương ứng.
- Các thay đổi schema có migration strategy rõ ràng.
- Không có dependency trực tiếp từ Domain Layer tới Room hoặc Compose.
- Các Use Cases có input/output và trách nhiệm cụ thể.
- Những giới hạn của Phase 1 được ghi nhận rõ ràng.
- Các quyết định kiến trúc quan trọng có lý do và trade-off.

**Dependency:** Cần truy cập source code và database schema thực tế của Phase 1 trước khi chốt Technical Design.
