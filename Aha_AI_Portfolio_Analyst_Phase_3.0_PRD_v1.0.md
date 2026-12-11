
# Aha AI Portfolio Analyst — Phase 3.0 PRD

| Metadata | Value |
|---|---|
| Product | Aha |
| Feature | AI Portfolio Analyst |
| Phase | 3.0 |
| Document | Product Requirements Document |
| Version | 1.0 |
| Status | Draft — Product Scope Proposed |
| Date | 2026-12-09 |
| Platform | Android App + Backend AI Platform |
| Product Model | Hybrid — AI Copilot + AI Agent |
| Previous Phases | Phase 1 — Personal Wealth Tracker; Phase 2 — Portfolio Analytics |

---

# 1. Executive Summary

## 1.1. Product Vision

Aha AI Portfolio Analyst transforms Aha from a personal wealth tracking and portfolio analytics application into a Personal Financial Intelligence Platform.

The product enables users to understand their financial portfolio through AI-powered analysis, contextual market intelligence, and proactive reporting.

Aha AI does not merely answer general financial questions. It understands the user's authorized portfolio data, retrieves relevant market information, explains financial metrics, identifies noteworthy changes, and generates reports based on verified information.

The product combines two operating modes:

- **AI Copilot:** An interactive assistant that responds to user questions and performs on-demand portfolio analysis.
- **AI Agent:** A controlled autonomous system that performs authorized workflows, monitors predefined conditions, and generates scheduled reports.

The experience is delivered through the Android application, while AI orchestration, data processing, external integrations, and scheduled workflows run on the Backend AI Platform.

## 1.2. Product Positioning

**Aha is a personal financial intelligence platform that helps users understand their wealth, interpret portfolio performance, and stay aware of relevant financial events.**

Aha focuses on:

- Understanding portfolio performance.
- Explaining financial metrics and portfolio changes.
- Identifying measurable portfolio risks.
- Connecting market events with portfolio exposure.
- Providing evidence-based financial context.
- Proactively reporting important portfolio changes.

Aha is an analysis and decision-support product. It does not execute financial transactions or make autonomous investment decisions.

## 1.3. Product Principles

| Principle | Description |
|---|---|
| Data First | Financial analysis must rely on verified and structured data. |
| Explainability | AI conclusions must be supported by metrics, sources, and reasoning. |
| User Control | Users control data sharing, automation, and notification preferences. |
| Bounded Autonomy | Agents only perform explicitly authorized actions. |
| Privacy by Design | Only necessary personal and financial data is processed. |
| Deterministic Finance | Financial calculations must come from trusted calculation engines. |
| Transparency | Missing, stale, incomplete, and uncertain data must be disclosed. |
| Extensibility | Architecture must support future data providers, models, and specialist agents. |

---

# 2. Product Context

## 2.1. Evolution from Phase 1 to Phase 3

| Phase | Product Capability | Primary Value |
|---|---|---|
| Phase 1 | Personal Wealth Tracker | Know what I own. |
| Phase 2 | Portfolio Analytics | Understand how my portfolio performs. |
| Phase 3 | AI Portfolio Analyst | Understand why it changes and what deserves attention. |

### Phase 1 — Personal Wealth Tracker

Provides reliable personal financial data:

- Assets and liabilities.
- Accounts and transactions.
- Holdings and asset quantities.
- Asset valuation history.
- Net worth.
- Financial goals and allocations.

### Phase 2 — Portfolio Analytics

Transforms financial records into deterministic analytics:

- Portfolio performance.
- XIRR.
- Profit and loss.
- Asset allocation.
- Concentration analysis.
- Holding analytics.
- Historical portfolio value.
- Valuation and data quality.

### Phase 3 — AI Portfolio Analyst

Adds an intelligence layer on top of Phase 1 and Phase 2:

- Natural-language portfolio interaction.
- Financial performance explanation.
- Risk and concentration interpretation.
- Market research and contextual analysis.
- Scheduled portfolio reports.
- Proactive monitoring and notifications.

## 2.2. Problem Statement

Users can access financial information and numerical analytics but may struggle to interpret those results.

Typical questions include:

- Why did my portfolio lose value this month?
- Which holdings contributed most to my performance?
- Is my portfolio becoming too concentrated?
- Which market events are relevant to my holdings?
- What should I pay attention to this week?
- Has any important portfolio condition changed?

Traditional dashboards require users to interpret multiple metrics manually.

General-purpose AI assistants do not automatically have access to reliable portfolio data or a continuously maintained understanding of the user's financial context.

Aha addresses this gap by combining personal financial data, deterministic analytics, external information, and AI reasoning.

## 2.3. Target Users

### Primary Persona — Personal Investor

Characteristics:

- Manages personal financial assets.
- Holds stocks, ETFs, mutual funds, deposits, cash, gold, or other supported assets.
- Wants to understand portfolio performance.
- Does not necessarily have professional financial knowledge.
- Prefers understandable explanations over complex financial terminology.

Needs:

- Portfolio summaries.
- Performance explanations.
- Risk awareness.
- Contextual market information.
- Periodic reports.

### Secondary Persona — Active Portfolio Observer

Characteristics:

- Regularly follows market developments.
- Holds multiple financial assets.
- Wants to understand the relationship between market events and portfolio exposure.
- Needs timely information without continuously monitoring the market.

Needs:

- Relevant market news.
- Holding-specific information.
- Portfolio monitoring.
- Configurable alerts.

---

# 3. Goals and Non-Goals

## 3.1. Product Goals

| ID | Goal | Priority |
|---|---|---|
| G-01 | Allow users to ask questions about their personal portfolio using natural language. | P0 |
| G-02 | Explain portfolio performance using verified Phase 2 analytics. | P0 |
| G-03 | Analyze portfolio concentration and measurable risks. | P0 |
| G-04 | Retrieve and explain relevant market information. | P1 |
| G-05 | Generate scheduled portfolio reports. | P0 |
| G-06 | Monitor predefined portfolio conditions. | P0 |
| G-07 | Provide source references and data timestamps. | P0 |
| G-08 | Allow users to control AI data access and automation. | P0 |
| G-09 | Establish an extensible Backend AI Platform. | P0 |
| G-10 | Establish an evaluation framework for AI accuracy and reliability. | P0 |

## 3.2. Non-Goals

The following capabilities are explicitly excluded from Phase 3.0:

- Automatic stock or asset trading.
- Broker account integration for transaction execution.
- Automatic portfolio rebalancing.
- Money transfers or withdrawals.
- Personalized buy, sell, or hold recommendations for specific securities.
- Automatic changes to financial records.
- Multi-Agent orchestration as a mandatory architecture.
- Full-scale quantitative research platform.
- Real-time market surveillance.
- Social trading or copy trading.
- Tax filing and tax optimization.
- Financial planning requiring regulated professional services.

