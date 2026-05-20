---
phase: 02-inventory-module-complete
plan: 03
subsystem: inventory
tags:
  - stock-opname
  - variance-analysis
  - workflow
requires:
  - 02-02 (StockMovement, StockBalanceService)
provides:
  - Opname workflow (DRAFT→SUBMITTED→APPROVED→ADJUSTED)
  - Variance analysis by value
affects:
  - cost-control (consumes variance reports)
tech-stack:
  added: []
patterns:
  - Workflow state machine with transition validation
  - System quantity snapshot at count time
  - Variance = physical - system, varianceValue = variance * unitCost
key-files:
  created:
    - src/main/java/com/omnistock/inventory/domain/OpnameSession.java
    - src/main/java/com/omnistock/inventory/domain/OpnameItem.java
    - src/main/java/com/omnistock/inventory/domain/OpnameStatus.java
    - src/main/java/com/omnistock/inventory/service/OpnameService.java
    - src/main/java/com/omnistock/inventory/service/VarianceService.java
    - src/main/java/com/omnistock/inventory/api/OpnameController.java
    - src/main/java/com/omnistock/inventory/api/VarianceController.java
    - src/main/java/com/omnistock/inventory/dto/OpnameSessionRequest.java
    - src/main/java/com/omnistock/inventory/dto/OpnameSessionResponse.java
    - src/main/java/com/omnistock/inventory/dto/OpnameItemRequest.java
    - src/main/java/com/omnistock/inventory/dto/OpnameItemResponse.java
    - src/main/java/com/omnistock/inventory/dto/VarianceReportResponse.java
    - src/main/java/com/omnistock/inventory/dto/VarianceItemResponse.java
    - src/main/java/com/omnistock/inventory/mapper/OpnameMapper.java
    - src/main/java/com/omnistock/inventory/repository/OpnameSessionRepository.java
    - src/main/java/com/omnistock/inventory/repository/OpnameItemRepository.java
    - src/main/resources/db/migration/V4__stock_opname_workflow.sql
key-decisions:
  - System quantity snapshotted via StockBalanceService.getBalance at count time
  - approveSession creates OPNAME StockMovement entries for each item with non-zero variance
  - Variance report sorted by varianceValue ASC (worst shortages first)
requirements-completed:
  - STCK-08
  - VRNC-01
  - VRNC-02
  - VRNC-03
  - VRNC-04
duration: 10 min
completed: 2026-05-20
---

# Phase 02 Plan 03: Stock Opname + Variance Analysis Summary

**One-liner:** Physical count workflow with state machine (DRAFT→SUBMITTED→APPROVED→ADJUSTED) and variance analysis by value.

## What Was Built

### Domain Model
- **OpnameSession**: Workflow entity with status transitions, period dates, outlet scope
- **OpnameItem**: Per-item count with system quantity (snapshotted), physical quantity, auto-computed variance
- **OpnameStatus enum**: DRAFT, SUBMITTED, APPROVED, ADJUSTED, CANCELLED with canTransitionTo validation

### Service Layer
- **OpnameService**: Full workflow — create session, record counts, submit, approve (creates OPNAME movements), cancel
- **VarianceService**: Generate variance report sorted by value, top variance items across sessions

### API Layer
- **OpnameController**: 8 endpoints for full opname workflow
- **VarianceController**: 2 endpoints for variance reports

### Deviations
- None significant — followed plan exactly.

## Verification
- `mvn compile` succeeds
- OpnameSession enforces valid state transitions
- approveSession creates OPNAME StockMovement entries
- System quantity snapshotted at count time
- All STCK-08 and VRNC-01~04 requirements covered

## Commits
- `1a515af` feat(02-03): build stock opname workflow + variance analysis
