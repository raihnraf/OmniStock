---
phase: 02-inventory-module-complete
plan: 02
subsystem: inventory
tags:
  - stock-movements
  - immutable-ledger
  - redis-caching
  - domain-events
requires:
  - 02-01 (Item entity, ItemRepository)
provides:
  - Immutable stock movement ledger
  - Redis-cached balance computation
  - StockChangedEvent for cross-module integration
affects:
  - stock-opname (creates OPNAME movements on approval)
  - stock-transfer (creates TRANSFER movements on dispatch/receive)
  - cost-control (consumes StockChangedEvent)
  - procurement (consumes StockChangedEvent for low stock alerts)
tech-stack:
  added:
    - RedisTemplate for balance caching
    - ApplicationEventPublisher for domain events
patterns:
  - Immutable ledger (INSERT-only, static factories)
  - Redis cache with TTL + invalidation
  - Event-driven integration via Spring ApplicationEvent
key-files:
  created:
    - src/main/java/com/omnistock/inventory/domain/StockMovement.java
    - src/main/java/com/omnistock/inventory/domain/MovementType.java
    - src/main/java/com/omnistock/inventory/domain/StockMovementReason.java
    - src/main/java/com/omnistock/inventory/event/StockChangedEvent.java
    - src/main/java/com/omnistock/inventory/repository/StockMovementRepository.java
    - src/main/java/com/omnistock/inventory/service/StockMovementService.java
    - src/main/java/com/omnistock/inventory/service/StockBalanceService.java
    - src/main/java/com/omnistock/inventory/api/StockMovementController.java
    - src/main/java/com/omnistock/inventory/dto/StockMovementRequest.java
    - src/main/java/com/omnistock/inventory/dto/StockMovementResponse.java
    - src/main/java/com/omnistock/inventory/dto/StockBalanceResponse.java
    - src/main/java/com/omnistock/inventory/mapper/StockMovementMapper.java
    - src/main/resources/db/migration/V3__stock_movement_ledger.sql
key-decisions:
  - StockMovement is immutable: no setters for core fields, only static factory methods
  - Redis cache key pattern: "stock:balance:{itemId}:{outletId}" with 1-hour TTL
  - StockChangedEvent published after each movement with newBalance computed post-invalidation
  - MapStruct createdBy mapping: used default method instead of expression (cleaner syntax)
requirements-completed:
  - STCK-01
  - STCK-02
  - STCK-03
  - STCK-04
  - STCK-05
  - STCK-06
  - STCK-07
duration: 15 min
completed: 2026-05-20
---

# Phase 02 Plan 02: Stock Movement Ledger + Balance + Events Summary

**One-liner:** Immutable stock movement ledger with Redis-cached balance computation and domain events for cross-module integration.

## What Was Built

### Domain Model (Task 1)
- **StockMovement entity**: Immutable INSERT-only record with 6 static factory methods (stockIn, stockOut, adjustment, waste, opname, transferIn/Out). No setters for core fields.
- **MovementType enum**: STOCK_IN, STOCK_OUT, TRANSFER, ADJUSTMENT, OPNAME, WASTE with isInflow/isOutflow helpers
- **StockMovementReason enum**: Categorized reasons for waste, adjustment, and stock-out movements
- **StockChangedEvent record**: Cross-module event with itemId, outletId, movementType, quantity, newBalance, timestamp
- **Flyway V3**: stock_movements table with CHECK constraints (quantity != 0, valid movement types), indexes for balance queries

### Service Layer (Task 1 + Task 2)
- **StockBalanceService**: Redis-cached balance computation
  - getBalance: checks Redis cache → computes SUM from DB → caches with 1-hour TTL
  - invalidateBalance: deletes cache entry after each movement
  - getAllBalancesForOutlet: computes all item balances (no cache — too broad)
- **StockMovementService**: Movement recording with full lifecycle
  - Validates quantity != 0, unitCost required for STOCK_IN
  - Creates StockMovement via appropriate factory
  - Invalidates Redis cache, computes new balance, publishes StockChangedEvent

### API Layer (Task 2)
- **StockMovementController**: 4 endpoints
  - POST /items/{itemId}/movements — record movement (201)
  - GET /items/{itemId}/balance — current balance (200)
  - GET /items/{itemId}/movements — paginated history (200)
  - GET /balances?outletId= — all balances for outlet (200)

### Deviations
- **MapStruct expression syntax**: Used `expression = "java(...)"` initially but switched to default method for cleaner mapping of User → String (createdBy email).
- **Transfer factory methods**: Added transferIn/transferOut factories to StockMovement even though they're used in Plan 02-04 — avoids duplication.

## Verification
- `mvn compile` succeeds
- StockMovement entity has no setters for core fields (immutable by design)
- Flyway V3 creates stock_movements with CHECK constraints
- StockBalanceService uses RedisTemplate with proper key pattern
- StockChangedEvent published via ApplicationEventPublisher
- All 7 STCK requirements covered: STCK-01 through STCK-07

## Commits
- `1f90503` feat(02-02): create StockMovement entity, Flyway V3, StockBalanceService, events
- `d94b233` feat(02-02): build StockMovementService, REST API, DTOs, MapStruct mapper

**Next:** Plans 02-03 (Stock Opname) and 02-04 (Stock Transfer + Low Stock) — parallel execution
