
# aha.

<p align="center">
  <strong>Understand More. Own Better.</strong>
</p>

<p align="center">
  A personal wealth tracking application designed to help you understand, organize, and manage your financial life in one place.
</p>

---

## Overview

**Aha** is a personal wealth management application that brings all your assets, accounts, transactions, and financial goals together in one place.

Today, personal wealth is often scattered across multiple platforms: bank accounts, stock brokers, investment funds, gold holdings, savings accounts, and other financial instruments.

Aha aims to solve this fragmentation by providing a centralized view of your financial position, helping you understand what you own, where your assets are, and how your wealth changes over time.

The project follows an **offline-first approach**, prioritizing data ownership, privacy, and reliable financial records.

## Vision

> Financial clarity starts with understanding what you own.

Aha is built around three principles:

- **Clarity** — Understand your complete financial position without switching between multiple platforms.
- **Ownership** — Keep control of your financial data and manage it on your own terms.
- **Awareness** — Build better financial awareness through consistent tracking and meaningful insights.

## Product Roadmap

Aha is planned to evolve through two major phases.

### Phase 1 — Personal Wealth Tracker

The initial focus is to build a reliable foundation for managing personal wealth.

Planned features:

- **Asset Management** — Track different asset classes, including cash, gold, stocks, ETFs, mutual funds, and deposits.
- **Account Management** — Organize assets across banks, brokers, investment platforms, and other accounts.
- **Transaction Tracking** — Record purchases, sales, deposits, withdrawals, transfers, dividends, interest, and fees.
- **Asset Valuation** — Update asset values and maintain historical valuation records.
- **Financial Goals** — Allocate assets to goals such as emergency funds, savings, and long-term plans.
- **Net Worth Dashboard** — View total assets, liabilities, and net worth in one place.
- **Reports & Insights** — Understand asset allocation and changes in wealth over time.
- **Backup & Restore** — Export and restore personal financial data.

### Phase 2 — Portfolio Analytics

Build on the foundation of Phase 1 to provide deeper portfolio analysis and investment insights.

Planned features:

- Portfolio performance tracking.
- Realized and unrealized profit/loss.
- Investment return calculations (IRR, XIRR, TWR).
- Asset allocation analysis.
- Risk and concentration analysis.
- Benchmark comparison.
- Market price integration.
- Portfolio alerts and investment insights.

## Design Principles

Aha follows several principles that guide product and engineering decisions:

| Principle | Description |
|---|---|
| Offline-first | Core functionality should work without an Internet connection. |
| Privacy-first | Financial data remains local by default. |
| Data accuracy | Financial calculations must be traceable and consistent. |
| Simplicity | Focus on useful features instead of unnecessary complexity. |
| Extensibility | Build a foundation that supports future portfolio analytics. |

## Tech Stack

The initial Android application is planned around the following technologies:

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Architecture | MVVM, Domain/Data separation |
| Local Database | Room |
| Asynchronous Operations | Kotlin Coroutines & Flow |
| Dependency Injection | Hilt |
| Background Tasks | WorkManager |
| Navigation | Navigation Compose |
| Security | Android Keystore, BiometricPrompt |

*The technology stack is subject to change during technical design and implementation.*

## Project Structure

The project structure will evolve as the application grows.

The intended architecture separates responsibilities into:

- **Presentation** — Screens, UI components, and state management.
- **Domain** — Business rules, entities, and use cases.
- **Data** — Repositories, local database, and data sources.
- **Core** — Shared utilities and common infrastructure.

The goal is to keep business logic independent of the UI framework and make the application easier to test and maintain.

## Getting Started

Setup instructions will be added when the initial Android project structure is ready.

### Prerequisites

- Android Studio
- Kotlin-compatible Android development environment
- Android SDK

## Project Status

**Status:** Early development / Planning

Aha is currently focused on defining its product requirements, domain model, and technical architecture before implementing the MVP.

## Long-term Direction

Aha is not intended to be another trading application.

Its long-term goal is to become a personal wealth intelligence platform — helping individuals understand their financial position, evaluate their portfolio, and make more informed financial decisions.

---

<p align="center">
  <strong>aha.</strong><br/>
  Understand More. Own Better.
</p>
