# Roadmap: OmniStock

**Defined:** 2026-05-20
**Project:** Multi-outlet F&B Inventory & Cost Control Backend API
**Mode:** Vertical MVP — each phase delivers end-to-end user capability

---

## Overview

**5 phases** | **72 requirements** | **Java 21 + Spring Boot 4.0 + Spring Modulith 2.0**

| Phase | Name | Goal | Requirements | Success Criteria |
|-------|------|------|--------------|------------------|
| 1 | Foundation | Auth, shared domain, module boundaries enforced | OUTL, AUTH, RBAC, AUDT (16) | Users can log in, outlets exist, module verification passes |
| 2 | Inventory | Complete inventory tracking with UoM engine | ITEM, STCK, LOW, VRNC (20) | Full stock lifecycle works, opname produces variance |
| 3 | Procurement | PR→PO→receipt workflow with supplier management | SUPP, PURQ, PO, RECV (15) | Outlet can request, purchasing can approve, goods receipt updates stock |
| 4 | Cost Control | Recipe costing, theoretical vs actual, dashboard API | RCPE, THAC, RPT (15) | Food cost % calculated, dashboard returns KPIs |
| 5 | Polish | Security hardening, performance, production readiness | None (quality gate) | System is demo-ready and portfolio-quality |

---

## Phase Details

### Phase 1: Foundation (Shared Infrastructure + Auth + Outlet Management)

**Goal:** Establish secure, outlet-scoped foundation with Spring Modulith boundaries enforced before any business logic exists.

**Mode:** mvp

**Requirements:**
- Multi-Outlet Structure: OUTL-01, OUTL-02, OUTL-03, OUTL-04
- Authentication: AUTH-01, AUTH-02, AUTH-03, AUTH-04, AUTH-05
- Role-Based Access Control: RBAC-01, RBAC-02, RBAC-03, RBAC-04, RBAC-05, RBAC-06, RBAC-07, RBAC-08
- Audit Trail: AUDT-01, AUDT-02, AUDT-03, AUDT-04

**Success Criteria:**
1. User can sign up, log in, receive JWT access+refresh tokens, and log out with token invalidation
2. Admin can create outlets (RESTAURANT, CENTRAL_KITCHEN, WAREHOUSE, HEAD_OFFICE) and assign users to outlets
3. User with `ROLE_CHEF` scoped to Outlet A cannot access Outlet B data (403 Forbidden)
4. Spring Modulith module verification test passes — cross-module dependencies are blocked
5. Event Publication Registry is configured and persists events for retry

**Key Deliverables:**
- Spring Boot 4.0.6 + Spring Modulith 2.0.6 project scaffold with 3 business modules (inventory, procurement, costcontrol) + shared
- PostgreSQL 16 + Redis 7.4 via Docker Compose
- JWT auth with access token (15 min) + refresh token with rotation, token_version in Redis for revocation
- Outlet, User, Role, Audit entities in shared module
- Hibernate @Filter for automatic outlet scoping on all outlet-scoped queries
- Flyway migrations for shared schema
- MapStruct configured for DTO mapping
- Springdoc OpenAPI 3.0.3 with API documentation
- Health/actuator endpoints

**Plans:** 4 plans

Plans:
- [x] 01-01-PLAN.md — Project scaffold: Maven, Docker Compose, Spring Modulith module structure, application config
- [x] 01-02-PLAN.md — Shared domain: entities (Outlet, User, Role, AuditRecord), Flyway V1, repositories, DTOs, MapStruct
- [x] 01-03-PLAN.md — JWT auth: signup, login, refresh, logout, Spring Security filter chain, Redis token revocation
- [x] 01-04-PLAN.md — Outlet management + RBAC: outlet CRUD, user management, Hibernate @Filter, method security, exception handling

---

### Phase 2: Inventory Module (Complete)

**Goal:** Complete inventory tracking with item master, UoM conversion, all 6 stock movement types, opname workflow, and variance analysis.

