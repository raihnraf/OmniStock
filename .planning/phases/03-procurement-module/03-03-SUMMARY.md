---
phase: 03-procurement-module
plan: 03
subsystem: procurement
tags: [purchase-order, pr-to-po-conversion, receipt-tracking]
dependency_graph:
  requires: [03-01, 03-02]
  provides: [PO-01, PO-02, PO-03, PO-04]
  affects: [03-04]
tech_stack:
  added: []
  patterns: [status-enum-canTransitionTo, po-number-generation, computed-status-from-line-items]
key_files:
  created:
    - src/main/java/com/omnistock/procurement/domain/POStatus.java
    - src/main/java/com/omnistock/procurement/domain/PurchaseOrder.java
    - src/main/java/com/omnistock/procurement/domain/POLineItem.java
    - src/main/java/com/omnistock/procurement/repository/PurchaseOrderRepository.java
    - src/main/java/com/omnistock/procurement/repository/POLineItemRepository.java
    - src/main/java/com/omnistock/procurement/service/PurchaseOrderService.java
    - src/main/java/com/omnistock/procurement/api/PurchaseOrderController.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseOrderRequest.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseOrderResponse.java
    - src/main/java/com/omnistock/procurement/dto/POLineItemRequest.java
    - src/main/java/com/omnistock/procurement/dto/POLineItemResponse.java
    - src/main/java/com/omnistock/procurement/mapper/PurchaseOrderMapper.java
    - src/main/resources/db/migration/V8__procurement_purchase_order.sql
  modified: []
decisions:
  - "PO number uses AtomicLong counter (in-memory) matching PR/Transfer pattern"
  - "PO status computed from POLineItem quantities via computeStatus() method — not manually set"
  - "PR-to-PO conversion uses ItemSupplier price as agreedUnitPrice, falling back to PR estimated price"
  - "POLineItem.receive() validates cannot receive more than ordered quantity"
metrics:
  duration: ~10min
  completed: 2026-05-20
---

# Phase 3 Plan 03: Purchase Order + PR-to-PO Conversion Summary

**One-liner:** Purchase order management with PR-to-PO conversion, direct PO creation, and receipt-tracking status (DRAFT→ISSUED→PARTIALLY_RECEIVED→FULLY_RECEIVED) computed from line item quantities.

## What Was Built

POStatus enum with `canTransitionTo()` validation. PurchaseOrder entity with auto-generated PO number, two static factories (fromPurchaseRequest and createDirect), `issue()` method, and `computeStatus()` that derives status from POLineItem received quantities. POLineItem entity with ordered/received quantity tracking and `receive()` method that validates cannot receive more than ordered. PurchaseOrderService with PR-to-PO conversion (copies line items, uses ItemSupplier prices), direct PO creation, issuance, and status computation. PurchaseOrderController exposes 7 REST endpoints. Flyway V8 creates 2 tables with proper constraints and indexes.

## Deviations from Plan

None - plan executed exactly as written.

## Verification

- `mvn compile` succeeds
- POStatus enum enforces valid transitions
- PO number auto-generated in PO-YYYYMMDD-NNNN format
- PR-to-PO conversion only works for APPROVED PRs
- Direct PO creation bypasses PR for urgent orders
- PO status computed from line item quantities (not manually set)
- POLineItem.receive() validates cannot receive more than ordered
- All 4 PO requirements covered: PO-01, PO-02, PO-03, PO-04

## Self-Check: PASSED
