# OmniStock

Multi-Outlet F&B Inventory & Cost Control System — a backend API for managing inventory, procurement, and recipe costing across restaurant outlets.

## Features

### Authentication & Security
- RS256 JWT-based authentication with access/refresh token rotation
- Role-based access control (RBAC): `ADMIN`, `PURCHASING_MANAGER`, `OUTLET_MANAGER`, `CHEF`, `STAFF`, `COST_CONTROL`, `FINANCE`
- Outlet-scoped data access via Hibernate filters — users only see their assigned outlets' data
- Token blacklisting on logout, brute-force rate limiting, CORS configuration
- RSA key pair per environment (fail-fast on missing keys in production)

### Inventory Management
- Item master CRUD with categories (`RAW_MATERIAL`, `FINISHED_GOODS`, `PACKAGING`, etc.), codes, base units
- Unit of measurement conversion system (e.g., kg ↔ g, liter ↔ ml) with precision config
- Double-entry stock movement ledger: `STOCK_IN`, `STOCK_OUT`, `WASTE`, `TRANSFER`, `ADJUSTMENT`, `OPNAME`
- Negative stock prevention with pessimistic locking (`SELECT FOR UPDATE`)
- Stock opname (physical count) workflow: draft → count → submit → approve → adjustment auto-created
- Inter-outlet stock transfer: create → dispatch (source stock deducted) → receive (destination stock added) → cancel support
- Low stock alerts with configurable par levels (min/max per item per outlet), acknowledge & resolve workflow
- Variance analysis — top variance items across opname sessions

### Procurement
- Supplier management with contact details, lead time, payment terms, item-supplier price mapping
- Price history tracking — automatic recording on goods receipt when actual cost differs from agreed price
- Purchase request workflow: draft → submit → approve (auto-generates PO) / reject with reason
- Direct purchase order creation (without PR) with supplier price lookup
- PO lifecycle: DRAFT → ISSUED → PARTIALLY_RECEIVED → FULLY_RECEIVED
- Goods receipt with automatic stock-in via event-driven architecture (`GoodsReceivedEvent`)
- Business number generation (`PO-YYYYMMDD-XXXX`, `GR-YYYYMMDD-XXXX`, `PR-YYYYMMDD-XXXX`, `TRF-YYYYMMDD-XXXX`) with Redis-backed persistent sequences

### Cost Control
- Recipe management with ingredient line items, categories, selling price, yield quantity
- Recipe costing with unit conversion — ingredients automatically converted to base unit before cost calculation
- Recommended selling price calculator based on target food cost percentage
- Manual sales entry for demo POS boundary
- Theoretical vs actual food cost analysis
- COGS (Cost of Goods Sold) reporting: `COGS = Beginning Inventory + Purchases − Ending Inventory`
- Inventory valuation at any point in time
- Dashboard KPIs: daily food cost trend, top wasted items, purchase trends, outlet comparison ranking

### Data Integrity & Operations
- PESSIMISTIC_WRITE locking on stock movements to prevent race conditions
- Redis-cached stock balances with immediate invalidation on write
- Flyway-managed database migrations (V1–V12+)
- Audit trail on all write operations (CREATE, UPDATE, DELETE, STOCK_IN, STOCK_OUT, TRANSFER, etc.)
- Global exception handling with proper HTTP status codes (400, 403, 404, 409, 500)

### API Design
- 97 REST endpoints across 19 controllers, 4 modules
- Pagination on all list endpoints (`page`, `size`, `sort` query params)
- Jakarta Bean Validation on all request DTOs (nested validation on line items)
- Springdoc OpenAPI 3.0 with Swagger UI
- Consistent camelCase JSON responses from Java records

## Tech Stack

- Java 21 with virtual threads
- Spring Boot 4.0.6 (Jakarta EE 11)
- Spring Modulith 2.0.6 (modular monolith)
- PostgreSQL 16 + Redis 7.4
- JJWT 0.13.0 (RS256 JWT)
- MapStruct 1.6.3
- Springdoc OpenAPI 3.0.3
- Flyway 12.x
- Docker (multi-stage build)

## Setup

### Prerequisites

- Java 21 (Eclipse Temurin recommended)
- Maven 3.9+
- Docker & Docker Compose (for containerized deployment)

### Quick Start (Docker)

```bash
# Build and start the full stack (app + PostgreSQL + Redis)
docker compose up -d --build
```

The application starts on `http://localhost:8080`.

### Quick Start (Local)

```bash
# Start PostgreSQL and Redis
docker compose up -d postgres redis

# Run the application
mvn spring-boot:run
```

The application starts on `http://localhost:8080`.

