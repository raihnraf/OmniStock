# Project Research Summary

**Project:** OmniStock
**Domain:** Multi-outlet F&B Inventory & Cost Control Backend API
**Researched:** 2026-05-20
**Confidence:** MEDIUM-HIGH

## Executive Summary

OmniStock is a multi-outlet F&B inventory and cost control backend API for PT Omotesando, a multi-outlet F&B operator with a central kitchen. Industry-standard F&B platforms (MarketMan, MarginEdge, Restaurant365) converge on the same core value proposition: accurate, timely food cost visibility through inventory tracking, recipe costing, and procurement management. The recommended approach is a Spring Boot 4.0 modular monolith using Spring Modulith 2.0 to enforce strict module boundaries between three business domains -- Inventory, Cost Control, and Procurement -- communicating via domain events and named-interface APIs over a shared infrastructure layer.

The primary architectural risk is the event-transaction mismatch inherent in Spring Modulith's cross-module communication: events published inside transactions can be lost on listener failure, while post-commit events create eventual consistency gaps. This is mitigated by Spring Modulith's Event Publication Registry (JPA-backed), which must be configured from day one. The primary domain risk is F&B's unit-of-measure conversion problem: ingredients are purchased in cases, counted in pieces, and used in recipes in grams. Without a first-class conversion engine, recipe costing breaks silently. Both risks are foundational and must be addressed in Phase 1, not retrofitted later.

## Key Findings

### Recommended Stack

The stack is a Java 21 / Spring Boot 4.0.6 backend with PostgreSQL 16 as the primary store, Redis 7.4 for caching and JWT token versioning, and Spring Modulith 2.0.6 for modular monolith structure. All core dependencies are managed by the Spring Boot BOM; only springdoc, JJWT, MapStruct, and Testcontainers require explicit version pins. The stack avoids Lombok (annotation processor conflicts with MapStruct, hides Java understanding in a portfolio project), Spring WebFlux (unnecessary with virtual threads), and Spring Cloud (microservice infrastructure overkill for a modular monolith).

**Core technologies:**
- Java 21 LTS: Runtime with virtual threads for I/O-heavy inventory operations
- Spring Boot 4.0.6: Application framework, GA and stable at patch 6
- Spring Modulith 2.0.6: CLOSED-module enforcement with ArchUnit verification -- the architectural differentiator for a portfolio project
- PostgreSQL 16: Primary RDBMS with JSONB for audit metadata, partial indexes for outlet scoping
- Redis 7.4: Caching (stock levels, recipe costs, dashboards) plus JWT token version store
- JJWT 0.13.0: Self-issued JWT (access + refresh) -- simpler than Spring OAuth2 Resource Server for non-external-IdP scenarios
- MapStruct 1.6.3: Compile-time DTO/entity mapping, zero runtime overhead
- Flyway 12.x: SQL-based migrations, simpler than Liquibase for single-PostgreSQL projects
- Testcontainers 2.0.x: Real PostgreSQL/Redis in integration tests

**Critical version constraints:**
- Springdoc OpenAPI must be 3.x (2.x is for Boot 3.x only)
- Flyway requires `flyway-database-postgresql` module separately (split in Flyway 10+)
- All dependencies must use `jakarta.*` namespace (javax.* is dead in Boot 4.x)

### Expected Features

**Must have (table stakes -- P1):**
- Item Master with unit-of-measure conversion -- the #1 underestimated F&B complexity; purchase/count/recipe unit chains
- Multi-Outlet Structure -- outlet, central kitchen, warehouse as distinct locations with scoped data
- Stock Movements (6 types: in, out, transfer, adjustment, opname, waste) -- immutable ledger, not mutable quantity
- Supplier Management + item-supplier mapping with price history
- Purchase Request + Approval + Purchase Order + Goods Receipt -- full procurement workflow
- Recipe Definition + Recipe Costing (food cost %, margin) -- the "cost control" in the system name
- User/Role Management with RBAC -- JWT with token version revocation
- Audit Trail -- every stock movement and financial transaction traceable
- Basic Reporting (COGS, inventory value, food cost per recipe)

**Should have (differentiators -- P2):**
- Theoretical vs actual food cost comparison -- the holy grail of F&B cost control
- Cost Control Dashboard API (daily food cost, variance, top waste, outlet comparison)
- Inventory variance analysis -- opname data turned into cost control insight
- Low stock alerts + par level management
- Supplier price comparison + price change alerts
- Recommended selling price calculation

**Defer (v2+ -- P3):**
- Central kitchen / commissary production workflow
- Menu engineering / profitability analysis
- POS sales data ingestion API (design schema now, implement later)
- Export API for accounting systems
- Historical trend analytics