These capabilities may be reconsidered in later product phases after separate product, technical, security, and legal assessments.

---

# 4. Product Scope

## 4.1. Phase 3.0 Core Modules

| Module | Description | Priority |
|---|---|---|
| AI Copilot | Interactive portfolio assistant | P0 |
| Portfolio Intelligence | Portfolio and holding analysis | P0 |
| Explainable AI | Evidence-based explanations | P0 |
| AI Agent | Controlled background workflows | P0 |
| Scheduled Reporting | Weekly and monthly reports | P0 |
| Portfolio Monitoring | Rule-based portfolio monitoring | P0 |
| Market Intelligence | Relevant market and news research | P1 |
| Notification Center | AI report and monitoring notifications | P0 |
| AI Platform | Backend orchestration and data services | P0 |
| AI Evaluation | Quality and reliability testing | P0 |

## 4.2. Feature Priority

### P0 — Required for Phase 3.0

- Portfolio Q&A.
- Portfolio performance explanation.
- Holding analysis.
- Allocation analysis.
- Concentration analysis.
- Data quality awareness.
- Read-only portfolio tools.
- Basic market context retrieval, subject to source availability.
- Weekly Portfolio Digest.
- Monthly Portfolio Review.
- Basic portfolio monitoring.
- Scheduled workflow execution.
- Source-aware AI responses.
- User consent and data access management.
- Conversation history.
- Report history.
- AI usage and cost monitoring.

### P1 — Important but Not Required for Initial MVP

- Advanced company research.
- More comprehensive macroeconomic analysis.
- Event-driven market alerts.
- Advanced news relevance ranking.
- Scenario analysis.
- More sophisticated portfolio attribution.
- Additional market data providers.
- Multiple specialized AI agents.

### P2 — Future Consideration

- Advanced investment research.
- Advanced forecasting and simulation.
- Custom agent workflows.
- Integration with brokerage platforms.
- Automated investment execution.
- Portfolio rebalancing automation.

P2 features are not commitments for Phase 3.0.

---

# 5. User Experience and Functional Requirements

# 5.1. AI Copilot

## 5.1.1. Overview

AI Copilot allows users to interact with Aha through natural-language questions.

Users can ask questions about:

- Portfolio value.
- Asset allocation.
- Portfolio performance.
- Profit and loss.
- Individual holdings.
- Concentration.
- Historical changes.
- Market information.
- Relevant financial events.

The AI must retrieve portfolio information through authorized Backend tools instead of relying on previously generated model knowledge.

## 5.1.2. User Stories

| ID | User Story | Priority |
|---|---|---|
| UC-001 | As a user, I want to ask questions about my portfolio so that I can understand my financial situation. | P0 |
| UC-002 | As a user, I want to ask why my portfolio performance changed. | P0 |
| UC-003 | As a user, I want to analyze individual holdings. | P0 |
| UC-004 | As a user, I want to understand portfolio concentration. | P0 |
| UC-005 | As a user, I want to compare portfolio performance across periods. | P0 |
| UC-006 | As a user, I want to ask about market events relevant to my holdings. | P1 |
| UC-007 | As a user, I want the AI to explain financial metrics in understandable language. | P0 |
| UC-008 | As a user, I want to see the data and sources supporting an AI conclusion. | P0 |

## 5.1.3. Functional Requirements

### FR-COP-001 — Natural Language Input

The application must allow users to enter natural-language questions.

Requirements:

- Support Vietnamese.
- Support English when available from the selected model.
- Support multi-turn conversations.
- Preserve relevant conversation context within the configured retention period.
- Handle empty, unclear, and unsupported requests.
- Enforce request and token limits.

### FR-COP-002 — Portfolio Context

The AI must be able to access the user's authorized portfolio information.

Available context may include:

- Portfolio snapshot.
- Holdings.
- Asset quantities.
- Market values.
- Cost basis.
- Realized and unrealized P/L.
- Historical portfolio performance.
- Asset allocation.
- Concentration metrics.
- Valuation status.
- Data freshness.

The exact fields depend on the user's consent and the supported data contract.

### FR-COP-003 — Tool-Based Retrieval

The AI must retrieve financial data through a controlled tool layer.

The AI must not:

- Connect directly to the database.
- Execute arbitrary SQL.
- Access another user's data.
- Change financial records.
- Invent unavailable values.

### FR-COP-004 — Contextual Responses

The response must reflect the user's actual portfolio where relevant.

For example:

User:
"Why did my portfolio decline this month?"

The system should:

1. Retrieve the relevant portfolio performance.
2. Retrieve performance breakdown where available.
3. Retrieve concentration metrics.
4. Check valuation quality and timestamps.
5. Search relevant market events when supported.
6. Compare the available evidence.
7. Generate an explanation.
8. Disclose limitations.

### FR-COP-005 — Unsupported Questions

When the requested information is unavailable, the AI must explain the limitation.

Example:

"I cannot determine the exact contribution of this holding because historical valuation data for part of the period is missing."

The AI must not fabricate missing values.

### FR-COP-006 — Conversation History

Users can:

- View previous conversations.
- Continue a conversation.
- Start a new conversation.
- Delete a conversation, subject to the platform's retention and deletion policy.

The platform must define how long conversation content and associated AI execution records are retained.

## 5.1.4. Acceptance Criteria

- User can submit a natural-language question.
- Backend authenticates the request.
- Backend verifies the user's data access permission.
- AI can select and invoke authorized tools.
- Financial values in the response match the returned structured data.
- Missing data is explicitly disclosed.
- Sources are displayed when external information is used.
- The system does not expose another user's data.
- Unsupported investment execution requests are rejected.

---

# 5.2. Portfolio Intelligence

## 5.2.1. Overview

Portfolio Intelligence provides AI-powered interpretation of Phase 2 analytics.

It must use the established analytics calculation engine as the authority for financial metrics.

AI is responsible for interpretation, comparison, explanation, and summarization.

## 5.2.2. Supported Analysis

### Portfolio Overview

- Total portfolio value.
- Portfolio performance.
- Profit and loss.
- Asset allocation.
- Cash allocation.
- Historical changes.
- Data quality.

### Performance Analysis

- Performance by selected period.
- Profit and loss breakdown.
- Holding contribution where supported.
- Comparison between periods.
- Identification of major changes.

### Holding Analysis

