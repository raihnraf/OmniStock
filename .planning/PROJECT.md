# OmniStock: Multi-Outlet F&B Inventory & Cost Control System

## What This Is

A backend-only Java API for multi-outlet F&B operations — inventory tracking, procurement, recipe costing, cost control reporting, and role-based access. Built as a portfolio project targeting PT Omotesando's F&B business context (restaurants, central kitchen, purchasing, cost control).

## Core Value

Accurate, real-time food cost visibility across all outlets — from raw ingredient to menu profitability.

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] Multi-outlet management (outlets, central kitchen, warehouse, users, roles)
- [ ] Inventory stock movement (stock in, stock out, transfer, adjustment, opname, waste/spoilage)
- [ ] Purchase request & purchase order workflow (request, approve/reject, PO generation, supplier management)
- [ ] Recipe costing / menu costing (ingredient breakdown, cost per menu, margin, food cost %, recommended price)
- [ ] Cost control dashboard API (daily food cost, inventory variance, top wasted items, low stock alerts, outlet cost comparison, purchase trends)
- [ ] Role-based access control (Admin, Purchasing Manager, Outlet Manager, Chef, Cost Control, Finance, Staff)

### Out of Scope

- Frontend / UI — backend only
- File storage (MinIO/S3) — not needed for demo
- CI/CD pipelines — Docker only
- Real POS integration — API endpoints designed for it but no actual integration
- Multi-tenancy — single organization only

## Context

- Portfolio project targeting PT Omotesando (premium F&B multi-outlet operator)
- Must demonstrate production-quality patterns, not just CRUD
- F&B domain has specific needs: daily stock tracking, spoilage, recipe costing, food cost percentages
- Modular monolith chosen over microservices — appropriate complexity for demo, shows architectural thinking

## Constraints

- **Tech Stack**: Java 21, Spring Boot 4.x (Jakarta EE 11), PostgreSQL, Redis, Docker — specified in project brief
- **Architecture**: Spring Modulith modular monolith with 3 modules (Inventory, Cost Control, Procurement)
- **Auth**: Spring Security + JWT with access and refresh tokens
- **API Style**: REST with Springdoc-OpenAPI (Swagger UI v2.x)
- **Deployment**: Docker only (multi-stage build with Eclipse Temurin JRE)
- **Scope**: Backend only — no frontend, no file storage, no CI/CD

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Spring Modulith (3 modules: Inventory, Cost Control, Procurement) | Enforces module boundaries within single deployable — right granularity for F&B domain | — Pending |
| Redis caching | Shows production-readiness; Docker Compose handles infra easily | — Pending |
| JWT access + refresh tokens | Demonstrates proper auth patterns expected in enterprise Java roles | — Pending |
| Recipe Costing inside Cost Control module | Recipe and costing are tightly coupled; separate module adds complexity without benefit at this scale | — Pending |
| PostgreSQL over MySQL | Better for complex relational queries and audit trails in inventory/cost domain | — Pending |
| No file storage (MinIO/S3) | Demo project; ingredient images and document uploads are not core value | — Pending |

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition** (via `/gsd-transition`):
1. Requirements invalidated? → Move to Out of Scope with reason
2. Requirements validated? → Move to Validated with phase reference
3. New requirements emerged? → Add to Active
4. Decisions to log? → Add to Key Decisions
5. "What This Is" still accurate? → Update if drifted

**After each milestone** (via `/gsd:complete-milestone`):
1. Full review of all sections
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state

---
*Last updated: 2026-05-20 after initialization*
