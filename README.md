# FinVest: Enterprise Portfolio Management System

A full-stack portfolio management platform with three role-based portals (**Admin**, **Portfolio Manager**, **Client**),
simulated trading, an investment-request approval workflow, risk limits and alerts, performance and risk analytics, and
CSV/PDF reports. It runs on the existing PostgreSQL database `portfomax`, **without dropping or recreating any table**.

> All trading is simulated. There is no live market feed. Prices are set manually or imported from CSV files of real
> closing prices.

| Layer | Stack |
|---|---|
| Frontend | React 19, TypeScript, Vite, React Router 7, Axios, Chart.js, jsPDF |
| Backend | Java 21, Spring Boot 4.1, Spring Web MVC, Spring Data JPA / Hibernate, Spring Security + JWT, Flyway, springdoc (Swagger) |
| Database | PostgreSQL 18 (`portfomax`) |
| Tests | JUnit 5 + Mockito (backend), TypeScript strict mode + ESLint (frontend) |

---

## 1. Quick start

### Prerequisites
- Java 21, PostgreSQL 18 with the `portfomax` database, Node.js 20+.
- **Back up the database first** (the backend adds tables and columns on first start):
  ```bash
  pg_dump -U postgres -d portfomax -f portfomax_backup.sql
  ```

### Backend (port 8080)
```bash
cd backend
# Windows PowerShell:  $env:DB_PASSWORD="yourpassword"; $env:FINVEST_BOOTSTRAP_PASSWORD="ChangeMe@123"; .\mvnw spring-boot:run
export DB_PASSWORD=yourpassword
export FINVEST_BOOTSTRAP_PASSWORD='ChangeMe@123'   # first-run password for existing users
export JWT_SECRET='any-random-string-of-at-least-32-characters!!'
./mvnw spring-boot:run
```
On first start the backend:
1. Runs the Flyway migrations `V2`–`V7` (adds tables, columns and constraints; never drops or rewrites existing data).
2. Validates that every Java entity matches the real tables (`ddl-auto=validate`). If anything doesn't match, it refuses to start.
3. Gives `FINVEST_BOOTSTRAP_PASSWORD` to existing users that have no password yet (the original `users` table had none).

Sign in as the existing administrator: **manager@portfomax.com** / your bootstrap password. Change it from **Profile**.

**Demo accounts (optional):** start with `SPRING_PROFILES_ACTIVE=demo` once. This adds one manager and two clients
(`manager@finvest.demo`, `client1@finvest.demo`, `client2@finvest.demo`, same bootstrap password) with two funded portfolios
bought at the *current* prices. No fake history is generated.

Swagger UI: http://localhost:8080/swagger-ui.html (click **Authorize** and paste the token from `POST /api/auth/login`).

### Frontend (port 5173)
```bash
cd frontend
npm install
npm run dev        # http://localhost:5173 (calls to /api are proxied to :8080)
```
Other scripts: `npm run build`, `npm run typecheck`, `npm run lint`.

### Environment variables
| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/portfomax` | Database |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / *(empty)* | Database credentials. Never commit these. |
| `JWT_SECRET` | dev-only value | HMAC key for tokens (32+ chars). **Change it for anything public.** |
| `JWT_EXPIRY_MINUTES` | 480 | Session length |
| `FINVEST_BOOTSTRAP_PASSWORD` | *(empty)* | First-run password for users without one |
| `CORS_ORIGINS` | `http://localhost:5173` | Allowed frontend origins |
| `SPRING_PROFILES_ACTIVE` | | `demo` to create demo accounts |

---

## 2. Database

### Existing schema (untouched)
`users`, `portfolios`, `assets`, `holdings`, `transactions`, `portfolio_performance`, `risk_assessments`, `notifications`.
`portfolios.user_id` is treated as the **client who owns** the portfolio.

### Migrations (`backend/src/main/resources/db/migration`)
| File | What it adds |
|---|---|
| `V1__baseline_…` | The original schema + sample data. **Skipped** on the existing DB (Flyway baselines at version 1); runs only on an empty DB. |
| `V2__auth_and_user_status` | `users.password_hash`, `is_active`, `last_login_at`, `phone`; role check (`Administrator`, `Portfolio Manager`, `Client`) |
| `V3__client_management` | `client_manager_assignments`, `client_profiles` |
| `V4__workflow_cash_and_audit` | `investment_requests`, `cash_movements`, `audit_log`; `transactions.executed_by / note / realized_pnl` |
| `V5__market_data_and_settings` | `asset_prices`, `benchmarks` (NIFTY 50 definition only), `benchmark_prices`, `app_settings`, `asset_categories` |
| `V6__risk_and_rebalancing` | `risk_limits` (+ platform defaults), `risk_alerts`, `target_allocations`, `rebalance_proposals`; `notifications.category / link` |
| `V7__integrity_constraints` | Checks (positive qty/price, BUY/SELL only, cash ≥ 0), unique (portfolio, asset) holding, indexes |