**Mode:** mvp

**Requirements:**
- Item Master & UoM: ITEM-01, ITEM-02, ITEM-03, ITEM-04, ITEM-05
- Stock Movements: STCK-01, STCK-02, STCK-03, STCK-04, STCK-05, STCK-06, STCK-07, STCK-08
- Low Stock & Par Levels: LOW-01, LOW-02, LOW-03
- Inventory Variance Analysis: VRNC-01, VRNC-02, VRNC-03, VRNC-04

**Success Criteria:**
1. Admin can create items with purchase/count/recipe units and conversion factors — recipe costing uses correct unit costs
2. User can record all 6 stock movement types — current balance is computed from immutable ledger (not mutable quantity)
3. Stock opname workflow produces variance report showing items with largest discrepancies by value
4. Stock transfer between outlets shows "in-transit" state before receiving outlet confirms
5. Low stock alert API returns items below reorder point with suggested reorder quantities

**Key Deliverables:**
- Item entity with UoM conversion engine (purchase unit → count unit → recipe unit)
- ItemSupplier mapping with supplier-specific prices and purchase units
- StockMovement entity (immutable INSERT-only ledger)
- Stock balance computed as SUM of movements, cached in Redis with event-driven invalidation
- All 6 movement types: STOCK_IN, STOCK_OUT, TRANSFER, ADJUSTMENT, OPNAME, WASTE
- Stock opname workflow with variance recording (theoretical vs actual)
- Transfer with in-transit state (pending source → confirmed destination)
- Low stock alerts based on min/max levels
- Inventory API endpoints (CRUD for items, movements, opname)
- Inventory module publishes StockChanged events for consumption by Procurement/CostControl

**Plans:** 4 plans

Plans:
- [x] 02-01-PLAN.md — Item master + UoM conversion engine: Item/ItemUnit/UnitConversion entities, Flyway V2, CRUD API, conversion service
- [x] 02-02-PLAN.md — Stock movement ledger + balance: StockMovement entity (immutable), Flyway V3, Redis-cached balance, StockChangedEvent, 5 movement types
- [x] 02-03-PLAN.md — Stock opname workflow + variance: OpnameSession/OpnameItem entities, Flyway V4, DRAFT→SUBMITTED→APPROVED→ADJUSTED workflow, variance report
- [x] 02-04-PLAN.md — Stock transfer + low stock alerts: StockTransfer with in-transit state, Flyway V5, ItemParLevel, LowStockAlert, transfer workflow

---

### Phase 3: Procurement Module (Complete)

**Goal:** Complete procurement workflow from purchase request through PO generation to goods receipt, with supplier management and price history.

**Mode:** mvp

**Requirements:**
- Supplier Management: SUPP-01, SUPP-02, SUPP-03
- Purchase Request & Approval: PURQ-01, PURQ-02, PURQ-03, PURQ-04
- Purchase Order: PO-01, PO-02, PO-03, PO-04
- Goods Receipt: RECV-01, RECV-02, RECV-03, RECV-04

**Success Criteria:**
1. Outlet Manager can create purchase request — Purchasing Manager can approve/reject with reason
2. Approved PR converts to PO — PO status tracks issued → partially received → fully received
3. Goods receipt against PO captures actual quantity and actual cost (may differ from PO)
4. Goods receipt automatically triggers STOCK_IN movement in Inventory module via domain event
5. Supplier item prices track historical changes — system shows price history per supplier-item pair

**Key Deliverables:**
- Supplier entity with contact, lead time, payment terms
- ItemSupplier entity linking items to suppliers with price and purchase unit
- SupplierPriceHistory tracking price changes over time
- PurchaseRequest entity with status workflow (draft → submitted → approved/rejected)
- PurchaseOrder entity with status workflow (draft → issued → partially received → fully received)
- POLineItem with ordered qty, received qty, unit price
- GoodsReceipt entity linking to PO with actual qty and actual cost
- Procurement module publishes GoodsReceived event — Inventory module listens and creates STOCK_IN
- Procurement API endpoints (suppliers, PRs, POs, goods receipt)
- Multi-step approval workflow (outlet manager → purchasing manager)

