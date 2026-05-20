# Project State: OmniStock

**Last Updated:** 2026-05-20
**Current Phase:** Phase 1 Complete — Foundation Ready
**Milestone:** v1

## Project Reference

See: `.planning/PROJECT.md` (updated 2026-05-20)

**Core value:** Accurate, real-time food cost visibility across all outlets — from raw ingredient to menu profitability

**Current focus:** Phase 1 — Foundation (Shared Infrastructure + Auth + Outlet Management)

---

## Progress

| Phase | Name | Status | Plans | Progress |
|-------|------|--------|-------|----------|
| 1 | Foundation | ● Complete | 4/4 | 100% |
| 2 | Inventory | ○ Pending | 0 | 0% |
| 3 | Procurement | ○ Pending | 0 | 0% |
| 4 | Cost Control | ○ Pending | 0 | 0% |
| 5 | Polish | ○ Pending | 0 | 0% |

**Overall:** 1/5 phases complete | 16/72 requirements verified

---

## Recent Activity

**2026-05-20: Phase 1 — Foundation Complete**
- Plan 01-01: Project scaffold — pom.xml, docker-compose.yml, application.yml, Spring Modulith 4-module structure, ModuleConfig beans, module verification test passing
- Plan 01-02: Shared domain — 7 entity/enum classes (Outlet, User, Role, AuditRecord, etc.), Flyway V1 migration (6 tables), 4 repositories, 4 DTOs, 2 MapStruct mappers
- Plan 01-03: JWT auth — JwtTokenProvider (access 15min + refresh 7d), JwtAuthenticationFilter, TokenBlacklistService (Redis), SecurityConfig, AuthService, AuthController (signup/login/refresh/logout), GlobalExceptionHandler
- Plan 01-04: Outlet + RBAC — CurrentOutletContext, OutletScopingFilter (Hibernate @Filter), OutletService/Controller (CRUD, ADMIN-only), UserManagementService/Controller (7 endpoints), exception handling
- All 16 Phase 1 requirements covered: OUTL-01~04, AUTH-01~05, RBAC-01~08, AUDT-01~04
- `mvn compile` succeeds

**2026-05-20: Project Initialized**
- Created PROJECT.md with context, requirements, constraints, key decisions
- Created config.json with workflow settings (YOLO mode, standard granularity, parallel execution)
- Completed domain research: STACK.md, FEATURES.md, ARCHITECTURE.md, PITFALLS.md, SUMMARY.md
- Defined 72 v1 requirements across 6 categories
- Created roadmap with 5 phases mapping all requirements
- Ready to begin Phase 1 planning

---

## Context Notes

**Tech Stack (Locked):**
- Java 21 with virtual threads
- Spring Boot 4.0.6 (Jakarta EE 11)
- Spring Modulith 2.0.6 (3 modules: Inventory, Cost Control, Procurement)
- PostgreSQL 16 + Redis 7.4
- JJWT 0.13.0 (self-issued JWT, access+refresh tokens)
- MapStruct 1.6.3 (DTO mapping)
- Springdoc OpenAPI 3.0.3 (NOT v2.x — critical for Boot 4.x)
- Flyway 12.x with separate `flyway-database-postgresql` module

**Critical Pitfalls (Must Avoid):**
1. Spring Modulith event-transaction mismatch → use Event Publication Registry from day one
2. Mutable stock quantity → immutable ledger only, current balance = SUM + Redis cache
3. Stale unit cost in recipe costing → use weighted average cost + event-driven invalidation
4. Multi-outlet data leakage → Hibernate @Filter on every outlet-scoped entity
5. JWT token revocation gap → token_version in Redis, increment on logout/deactivation
6. Module boundary erosion → `@ApplicationModule(allowedDependencies=...)` + verification test

**Architecture Pattern:**
- Spring Modulith modular monolith with CLOSED modules
- Event-driven integration for write side effects
- Named-interface API for read-only queries
- Inventory is foundation (zero cross-module deps)
- Cost Control and Procurement consume from Inventory, never depend on each other

**Phase 1 Focus:**
Establish secure, outlet-scoped foundation before any business logic:
- Spring Modulith scaffold with 3 business modules + shared
- JWT auth with access+refresh tokens, token_version revocation
- Outlet, User, Role entities with Hibernate @Filter for outlet scoping
- Event Publication Registry configured
- Module verification test passing
- Flyway migrations for shared schema
- Docker Compose (PostgreSQL + Redis)

---

## Next Steps

**Immediate:** `/gsd-execute-phase 2` — begin Phase 2 (Inventory module)

**Alternative:**
- Run integration tests with Testcontainers (PostgreSQL + Redis)
- Docker Compose smoke test: `docker compose up -d && mvn spring-boot:run`

---

## Milestone Definition

**v1 Milestone** = Phases 1-5 complete

**Entrance Criteria:** All planning artifacts complete, research done, roadmap defined
**Exit Criteria:**
- All 72 requirements implemented and verified
- Testcontainers integration test coverage > 80%
- API documentation complete (Swagger UI)
- Docker Compose full stack operational
- Demo script validated

**Current Milestone Status:** Phase 1 complete — 16/72 requirements implemented

---

*State initialized: 2026-05-20*
