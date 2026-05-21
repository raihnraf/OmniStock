---
phase: 02-inventory-module-complete
plan: 01
subsystem: inventory
tags:
  - item-master
  - uom-conversion
  - flyway
requires:
  - 01-foundation (Outlet, User, AuditRecord entities)
provides:
  - Item CRUD API
  - Unit conversion engine
  - Database-stored conversion factors
affects:
  - stock-movements (needs Item reference)
  - recipe-costing (needs UoM conversion)
tech-stack:
  added:
    - Springdoc OpenAPI 3.0.3 tags on controllers
patterns:
  - Hibernate @Filter for outlet scoping
  - MapStruct componentModel=spring
  - Constructor injection
  - SecurityContextHolder for audit context
key-files:
  created:
    - src/main/java/com/omnistock/inventory/domain/Item.java
    - src/main/java/com/omnistock/inventory/domain/ItemUnit.java
    - src/main/java/com/omnistock/inventory/domain/UnitConversion.java
    - src/main/java/com/omnistock/inventory/domain/ItemCategory.java
    - src/main/java/com/omnistock/inventory/repository/ItemRepository.java
    - src/main/java/com/omnistock/inventory/repository/UnitConversionRepository.java
    - src/main/java/com/omnistock/inventory/service/ItemService.java
    - src/main/java/com/omnistock/inventory/service/UnitConversionService.java
    - src/main/java/com/omnistock/inventory/api/ItemController.java
    - src/main/java/com/omnistock/inventory/api/UnitConversionController.java
    - src/main/java/com/omnistock/inventory/dto/ItemRequest.java
    - src/main/java/com/omnistock/inventory/dto/ItemResponse.java
    - src/main/java/com/omnistock/inventory/dto/UnitConversionRequest.java
    - src/main/java/com/omnistock/inventory/dto/UnitConversionResponse.java
    - src/main/java/com/omnistock/inventory/mapper/ItemMapper.java
    - src/main/java/com/omnistock/inventory/mapper/UnitConversionMapper.java
    - src/main/resources/db/migration/V2__inventory_item_master.sql
key-decisions:
  - Used SecurityContextHolder pattern (matching OutletService) instead of passing User from controller — consistent with Phase 1
  - MapStruct boolean property mapping: Item.active -> ItemResponse.isActive (explicit @Mapping required)
  - OutletNotFoundException takes UUID constructor — matched existing exception signature
requirements-completed:
  - ITEM-01
  - ITEM-02
  - ITEM-03
  - ITEM-04
  - ITEM-05
duration: 15 min
completed: 2026-05-20
---

# Phase 02 Plan 01: Item Master + UoM Conversion Engine Summary

**One-liner:** Item master CRUD with database-stored unit-of-measure conversion engine — foundation for all inventory tracking and recipe costing.

## What Was Built

### Domain Model (Task 1)
- **Item entity**: Outlet-scoped entity with @Filter (`inventoryOutletScope`), category, name, code, base unit, active flag, audit timestamps
- **ItemUnit entity**: Unit definitions per item with PURCHASE/COUNT/RECIPE types and factor-to-base
- **UnitConversion entity**: Conversion factors between any two units for an item, validated > 0
- **ItemCategory enum**: 13 F&B categories (RAW_MATERIAL, INGREDIENT, PACKAGING, etc.)
- **Flyway V2**: 3 tables (items, item_units, unit_conversions) with FKs, unique constraints, indexes

### Service Layer (Task 2)
- **UnitConversionService**: Core conversion engine with 3 strategies:
  1. Same-unit passthrough (returns quantity as-is)
  2. Direct conversion (quantity * factor)
  3. Reverse conversion (quantity / factor)
  4. Throws IllegalArgumentException if no path exists
- **ItemService**: Full CRUD with audit trail, outlet validation, Hibernate @Filter auto-scoping

### API Layer (Task 2)
- **ItemController**: 6 endpoints — create (201), update (200), deactivate (204), list (200), get (200), get-by-code (200)
- **UnitConversionController**: 3 endpoints — create conversion (201), list conversions (200), perform conversion (200)
- All endpoints tagged with Springdoc OpenAPI, role-based access control

### Deviations
- **MapStruct boolean mapping**: Item entity uses `boolean isActive` field with `isActive()` getter, which MapStruct maps as `active` property. Required explicit `@Mapping(target = "isActive", source = "item.active")` in ItemMapper.
- **OutletNotFoundException**: Existing exception takes UUID constructor, not String message. Adapted service calls accordingly.
- **Audit pattern**: Followed OutletService pattern — SecurityContextHolder in service layer, null performedBy in audit records (consistent with Phase 1).

## Verification
- `mvn compile` succeeds with no errors
- MapStruct generates mapper implementations (ItemMapperImpl, UnitConversionMapperImpl)
- Flyway V2 SQL is valid PostgreSQL with proper constraints
- All 5 ITEM requirements covered: ITEM-01 through ITEM-05

## Commits
- `51332e1` feat(02-01): create Item domain model, UoM conversion engine, Flyway V2
- `fb65b02` feat(02-01): build ItemService, UnitConversionService, controllers, DTOs, mappers

**Next:** Plan 02-02 — Stock movement ledger + balance + events