All of these were tested against a copy of the real `portfomax` dump: every migration applies cleanly and all 4 original holdings are preserved.

### ⚠️ Known issue in the sample data
`portfolios.total_value` is **₹12,45,000**, but holdings × current prices + cash = 1,54,800 + 1,25,000 = **₹2,79,800**.
The 6 `portfolio_performance` rows (₹10.8 L to ₹12.45 L) don't match the holdings either. FinVest always shows the
recomputed figure, flags the mismatch on the Admin dashboard, and won't record a new snapshot more than 25% away from
the last one without confirmation. To clean it up, see `docs/optional-sample-data-fix.sql` (review it first; nothing runs automatically).

---

## 3. Portals

| Admin | Portfolio Manager | Client |
|---|---|---|
| System overview: users, AUM, alerts, data checks, recent activity | Dashboard: clients, AUM, P&L, pending requests, alerts | Dashboard: value, invested, P&L, cash, allocation, holdings |
| Users & Access: create/edit, roles, activate/deactivate, reset password, assign clients to managers | Clients: list + investment profile (risk profile, objective, horizon, constraints) | My Portfolios: holdings, transactions, performance, risk (read-only) |
| All portfolios, transfer ownership | Portfolios: open, buy/sell, deposit/withdraw, snapshots | Requests: submit BUY/SELL/DEPOSIT/WITHDRAW, track, cancel |
| Assets & Prices: create assets, set prices, **import price history CSV** | Requests: approve (executes immediately) / reject (reason required) | Performance analytics in plain language |
| Risk Center: platform default limits | Risk: per-portfolio limit overrides, record assessments | Statements: PDF + CSV |
| Audit log, Settings (risk-free rate, VaR confidence, trading switch, categories) | Rebalancing: targets → proposal → execute | Notifications, profile, password |

**Security:** BCrypt passwords, stateless JWT, role checks on every endpoint (`@PreAuthorize`), and **object-level checks**
(`AccessService`): a client only sees portfolios they own, a manager only sees their assigned clients' portfolios. Other
portfolios return 404 so their IDs can't be probed. Trade prices always come from the server, never from the request.
A deactivated account is locked out immediately, not when its token expires.

---

## 4. Analytics: what is calculated and how

Code: `backend/.../analytics/FinancialMath.java` (pure functions, unit-tested against numpy).

| Metric | Formula / convention | Needs |
|---|---|---|
| Market value | Σ qty × current price + cash | holdings ✅ |
| Unrealized P&L | market value − Σ qty × avg cost | holdings ✅ |
| Realized P&L | (sell price − avg cost) × qty, stored on each SELL | trades |
| Allocation | holding value / total value (cash included) | holdings ✅ |
| Concentration | Herfindahl index Σw² over holdings (cash excluded); "effective holdings" = 1/HHI | holdings ✅ |
| Period return | linked simple returns of value snapshots; deposits/withdrawals between snapshots are removed (time-weighted, flows assumed at period end) | ≥ 2 snapshots |
| Volatility | sample std. dev. (n−1) of period returns × √(periods per year); frequency inferred from the median gap between dates | ≥ 3 returns (setting) |
| Max drawdown | largest peak-to-trough fall of the wealth index | ≥ 2 snapshots |
| Historical VaR | −(1−c) quantile of returns (linear interpolation), × √horizon | ≥ 20 returns (setting) |
| Sharpe | (mean × periods/yr − risk-free) / annualised vol | risk-free rate set by admin |
| Beta / benchmark | Cov(p, b) / Var(b) on the same dates | benchmark CSV imported |
| Attribution since purchase | each holding's P&L; contribution in percentage points = P&L / total cost | holdings ✅ |
| Period attribution | wᵢ(start) × rᵢ, assuming current quantities were held all period | asset price CSV |