**Plans:** 4 plans

Plans:
- [x] 03-01-PLAN.md — Supplier management + item-supplier mapping + price history + GoodsReceivedEvent
- [x] 03-02-PLAN.md — Purchase request + approval workflow (draft → submitted → approved/rejected)
- [x] 03-03-PLAN.md — Purchase order + PR-to-PO conversion + receipt-tracking status
- [x] 03-04-PLAN.md — Goods receipt + cross-module event + PO status auto-update

---

### Phase 4: Cost Control Module

**Goal:** Recipe definition and costing, theoretical vs actual food cost comparison, variance analysis, and cost control dashboard API.

**Mode:** mvp

**Requirements:**
- Recipe & Costing: RCPE-01, RCPE-02, RCPE-03, RCPE-04, RCPE-05, RCPE-06, RCPE-07
- Theoretical vs Actual: THAC-01, THAC-02, THAC-03, THAC-04
- Cost Control & Reporting: RPT-01, RPT-02, RPT-03, RPT-04

**Success Criteria:**
1. Chef can define recipe with ingredient lines using recipe units — system calculates food cost % and margin
2. Recipe costing uses UoM conversion and weighted average cost — menu price recommendation works
3. Theoretical vs actual food cost report shows variance — positive variance indicates waste/theft
4. Cost control dashboard API returns daily food cost, top wasted items, outlet cost comparison, purchase trends
5. Outlet cost comparison report ranks outlets by food cost % — identifies which outlets control costs best

**Key Deliverables:**
- Recipe entity with header (name, category, selling price, yield) and lines (ingredient, qty, unit)
- Recipe costing engine using UoM conversion + weighted average cost + yield percentage
- FoodCostPercentage and Margin calculations
- RecommendedSellingPrice based on target food cost %
- Recipe cost recalculation triggered by purchase price changes (via event-driven invalidation)
- Manual sales entry endpoint for demo purposes (POS integration boundary)
- TheoreticalFoodCost = sum(recipe cost × units sold)
- ActualFoodCost = COGS (beginning inventory + purchases - ending inventory)
- CostVariance = theoretical - actual
- Inventory variance analysis consuming opname data
- Cost control dashboard API aggregating daily food cost, top waste, outlet comparison, purchase trends
- Outlet-level cost comparison report
- Recipe cost caching in Redis with event-driven invalidation
- Cost control API endpoints (recipes, costing, theoretical vs actual, dashboard)

**Plans:** 4 plans

Plans:
- [x] 04-01-PLAN.md — Recipe domain entities, Flyway V10, shared query interfaces, Recipe CRUD + SalesEntry API
- [x] 04-02-PLAN.md — Recipe costing engine, Redis caching, event-driven cache invalidation, cost API
- [x] 04-03-PLAN.md — Theoretical vs actual analysis, COGS report, variance calculation, recipe audit logging
- [x] 04-04-PLAN.md — Dashboard API (daily food cost, top waste, outlet comparison, purchase trends), inventory valuation

---

### Phase 5: Polish & Production Readiness

**Goal:** Security hardening, performance optimization, comprehensive testing, and production-ready Docker build.

**Mode:** mvp

**Requirements:**
- None (quality gate phase — focuses on non-functional requirements)

**Success Criteria:**
1. JWT uses RS256 asymmetric signing (not shared secret) — refresh token rotation works correctly
2. Rate limiting prevents brute-force auth attempts — CORS configured for API access
3. Testcontainers integration tests cover all modules — module verification test runs in CI
4. Multi-stage Docker build produces production image under 300MB — containers start in under 10 seconds
5. Event publication cleanup scheduled task runs without accumulating stale events
6. API documentation (Springdoc) is complete and accurate — all endpoints documented
7. Performance benchmarks show stock queries and recipe costing complete in under 100ms for 1000 records

