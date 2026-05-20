---
phase: 02-inventory-module-complete
plan: 04
subsystem: inventory
tags:
  - stock-transfer
  - low-stock-alerts
  - par-levels
requires:
  - 02-02 (StockMovement, StockBalanceService)
provides:
  - Inter-outlet stock transfer with in-transit state
  - Low stock alerts based on par levels
affects:
  - procurement (consumes low stock alerts for auto-PO)
tech-stack:
  added: []
patterns:
  - Workflow state machine (PENDING→DISPATCHED→RECEIVED/CANCELLED)
  - Dispatch decrements source, receive increments destination
  - Par levels with min/max per item per outlet
key-files:
  created:
    - src/main/java/com/omnistock/inventory/domain/StockTransfer.java
    - src/main/java/com/omnistock/inventory/domain/TransferLineItem.java
    - src/main/java/com/omnistock/inventory/domain/TransferStatus.java
    - src/main/java/com/omnistock/inventory/domain/ItemParLevel.java
    - src/main/java/com/omnistock/inventory/domain/LowStockAlert.java
    - src/main/java/com/omnistock/inventory/service/TransferService.java
    - src/main/java/com/omnistock/inventory/service/LowStockService.java
    - src/main/java/com/omnistock/inventory/api/TransferController.java
    - src/main/java/com/omnistock/inventory/api/LowStockController.java
    - src/main/java/com/omnistock/inventory/dto/TransferRequest.java
    - src/main/java/com/omnistock/inventory/dto/TransferResponse.java
    - src/main/java/com/omnistock/inventory/dto/TransferLineItemRequest.java
    - src/main/java/com/omnistock/inventory/dto/TransferLineItemResponse.java
    - src/main/java/com/omnistock/inventory/dto/LowStockAlertResponse.java
    - src/main/java/com/omnistock/inventory/dto/ItemParLevelRequest.java
    - src/main/java/com/omnistock/inventory/mapper/TransferMapper.java
    - src/main/java/com/omnistock/inventory/mapper/LowStockMapper.java
    - src/main/java/com/omnistock/inventory/repository/StockTransferRepository.java
    - src/main/java/com/omnistock/inventory/repository/TransferLineItemRepository.java
    - src/main/java/com/omnistock/inventory/repository/ItemParLevelRepository.java
    - src/main/java/com/omnistock/inventory/repository/LowStockAlertRepository.java
    - src/main/resources/db/migration/V5__stock_transfer_and_low_stock.sql
key-decisions:
  - Transfer number format: TRF-YYYYMMDD-NNNN (auto-incrementing sequence)
  - Dispatch creates STOCK_OUT for source, receive creates STOCK_IN for destination
  - Cancel of dispatched transfer creates reversal STOCK_IN for source
  - Low stock alerts computed by comparing balance against min par level
  - Suggested reorder qty = max level - current balance
requirements-completed:
  - LOW-01
  - LOW-02
  - LOW-03
duration: 10 min
completed: 2026-05-20
---

# Phase 02 Plan 04: Stock Transfer + Low Stock Alerts Summary

**One-liner:** Inter-outlet stock transfer with in-transit state management and configurable par-level-based low stock alerts.

## What Was Built

### Domain Model
- **StockTransfer**: Transfer entity with PENDING→DISPATCHED→RECEIVED/CANCELLED workflow, auto-generated transfer numbers
- **TransferLineItem**: Per-item transfer lines with ordered vs received quantity tracking
- **ItemParLevel**: Min/max stock levels per item per outlet
- **LowStockAlert**: Active→Acknowledged→Resolved lifecycle for low stock notifications
- **TransferStatus enum**: PENDING, DISPATCHED, RECEIVED, CANCELLED with transition validation

### Service Layer
- **TransferService**: Create transfer (validates source != dest, sufficient stock), dispatch (STOCK_OUT source), receive (STOCK_IN dest), cancel (reversal if dispatched)
- **LowStockService**: Get low stock items (balance < min level), set par levels, acknowledge/resolve alerts

### API Layer
- **TransferController**: 8 endpoints — create, dispatch, receive, cancel, in-transit, list, detail, line items
- **LowStockController**: 5 endpoints — low stock alerts, set par level, list par levels, acknowledge, resolve

### Deviations
- **MapStruct expression syntax**: Used `ignore = true` for lineItemCount instead of expression (same pattern as previous plans)
- **GenericGenerator import**: Used fully qualified `org.hibernate.annotations.GenericGenerator` in new entities to avoid import conflicts

## Verification
- `mvn compile` succeeds
- StockTransfer workflow enforces valid state transitions
- Dispatch creates STOCK_OUT, receive creates STOCK_IN
- Cancel of dispatched transfer creates reversal
- Low stock alerts computed against par levels
- All LOW-01~03 requirements covered

## Commits
- `b60b768` feat(02-04): build stock transfer + low stock alerts