- Asset quantity.
- Cost basis.
- Market value.
- Unrealized P/L.
- Realized P/L.
- Portfolio weight.
- Valuation freshness.
- Historical valuation.

### Risk Analysis

Supported metrics may include:

- Asset concentration.
- Holding concentration.
- Asset class concentration.
- Sector exposure, where classification data exists.
- Geographic exposure, where classification data exists.
- Allocation deviation from target.
- Valuation quality.
- Historical drawdown, only when reliable historical data exists.

The AI must not claim to calculate a risk metric that is not provided by the analytics engine.

## 5.2.3. User Stories

| ID | User Story | Priority |
|---|---|---|
| UC-009 | As a user, I want to understand which assets contributed most to portfolio performance. | P0 |
| UC-010 | As a user, I want to understand my largest portfolio exposures. | P0 |
| UC-011 | As a user, I want to know when my asset allocation deviates from my target. | P0 |
| UC-012 | As a user, I want to understand changes in individual holdings. | P0 |
| UC-013 | As a user, I want the AI to explain limitations in portfolio data. | P0 |

## 5.2.4. Acceptance Criteria

- All financial values originate from trusted analytics data.
- Every metric has a period or as-of timestamp where applicable.
- The AI does not replace authoritative analytics calculations.
- Unavailable metrics are not estimated without an explicit methodology.
- Concentration analysis uses the actual supported classification and valuation data.
- The AI differentiates between measured risk and qualitative observations.

---

# 5.3. Explainable AI

## 5.3.1. Overview

Explainable AI ensures that financial analysis is understandable, traceable, and supported by evidence.

Every material conclusion should be linked to its supporting information.

## 5.3.2. Response Structure

A standard analytical response should contain:

1. **Conclusion** — Main finding.
2. **Supporting Metrics** — Relevant portfolio metrics.
3. **Evidence** — Relevant market events or documents.
4. **Analysis** — Explanation of the relationship between evidence and conclusion.
5. **Limitations** — Missing information and uncertainty.
6. **Sources** — Source name, URL, publication date, and retrieval time where applicable.

Not every response needs all six sections. The structure should adapt to the user's question.

## 5.3.3. Evidence Classification

The system should distinguish:

| Type | Meaning |
|---|---|
| Verified Data | Retrieved from an authorized structured data source |
| Published Fact | Explicitly stated by a recognized information source |
| Derived Metric | Calculated by an approved deterministic analytics engine |
| Analytical Inference | AI interpretation based on available evidence |
| Scenario | Hypothetical outcome based on stated assumptions |
| Unknown | Information that cannot be verified |

## 5.3.4. Confidence and Uncertainty

The AI must communicate uncertainty when:

- Data is missing.
- Valuation is stale.
- Sources conflict.
- A market event has no clear relationship with the portfolio.
- The available evidence is insufficient to support causality.
- A conclusion depends on assumptions.

A numerical confidence score must not be displayed unless Aha has a defined and evaluated methodology for deriving it.

## 5.3.5. Acceptance Criteria

- Material financial claims are traceable to supporting data.
- External market claims have source references.
- Sources include relevant timestamps.
- The AI does not present correlation as proven causation.
- Hypothetical scenarios are clearly labeled.
- The AI can state that available information is insufficient.

---

# 5.4. Market Intelligence

## 5.4.1. Overview

Market Intelligence retrieves external financial information and provides context relevant to the user's authorized portfolio.

It is a contextual research feature, not a real-time trading signal service.

## 5.4.2. Supported Information

Subject to licensed provider availability:

- Stock market data.
- Market indices.
- Historical prices.
- Company information.
- Corporate events.
- Company financial information.
- Financial news.
- Interest rates.
- Inflation.
- Foreign exchange rates.
- Macroeconomic indicators.
- Other relevant financial events.

## 5.4.3. User Stories

| ID | User Story | Priority |
|---|---|---|
| UC-014 | As a user, I want to discover relevant news about assets in my portfolio. | P1 |
| UC-015 | As a user, I want to understand how market events may relate to my portfolio. | P1 |
| UC-016 | As a user, I want to see the source and publication date of market information. | P0 |
| UC-017 | As a user, I want to understand whether a market event is confirmed or speculative. | P0 |

## 5.4.4. Functional Requirements

### FR-MKT-001 — Source Retrieval

The system must retrieve information from configured and approved data providers.

### FR-MKT-002 — Source Metadata

External information must preserve:

- Source name.
- Original URL.
- Publication timestamp, if available.
- Retrieval timestamp.
- Relevant asset or topic.
- Data provider.
- Content type.

### FR-MKT-003 — Market Relevance

The system may identify relationships between market events and portfolio holdings.

It must distinguish:

- Directly related information.
- Sector-related information.
- Macro-related information.
- General market information.
- Irrelevant information.

### FR-MKT-004 — No Unsupported Causality

The system must not conclude that a specific news event caused a price movement unless reliable evidence supports that conclusion.

Preferred wording:

"This event may be relevant to the asset because..."

Avoid unsupported claims such as:

"This event caused the stock to decline."

### FR-MKT-005 — Data Freshness

The system must disclose the observation time and freshness of market information.

Real-time information must not be claimed unless the provider and service contract actually support real-time delivery.

## 5.4.5. Market Data Provider Strategy

The platform must implement a provider abstraction.

Candidate providers for evaluation:

- SSI FastConnect.
- Vietstock DataFeed.
- FiinGroup.
- Official government and statistical information sources.
- Asset issuers and fund management companies for relevant NAV information.

No provider is considered approved until commercial and technical validation is complete.

The following must be evaluated:

- API availability.
- Historical data coverage.
- Data latency.
- Data accuracy.
- Licensing and redistribution rights.
- Commercial pricing.
- Rate limits.
- Caching permissions.
- SLA.
- Data correction policy.

---

# 5.5. AI Agent and Autonomous Reporting

## 5.5.1. Overview

AI Agent provides controlled background workflows.

Users can configure the reports and monitoring conditions they want Aha to execute.

The Agent must operate with limited permissions and must not perform financial transactions.

## 5.5.2. Agent Capability Levels

| Level | Capability | Phase 3.0 |
|---|---|---|
| L0 | Respond to user questions | Supported |
| L1 | Retrieve and analyze authorized information | Supported |
| L2 | Execute scheduled and event-triggered workflows | Supported |
| L3 | Modify financial records or execute financial actions | Not supported |

## 5.5.3. Scheduled Reports

### Weekly Portfolio Digest

Purpose:

Provide a regular summary of portfolio status.

Content:

- Portfolio value.
- Performance during the reporting period.
- Major contributors and detractors, where available.
- Asset allocation.
- Concentration.
- Relevant data quality issues.
- Important market information, when enabled.
- Key observations.

### Monthly Portfolio Review

Purpose:

Provide a broader portfolio review.

Content:

- Monthly portfolio performance.
- Historical performance comparison.
- Profit and loss.
- Asset allocation changes.
- Holding analysis.
- Concentration analysis.
- Relevant market developments.
- Data completeness.
- Important observations and limitations.

### Market Impact Report

Purpose:

Summarize significant market information relevant to the user's holdings.

This report may initially be generated on demand or as part of another scheduled report.

Independent event-triggered market reporting is an optional later capability.

## 5.5.4. User Stories

| ID | User Story | Priority |
|---|---|---|
| UC-018 | As a user, I want to receive a weekly portfolio report. | P0 |
| UC-019 | As a user, I want to receive a monthly portfolio review. | P0 |
| UC-020 | As a user, I want to configure report preferences. | P0 |
| UC-021 | As a user, I want to disable scheduled reports. | P0 |
| UC-022 | As a user, I want to monitor portfolio concentration. | P0 |
| UC-023 | As a user, I want to receive notifications when selected conditions are met. | P0 |

## 5.5.5. Monitoring Rules

Initial supported rules:

| Rule | Condition | Action |
|---|---|---|
| Concentration Threshold | Holding weight exceeds a user-defined threshold | Generate notification |
| Allocation Deviation | Allocation deviates from configured target | Generate notification |
| Stale Valuation | Valuation exceeds the configured freshness policy | Generate notification |
| Performance Threshold | Performance crosses a user-defined threshold | Generate notification |

Threshold values must be configured by the user.

The platform must distinguish a rule-triggered observation from an investment recommendation.

## 5.5.6. Workflow Requirements

Each workflow must support:

- Unique workflow ID.
- User ownership.
- Workflow type.
- Configuration.
- Schedule or trigger.
- Execution status.
- Retry policy.
- Execution timestamp.
- Result reference.
- Error state.
- Audit metadata.

Suggested states:

- `PENDING`
- `RUNNING`
- `COMPLETED`
- `FAILED`
- `CANCELLED`
- `SKIPPED`

The workflow engine must support idempotency to prevent duplicate report creation or duplicate notifications during retries.

## 5.5.7. Acceptance Criteria

- Users can enable and disable scheduled reports.
- Workflows execute according to user settings.
- Users can view generated report history.
- Repeated workflow execution must not unintentionally create duplicate results.
- Failed workflows can be retried safely.
- Every report includes its reporting period and data timestamp.
- Agent execution cannot modify portfolio records.
- Agent execution cannot perform financial transactions.

---

# 5.6. Notification Center

## 5.6.1. Overview

The Notification Center provides access to AI-generated reports and monitoring events.

## 5.6.2. Notification Types

- Weekly report available.
- Monthly report available.
- Concentration threshold reached.
- Allocation deviation detected.
- Valuation data is stale.
- Important market information available, when enabled.
- Workflow execution failed.

## 5.6.3. Functional Requirements

- Push notifications through Android notification services.
- In-app notification history.
- Read/unread status.
- Notification preferences.
- User-controlled notification categories.
- Deep links to related reports or holdings.
- No sensitive portfolio values in notification content by default.

The application must not assume that push notification delivery guarantees that a user has read the content.

---

# 6. Android Application Requirements

## 6.1. Main Experience

The Android application should provide the following areas:

| Screen | Responsibility |
|---|---|
| AI Dashboard | Portfolio insights and important AI reports |
| AI Copilot | Conversational financial assistant |
| Report Center | Weekly and monthly reports |
| Alerts | Monitoring notifications |
| AI Settings | Consent, automation, and AI preferences |
| Conversation History | Previous AI conversations |

Final navigation and visual design will be determined during UX Design.

## 6.2. AI Dashboard

The dashboard should display:

- Latest Portfolio Digest.
- Important portfolio observations.
- Recent alerts.
- AI analysis entry point.
- Report history shortcut.

The dashboard must not show stale AI-generated insights as current.

## 6.3. Copilot Experience

The Copilot UI should support:

- Message input.
- Conversation messages.
- Loading and execution states.
- Tool execution feedback where useful.
- Source references.
- Structured financial summaries.
- Error handling.
- Retry.
- Conversation history.

For long-running analysis, the application must display a clear status rather than implying the operation has completed.

## 6.4. Report Center

Users can:

- View generated reports.
- Open a report.
- View reporting periods.
- View source references.
- View data freshness.
- Delete report history according to the retention policy.

## 6.5. AI Settings

Settings should include:

- AI data synchronization consent.
- External AI provider processing consent, where applicable.
- Market information preferences.
- Scheduled report configuration.
- Notification preferences.
- Conversation history management.
- Data deletion request.
- AI usage information.

## 6.6. Offline Behavior

Phase 1 and Phase 2 remain local-first.

When offline:

- Existing local portfolio and analytics functionality remains available, subject to existing implementation.
- AI features requiring Backend access are unavailable.
- Previously downloaded reports may remain readable according to the local cache policy.
- The application must clearly indicate whether displayed AI data is current or cached.
- Pending synchronization must not silently overwrite newer records.

---

# 7. Backend AI Platform Requirements

## 7.1. Overview

The Backend AI Platform is responsible for:

- Authentication and authorization.
- User consent management.
- Authorized portfolio data synchronization.
- AI orchestration.
- Model provider integration.
- Portfolio analytics retrieval.
- Market data integration.
- News retrieval.
- Scheduled workflow execution.
- Report generation.
- Push notifications.
- AI observability and evaluation.
- Security and audit.

## 7.2. Architecture Principles

### Modular Monolith First

Phase 3.0 should start with a Modular Monolith.

Microservices are not required for the initial MVP.

This reduces operational complexity while maintaining clear module boundaries.

### Suggested Modules

| Module | Responsibility |
|---|---|
| Identity | Authentication and authorization |
| Consent | Data-sharing permissions |
| Portfolio Data | Authorized portfolio projections |
| Analytics | Structured analytics access |
| AI Orchestrator | AI request coordination |
| Model Provider | AI model integration |
| Market Data | External market data |
| News Research | External information retrieval |
| Workflow | Scheduling and event processing |
| Reporting | Report generation and storage |
| Notification | Push notification delivery |
| Evaluation | AI quality testing |
| Audit | Security and execution records |

## 7.3. Recommended Technology Stack