## API Documentation

Swagger UI is available at: `http://localhost:8080/swagger-ui.html`

OpenAPI spec: `http://localhost:8080/api-docs`

## Default Credentials

Create an admin user via the signup endpoint:

```bash
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@omnistock.com", "password": "admin123", "fullName": "Admin User"}'
```

Then login:

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "admin@omnistock.com", "password": "admin123"}'
```

Use the returned access token in subsequent requests:

```bash
curl http://localhost:8080/api/inventory/items \
  -H "Authorization: Bearer <access_token>"
```

## Production Deployment

### Required Environment Variables

| Variable | Description |
|---|---|
| `JWT_PRIVATE_KEY` | Base64-encoded RSA private key for JWT signing |
| `JWT_PUBLIC_KEY` | Base64-encoded RSA public key for JWT verification |
| `JWT_REFRESH_PRIVATE_KEY` | Base64-encoded RSA private key for refresh token signing |
| `JWT_REFRESH_PUBLIC_KEY` | Base64-encoded RSA public key for refresh token verification |
| `POSTGRES_PASSWORD` | PostgreSQL database password |
| `REDIS_PASSWORD` | Redis password (if auth is enabled) |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed origins (e.g., `https://app.example.com`) |
| `SPRING_PROFILES_ACTIVE` | `prod` for production mode |

Generate RSA key pairs:
```bash
# Access token keys
openssl genpkey -algorithm RSA -out private_key.pem -pkeyopt rsa_keygen_bits:2048
openssl rsa -pubout -in private_key.pem -out public_key.pem

# Refresh token keys
openssl genpkey -algorithm RSA -out refresh_private_key.pem -pkeyopt rsa_keygen_bits:2048
openssl rsa -pubout -in refresh_private_key.pem -out refresh_public_key.pem
```

Deploy:
```bash
# Set required environment variables
export JWT_PRIVATE_KEY=$(cat private_key.pem | base64 -w0)
export JWT_PUBLIC_KEY=$(cat public_key.pem | base64 -w0)
export JWT_REFRESH_PRIVATE_KEY=$(cat refresh_private_key.pem | base64 -w0)
export JWT_REFRESH_PUBLIC_KEY=$(cat refresh_public_key.pem | base64 -w0)
export POSTGRES_PASSWORD=your-secure-password

# Build and deploy
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

## Project Structure

```
src/main/java/com/omnistock/
├── shared/                # Auth, RBAC, outlet scoping, audit, business number generator
│   ├── api/               # AuthController, OutletController, UserManagementController
│   ├── domain/            # User, Outlet, Role, AuditRecord entities
│   ├── dto/               # Request/response DTOs
│   ├── event/             # Cross-module domain events (GoodsReceivedEvent)
│   ├── exception/         # Custom exceptions
│   ├── repository/        # User, Outlet, Audit repositories
│   ├── security/          # JWT provider, auth/token/outlet filters, rate limiter
│   └── service/           # Auth, user management, query interfaces
├── inventory/             # Item master, stock ledger, opname, transfers, low stock, variance
│   ├── api/               # ItemController, StockMovementController, OpnameController, etc.
│   ├── domain/            # Item, StockMovement, StockTransfer, OpnameSession, etc.
│   ├── dto/               # Request/response DTOs
│   ├── event/             # StockChangedEvent
│   ├── listener/          # InventoryEventListener (GoodsReceivedEvent → STOCK_IN)
│   ├── mapper/            # MapStruct mappers
│   ├── repository/        # JPA repositories
│   └── service/           # Business logic services
├── procurement/           # Suppliers, purchase requests, purchase orders, goods receipts
│   ├── api/               # SupplierController, PurchaseRequestController, PurchaseOrderController, GoodsReceiptController
│   ├── domain/            # Supplier, PurchaseRequest, PurchaseOrder, GoodsReceipt, etc.
│   ├── dto/               # Request/response DTOs
│   ├── mapper/            # MapStruct mappers
│   ├── repository/        # JPA repositories
│   └── service/           # Business logic services
└── costcontrol/           # Recipes, costing, sales entry, dashboard, COGS analysis
    ├── api/               # RecipeController, SalesEntryController, DashboardController, CostAnalysisController
    ├── domain/            # Recipe, SalesEntry, RecipeCost entities
    ├── dto/               # Request/response DTOs
    ├── listener/          # RecipeCostInvalidationListener (GoodsReceivedEvent → cache invalidation)
    ├── mapper/            # MapStruct mappers
    ├── repository/        # JPA repositories
    └── service/           # Business logic services
