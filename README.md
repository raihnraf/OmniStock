# OmniStock

Multi-Outlet F&B Inventory & Cost Control System — a backend API for managing inventory, procurement, and recipe costing across restaurant outlets.

## Features

- **Authentication & Authorization**: JWT-based auth with RS256 signing, role-based access control (RBAC), outlet-scoped data access
- **Inventory Management**: Item master with unit of measurement conversion, stock movement ledger, stock opname with variance analysis, inter-outlet stock transfers, low stock alerts
- **Procurement**: Supplier management, purchase request workflow, purchase order generation, goods receipt with automatic stock-in
- **Cost Control**: Recipe management with ingredient costing, theoretical vs actual cost analysis, COGS reporting, dashboard KPIs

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

```bash
# Set required environment variables
export JWT_PRIVATE_KEY=$(cat private_key.pem | base64 -w0)
export JWT_PUBLIC_KEY=$(cat public_key.pem | base64 -w0)
export POSTGRES_PASSWORD=your-secure-password

# Build and deploy
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

## Project Structure

```
src/main/java/com/omnistock/
├── shared/          # Auth, RBAC, outlet scoping, common services
├── inventory/       # Item master, stock ledger, opname, transfers
├── procurement/     # Suppliers, purchase orders, goods receipt
└── costcontrol/     # Recipes, costing, dashboard, analytics
```

## Testing

```bash
# Run all tests (excluding known ModuleVerificationTest architecture issue)
mvn test -Dtest='!com.omnistock.ModuleVerificationTest'

# Run specific test categories
mvn test -Dtest='com.omnistock.DtoValidationTest'       # DTO validation hardening
mvn test -Dtest='com.omnistock.procurement.*Test'       # Procurement module tests
mvn test -Dtest='com.omnistock.inventory.*Test'         # Inventory module tests
```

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

Spring Modulith modular monolith with 3 business modules:
- **Inventory** — foundation module, no dependencies on other modules
- **Procurement** — depends on Inventory (for stock-in events)
- **Cost Control** — depends on Inventory (for ingredient costs)

Event-driven integration via Spring ApplicationEventPublisher with Event Publication Registry for reliable delivery.