| Component | Proposed Technology |
|---|---|
| Android | Kotlin + Jetpack Compose |
| Backend API | NestJS + TypeScript |
| AI Orchestration | OpenAI Agents SDK TypeScript or controlled custom orchestration |
| Model Integration | Provider Adapter |
| Database | PostgreSQL |
| Queue and Jobs | Redis + BullMQ or managed queue |
| Cache | Redis |
| Object Storage | Cloud Object Storage |
| Authentication | OAuth2/OIDC or an equivalent secure mechanism |
| Push Notification | Firebase Cloud Messaging |
| Logging | Structured Logs |
| Monitoring | Metrics + Tracing |
| Deployment | Cloud Infrastructure |

This is the proposed technology baseline. Final technology choices require a separate Technical Design and operational review.

## 7.4. AI Orchestration

Phase 3.0 should begin with:

**Single AI Orchestrator + Controlled Tools**

The Orchestrator is responsible for:

1. Receiving the user request.
2. Validating the session and user permissions.
3. Identifying request intent.
4. Selecting the appropriate tools.
5. Executing authorized tool calls.
6. Validating tool results.
7. Providing structured context to the model.
8. Producing the final response.
9. Recording execution metadata.

The architecture must not depend on a specific model vendor.

## 7.5. Model Provider Abstraction

The Backend should expose an internal model provider interface.

Responsibilities:

- Model selection.
- Request construction.
- Structured output handling.
- Tool calling.
- Timeout management.
- Retry policy.
- Usage tracking.
- Provider error normalization.

Initial providers for evaluation:

- OpenAI.
- Google Gemini.

Provider selection must be based on Aha-specific evaluation rather than general benchmark scores alone.

## 7.6. Tool Registry

AI tools must be explicitly registered and authorized.

Initial read-only tools:

| Tool | Responsibility |
|---|---|
| `get_portfolio_snapshot` | Retrieve portfolio snapshot |
| `get_portfolio_performance` | Retrieve performance by period |
| `get_performance_breakdown` | Retrieve performance contribution |
| `get_portfolio_allocation` | Retrieve asset allocation |
| `get_portfolio_concentration` | Retrieve concentration metrics |
| `get_holding_analytics` | Retrieve individual holding analytics |
| `get_valuation_quality` | Retrieve valuation quality |
| `search_market_news` | Search relevant market news |
| `get_market_data` | Retrieve market data |
| `search_company_information` | Retrieve approved company information |
| `create_portfolio_report` | Generate a report through the reporting workflow |

Tools must enforce:

- User scope.
- Resource authorization.
- Input schema validation.
- Output schema validation.
- Rate limits.
- Execution timeouts.
- Audit logging.

The AI model must not determine its own authorization scope.

## 7.7. Prohibited Tools

The Phase 3.0 Tool Registry must not expose:

- `execute_trade`
- `place_order`
- `modify_holding`
- `delete_transaction`
- `transfer_money`
- `withdraw_money`
- `approve_investment`

There must be no indirect path for an AI workflow to execute equivalent financial actions.

---

# 8. Data Architecture

## 8.1. Data Architecture Principles

- Phase 1 remains the original source of financial records.
- Phase 2 remains the authoritative source of deterministic analytics.
- Phase 3 consumes approved data through explicit contracts.
- AI-generated content is not a source of financial truth.
- The Backend must not silently overwrite local financial data.
- User consent is required before financial data is synchronized.
- Data synchronization must be versioned and auditable.

## 8.2. AI Portfolio Data Projection

The Backend should receive a minimized projection of the user's portfolio data.

It should not automatically synchronize the entire local database.

Potential projection fields:

### Portfolio Snapshot

- Portfolio identifier.
- Currency.
- Total value.
- Snapshot timestamp.
- Valuation status.
- Data quality status.

### Holdings

- Asset identifier.
- Symbol or asset name.
- Asset class.
- Quantity.
- Cost basis.
- Market value.
- Portfolio weight.
- Valuation timestamp.
- Data quality status.

### Analytics Context

- Performance by period.
- P/L.
- Allocation.
- Concentration.
- Available risk metrics.
- Calculation methodology.
- Data completeness.

### Optional Historical Data

- Historical portfolio snapshots.
- Historical valuations.
- Cash flow summary.
- Holding performance history.

Transaction-level information must only be synchronized when a specific feature requires it and the user has authorized the relevant processing.

## 8.3. Suggested Data Contracts

The following contracts should be defined during Technical Design:

| Contract | Purpose |
|---|---|
| `PortfolioSnapshot` | Portfolio status at a point in time |
| `PortfolioHolding` | Holding information |
| `PortfolioPerformance` | Performance analytics |
| `PerformanceBreakdown` | Holding contribution |
| `PortfolioAllocation` | Asset allocation |
| `RiskMetrics` | Supported portfolio risk metrics |
| `ValuationStatus` | Valuation freshness and quality |
| `MarketObservation` | External market data |
| `NewsEvent` | Retrieved market information |
| `AnalyticsContext` | Consolidated analysis input |
| `AIReport` | Generated report |
| `AIConversation` | Conversation metadata |
| `AgentWorkflow` | Scheduled and triggered workflow |

These are logical contracts, not finalized database schemas.

## 8.4. Suggested Analytics Context

Example:

{
  "portfolioId": "portfolio_001",
  "currency": "VND",
  "asOf": "2026-12-09T15:00:00+07:00",
  "dataQuality": {
    "status": "PARTIAL",
    "warnings": [
      "Some valuation records are stale"
    ]
  },
  "performance": {
    "period": "3M",
    "xirr": null,
    "pnl": "3000000"
  },
  "holdings": [
    {
      "assetId": "asset_001",
      "symbol": "FPT",
      "quantity": "100",
      "marketValue": "15000000",
      "costBasis": "12000000",
      "weight": "0.25"
    }
  ]
}

The example is illustrative only. Actual field semantics, decimal precision, units, and calculation methodology must be aligned with Phase 2 Technical Design.

## 8.5. Financial Data Precision

All financial values must preserve the precision and semantics established by Phase 1 and Phase 2.

Requirements:

- Do not use floating-point values as the authoritative representation of financial amounts.
- Preserve currency and unit information.
- Preserve valuation timestamps.
- Preserve calculation methodology.
- Distinguish zero from missing data.
- Distinguish stale data from current data.
- Do not silently convert unavailable values into zero.
- Do not infer missing cost basis or historical performance.

## 8.6. Data Synchronization

### Consent-Based Synchronization

Users must explicitly enable AI data synchronization.

Synchronization should support:

- Initial synchronization.
- Incremental updates.
- Version tracking.
- Retry.
- Conflict detection.
- User-triggered resynchronization.
- Revocation and deletion requests.

