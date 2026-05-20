---
phase: 03-procurement-module
plan: 02
subsystem: procurement
tags: [purchase-request, approval-workflow, status-machine]
dependency_graph:
  requires: [03-01]
  provides: [PURQ-01, PURQ-02, PURQ-03, PURQ-04]
  affects: [03-03, 03-04]
tech_stack:
  added: []
  patterns: [status-enum-canTransitionTo, pr-number-generation, outlet-scoping-filter]
key_files:
  created:
    - src/main/java/com/omnistock/procurement/domain/PRStatus.java
    - src/main/java/com/omnistock/procurement/domain/PurchaseRequest.java
    - src/main/java/com/omnistock/procurement/domain/PurchaseRequestLineItem.java
    - src/main/java/com/omnistock/procurement/repository/PurchaseRequestRepository.java
    - src/main/java/com/omnistock/procurement/repository/PurchaseRequestLineItemRepository.java
    - src/main/java/com/omnistock/procurement/service/PurchaseRequestService.java
    - src/main/java/com/omnistock/procurement/api/PurchaseRequestController.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseRequestRequest.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseRequestResponse.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseRequestLineItemRequest.java
    - src/main/java/com/omnistock/procurement/dto/PurchaseRequestLineItemResponse.java
    - src/main/java/com/omnistock/procurement/mapper/PurchaseRequestMapper.java
    - src/main/resources/db/migration/V7__procurement_purchase_request.sql
  modified: []
decisions:
  - "PR number uses AtomicLong counter (in-memory) matching TransferService pattern"
  - "User.fullName used instead of User.name (entity field is fullName)"
  - "Hibernate @Filter applied to PurchaseRequest for outlet scoping"
  - "Rejection reason passed via request body Map for simplicity"
metrics:
  duration: ~10min
  completed: 2026-05-20
---

# Phase 3 Plan 02: Purchase Request + Approval Workflow Summary

**One-liner:** Purchase request creation with outlet-level demand signaling, PR-YYYYMMDD-NNNN auto-numbering, and multi-role approval workflow (DRAFT→SUBMITTED→APPROVED/REJECTED).

## What Was Built

PRStatus enum with `canTransitionTo()` validation enforcing DRAFT→SUBMITTED→APPROVED/REJECTED transitions. PurchaseRequest entity with auto-generated PR number, status workflow methods (submit/approve/reject), rejection reason tracking, and Hibernate @Filter for outlet scoping. PurchaseRequestLineItem entity for per-item PR lines. PurchaseRequestService with full workflow: create (with line items), submit, approve, reject, plus enrichment with requester name and supplier name. PurchaseRequestController exposes 8 REST endpoints with role-based access control. Flyway V7 creates 2 tables with proper constraints and indexes.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] User.getName() → User.getFullName()**
- **Found during:** Task 2 (compilation)
- **Issue:** Referenced `user.getName()` but User entity field is `fullName` with getter `getFullName()`
- **Fix:** Changed to `requester.get().getFullName()`
- **Files modified:** PurchaseRequestService.java
- **Commit:** 5b46cf4

## Verification

- `mvn compile` succeeds
- PRStatus enum enforces valid transitions
- PR number auto-generated in PR-YYYYMMDD-NNNN format
- Rejection reason required when rejecting (validated in service)
- Hibernate @Filter applied to PurchaseRequest for outlet scoping
- All 4 PURQ requirements covered: PURQ-01, PURQ-02, PURQ-03, PURQ-04

## Self-Check: PASSED
