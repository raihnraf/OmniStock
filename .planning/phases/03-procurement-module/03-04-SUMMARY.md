---
phase: 03-procurement-module
plan: 04
subsystem: procurement
tags: [goods-receipt, cross-module-event, po-status-update, price-history]
dependency_graph:
  requires: [03-01, 03-02, 03-03]
  provides: [RECV-01, RECV-02, RECV-03, RECV-04]
  affects: [04-cost-control-module]
tech_stack:
  added: [ApplicationEventPublisher]
  patterns: [event-publishing, status-computation, price-change-recording]
key_files:
  created:
    - src/main/java/com/omnistock/procurement/domain/GoodsReceipt.java
    - src/main/java/com/omnistock/procurement/domain/GoodsReceiptLineItem.java
    - src/main/java/com/omnistock/procurement/repository/GoodsReceiptRepository.java
    - src/main/java/com/omnistock/procurement/repository/GoodsReceiptLineItemRepository.java
    - src/main/java/com/omnistock/procurement/service/GoodsReceiptService.java
    - src/main/java/com/omnistock/procurement/api/GoodsReceiptController.java
    - src/main/java/com/omnistock/procurement/dto/GoodsReceiptRequest.java
    - src/main/java/com/omnistock/procurement/dto/GoodsReceiptResponse.java
    - src/main/java/com/omnistock/procurement/dto/GoodsReceiptLineItemRequest.java
    - src/main/java/com/omnistock/procurement/dto/GoodsReceiptLineItemResponse.java
    - src/main/java/com/omnistock/procurement/mapper/GoodsReceiptMapper.java
    - src/main/resources/db/migration/V9__procurement_goods_receipt.sql
  modified: []
decisions:
  - "GoodsReceivedEvent published synchronously via ApplicationEventPublisher — inventory listener creates STOCK_IN"
  - "PO status auto-updated via purchaseOrderService.updatePOStatus() after each receipt"
  - "Price history recorded when actual cost differs from agreed price via supplierService.recordPriceChange()"
  - "Receiver ID simplified to 'system' placeholder — would be resolved from SecurityContext in production"
metrics:
  duration: ~10min
  completed: 2026-05-20
---

# Phase 3 Plan 04: Goods Receipt + Cross-Module Event Summary

**One-liner:** Goods receipt against PO with actual quantity/cost capture, partial delivery support, GoodsReceivedEvent publishing for inventory STOCK_IN trigger, and automatic PO status computation.

## What Was Built

GoodsReceipt entity with auto-generated GR number, PO reference, outlet scoping via Hibernate @Filter. GoodsReceiptLineItem entity capturing actual quantity and actual unit cost per received item. GoodsReceiptService with the most critical integration points in procurement: validates PO status (ISSUED or PARTIALLY_RECEIVED only), validates cannot receive more than ordered quantity, publishes GoodsReceivedEvent for each received line item (triggering inventory STOCK_IN), auto-updates PO status (PARTIALLY_RECEIVED or FULLY_RECEIVED), and records price history when actual cost differs from agreed price. GoodsReceiptController exposes 5 REST endpoints. Flyway V9 creates 2 tables with proper constraints and indexes.

## Deviations from Plan

None - plan executed exactly as written.

## Verification

- `mvn compile` succeeds
- Goods receipt only works against ISSUED or PARTIALLY_RECEIVED POs
- Cannot receive more than ordered quantity per line item
- GoodsReceivedEvent published for each received line item (RECV-03)
- PO status auto-updated to PARTIALLY_RECEIVED or FULLY_RECEIVED (RECV-02, RECV-04)
- Price history recorded when actual cost differs from agreed price
- All 4 RECV requirements covered: RECV-01, RECV-02, RECV-03, RECV-04

## Self-Check: PASSED