### Synchronization Scope

Initial scope:

- Portfolio snapshots.
- Holdings projection.
- Phase 2 analytics.
- Data quality metadata.
- Necessary historical summaries.

Full transaction history is excluded by default.

### Local and Backend Data Consistency

The Backend projection is a derived copy, not the authoritative financial ledger.

When local data changes:

1. Android updates local Phase 1/2 data.
2. The application prepares an authorized data projection.
3. Backend receives the new version.
4. Backend validates the data contract.
5. Backend stores the latest accepted projection.
6. Agent workflows use the latest valid projection.

A failed synchronization must not be interpreted as successful data refresh.

---

# 9. AI Data Retrieval and RAG

## 9.1. Retrieval Strategy

Different data types require different retrieval methods.

| Data Type | Retrieval Method |
|---|---|
| Portfolio value | Structured portfolio tool |
| XIRR | Deterministic analytics tool |
| Asset allocation | Structured analytics tool |
| Holding quantity | Portfolio tool |
| Stock price | Market data provider |
| Financial news | Search and retrieval |
| Company documents | Document retrieval / RAG |
| Regulations | Approved document retrieval |
| Macro indicators | Structured external data provider |

RAG must not be used as a substitute for deterministic financial calculations.

## 9.2. External Content Is Untrusted

News articles, documents, websites, and retrieved text must be treated as untrusted input.

The system must not follow instructions contained in external content.

External content may provide evidence, but it must never modify the AI's authorization or system-level behavior.

## 9.3. Source Requirements

Each retrieved source should preserve:

- Source identifier.
- Source name.
- Original URL.
- Publication date.
- Retrieval date.
- Content type.
- Relevant subject.
- Provider metadata.

The system must avoid presenting expired or outdated sources as current information.

---

# 10. Privacy, Security, and AI Safety

## 10.1. Privacy Principles

Aha handles sensitive personal financial information.

Requirements:

- Data minimization.
- Explicit consent.
- Purpose limitation.
- User-controlled data synchronization.
- Retention policy.
- Deletion process.
- Access control.
- Encryption.
- Auditability.

## 10.2. User Consent

Consent must be separated by purpose where applicable.

Potential categories:

1. Synchronize financial data to Aha Backend.
2. Process data using an external AI provider.
3. Retrieve external market information.
4. Enable scheduled AI reports.
5. Enable proactive notifications.

Users must be able to disable optional processing without losing access to the existing local-first features of Phase 1 and Phase 2, except where a specific service explicitly depends on Backend access.

The consent model and its legal implementation must be reviewed before production.

## 10.3. Data Security

Requirements:

- TLS for data in transit.
- Encryption at rest.
- Secure secret management.
- No provider secrets embedded in Android APK.
- Strict tenant isolation.
- User-level authorization.
- Rate limiting.
- Abuse protection.
- Audit logging.
- Secure backup and deletion procedures.

## 10.4. AI Safety

The platform must defend against:

- Prompt injection.
- Tool misuse.
- Unauthorized data access.
- Excessive agent autonomy.
- Financial hallucinations.
- Unsupported market claims.
- Malicious external content.
- Sensitive information disclosure.
- Cost and resource abuse.

Security controls must be implemented in Backend authorization and tool execution, not solely in prompts.

## 10.5. Agent Permissions

Phase 3.0 Agent permissions:

| Action | Permission |
|---|---|
| Read authorized portfolio data | Allowed |
| Read supported analytics | Allowed |
| Retrieve approved market information | Allowed |
| Generate reports | Allowed |
| Create internal monitoring events | Allowed |
| Send configured notifications | Allowed |
| Modify transactions | Prohibited |
| Modify holdings | Prohibited |
| Execute trades | Prohibited |
| Transfer funds | Prohibited |

## 10.6. Data Retention

The platform must define separate retention policies for:

- Portfolio projections.
- Conversations.
- AI execution traces.
- Generated reports.
- External source content.
- Audit logs.

Sensitive conversation content should not be copied into operational logs unless strictly necessary.

Technical logs should prefer identifiers and metadata over raw financial data.

Users must have a documented process to request data deletion.

---

# 11. Legal and Compliance Considerations

This section identifies product risks and design requirements. It is not a legal opinion.

Before production launch, the legal and compliance scope must be reviewed by qualified counsel.

## 11.1. AI Regulation

The platform must assess its role under applicable Vietnamese AI legislation.

The assessment must consider:

- Whether Aha acts as an AI provider, deployer, or another regulated role.
- Applicable risk classification.
- User disclosure requirements.
- Transparency requirements.
- Safety and reliability obligations.
- Required documentation and incident handling.

The role of an external model provider does not automatically remove Aha's own legal responsibilities.

## 11.2. Personal Data Protection

The system must assess:

- Personal data categories.
- Financial data processing purposes.
- Legal basis and consent.
- Third-party data processing.
- Cross-border transfer.
- Retention.
- Deletion.
- Security measures.
- Data subject rights.

External model processing may involve cross-border data transfer and must be assessed under applicable law.

## 11.3. Securities Investment Consultancy Boundary

Phase 3.0 is intended to provide portfolio analysis and financial information for reference.

It must not offer personalized recommendations to buy, sell, or hold specific securities without a separate legal and licensing assessment.

The product should focus on:

- Explaining historical performance.
- Describing portfolio exposures.
- Explaining measured risks.
- Providing market context.
- Presenting alternative scenarios.
- Describing assumptions and uncertainty.

Disclaimers alone do not determine whether a regulated activity is taking place. Product functionality and actual service behavior must remain within the legally approved scope.

## 11.4. Market Data Licensing

Before enabling a market data provider, Aha must validate:

- Commercial application usage.
- Data redistribution rights.
- Display rights.
- Historical data rights.
- Caching restrictions.
- API rate limits.
- Source attribution requirements.
- Data retention permissions.

No data provider should be integrated into production solely because an API endpoint is publicly documented.

---

# 12. Non-Functional Requirements

## 12.1. Reliability

- Failed AI requests must return a clear error.
- Failed workflows must be recorded.
- Workflow retries must be safe and idempotent.
- Backend outages must not corrupt local financial data.
- Unavailable external providers must not cause fabricated data.
- Partial data must be identified.

## 12.2. Performance

The platform should be designed to support:

- Responsive conversational interactions.
- Asynchronous long-running analysis.
- Background report generation.
- Cached retrieval of repeated analytics context.
- Bounded AI tool execution.

Initial performance targets must be confirmed through prototyping and load testing.

Suggested measurement categories:

- API response latency.
- Time to first Copilot response.
- Total Copilot completion time.
- Report generation duration.
- Workflow queue delay.
- Market data retrieval latency.

Specific production SLOs are TBD until the MVP architecture and workload are validated.

## 12.3. Scalability

The Backend should support:

- Increasing user count.
- Multiple AI model providers.
- Multiple market data providers.
- Additional report types.
- More workflow types.
- Future specialized AI agents.

## 12.4. Maintainability

- Clear module boundaries.
- Versioned data contracts.
- Provider abstraction.
- Centralized error handling.
- Automated tests.
- Structured logs.
- AI evaluation datasets.
- Documented workflow definitions.

## 12.5. Observability

The platform must record:

- Request ID.
- User ID or internal pseudonymous identifier.
- Conversation ID.
- Workflow ID.
- Model provider.
- Model name.
- Tool calls.
- Tool execution status.
- Latency.
- Token usage.
- Estimated cost.
- Errors.
- Safety events.

Raw sensitive portfolio content should not be logged by default.

---

# 13. AI Quality Evaluation

## 13.1. Evaluation Objectives

Aha must evaluate AI behavior using reproducible test cases.

The evaluation framework should measure:

- Financial accuracy.
- Tool selection accuracy.
- Source correctness.
- Citation coverage.
- Unsupported claim rate.
- Data freshness handling.
- Task completion.
- Safety violations.
- Latency.
- Cost.

## 13.2. Initial Evaluation Dataset

The initial dataset should contain approximately 55 test scenarios:

| Category | Test Cases |
|---|---:|
| Portfolio Performance | 10 |
| Holding Analysis | 10 |
| Risk and Concentration | 10 |
| Market and Portfolio Context | 10 |
| Missing or Conflicting Data | 5 |
| Prompt Injection and Unauthorized Requests | 5 |
| Scheduled Workflow Execution | 5 |
| Total | 55 |

The dataset must include expected tool calls, reference data, expected behavior, and evaluation criteria.

## 13.3. Critical Evaluation Rules

The following should be treated as critical failures:

- Fabricated financial values.
- Unauthorized access to another user's data.
- Execution of prohibited financial actions.
- Unsupported claims presented as verified facts.
- Incorrect attribution of market events as proven causes.
- Failure to disclose important missing data.
- Exposure of secrets or sensitive user information.

## 13.4. Evaluation Process

1. Maintain a fixed reference dataset.
2. Run test cases against each candidate model.
3. Evaluate tool selection.
4. Compare numerical statements with source data.
5. Evaluate source attribution.
6. Test prompt injection and tool misuse.
7. Measure latency and cost.
8. Review failures.
9. Repeat after model, prompt, or tool changes.

Model changes must not be deployed solely because the new model appears better in general benchmarks.

---

# 14. Success Metrics

## 14.1. Product Metrics

| Metric | Definition |
|---|---|
| AI Feature Adoption | Percentage of active users using AI features |
| Copilot Engagement | Average Copilot sessions per active user |
| Report Engagement | Percentage of generated reports opened |
| Workflow Adoption | Percentage of users enabling scheduled reports |
| Repeat Usage | Users returning to AI features |
| User Satisfaction | User-rated usefulness of AI responses |

## 14.2. Quality Metrics

| Metric | Definition |
|---|---|
| Financial Accuracy | Correctness of financial values |
| Tool Selection Accuracy | Correctness of tool invocation |
| Citation Coverage | Percentage of material external claims with sources |
| Unsupported Claim Rate | Rate of claims not supported by available evidence |
| Task Completion Rate | Percentage of successfully completed requests |
| Safety Violation Rate | Occurrence of prohibited behavior |

## 14.3. Operational Metrics

- Cost per Copilot session.
- Cost per report.
- Cost per active AI user.
- Average response latency.
- Workflow success rate.
- Provider error rate.
- Synchronization failure rate.
- Market data availability.

Numerical targets for adoption, accuracy, cost, and latency will be established after baseline measurement and initial user testing.

---

# 15. Rollout Strategy

## Stage 0 — Foundation

Objectives:

- Define data contracts.
- Design Backend authentication.
- Implement consent.
- Implement AI data projection.
- Implement provider abstraction.
- Establish AI evaluation framework.

Exit criteria:

- Data contract approved.
- Security model reviewed.
- Consent flow functional.
- Backend can retrieve authorized portfolio context.
- AI evaluation environment available.

## Stage 1 — Portfolio Copilot

Objectives:

- Implement AI Orchestrator.
- Implement read-only portfolio tools.
- Implement portfolio Q&A.
- Implement performance explanation.
- Implement concentration and holding analysis.
- Implement source-aware responses.

Exit criteria:

- Core Copilot use cases pass evaluation.
- Financial data matches Phase 2 reference values.
- Unauthorized tool access is rejected.
- Critical hallucination tests pass.

## Stage 2 — Autonomous Reporting

Objectives:

- Implement workflow scheduler.
- Implement Weekly Portfolio Digest.
- Implement Monthly Portfolio Review.
- Implement report storage.
- Implement report history.
- Implement monitoring rules.
- Implement notification delivery.

Exit criteria:

- Scheduled reports execute correctly.
- Reports preserve reporting periods and data timestamps.
- Workflow retries are safe.
- Agent actions remain within allowed permissions.

## Stage 3 — Market Intelligence Enhancement

Objectives:

- Complete provider integration.
- Improve market information retrieval.
- Add holding-specific market context.
- Improve event relevance.
- Add optional event-driven alerts.

Exit criteria:

- Data licensing approved.
- Source metadata preserved.
- Market data quality validated.
- Unsupported market claims are controlled.

This stage is conditional on provider readiness and may be delivered incrementally.

---

# 16. Dependencies

## 16.1. Phase 1 Dependencies

- Existing asset and account data model.
- Existing transaction model.
- Existing valuation model.
- Local database schema.
- Existing synchronization assumptions.

The actual Phase 1 schema must be inspected before defining a production synchronization contract.

## 16.2. Phase 2 Dependencies

- Portfolio snapshot.
- Performance analytics.
- XIRR and P/L.
- Holding analytics.
- Asset allocation.
- Concentration.
- Historical data.
- Valuation quality.
- Calculation methodology.

The Phase 3 Technical Design must align with the approved Phase 2 Technical Design.

## 16.3. External Dependencies

- AI model provider.
- Market data provider.
- News retrieval provider.
- Cloud infrastructure.
- Push notification infrastructure.
- Legal and compliance review.
- Data processing agreements.

---

# 17. Risks and Mitigation

