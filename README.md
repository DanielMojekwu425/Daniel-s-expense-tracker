# LedgerFlow — Personal Income & Expense Tracker

A full-stack personal finance tracker built with **PostgreSQL**, **Spring Boot 3 (Java 21)**, **Flyway**, **Spring Security + JWT**, and **React (Vite + TypeScript + Recharts)**.

## Implemented Features
- **PostgreSQL + Flyway schema** (`V1__init_schema.sql`): `users`, `accounts`, `categories`, `transactions`, `tags`, `transaction_tags`, `attachments`, `budgets`, `recurring_rules`, `audit_log`, and `account_balances` view.
- **Spring Security + JWT auth**: registration (automatically seeds default income/expense categories and starter accounts: Cash, Bank Account, Mobile Money), login, and user-isolated APIs.
- **Accounts with computed balances**: `bank`, `cash`, `mobile_money`, `card`, and `savings` accounts using `NUMERIC(14,2)` precision.
- **Unified chronological transactions**: `income`, `expense`, and `transfer` (transfers move balance between accounts without inflating income or expense totals), tags, counterparty, payment reference, soft delete, and audit trail.
- **Filtering, Search & Export**: filter by date range, account, category, transaction type, or search across title/description/counterparty/amount; export filtered rows to CSV.
- **Daily / Monthly / Yearly Reports & Charts**: timezone-aware (`Africa/Lagos` default) summary cards, period breakdown tables, Recharts trend & category breakdown charts.
- **Budgets & Recurring Rules**: category budget limits with overspend alerts, plus scheduled recurring rules with one-click manual trigger.

## Quick Start with Docker Compose
```bash
cp .env.example .env
docker compose up --build
```
- Web app: `http://localhost:3000`
- Backend API: `http://localhost:8080/api/health`

## Local Development (Without Docker for App)
1. Start PostgreSQL (e.g., `docker compose up -d postgres`).
2. Run the Spring Boot backend:
   ```bash
   cd backend
   mvn spring-boot:run
   ```
3. Run the React frontend:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open `http://localhost:5173`.