### Architecture Approach

A Spring Modulith modular monolith with three CLOSED business modules (Inventory, Cost Control, Procurement) plus an OPEN shared infrastructure module. Cross-module communication uses domain events (for write side effects) and named-interface API queries (for read-only current-state access). Inventory is the foundation module with zero cross-module dependencies; Cost Control and Procurement both consume from Inventory but never depend on each other. All modules share a PostgreSQL database with Hibernate @Filter for automatic outlet scoping, and Redis for caching with event-driven invalidation.

**Major components:**
1. **Shared Infrastructure** -- Outlet, User, Role, Category, Audit entities (OPEN module, accessed by all)
2. **Inventory Module** -- Stock items, movements, adjustments, opname, waste, transfers (CLOSED, depends only on shared; publishes stock change events)
3. **Cost Control Module** -- Recipes, menu costing, food cost records, variance analysis, dashboards (CLOSED, depends on inventory::api and inventory::events)
4. **Procurement Module** -- Suppliers, purchase requests, approval workflow, purchase orders, goods receipt (CLOSED, depends on inventory::api and inventory::events)

**Key patterns:**
- Event-Driven Module Integration via `@ApplicationModuleListener` with JPA-backed Event Publication Registry
- Synchronous Query via Named Interface API for read-only cross-module current-state queries
- Aggregate Root with Domain Events for write operations (business logic on entities, not anemic CRUD)
- Immutable Stock Movement Ledger (INSERT-only, current stock = SUM + Redis cache)

### Critical Pitfalls

1. **Spring Modulith Event-Transaction Mismatch** -- Events lost on listener failure; use Event Publication Registry (`spring-modulith-events-jpa`) from day one, enable republish-on-restart, schedule completed event cleanup. Never use plain `@EventListener` for cross-module communication.

2. **Mutable Stock Quantity (Audit Trail Destruction)** -- Every stock movement must be an immutable ledger entry (INSERT-only). Current stock level = SUM of movements, cached in Redis. Never allow UPDATE on a StockMovement row. This is the single most important data modeling decision.

3. **Stale/Wrong Unit Cost in Recipe Costing** -- Use weighted average cost (WAC), include yield percentage on every recipe ingredient, store conversion factors in the database (not hardcoded), recalculate recipe costs on purchase price changes via event-driven invalidation.

4. **Multi-Outlet Data Leakage** -- Use Hibernate `@FilterDef`/`@Filter` on every outlet-scoped entity with a request-scoped interceptor. Validate outlet IDs from JWT claims, never trust request body. Write integration tests that verify cross-outlet isolation.

5. **JWT Token Revocation Gap** -- Short access token lifetime (15-30 min), refresh token rotation with revocation, Redis-based token version per user. Increment version on logout, deactivation, or role change. Use `SessionCreationPolicy.STATELESS`.

6. **Module Boundary Erosion** -- Declare `@ApplicationModule(allowedDependencies=...)` on every module, define named interfaces, run `modules.verify()` in CI, never inject another module's repository.

## Implications for Roadmap

Based on research, suggested phase structure:

### Phase 1: Foundation (Shared Infrastructure + Auth + Inventory Skeleton)

**Rationale:** Everything depends on outlets, users, roles, and JWT auth. The module boundary enforcement (Spring Modulith verification test) and outlet-scoping mechanism (Hibernate @Filter) must be established before any business logic is written. The stock movement ledger pattern (immutable INSERT-only) must be the first data model decision. The Event Publication Registry must be configured before the first cross-module event is published. Retrofitting any of these is extremely costly.

**Delivers:** Project skeleton with Spring Boot 4.0.6 + Spring Modulith 2.0.6, Docker Compose (PostgreSQL + Redis), shared domain entities, JWT auth with token versioning, outlet-scoped Hibernate @Filter, module verification test passing, flyway migrations for shared schema, basic CRUD for outlets/users/roles, health/actuator endpoints.

**Addresses:** Features -- Multi-Outlet Structure, User/Role Management, Audit Trail
**Avoids:** Pitfalls 1 (event-transaction mismatch), 2 (mutable stock), 4 (data leakage), 5 (ghost sessions), 6 (boundary erosion), 8 (cross-module transactions)

### Phase 2: Inventory Module (Complete)

**Rationale:** Inventory is the foundation module with zero cross-module dependencies. Stock items, movements (all 6 types), opname workflow, and the UoM conversion engine must be complete and tested before Cost Control or Procurement can consume inventory data. The stock opname must be a proper workflow (not a simple update) because variance data feeds the cost control module.