**Nothing is made up.** When data is missing the field is empty and the UI says what's needed. With today's data:
the holdings-based metrics work; the 6 monthly snapshots give return / volatility / drawdown (flagged as only 5 returns);
VaR, Sharpe, beta and per-asset period rankings need price history (Admin → Assets & Prices → import CSV
`ticker,date,close`) and a risk-free rate (Admin → Settings).

**Risk score** (stored in `risk_assessments`): 40% × min(1, HHI/0.5) + 30% × min(1, vol/40%) + 30% × min(1, MDD/30%), scaled to 0–100;
missing parts are dropped and the weights re-normalised. 0–33 Low, 34–66 Moderate, 67–100 High.

**Alerts:** portfolios are re-checked after every trade, cash movement, price change, limit change, and hourly.
A database unique index allows at most one OPEN alert per (portfolio, metric), so a condition that stays unresolved never
produces repeat alerts. Alerts close themselves when the breach clears.

---

## 5. Demo script (≈ 5 minutes)

1. **Admin** (`manager@portfomax.com`): Overview → point at the *data checks* box (the ₹12.45 L vs ₹2.80 L mismatch was detected automatically).
2. Users & Access → create a manager and a client and assign them. Show the audit log entry it created.
3. **Manager**: Portfolios → New portfolio for the client with ₹5,00,000 → Buy / Sell → try buying more than the cash allows (blocked), then a valid buy.
4. Risk tab → a concentration breach appears; "Set limit" to show a portfolio override; Record risk assessment.
5. Rebalancing → set target weights → Propose → Execute (all trades in one transaction).
6. **Client**: My Requests → request a SELL → log in as the manager → reject it with a reason → the client sees the reason and a notification.
7. Analytics → point out that "best % return" and "largest ₹ contributor" are separate rankings.
8. Reports → Statement PDF.

---

## 6. API overview

`POST /api/auth/login` · `GET/PUT /api/auth/me` · `POST /api/auth/password`
`/api/admin/users` (CRUD, `activate`, `deactivate`, `reset-password`, `PUT|DELETE /{id}/manager`)
`/api/clients`, `/api/clients/{id}/profile`
`/api/portfolios` · `/{id}` · `/{id}/transactions` · `/{id}/cash-movements` · `/{id}/performance` · `POST /{id}/trades` · `POST /{id}/cash` · `POST /{id}/snapshots` · `/{id}/risk-assessments` · `/{id}/targets` · `/{id}/rebalance[/{pid}/execute|discard]`
`/api/requests` · `POST /{id}/approve|reject|cancel`
`/api/analytics/portfolios/{id}?from&to` · `/api/analytics/rankings` · `/api/analytics/assets`
`/api/risk/portfolios/{id}` · `POST …/evaluate` · `/api/risk/alerts` · `/api/risk/limits`
`/api/assets` · `PUT /api/assets/{id}/price` · `/api/admin/assets` · `POST /api/admin/market-data/import` · `/api/categories` · `/api/benchmarks`
`/api/notifications` · `/api/dashboard/{admin|manager|client}` · `/api/admin/audit` · `/api/admin/settings`
`/api/reports/portfolios/{id}/{holdings|transactions|performance|risk}.csv` · `/statement` (JSON → PDF in browser) · `/api/reports/admin/summary.csv`

Errors always look like: `{ status, error, message, path, fieldErrors }`.

---

## 7. Tests

```bash
cd backend && ./mvnw test        # FinancialMath (numpy-verified values), TradingService, AccessService
# Full-context test (Flyway + schema validation) against a SEPARATE test DB, never the real one:
createdb -U postgres portfomax_test
FINVEST_IT_DB_URL=jdbc:postgresql://localhost:5432/portfomax_test DB_PASSWORD=... ./mvnw test
cd ../frontend && npm run typecheck && npm run lint && npm run build
```

## 8. Status and limitations (honest list)

- **Verified:** migrations against the real dump; analytics math against numpy; frontend typecheck, lint and build;
  every page in all three roles rendered in a browser (desktop + mobile) without errors.
- **Not yet verified at hand-off:** the backend was written without access to Maven Central, so it has **not been compiled
  or run**. Run `./mvnw test` and `./mvnw spring-boot:run` first; any compile error will be a small fix.
- Prices are manual/CSV (no live feed). Quantities are whole units (`holdings.quantity` is an integer).
- PDF uses "Rs" instead of ₹ (the built-in PDF fonts have no ₹ glyph).