```

## Testing

### Test Suite (45 tests, 10 files)

```bash
# Run all tests (excluding known ModuleVerificationTest architecture issue)
mvn test -Dtest='!com.omnistock.ModuleVerificationTest'

# Run specific test categories
mvn test -Dtest='com.omnistock.DtoValidationTest'               # DTO validation hardening (7 tests)
mvn test -Dtest='com.omnistock.procurement.*Test'               # Procurement module tests
mvn test -Dtest='com.omnistock.inventory.*Test'                 # Inventory module tests
mvn test -Dtest='com.omnistock.shared.*Test'                   # Shared module tests
mvn test -Dtest='com.omnistock.costcontrol.*Test'              # Cost control tests
```

### Test Coverage by Domain

| Domain | Test File | Tests | Covers |
|---|---|---|---|
| DTO Validation | `DtoValidationTest.java` | 7 | Stock movement, transfer, item, supplier, goods receipt, purchase request, recipe validation |
| Stock Movements | `StockMovementRecordingTest.java` | 5 | Movement recording, balance check, history, unit cost enforcement |
| Negative Stock | `NegativeStockPreventionTest.java` | 4 | Balance enforcement: exceeding, exact, below, waste |
| Concurrency | `ConcurrentStockMovementTest.java` | 2 | Concurrent stock-in accuracy, optimistic locking |
| Transfers | `TransferWorkflowTest.java` | 1 | Full lifecycle: create → dispatch → receive |
| Goods Receipts | `GoodsReceiptStockInTest.java` | 1 | GR → STOCK_IN event flow with repository assertions |
| Recipe Costing | `RecipeCostingAccuracyTest.java` | 6 | Unit conversion (kg→g), precision edge, zero-cost, yield-adjusted |
| Business Numbers | `BusinessNumberGeneratorTest.java` | 8 | Format, sequence, prefix isolation, overflow, TTL, concurrency |
| RBAC | `RbacTest.java` | 9 | Role-based access denial (STAFF/CHEF→403), ADMIN→200, unauthenticated |
| Auth | `AuthIntegrationTest.java` | 2 | Signup + login flow, token refresh |

## Pagination

All list endpoints return `Page<T>` with standard Spring Data pagination query parameters:

```
GET /api/inventory/items?page=0&size=20&sort=createdAt,desc
GET /api/suppliers?page=0&size=20&sort=name,asc
GET /api/costcontrol/recipes?outletId=<id>&page=0&size=10
```

Response format:
```json
{
  "content": [ ... ],
  "pageable": { "page": 0, "size": 20, "sort": "createdAt,DESC" },
  "totalElements": 150,
  "totalPages": 8,
  "number": 0,
  "size": 20
}
```

Default: `page=0`, `size=20`, `sort=createdAt,desc`.

## Architecture

### Modules & Dependencies

Spring Modulith modular monolith with 4 modules:

```
shared ──────────────────────────────────────────
 ↑       ↑                                          ↑
 │   inventory ──────┐                              │
 │    ↑               ↓                              │
 │    │           procurement ────┐                   │
 │    │            ↑              ↓                   │
 │    └── costcontrol ◄───────────┘                  │
 └───────────────────────────────────────────────────┘
```

- **Shared** — Foundation: auth, RBAC, outlet scoping, audit, business number generator
- **Inventory** — Core stock ledger, depends on Shared only
- **Procurement** — Supplier→PR→PO→GR workflow, depends on Inventory
- **Cost Control** — Recipes, costing, dashboard, depends on Inventory (and potentially Procurement)

### Event-Driven Flows

| Event | Publisher | Listener | Effect |
|---|---|---|---|
| `GoodsReceivedEvent` | `GoodsReceiptService` (procurement) | `InventoryEventListener` (inventory) | Creates `STOCK_IN` movement |
| `GoodsReceivedEvent` | `GoodsReceiptService` (procurement) | `RecipeCostInvalidationListener` (costcontrol) | Invalidates recipe cost cache |
| `StockChangedEvent` | `StockMovementService` (inventory) | (future) | Real-time low stock alert generation |

### Roles & Permissions

| Role | Scope |
|---|---|
| `ADMIN` | Full access: user management, outlet creation, system configuration |
| `PURCHASING_MANAGER` | Procurement: suppliers, PR approval, PO creation/issuance, goods receipt |
| `OUTLET_MANAGER` | Outlet operations: stock movements, transfers, opname, PR creation |
| `CHEF` | Kitchen: recipe management, sales entry, PR creation |
| `COST_CONTROL` | Read-only: dashboards, costing reports, variance analysis |
| `FINANCE` | Read-only: COGS, inventory valuation, supplier costs |
| `STAFF` | Minimal: stock recording, item lookup |