**Delivers:** Item Master with UoM conversion, stock movements (in, out, transfer, adjustment, opname, waste), stock opname as a workflow with variance recording, transfer with in-transit state, low stock alerts, stock level caching in Redis with invalidation, inventory API endpoints, MapStruct DTO mapping.

**Addresses:** Features -- Item Master, Stock Movements, Waste Tracking, Low Stock Alerts
**Avoids:** Pitfall 7 (opname variance blindness), Pitfall C (transfer without in-transit state)
**Uses:** Spring Data JPA, Hibernate @Filter, Redis caching, Spring ApplicationEventPublisher

### Phase 3: Procurement Module

**Rationale:** Procurement depends on Inventory (reads stock levels via api, listens for low-stock events). Building it before Cost Control means the goods-receiving-to-inventory-update event flow can be tested end-to-end. Purchase order approval workflows demonstrate multi-step business processes. Supplier-item pricing history enables future price comparison features.

**Delivers:** Supplier management with item-supplier mapping, purchase request with approval workflow, purchase order generation from approved PRs, goods receipt against PO (triggers inventory stock-in via event), procurement API endpoints.

**Addresses:** Features -- Supplier Management, Purchase Request + PO Workflow, Goods Receipt
**Avoids:** Pitfall D (purchase price without supplier comparison) -- lay the data model groundwork
**Implements:** Procurement module from ARCHITECTURE.md

### Phase 4: Cost Control Module

**Rationale:** Cost Control is the most read-heavy and analytically complex module. It consumes data from both Inventory and Procurement. Building it last means both data sources are available for integration testing. Recipe costing with WAC, yield factors, and UoM conversion is the core value. The dashboard API is the capstone that demonstrates the full system's value.

**Delivers:** Recipe definition with ingredient lines, recipe costing using WAC and yield factors, food cost percentage and margin calculation, theoretical vs actual food cost comparison, inventory variance analysis (consumes opname data), cost control dashboard API (daily food cost, variance, top waste, outlet comparison), recipe cost caching with event-driven invalidation.

**Addresses:** Features -- Recipe Costing, Theoretical vs Actual, Variance Analysis, Dashboard API, Recommended Selling Price, Outlet Cost Comparison
**Avoids:** Pitfall 3 (stale unit cost), Pitfall B (ingredient-recipe dependency chain)
**Implements:** Cost Control module from ARCHITECTURE.md

### Phase 5: Polish & Production Readiness

**Rationale:** Security hardening, performance optimization, comprehensive test coverage, Docker production build, API documentation review. This phase ensures the project is demo-ready and portfolio-quality.

**Delivers:** Rate limiting on auth endpoints, CORS configuration, asymmetric JWT signing keys (RS256), Springdoc OpenAPI review, Testcontainers integration tests for all modules, multi-stage Docker build, event publication cleanup scheduled task, performance benchmarks for stock queries and recipe costing.

**Addresses:** All remaining PITFALLS.md security mistakes, performance traps, and the "Looks Done But Isn't" checklist

### Phase Ordering Rationale

- Shared + Auth first: zero business dependencies, but everything depends on it; foundational pitfalls (1, 4, 5, 6, 8) must be prevented here
- Inventory before Procurement: Procurement triggers inventory stock-in on goods receipt; Inventory must be stable first
- Procurement before Cost Control: Food cost calculation needs purchase data (COGS = beginning + purchases - ending); Procurement provides purchase events
- Cost Control last: primarily a data consumer; its value (dashboards, variance, food cost %) is only visible when underlying data exists
- Polish at the end: security hardening and performance tuning are iterative; best done when feature set is stable

### Research Flags

Phases likely needing deeper research during planning:
- **Phase 1:** Spring Modulith 2.0.6 + Spring Boot 4.0.6 compatibility edge cases (MEDIUM confidence in Modulith ecosystem maturity); Hibernate @Filter + Spring Security integration for outlet scoping
- **Phase 2:** Stock opname workflow state machine patterns; UoM conversion engine data model design (deceptively complex domain)
- **Phase 4:** Theoretical vs actual food cost computation algorithm; dashboard aggregation query patterns for multi-outlet rollups

Phases with standard patterns (skip research-phase):
- **Phase 3:** Standard CRUD + approval workflow; well-documented Spring patterns
- **Phase 5:** Standard production hardening; well-documented Spring Boot + Docker patterns

## Confidence Assessment