**Key Deliverables:**
- RS256 JWT signing with keypair rotation
- Rate limiting on auth endpoints (Spring Cloud Gateway or custom filter)
- CORS configuration for API access
- Testcontainers integration tests for all modules (PostgreSQL, Redis)
- Multi-stage Docker build (Eclipse Temurin JRE mini, layer optimization)
- Springdoc OpenAPI review — ensure all endpoints are documented
- Event publication cleanup scheduled task (removes completed events older than 7 days)
- Performance benchmarks for stock queries and recipe costing
- Security audit: SQL injection, XSS, CSRF, mass assignment prevention
- Production-ready application.yml (profiles: dev, prod)
- Docker Compose production override
- README with setup and run instructions

**Plans:** 4 plans

Plans:
- [ ] 05-01-PLAN.md — JWT RS256 migration, refresh token rotation, production keypair config
- [ ] 05-02-PLAN.md — Rate limiting on auth endpoints, CORS configuration
- [ ] 05-03-PLAN.md — Testcontainers integration tests for all modules (auth, inventory, procurement, cost control)
- [ ] 05-04-PLAN.md — Multi-stage Dockerfile, event cleanup scheduler, Springdoc review, README, docker-compose prod

---

## Traceability

All 72 v1 requirements are mapped to exactly one phase.

| Phase | Requirements | Count |
|-------|-------------|-------|
| 1 | OUTL-01~04, AUTH-01~05, RBAC-01~08, AUDT-01~04 | 16 |
| 2 | ITEM-01~05, STCK-01~08, LOW-01~03, VRNC-01~04 | 20 |
| 3 | SUPP-01~03, PURQ-01~04, PO-01~04, RECV-01~04 | 15 |
| 4 | RCPE-01~07, THAC-01~04, RPT-01~04 | 15 |
| 5 | (quality gate) | 0 |

**Total:** 72 requirements mapped to phases | 100% coverage

---

## Risk Notes

**Critical Path Risks:**
1. **Spring Modulith 2.0.6 + Boot 4.0.6 compatibility** — newer Modulith 2.0.x line, edge cases may exist. Mitigation: Phase 1 immediately runs module verification and event publication registry tests. Fallback: ArchUnit with manual package structure.
2. **UoM conversion engine complexity** — deceptively complex domain problem. Mitigation: Phase 2 research spike on conversion graph pattern. Design conversion factors as database entities (not hardcoded).
3. **Hibernate @Filter + Spring Security integration** — outlet scoping must be automatic. Mitigation: Phase 1 proven reference implementation. Integration tests verify cross-outlet isolation.

**By-Phase Risks:**
- **Phase 1:** Event Publication Registry configuration errors cause event loss. Test: publish event, verify persisted, simulate listener failure, verify retry.
- **Phase 2:** Stock ledger mutation destroys audit trail. Test: verify UPDATE on StockMovement is blocked via entity immutability or JPA audit.
- **Phase 3:** Goods receipt doesn't trigger stock-in. Test: integration test verifies GoodsReceived event → STOCK_IN created.
- **Phase 4:** Recipe cost uses stale prices. Test: purchase price change triggers recipe cost recalculation via event invalidation.
- **Phase 5:** Production Docker image too large. Test: multi-stage build target JRE mini, verify image size under 300MB.

---

## Milestone Definition

**v1 Milestone** = Phases 1-5 complete — all functional requirements delivered, system is demo-ready and portfolio-quality.

**v1 Success Criteria:**
- All 72 requirements implemented and verified
- Testcontainers integration test coverage > 80%
- API documentation complete and accessible via Swagger UI
- Docker Compose brings up full stack (app, PostgreSQL, Redis)
- Demo script walks through: login → create item → stock-in → create recipe → cost recipe → dashboard KPIs

---

*Roadmap created: 2026-05-20*
*Last updated: 2026-05-20 after initial creation*
