# FinVest — Enterprise Portfolio Management System

**A full-stack, role-based investment and portfolio management platform for financial administration, simulated trading, portfolio analytics and risk management.**

![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5.8-3178C6?logo=typescript&logoColor=white)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-18-4169E1?logo=postgresql&logoColor=white)
![Security](https://img.shields.io/badge/Security-JWT%20%2B%20RBAC-blue)
![Status](https://img.shields.io/badge/Status-Running-success)

---

## 1. Project Overview

FinVest is a comprehensive portfolio management system designed to simplify the management, monitoring and analysis of investment portfolios through a centralized digital platform.

The system connects administrators, portfolio managers and clients through dedicated role-based portals, enabling structured investment workflows, simulated financial transactions, portfolio performance evaluation, risk assessment and transparent financial reporting.

Unlike a conventional investment tracking application, FinVest incorporates financial business logic, transaction validation, portfolio rebalancing, investment approval workflows, automated risk evaluation and secure access control.

The platform follows a layered full-stack architecture with a React and TypeScript frontend, a Spring Boot REST API and a PostgreSQL relational database.

> **Disclaimer:** FinVest is an academic software engineering project. All financial transactions are simulated. The application does not execute real-money trades or provide professional investment advice.

---

## 2. Problem Statement

Traditional portfolio management involves multiple challenges:

- Fragmented investment and client information.
- Manual calculation of investment returns and portfolio valuations.
- Limited visibility into financial risk and asset allocation.
- Inefficient communication between clients and portfolio managers.
- Lack of transparent investment approval mechanisms.
- Difficulty maintaining consistent transaction records.
- Insufficient accountability and administrative oversight.

FinVest addresses these challenges by providing an integrated platform that centralizes portfolio management, automates financial calculations and establishes structured workflows between different categories of users.

---

## 3. Project Objectives

- Develop a secure and scalable full-stack portfolio management application.
- Implement role-based authentication and authorization.
- Enable administrators to manage users, assets and system configurations.
- Allow portfolio managers to manage investments for assigned clients.
- Provide clients with transparent access to their investment performance.
- Implement simulated buying and selling with financial validation.
- Calculate portfolio valuation, realized profit and loss, unrealized profit and loss, and investment returns.
- Support quantitative risk analysis and automated risk alerts.
- Implement portfolio rebalancing based on target asset allocations.
- Generate downloadable financial reports and statements.
- Maintain transaction integrity and administrative accountability.

---

## 4. Key Features

| Module | Functionality |
|---|---|
| Authentication | Secure login, JWT authentication and BCrypt password hashing |
| Role-Based Access | Separate Admin, Portfolio Manager and Client portals |
| User Management | User creation, role assignment, account activation and deactivation |
| Client Management | Client-manager assignments and investment profiles |
| Portfolio Management | Portfolio creation, holdings, valuations and transaction history |
| Simulated Trading | Buy and sell transactions with cash and quantity validation |
| Cash Management | Deposits, withdrawals and cash movement records |
| Investment Requests | Client requests, manager approval, rejection and cancellation |
| Financial Analytics | Profit and loss, returns, allocation and performance analysis |
| Risk Management | Risk scoring, concentration analysis, limits and automated alerts |
| Portfolio Rebalancing | Target allocations, trade proposals and execution |
| Market Data | Manual asset price updates and historical CSV imports |
| Notifications | In-application workflow and risk notifications |
| Financial Reporting | Downloadable PDF statements and CSV reports |
| Audit Logging | Administrative and financial activity tracking |
| System Settings | Configurable financial and risk parameters |
| API Documentation | Interactive Swagger/OpenAPI documentation |

---

## 5. User Roles and Functionalities

### 5.1 Administrator

The administrator oversees platform operations, user access, financial reference data and system-wide risk configurations.

**Functionalities:**

- View the administrative dashboard.
- Monitor registered users and assets under management.
- Create and update user accounts.
- Assign user roles.
- Activate or deactivate accounts.
- Reset user passwords.
- Assign clients to portfolio managers.
- View all investment portfolios.
- Transfer portfolio ownership.
- Create and manage financial assets.
- Update current asset prices.
- Import historical asset and benchmark prices.
- Configure platform-wide risk limits.
- Manage asset categories.
- Configure financial analytics parameters.
- Review system audit logs.
- Enable or disable simulated trading.
- Detect inconsistencies in stored portfolio valuations.
- Export administrative summary reports.

### 5.2 Portfolio Manager

Portfolio managers are responsible for managing the investments of their assigned clients.

**Functionalities:**

- View assigned clients and portfolio summaries.
- Monitor assets under management and investment performance.
- Maintain client investment profiles.
- Record investment objectives, risk profiles and investment horizons.
- Create investment portfolios for assigned clients.
- Execute simulated buy and sell transactions.
- Manage deposits and withdrawals.
- Approve or reject client investment requests.
- Monitor realized and unrealized profit and loss.
- Analyze portfolio asset allocation.
- Record portfolio performance snapshots.
- Evaluate portfolio risk.
- Configure portfolio-specific risk limits.
- Record risk assessments.
- Generate and execute rebalancing proposals.
- Review notifications and financial reports.

### 5.3 Client

Clients can monitor their investments and communicate investment requirements to their assigned portfolio managers.

**Functionalities:**

- View personalized investment dashboards.
- Monitor portfolio value and available cash.
- Review invested capital and investment returns.
- Track individual asset holdings.
- View transaction history.
- Analyze asset allocation and historical performance.
- Review portfolio risk information.
- Submit buy, sell, deposit and withdrawal requests.
- Track the status of submitted requests.
- Cancel eligible pending requests.
- Receive approval, rejection and risk notifications.
- Download portfolio statements and financial reports.
- Manage personal profile and password.

---

## 6. System Architecture

FinVest follows a three-tier architecture with a clear separation between the presentation layer, application layer and data layer.

```mermaid
flowchart TD
    A[Administrator]
    B[Portfolio Manager]
    C[Client]

    A --> D[React and TypeScript Frontend]
    B --> D
    C --> D

    D --> E[REST API - Spring Boot]
    E --> F[Spring Security and JWT]
    F --> G[Controllers]
    G --> H[Business Service Layer]

    H --> I[Portfolio and Trading Services]
    H --> J[Analytics and Risk Services]
    H --> K[User and Request Services]
    H --> L[Reporting and Audit Services]

    I --> M[Spring Data JPA and Hibernate]
    J --> M
    K --> M
    L --> M

    M --> N[(PostgreSQL Database)]
```

### Presentation Layer

The frontend is responsible for user interaction, navigation, form validation, financial visualizations and communication with the backend REST API.

### Application Layer

The Spring Boot backend handles authentication, authorization, business rules, financial calculations, transaction processing, validation and risk management.

### Data Layer

PostgreSQL provides persistent relational storage for users, portfolios, assets, holdings, transactions, historical prices, investment requests and audit records.

Flyway manages database schema migrations, while Hibernate validates the compatibility of database tables and Java entities.

---

## 7. Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, TypeScript, Vite |
| Routing | React Router 7 |
| API Communication | Axios |
| Data Visualization | Chart.js, React Chart.js |
| PDF Generation | jsPDF, jsPDF AutoTable |
| Backend | Java 21, Spring Boot 4.1.1 |
| REST API | Spring Web MVC |
| Authentication | Spring Security, JWT |
| Password Security | BCrypt |
| ORM | Hibernate |
| Data Access | Spring Data JPA |
| Database | PostgreSQL 18 |
| Database Migration | Flyway |
| Build Management | Maven, Maven Wrapper |
| API Documentation | Swagger, OpenAPI |
| Backend Testing | JUnit, Mockito |
| Frontend Validation | TypeScript, ESLint |
| Version Control | Git and GitHub |
| System Modeling | Draw.io |

The backend is configured to target Java 21 and has been successfully run locally using Java 24.

---

## 8. Investment Request Workflow

FinVest implements a structured approval process that separates client investment requests from portfolio manager transaction execution.

```mermaid
flowchart TD
    A[Client submits investment request] --> B[Pending request]
    B --> C[Portfolio manager reviews request]
    C --> D{Decision}

    D -->|Approve| E[Validate transaction]
    E --> F[Execute simulated transaction]
    F --> G[Update holdings and cash]
    G --> H[Recalculate portfolio valuation]
    H --> I[Evaluate portfolio risk]
    I --> J[Notify client and record activity]

    D -->|Reject| K[Record rejection reason]
    K --> L[Notify client]
```

Supported investment request types:

- BUY
- SELL
- DEPOSIT
- WITHDRAW

Approved requests are processed through the relevant transaction services rather than merely updating the request status.

Rejected requests retain the rejection reason and do not execute financial transactions.

---

## 9. Simulated Trading Engine

The simulated trading engine implements the financial business logic required to maintain consistent investment portfolios.

### Buy Transactions

- Verify access to the selected portfolio.
- Retrieve the asset price from the backend.
- Validate the requested quantity.
- Check available portfolio cash.
- Reject transactions exceeding available funds.
- Update existing holdings or create new holdings.
- Recalculate the weighted-average purchase price.
- Deduct the transaction amount from available cash.
- Record the transaction.
- Refresh portfolio valuation.

### Sell Transactions

- Verify ownership of the required asset quantity.
- Prevent selling more units than are available.
- Retrieve the current asset price.
- Calculate realized profit or loss.
- Update or remove the holding.
- Credit the sale proceeds to available cash.
- Record the transaction.
- Refresh portfolio valuation.

The trading engine uses transactional database operations and locking mechanisms to protect financial consistency.

All execution prices are obtained from server-side asset records rather than trusting prices supplied by the frontend.

---

## 10. Financial Calculations and Analytics

FinVest calculates financial metrics using persisted asset prices, holding quantities, purchase prices, cash movements and historical performance records.

Financial calculations are performed through dedicated backend services, including `ValuationService.java`, `AnalyticsService.java` and `FinancialMath.java`.

### 10.1 Holdings Market Value

```
Holdings Value = Sum of (Quantity × Current Asset Price)
```

### 10.2 Total Portfolio Value

```
Portfolio Value = Holdings Value + Available Cash
```

### 10.3 Investment Cost Basis

```
Cost Basis = Sum of (Quantity × Average Purchase Price)
```

### 10.4 Unrealized Profit and Loss

```
Unrealized P&L = Holdings Market Value − Investment Cost Basis
```

Unrealized profit and loss represents the gain or loss on investments that are still held in the portfolio.

Available cash is excluded from this calculation. Holdings with unknown purchase prices are excluded from both the relevant market value and cost basis used for P&L.

### 10.5 Realized Profit and Loss

```
Realized P&L = (Selling Price − Average Purchase Price) × Quantity Sold
```

Realized profit and loss is recorded when an investment is sold.

### 10.6 Unrealized Return Percentage

```
Return (%) = (Unrealized P&L / Investment Cost Basis) × 100
```

### 10.7 Weighted-Average Purchase Price

```
New Average Price =
(Existing Quantity × Existing Average Price
+ Purchased Quantity × Purchase Price)
/
(Existing Quantity + Purchased Quantity)
```

### 10.8 Asset Allocation

```
Asset Weight (%) = (Asset Market Value / Total Portfolio Value) × 100
```

### Example

Consider an investment of 20 shares purchased at an average price of Rs. 2,445 per share.

| Metric | Value |
|---|---:|
| Quantity | 20 |
| Average purchase price | Rs. 2,445 |
| Current asset price | Rs. 2,650 |
| Investment cost | Rs. 48,900 |
| Current holdings value | Rs. 53,000 |
| Unrealized profit | Rs. 4,100 |
| Unrealized return | 8.38% |

If the stored asset price increases to Rs. 3,000, the holdings value becomes Rs. 60,000 and unrealized profit increases to Rs. 11,100.

This illustrates the dynamic financial calculation mechanism implemented in FinVest.

### 10.9 Advanced Financial Analytics

| Metric | Description |
|---|---|
| Period Return | Measures portfolio performance over a selected period |
| Time-Weighted Return | Links period returns while adjusting for external cash flows under a period-end flow assumption |
| Volatility | Measures the variability of portfolio returns |
| Annualized Volatility | Estimates annualized return variability |
| Sharpe Ratio | Measures risk-adjusted return relative to a configured risk-free rate |
| Beta | Measures portfolio sensitivity to benchmark movements |
| Value at Risk (VaR) | Estimates potential downside loss at a specified confidence level |
| Maximum Drawdown | Measures the largest historical peak-to-trough decline |
| Concentration Index | Evaluates investment concentration using the Herfindahl index |
| Effective Holdings | Estimates the effective degree of portfolio diversification |
| Benchmark Comparison | Compares portfolio performance against imported benchmark history |
| Performance Attribution | Measures individual asset contributions to portfolio performance |
| Asset Rankings | Separates percentage returns from monetary profit contributions |

Advanced metrics are calculated only when sufficient input data is available.

FinVest does not generate artificial historical performance to populate missing financial metrics. When the required information is unavailable, the interface communicates the corresponding data requirements.

Historical period attribution assumes current holding quantities were maintained throughout the selected period. This is a documented analytical limitation.

---

## 11. Market Data Management

FinVest supports two distinct market data mechanisms.

### Current Asset Prices

Current asset prices are maintained in the PostgreSQL database and can be updated by authorized users.

When an asset price is updated:

1. The asset's current price is modified.
2. A corresponding dated price record is maintained.
3. Affected portfolio valuations are refreshed.
4. Unrealized profit and loss is recalculated.
5. Risk conditions are reevaluated.
6. An audit record is generated.

### Historical Market Data

Historical asset and benchmark prices can be imported using CSV files.

Supported CSV format:

```csv
ticker,date,close
RELIANCE,2026-09-01,2611.40
TCS,2026-09-01,3450.00
NIFTY50,2026-09-01,24890.10
```

The values above are illustrative examples of the required file format.

Historical imports support performance analysis, benchmark comparisons and asset attribution.

Importing historical prices is separate from updating an asset's current execution price.

> FinVest does not currently integrate an automated NSE or BSE live market data feed. Financial calculations are dynamic, but they operate on the current prices maintained within the application.

---

## 12. Risk Management System

The risk management module helps administrators and portfolio managers identify excessive financial exposure and monitor portfolio risk conditions.

### Risk Management Features

- Portfolio concentration analysis.
- Configurable risk limits.
- Portfolio-specific risk limit overrides.
- Historical volatility analysis.
- Maximum drawdown analysis.
- Historical Value at Risk.
- Risk assessment records.
- Automated risk alerts.
- Risk breach resolution tracking.

### Risk Scoring Model

FinVest implements a configurable application-level risk assessment approach using concentration, volatility and maximum drawdown.

| Risk Component | Weight |
|---|---:|
| Portfolio Concentration | 40% |
| Volatility | 30% |
| Maximum Drawdown | 30% |

The implemented risk score is:

```
Risk Score = 100 × [
    0.40 × min(1, HHI / 0.50)
  + 0.30 × min(1, Volatility / 0.40)
  + 0.30 × min(1, Maximum Drawdown / 0.30)
]
```

When a required metric is unavailable, the remaining component weights are normalized.

| Risk Score | Classification |
|---|---|
| 0–33 | Low Risk |
| 34–66 | Moderate Risk |
| 67–100 | High Risk |

This score is an application-defined educational risk model and is not a certified investment risk rating.

### Automated Risk Evaluation

Portfolios are evaluated following relevant events, including:

- Buy or sell transactions.
- Deposits or withdrawals.
- Asset price updates.
- Risk limit changes.
- Scheduled hourly evaluations.

Duplicate open alerts for the same portfolio and risk metric are prevented through database constraints.

Alerts are automatically resolved when the corresponding risk breach clears.

---

## 13. Portfolio Rebalancing

Portfolio rebalancing allows managers to adjust investment allocations according to predefined portfolio objectives.

```mermaid
flowchart LR
    A[Current Allocation] --> B[Define Target Allocation]
    B --> C[Calculate Allocation Differences]
    C --> D[Generate Trade Proposal]
    D --> E[Manager Review]
    E --> F[Execute Proposed Trades]
    F --> G[Updated Portfolio]
```

The rebalancing module supports:

- Configuring target allocation percentages.
- Comparing current and desired allocations.
- Generating proposed buy and sell transactions.
- Reviewing proposed adjustments.
- Executing approved proposals.
- Discarding unexecuted proposals.
- Recording portfolio changes.

Rebalancing trades are processed within a transactional operation to maintain financial consistency.

---

## 14. Security and Access Control

FinVest implements authentication and authorization at the backend rather than relying exclusively on frontend restrictions.

### Security Mechanisms

| Mechanism | Purpose |
|---|---|
| JWT Authentication | Stateless authentication for protected API requests |
| BCrypt Hashing | Secure storage of user passwords |
| Role-Based Access Control | Restricts functionality according to user roles |
| Object-Level Authorization | Restricts access to specific portfolios and clients |
| Account Status Validation | Prevents deactivated accounts from accessing protected resources |
| Input Validation | Validates incoming API requests |
| Server-Side Trade Pricing | Prevents manipulation of transaction prices |
| Database Constraints | Enforces financial data integrity |
| Audit Logging | Records important administrative and financial actions |
| Environment Variables | Supports external configuration of credentials and secrets |

### Access Restrictions

- Administrators have system-wide administrative access.
- Portfolio managers can access portfolios belonging to their assigned clients.
- Clients can access their own portfolios.
- Unauthorized portfolio access is restricted by backend authorization checks.
- Deactivated accounts are prevented from accessing protected resources.

### Configuration Security

Database passwords and production JWT secrets must be supplied through environment variables.

The application's development-only JWT default and demo credentials must not be used in a public deployment.

---

## 15. Database Design

FinVest uses PostgreSQL as its relational database management system.

Database name:

```
portfomax
```

### Existing Database Entities

- `users`
- `portfolios`
- `assets`
- `holdings`
- `transactions`
- `portfolio_performance`
- `risk_assessments`
- `notifications`

### Extended Database Entities

- `client_manager_assignments`
- `client_profiles`
- `investment_requests`
- `cash_movements`
- `audit_log`
- `asset_prices`
- `benchmarks`
- `benchmark_prices`
- `app_settings`
- `asset_categories`
- `risk_limits`
- `risk_alerts`
- `target_allocations`
- `rebalance_proposals`

### Conceptual Entity Relationships

```mermaid
erDiagram
    USERS ||--o{ PORTFOLIOS : owns
    USERS ||--o{ CLIENT_MANAGER_ASSIGNMENTS : participates
    USERS ||--o{ INVESTMENT_REQUESTS : submits
    USERS ||--o{ NOTIFICATIONS : receives
    PORTFOLIOS ||--o{ HOLDINGS : contains
    ASSETS ||--o{ HOLDINGS : represents
    PORTFOLIOS ||--o{ TRANSACTIONS : records
    PORTFOLIOS ||--o{ CASH_MOVEMENTS : records
    PORTFOLIOS ||--o{ PORTFOLIO_PERFORMANCE : tracks
    PORTFOLIOS ||--o{ RISK_ASSESSMENTS : evaluates
    PORTFOLIOS ||--o{ RISK_ALERTS : generates
    PORTFOLIOS ||--o{ INVESTMENT_REQUESTS : receives
    ASSETS ||--o{ ASSET_PRICES : maintains
    PORTFOLIOS ||--o{ TARGET_ALLOCATIONS : defines
    PORTFOLIOS ||--o{ REBALANCE_PROPOSALS : generates
    BENCHMARKS ||--o{ BENCHMARK_PRICES : maintains
```

### Database Migration Management

Flyway provides version-controlled database schema management.

| Migration | Purpose |
|---|---|
| V1 | Baseline schema and initial sample data |
| V2 | Authentication and user account status |
| V3 | Client profiles and manager assignments |
| V4 | Investment requests, cash movements and audit logging |
| V5 | Historical market data and application settings |
| V6 | Risk limits, alerts and portfolio rebalancing |
| V7 | Financial integrity constraints and indexes |

For an existing compatible `portfomax` database, Flyway recognizes the baseline schema and applies the required subsequent migrations.

For an empty database, the baseline migration initializes the original schema.

Hibernate uses schema validation rather than automatically recreating database tables.

### Database Integrity

The application incorporates:

- Primary and foreign key relationships.
- Unique holding constraints.
- Positive quantity and price validation.
- Non-negative available cash constraints.
- Transaction type restrictions.
- Duplicate risk alert prevention.
- Transactional persistence.

---

## 16. Project Structure

```text
Portfolio-Management-Project/
│
├── backend/
│   ├── .mvn/
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/finvest/backend/
│       │   │   ├── analytics/
│       │   │   ├── common/
│       │   │   ├── config/
│       │   │   ├── domain/
│       │   │   ├── repository/
│       │   │   ├── security/
│       │   │   ├── service/
│       │   │   ├── web/
│       │   │   └── BackendApplication.java
│       │   └── resources/
│       │       ├── application.properties
│       │       └── db/migration/
│       └── test/
│
├── frontend/
│   ├── src/
│   │   ├── api/
│   │   ├── auth/
│   │   ├── components/
│   │   ├── pages/
│   │   │   ├── admin/
│   │   │   ├── client/
│   │   │   ├── manager/
│   │   │   └── shared/
│   │   ├── utils/
│   │   ├── App.tsx
│   │   ├── main.tsx
│   │   └── finvest.css
│   ├── .env.example
│   ├── package.json
│   ├── tsconfig.json
│   └── vite.config.ts
│
├── Diagrams/
├── docs/
│   └── optional-sample-data-fix.sql
├── .github/
├── .gitignore
├── portfolio_management_proposal.pdf
├── portfolio_management_proposal.tex
└── README.md
```

### Backend Design Layers

| Package | Responsibility |
|---|---|
| `domain` | Database entities and domain models |
| `repository` | Database access using Spring Data JPA |
| `service` | Application business logic |
| `web` | REST API controllers and DTOs |
| `security` | Authentication and authorization |
| `analytics` | Financial and statistical calculations |
| `config` | Application configuration and initialization |
| `common` | Shared utilities and exception handling |

---

## 17. Installation and Setup

### Prerequisites

Ensure the following software is installed:

- Java Development Kit 21 or a compatible newer JDK.
- Node.js 24 recommended.
- npm.
- PostgreSQL 18.
- Git.
- Internet connectivity for initial dependency installation.

Maven is available through the included Maven Wrapper.

### Step 1 — Clone the Repository

```bash
git clone https://github.com/simararora-pixel/Portfolio-Management-Project.git
cd Portfolio-Management-Project
```

### Step 2 — Configure PostgreSQL

Create a PostgreSQL database named `portfomax` using pgAdmin or the PostgreSQL command-line utilities.

```sql
CREATE DATABASE portfomax;
```

If the database already exists, do not recreate it.

For an existing database, create a backup before running migrations:

```bash
pg_dump -U postgres -d portfomax -f portfomax_backup.sql
```

### Step 3 — Start the Backend

#### Windows PowerShell

Open a terminal in the project root:

```powershell
cd backend

$env:DB_PASSWORD="YOUR_POSTGRES_PASSWORD"
$env:FINVEST_BOOTSTRAP_PASSWORD="YOUR_INITIAL_LOGIN_PASSWORD"
$env:JWT_SECRET="REPLACE_WITH_A_LONG_RANDOM_SECRET"
$env:SPRING_PROFILES_ACTIVE="demo"

.\mvnw.cmd spring-boot:run
```

Use your actual PostgreSQL password and choose a strong bootstrap password. The JWT secret must contain at least 32 bytes and should be randomly generated.

#### Linux / macOS

```bash
cd backend

export DB_PASSWORD="YOUR_POSTGRES_PASSWORD"
export FINVEST_BOOTSTRAP_PASSWORD="YOUR_INITIAL_LOGIN_PASSWORD"
export JWT_SECRET="REPLACE_WITH_A_LONG_RANDOM_SECRET"
export SPRING_PROFILES_ACTIVE="demo"

./mvnw spring-boot:run
```

The backend runs at:

```
http://localhost:8080
```

Successful startup includes messages indicating that the PostgreSQL connection, Flyway migrations, Hibernate and embedded Tomcat server have initialized.

### Step 4 — Start the Frontend

Open a second terminal in the project root:

```bash
cd frontend
npm install
npm run dev
```

The frontend runs at:

```
http://localhost:5173
```

The Vite development server proxies `/api` requests to the Spring Boot backend running on port `8080`.

Keep both terminals running while using the application.

### Step 5 — Access FinVest

Open the following URL in a browser:

**http://localhost:5173**

---

## 18. Environment Variables

| Variable | Default / Configuration | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/portfomax` | PostgreSQL connection URL |
| `DB_USERNAME` | `postgres` | Database username |
| `DB_PASSWORD` | Supplied by user | Database password |
| `JWT_SECRET` | Development-only default | JWT signing secret |
| `JWT_EXPIRY_MINUTES` | `480` | Authentication token expiry |
| `FINVEST_BOOTSTRAP_PASSWORD` | Supplied by user | Initial password for users without credentials |
| `SPRING_PROFILES_ACTIVE` | Optional `demo` | Enables demo account initialization |
| `CORS_ORIGINS` | `http://localhost:5173` | Allowed frontend origins |
| `PORT` | `8080` | Backend server port |
| `RISK_CRON` | Hourly schedule | Automated risk evaluation frequency |

Never commit actual database credentials, private keys or production secrets to the repository.

---

## 19. Demo Accounts

The optional Spring Boot `demo` profile initializes sample manager and client accounts with funded demonstration portfolios.

| Role | Email |
|---|---|
| Administrator | `manager@portfomax.com` |
| Portfolio Manager | `manager@finvest.demo` |
| Client 1 | `client1@finvest.demo` |
| Client 2 | `client2@finvest.demo` |

The administrator account originates from the existing or baseline database.

For newly initialized demo accounts, use the valid bootstrap password configured during initialization.

Existing account passwords are not automatically overwritten when the bootstrap environment variable is changed.

Demo portfolios are funded using simulated cash, with investments purchased at the asset prices maintained in the database.

Demo initialization does not generate artificial historical market performance.

Demo credentials are intended exclusively for local demonstration environments.

---

## 20. REST API Documentation

FinVest provides RESTful APIs for communication between the frontend and backend.

Interactive Swagger documentation is available while the backend is running:

**http://localhost:8080/swagger-ui.html**

OpenAPI specification:

**http://localhost:8080/v3/api-docs**

### Major API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/login` | Authenticate user |
| GET | `/api/auth/me` | Retrieve current user |
| PUT | `/api/auth/me` | Update profile |
| POST | `/api/auth/password` | Change password |
| GET | `/api/admin/users` | Retrieve managed users |
| GET | `/api/clients` | Retrieve accessible clients |
| GET | `/api/portfolios` | Retrieve accessible portfolios |
| POST | `/api/portfolios` | Create portfolio |
| GET | `/api/portfolios/{id}` | Portfolio details |
| POST | `/api/portfolios/{id}/trades` | Execute simulated trade |
| POST | `/api/portfolios/{id}/cash` | Record cash movement |
| GET | `/api/portfolios/{id}/transactions` | Transaction history |
| GET | `/api/portfolios/{id}/performance` | Portfolio performance |
| POST | `/api/portfolios/{id}/snapshots` | Record performance snapshot |
| GET | `/api/requests` | Retrieve investment requests |
| POST | `/api/requests` | Submit investment request |
| POST | `/api/requests/{id}/approve` | Approve request |
| POST | `/api/requests/{id}/reject` | Reject request |
| POST | `/api/requests/{id}/cancel` | Cancel request |
| GET | `/api/assets` | Retrieve financial assets |
| PUT | `/api/assets/{id}/price` | Update current asset price |
| POST | `/api/admin/market-data/import` | Import historical market data |
| GET | `/api/analytics/portfolios/{id}` | Retrieve portfolio analytics |
| GET | `/api/risk/portfolios/{id}` | Retrieve portfolio risk information |
| GET | `/api/risk/alerts` | Retrieve risk alerts |
| GET | `/api/notifications` | Retrieve notifications |
| GET | `/api/admin/audit` | Retrieve audit logs |

Additional endpoints for administrative settings, portfolio targets, rebalancing, reports and user management are documented in Swagger.

### Authentication

Protected endpoints require an authentication token:

```http
Authorization: Bearer YOUR_JWT_TOKEN
```

### Error Handling

The backend provides structured error responses containing information such as:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Insufficient available cash",
  "path": "/api/portfolios/1/trades",
  "fieldErrors": {}
}
```

The response above illustrates the API error structure.

---

## 21. Reporting and Audit System

FinVest supports financial reporting and accountability through downloadable statements and activity records.

### Financial Reports

- Portfolio statements.
- Holdings reports.
- Transaction history reports.
- Portfolio performance reports.
- Risk assessment reports.
- Administrative summary reports.

Supported export formats include:

- PDF
- CSV

PDF statements are generated through the frontend using jsPDF, while report data is retrieved from the backend.

### Audit Logging

Important system activities are recorded for administrative review.

Examples include:

- User creation and modification.
- Client-manager assignments.
- Asset creation and price updates.
- Simulated investment transactions.
- Investment request decisions.
- Portfolio administration.
- Changes to system settings.

Audit logging supports transparency, traceability and operational accountability.

---

## 22. Testing and Validation

FinVest includes backend unit tests, authorization tests, financial calculation tests and frontend validation tools.

### Backend Tests

Test coverage includes:

- Financial mathematics.
- Trading service business rules.
- Portfolio access authorization.
- Application context and database schema validation.

Run backend tests on Windows:

```powershell
cd backend
.\mvnw.cmd test
```

Linux or macOS:

```bash
cd backend
./mvnw test
```

### Database Integration Testing

Full application context testing requires a separate test database.

```sql
CREATE DATABASE portfomax_test;
```

Configure the test database before running integration tests:

```powershell
$env:FINVEST_IT_DB_URL="jdbc:postgresql://localhost:5432/portfomax_test"
$env:DB_PASSWORD="YOUR_POSTGRES_PASSWORD"
.\mvnw.cmd test
```

The application context test is skipped when the integration-test database URL is not configured.

Do not use the main application database for integration testing.

### Frontend Validation

```bash
cd frontend

npm run typecheck
npm run lint
npm run build
```

### Verified Local Execution

The following have been verified through local application execution:

- Backend compilation and startup.
- PostgreSQL database connectivity.
- Flyway migration validation.
- Hibernate entity and schema initialization.
- Spring Data JPA repository initialization.
- Frontend execution.
- Local frontend-backend integration.

Frontend type checking, linting and production build were also reported as verified during development.

Comprehensive automated integration, concurrency, performance and production security testing remain areas for further validation.

---

## 23. Software Engineering Principles

FinVest incorporates several software engineering principles and architectural practices:

- Separation of concerns.
- Layered application architecture.
- Modular component design.
- Object-oriented programming.
- RESTful API design.
- Dependency injection.
- Repository pattern.
- Service-layer business logic.
- Data Transfer Objects.
- Centralized exception handling.
- Transaction management.
- Role-based authorization.
- Database normalization.
- Version-controlled schema migrations.
- Reusable frontend components.
- Version control using Git.

These practices improve the maintainability, extensibility and organization of the application.

---

## 24. Non-Functional Requirements

| Requirement | Implementation Approach |
|---|---|
| Security | Authentication, authorization, password hashing and input validation |
| Maintainability | Modular frontend and layered backend architecture |
| Reliability | Transactional operations, data validation and database constraints |
| Usability | Dedicated role-based dashboards and financial visualizations |
| Data Integrity | Server-side transaction rules and relational constraints |
| Extensibility | Independent services and REST API modules |
| Accountability | Audit logs and financial transaction records |
| Portability | Cross-platform Java and Node.js development environment |
| Performance | Database indexes and batched portfolio valuation queries |

The architecture supports these requirements, although production-scale performance and security guarantees require further testing.

---

## 25. Software Design Documentation

The repository includes software engineering design artifacts used during the planning and development of FinVest.

These include:

- Use Case Diagram.
- Activity Diagram.
- Data Flow Diagram.
- Swimlane Diagram.
- Original project proposal.

The diagrams are available in the [Diagrams](Diagrams/) directory.

The original project proposal is available here:

[Portfolio Management System — Project Proposal](portfolio_management_proposal.pdf)

These documents describe the planned system requirements, user interactions and business processes.

---

## 26. Project Demonstration

The following sequence demonstrates the integration of the major FinVest modules.

### Administrative Workflow

1. Log in as an administrator.
2. Review the administrative dashboard.
3. Create or inspect manager and client accounts.
4. Assign a client to a portfolio manager.
5. Review the corresponding audit entry.

### Portfolio Management Workflow

1. Log in as a portfolio manager.
2. Select an assigned client.
3. Create or open an investment portfolio.
4. Execute a valid simulated purchase.
5. Attempt a transaction exceeding available cash to demonstrate validation.
6. Review updated holdings, available cash and transaction history.

### Investment Request Workflow

1. Log in as a client.
2. Submit a buy or sell request.
3. Log in as the assigned portfolio manager.
4. Approve or reject the request.
5. Review the resulting transaction or rejection reason.
6. Log in as the client to verify the updated request status and notification.

### Dynamic Profit and Loss Demonstration

1. Open a portfolio containing an existing asset.
2. Record the current holdings value and unrealized profit or loss.
3. Update the corresponding asset price through an authorized account.
4. Reopen or refresh the portfolio.
5. Observe the recalculated holdings value and profit or loss.

### Risk and Reporting Demonstration

1. Open the portfolio Risk Center.
2. Review concentration and risk measurements.
3. Configure a portfolio risk limit.
4. Review the resulting risk alert where applicable.
5. Generate a rebalancing proposal.
6. Download a portfolio statement as a PDF.

---

## 27. Known Sample Data Considerations

The original sample database contains a discrepancy between its stored portfolio valuation and the value calculated from actual holdings and available cash.

Original sample values:

| Metric | Amount |
|---|---:|
| Previously stored portfolio value | Rs. 12,45,000 |
| Calculated holdings value | Rs. 1,54,800 |
| Available cash | Rs. 1,25,000 |
| Recalculated portfolio value | Rs. 2,79,800 |

FinVest detects and reports this inconsistency rather than blindly trusting the previously stored total.

Current portfolio valuation is recalculated from the actual holdings, current asset prices and available cash.

The original historical performance records may also be inconsistent with the initial holdings. The application includes data-quality checks and safeguards around recording new performance snapshots.

An optional correction script is available at:

[docs/optional-sample-data-fix.sql](docs/optional-sample-data-fix.sql)

The script does not execute automatically and should be reviewed and backed up before use.

---

## 28. Current Limitations

FinVest is a functional academic portfolio management platform with the following documented limitations:

- All financial transactions are simulated.
- Automated live stock exchange price integration is not currently available.
- Current execution prices are maintained within the application.
- Historical financial analytics depend on sufficient imported data and recorded performance snapshots.
- Portfolio performance attribution uses simplifying historical holding assumptions.
- Investment quantities are restricted to whole units.
- PDF reports use "Rs" instead of the rupee symbol due to built-in font limitations.
- AI-assisted financial explanations are not currently integrated.
- Multifactor authentication is not implemented.
- Comprehensive concurrency and production-scale load testing require further validation.
- Docker deployment and automated CI/CD are future deployment enhancements.

---

## 29. Future Scope

Potential future enhancements include:

### Market Intelligence

- Automated market data synchronization.
- Live and delayed stock exchange data integration.
- Interactive market watchlists.
- Automated price alerts.
- Advanced asset comparisons.

### Investment Intelligence

- AI-assisted portfolio explanations using locally hosted language models.
- Portfolio stress testing.
- Market crash scenario simulation.
- Investment goal planning.
- Asset correlation analysis.
- Portfolio optimization and efficient frontier analysis.

### Advanced Trading

- Transaction fees and brokerage calculations.
- Additional simulated order types.
- Fractional investment quantities.
- Enhanced duplicate transaction prevention.

### Security and Infrastructure

- Multifactor authentication.
- Enhanced session management.
- API rate limiting.
- Containerized deployment using Docker.
- Continuous integration and deployment pipelines.
- Cloud-hosted infrastructure.
- Application monitoring and automated database backups.

### User Experience

- Automated email notifications.
- Scheduled financial statements.
- Enhanced mobile experience.
- Personalized investment insights.

---

## 30. Project Status

| Module | Status |
|---|---|
| Authentication and Authorization | Implemented |
| Administrator Portal | Implemented |
| Portfolio Manager Portal | Implemented |
| Client Portal | Implemented |
| Portfolio Management | Implemented |
| Simulated Trading | Implemented |
| Cash Management | Implemented |
| Investment Approval Workflow | Implemented |
| Financial Calculations | Implemented |
| Performance Analytics | Implemented — Data Dependent |
| Risk Management | Implemented |
| Portfolio Rebalancing | Implemented |
| Notifications | Implemented |
| Financial Reporting | Implemented |
| Audit Logging | Implemented |
| Database Migrations | Implemented and Validated Locally |
| Historical Market Data Import | Implemented |
| Automated Live Market Data | Future Enhancement |
| AI Integration | Future Enhancement |
| Cloud Deployment | Future Enhancement |
| Local Application Execution | Verified |

---

## 31. Troubleshooting

### Port 8080 Already in Use

If the backend reports that port `8080` is occupied, identify the running process:

```powershell
netstat -ano | findstr :8080
```

Then inspect the process using its PID:

```powershell
Get-Process -Id PROCESS_ID
```

If the existing process is already the functioning FinVest backend, another backend instance is not required.

Stop a process only after confirming its identity and that it is safe to terminate.

### PostgreSQL Connection Failure

Verify that:

- PostgreSQL is running.
- The `portfomax` database exists.
- The configured database username is correct.
- The database password environment variable is set.
- PostgreSQL is accessible on the configured port.

### Frontend Cannot Connect to Backend

Verify that:

- The backend is running on port `8080`.
- The frontend is running on port `5173`.
- The Vite API proxy configuration is correct.

### Login Failure

Verify that:

- The correct account email is being used.
- The account is active.
- The correct initialized password is being used.
- The optional demo profile has been enabled if demo accounts are required.

---

## 32. Conclusion

FinVest demonstrates the practical application of software engineering principles in the financial technology domain.

By combining role-based access control, simulated trading, financial analytics, portfolio management, risk assessment, investment approval workflows and relational database management, the system provides an integrated environment for managing and evaluating investment portfolios.

The project emphasizes secure architecture, modular development, financial data integrity, transparent decision-making and maintainable full-stack implementation.

FinVest establishes a functional foundation that can be extended with automated market intelligence, advanced portfolio optimization, AI-assisted financial analysis and cloud-based deployment.

---

## Repository

**Project:** FinVest — Enterprise Portfolio Management System

**Category:** Software Engineering / Financial Technology

**Architecture:** Three-Tier Full-Stack Application

**Repository:** [Portfolio Management Project](https://github.com/simararora-pixel/Portfolio-Management-Project)

---

**Developed as an academic Software Engineering project to demonstrate the integration of modern web technologies, financial business logic, database engineering and secure software development.**

*FinVest — Portfolio Management, Financial Intelligence and Risk Monitoring.*
