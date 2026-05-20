---
phase: 03-procurement-module
plan: 01
subsystem: procurement
tags: [supplier-management, price-history, cross-module-event]
dependency_graph:
  requires: []
  provides: [SUPP-01, SUPP-02, SUPP-03, GoodsReceivedEvent]
  affects: [03-02, 03-03, 03-04]
tech_stack:
  added: [Spring Web MVC, MapStruct 1.6.3, Flyway 12.x, Jakarta Validation]
  patterns: [entity-static-factory, repository-jpa, service-constructor-injection, rest-controller-rbac]
key_files:
  created:
    - src/main/java/com/omnistock/procurement/domain/Supplier.java
    - src/main/java/com/omnistock/procurement/domain/ItemSupplier.java
    - src/main/java/com/omnistock/procurement/domain/SupplierPriceHistory.java
    - src/main/java/com/omnistock/procurement/repository/SupplierRepository.java
    - src/main/java/com/omnistock/procurement/repository/ItemSupplierRepository.java
    - src/main/java/com/omnistock/procurement/repository/SupplierPriceHistoryRepository.java
    - src/main/java/com/omnistock/procurement/service/SupplierService.java
    - src/main/java/com/omnistock/procurement/api/SupplierController.java
    - src/main/java/com/omnistock/procurement/dto/SupplierRequest.java
    - src/main/java/com/omnistock/procurement/dto/SupplierResponse.java
    - src/main/java/com/omnistock/procurement/dto/ItemSupplierRequest.java
    - src/main/java/com/omnistock/procurement/dto/ItemSupplierResponse.java
    - src/main/java/com/omnistock/procurement/dto/PriceHistoryResponse.java
    - src/main/java/com/omnistock/procurement/mapper/SupplierMapper.java
    - src/main/java/com/omnistock/procurement/mapper/ItemSupplierMapper.java
    - src/main/java/com/omnistock/shared/event/GoodsReceivedEvent.java
    - src/main/resources/db/migration/V6__procurement_supplier_management.sql
  modified: []
decisions:
  - "Made no-arg constructors public on entities to allow MapStruct code generation across packages"
  - "Supplier is global (no outlet scoping) — managed centrally by Purchasing Manager"
  - "ItemSupplier uses UUID references only (no JPA @ManyToOne) — procurement module is CLOSED"
  - "Price history records only when price actually changes (compareTo check in recordPriceChange)"
metrics:
  duration: ~15min
  completed: 2026-05-20
---

# Phase 3 Plan 01: Supplier Management Summary

**One-liner:** Supplier CRUD with item-supplier price mapping, price history audit trail, and GoodsReceivedEvent for cross-module procurement→inventory integration.

## What Was Built

Three procurement domain entities (Supplier, ItemSupplier, SupplierPriceHistory) with static factory methods, JPA annotations, and public no-arg constructors for MapStruct. Three repositories with query methods for active suppliers, item-supplier pairs, and price history. A GoodsReceivedEvent record in the shared module enabling procurement→inventory integration without module boundary violations. Flyway V6 migration creates 3 tables with proper constraints, foreign keys, and indexes.

SupplierService provides full CRUD, item-supplier mapping with uniqueness validation, and automatic price history recording when prices change. SupplierController exposes 10 REST endpoints with role-based access control (Admin/Purchasing Manager for writes, Cost Control/Finance read-only).

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] MapStruct constructor visibility**
- **Found during:** Task 2 (compilation)
- **Issue:** Entity no-arg constructors were `private`, then `protected`, then package-private — MapStruct's generated implementation classes live in a different package (`com.omnistock.procurement.mapper`) and cannot access non-public constructors from `com.omnistock.procurement.domain`
- **Fix:** Changed no-arg constructors to `public` on Supplier, ItemSupplier, and SupplierPriceHistory entities. Also updated mappers with `@Mapping` annotations to ignore auto-generated fields (id, active, createdAt, updatedAt)
- **Files modified:** Supplier.java, ItemSupplier.java, SupplierPriceHistory.java, SupplierMapper.java, ItemSupplierMapper.java
- **Commits:** 900b092 (domain), 9b4cbcb (service+controller)

## Key Decisions

1. **Supplier is global** — no outlet scoping, managed centrally by Purchasing Manager
2. **ItemSupplier uses UUID references only** — no JPA @ManyToOne to Item (procurement is CLOSED)
3. **Price history records only on actual change** — `compareTo` check prevents duplicate entries
4. **MapStruct mappers ignore auto-generated fields** — id, active, createdAt, updatedAt set by JPA/entity lifecycle

## Verification

- `mvn compile` succeeds with no errors
- 3 entities with static factories and proper JPA annotations
- GoodsReceivedEvent record with non-null validation in shared module
- 3 repositories with query methods
- Flyway V6 SQL creates 3 tables with proper constraints, FKs, and indexes
- No imports from `com.omnistock.inventory.*` in any procurement file
- 10 REST endpoints with proper RBAC via @PreAuthorize
- All 3 SUPP requirements covered: SUPP-01, SUPP-02, SUPP-03

## Self-Check: PASSED