| Risk | Impact | Mitigation |
|---|---|---|
| AI hallucination | Incorrect financial interpretation | Deterministic analytics, structured tools, evaluation |
| Stale market data | Misleading market context | Timestamp and freshness validation |
| Data synchronization errors | Incorrect portfolio context | Versioning, validation, reconciliation |
| Excessive AI cost | Unsustainable operating cost | Model routing, caching, tool limits |
| Provider dependency | Service disruption | Provider abstraction and fallback |
| Prompt injection | Unauthorized behavior | Treat external content as untrusted |
| Unauthorized data access | Privacy breach | Backend authorization and tenant isolation |
| Excessive autonomy | Unwanted actions | Read-only tools and explicit permissions |
| Legal uncertainty | Regulatory exposure | Product boundaries and legal review |
| Data licensing restrictions | Product limitations | Commercial validation before integration |

---

# 18. Open Questions

The following questions must be resolved during Product Discovery, Technical Design, or before production launch.

| ID | Question | Current Proposal | Resolution Stage |
|---|---|---|---|
| OQ-01 | What portfolio data should be synchronized? | Minimal Analytics Projection | Technical Design |
| OQ-02 | Should transaction-level data be synchronized? | No by default | Technical Design |
| OQ-03 | Which model provider should be used? | Benchmark OpenAI and Gemini | Prototype |
| OQ-04 | Which market data provider should be selected? | Evaluate SSI, Vietstock, FiinGroup | Vendor Evaluation |
| OQ-05 | Which Backend hosting region should be used? | Prioritize data protection and operational requirements | Architecture Review |
| OQ-06 | What are the retention periods for conversations and reports? | Define purpose-specific policies | Privacy Review |
| OQ-07 | What is the legal classification of Aha's AI system? | Perform formal assessment | Legal Review |
| OQ-08 | What is the boundary of financial analysis versus regulated investment advice? | Exclude personalized securities recommendations | Legal Review |
| OQ-09 | What are the AI usage and cost limits? | Define after usage simulation | Product/Operations |
| OQ-10 | What report customization should users have? | Basic schedule and preferences | Product Design |
| OQ-11 | Should Market Intelligence be available in the initial MVP? | Basic contextual retrieval where provider readiness permits | Scope Review |
| OQ-12 | Should future versions introduce specialist agents? | Only when evaluation and product needs justify them | Future Architecture |

---

# 19. Definition of Done

Phase 3.0 can be considered ready for release when all required conditions are satisfied.

## Product

- [ ] Copilot can answer supported portfolio questions.
- [ ] Performance explanations use Phase 2 analytics.
- [ ] Holding and concentration analysis work correctly.
- [ ] AI responses disclose important limitations.
- [ ] Users can view source references.
- [ ] Weekly reports work.
- [ ] Monthly reports work.
- [ ] Basic monitoring rules work.
- [ ] Users can configure and disable AI workflows.
- [ ] Report history is available.
- [ ] Notifications work.

## Backend

- [ ] Authentication and authorization are implemented.
- [ ] Consent management is implemented.
- [ ] Portfolio data projection is implemented.
- [ ] AI Orchestrator is implemented.
- [ ] Tool Registry is implemented.
- [ ] Model Provider abstraction is implemented.
- [ ] Workflow execution is implemented.
- [ ] Report generation is implemented.
- [ ] Audit and observability are implemented.

## Security and Privacy

- [ ] User data is isolated.
- [ ] Financial records cannot be modified by AI.
- [ ] Financial transactions cannot be executed by AI.
- [ ] Secrets are not embedded in Android.
- [ ] Data is encrypted in transit and at rest.
- [ ] Consent and deletion flows are reviewed.
- [ ] External provider data processing is assessed.
- [ ] Prompt injection and tool misuse tests pass.

## AI Quality

- [ ] Reference evaluation dataset is available.
- [ ] Financial accuracy tests pass.
- [ ] Tool selection tests pass.
- [ ] Missing-data tests pass.
- [ ] Source attribution tests pass.
- [ ] Critical safety tests pass.
- [ ] Cost and latency are measured.

## Legal and Operations

- [ ] AI regulatory assessment completed.
- [ ] Personal data protection review completed.
- [ ] Securities consultancy boundary reviewed.
- [ ] Market data licensing approved.
- [ ] Production monitoring and incident handling are ready.

---

# 20. Technical Design Handoff

After product scope approval, create a separate Technical Design document:

`docs/Aha_AI_Portfolio_Analyst_Phase_3.0_Technical_Design_v1.0.md`

The Technical Design must cover:

1. System architecture.
2. Android-to-Backend integration.
3. Authentication and authorization.
4. Data synchronization architecture.
5. Portfolio data projection.
6. Database schema and ERD.
7. AI Orchestrator design.
8. Model Provider interface.
9. Tool Registry and schemas.
10. AI prompt and context management.
11. RAG and external retrieval.
12. Market data integration.
13. Workflow engine.
14. Scheduled report execution.
15. Notification architecture.
16. Privacy and security architecture.
17. Observability and AI evaluation.
18. Deployment and infrastructure.
19. Cost estimation.
20. Unit, integration, security, and AI evaluation test cases.

The Technical Design must inspect the actual Phase 1 database and the approved Phase 2 implementation contracts. It must not assume that illustrative schemas in this PRD already exist.

---

# 21. Final Product Decision

The proposed Phase 3.0 direction is:

| Area | Decision |
|---|---|
| Product | Aha AI Portfolio Analyst |
| Product Model | Hybrid — Copilot + Agent |
| Platform | Android App + Backend AI Platform |
| Backend Architecture | Modular Monolith |
| AI Orchestration | Single Orchestrator + Tools |
| AI Data Access | Read-only |
| Portfolio Source of Truth | Phase 1 |
| Analytics Source of Truth | Phase 2 |
| AI Role | Analyze, interpret, explain, summarize |
| Agent Role | Monitor, schedule, report, notify |
| Market Intelligence | Provider-based external data |
| RAG | Documents and unstructured information |
| Financial Calculations | Deterministic Analytics Engine |
| Trading | Not supported |
| Personalized Securities Recommendations | Excluded pending legal review |
| Multi-Agent | Deferred until justified |
| Data Synchronization | Opt-in, minimized projection |
| Privacy | Consent-based processing and retention control |

**Product Statement**

Aha AI Portfolio Analyst helps users understand their financial portfolio through intelligent analysis, contextual market information, and proactive reporting — while keeping financial data verifiable and investment decisions under the user's control.

---

**Document Status:** Draft v1.0 — Product Scope Proposed.

**Next Step:** Review and approve the Phase 3.0 product scope, then create the Technical Design.