| Area | Confidence | Notes |
|------|------------|-------|
| Stack | HIGH | Core stack (Spring Boot 4.0.6, Java 21, PostgreSQL 16, Redis 7.4) verified via Context7 + Maven Central. Spring Modulith 2.0.6 is the only MEDIUM-confidence component (newer 2.0.x line, Boot 4 compatibility was snapshot-tested). |
| Features | MEDIUM | Feature landscape derived from product page analysis and industry knowledge, not API documentation of competitors. F&B domain features (UoM, opname, recipe costing) are well-understood industry standards. RBAC roles are inferred from domain patterns. |
| Architecture | HIGH | Spring Modulith patterns sourced from official documentation (Context7-verified). Module structure, named interfaces, and event publication are well-documented. Build order follows clear dependency direction. |
| Pitfalls | MEDIUM-HIGH | Spring Modulith event-transaction pitfalls are from official docs. Hibernate @Filter patterns are well-documented but outlet-specific usage is inferred. JWT best practices are standards-based (RFC 9068) but implementation varies. F&B domain pitfalls (WAC, yield, opname) are industry-standard knowledge. |

**Overall confidence:** MEDIUM-HIGH

### Gaps to Address

- **Spring Modulith 2.0.6 + Boot 4.0.6 runtime validation:** The compatibility matrix says it works, but the 2.0.x line is newer. During Phase 1 setup, immediately run the module verification test and event publication registry to confirm runtime behavior. If edge cases emerge, the fallback is ArchUnit + manual package structure (documented in STACK.md alternatives).

- **UoM conversion engine data model:** The domain complexity is well-understood (purchase/count/recipe units with conversion chains), but the exact table design (self-referencing? conversion graph? per-item conversion factors?) needs careful design during Phase 2 planning. Research the conversion graph pattern during Phase 2 planning.

- **Hibernate @Filter + Spring Security integration:** The pattern of enabling Hibernate filters from a Spring Security context is well-documented in isolation but the specific integration (reading outlet ID from JWT claims, setting it on the Hibernate session via a servlet filter or AOP) needs a proven reference implementation. Validate this during Phase 1.

- **Spring Security 7.0.x JWT filter chain:** Security 7.0.x is a new major version. The JWT filter chain patterns from 6.x should carry over, but verify the specific `SecurityFilterChain` bean configuration and `SecurityContext` persistence API during Phase 1.

- **Central kitchen outlet type:** The `outlet_type` enum (RESTAURANT, CENTRAL_KITCHEN, WAREHOUSE) must be in the shared module from Phase 1, but central kitchen-specific workflows (production BOM, distribution) are deferred to v2+. Ensure the data model supports outlet type branching without implementing the workflows yet.

## Sources

### Primary (HIGH confidence)
- /spring-projects/spring-boot (Context7) -- Spring Boot 4.0 system requirements, Java 17-26 compatibility
- /spring-projects/spring-modulith (Context7) -- Spring Modulith 2.0 BOM configuration, Event Publication Registry, @ApplicationModuleListener, module verification
- /websites/spring_io_spring-security_reference_6_5 (Context7) -- Spring Security JWT resource server, session management, SecurityContext
- /websites/springdoc (Context7) -- springdoc-openapi 3.x compatibility (Boot 4.x -> springdoc 3.x)
- /jwtk/jjwt (Context7) -- JJWT 0.13 API: JWT builder, claims, HMAC signing
- /mapstruct/mapstruct (Context7) -- MapStruct 1.6.3 Maven configuration, annotation processor setup
- /hibernate/hibernate-orm (Context7) -- Hibernate 7, Jakarta Persistence 4.0
- GitHub Releases + Maven Central (verified 2026-05-20) -- version availability confirmation

### Secondary (MEDIUM confidence)
- MarketMan, MarginEdge, Restaurant365, MezzaByte product pages -- feature landscape analysis
- 7shifts, TouchBistro blog posts -- F&B inventory best practices
- PT Omotesando project context -- target user, operational context
- F&B industry standards -- WAC methodology, COGS formula, yield percentages, food cost benchmarks
- Hibernate @Filter documentation -- multi-tenant/multi-outlet isolation pattern
- RFC 9068 / OAuth2 working group -- JWT best practices (token rotation, revocation)

### Tertiary (LOW confidence)
- Spring Modulith 2.0.x runtime behavior with Boot 4.0.6 -- compatibility confirmed via official matrix but not battle-tested at scale; edge cases may exist
- Central kitchen workflow specifics -- inferred from F&B domain knowledge, not from a specific software reference
- Outlet-scoped Hibernate @Filter integration with Spring Security -- pattern is well-documented independently, but the specific combination needs validation

---
*Research completed: 2026-05-20*
*Ready for roadmap: yes*
