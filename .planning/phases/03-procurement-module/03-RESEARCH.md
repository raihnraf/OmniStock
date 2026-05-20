# Research: Procurement Module — F&B Purchase Request → PO → Goods Receipt

**Phase:** 03-procurement-module
**Date:** 2026-05-20

## Domain Overview

F&B procurement follows a three-stage workflow: **Purchase Request → Purchase Order → Goods Receipt**. This is the supply chain backbone — outlets request materials, purchasing approves and orders from suppliers, and receiving confirms what actually arrived.

### Why This Matters for OmniStock

Procurement is where actual costs enter the system. Purchase prices from goods receipt flow into the weighted average cost calculation (Phase 4 recipe costing depends on this). Without accurate procurement data, recipe costing is fiction.

## Architectural Responsibility Map

| Tier | Responsibility | Entities |
|------|---------------|----------|
| **Supplier Tier** | Master data for who we buy from | Supplier, ItemSupplier, SupplierPriceHistory |
| **Request Tier** | Outlet-level demand signaling | PurchaseRequest, PurchaseRequestLineItem |
| **Order Tier** | Purchasing-level commitment | PurchaseOrder, POLineItem |
| **Receipt Tier** | Actual cost capture + stock trigger | GoodsReceipt, GoodsReceiptLineItem, GoodsReceivedEvent |

## Standard Stack

**Do NOT hand-roll:**
- Status workflow state machines — use enum with `canTransitionTo()` validation (matches Phase 2 OpnameStatus/TransferStatus pattern)
- Number generation — use auto-incrementing sequence with prefix format (matches Phase 2 TRF-YYYYMMDD-NNNN pattern)
- Audit trail — use existing AuditRecord + AuditActionType from shared (PR_CREATE, PR_APPROVE, PR_REJECT, PO_CREATE, PO_ISSUE, GR_CREATE already defined)
- Outlet scoping — use Hibernate @Filter pattern from Phase 1/2
- DTO mapping — use MapStruct componentModel=spring (established pattern)
- Exception handling — use GlobalExceptionHandler pattern, add new exceptions as needed

**Key libraries already in project:**
- Spring Data JPA (repositories, @Entity, @Filter)
- MapStruct 1.6.3 (DTO mapping)
- Flyway 12.x (migrations — V6+ needed)
- Springdoc OpenAPI 3.0.3 (API docs)
- Spring Security (method-level @PreAuthorize)
- ApplicationEventPublisher (domain events)

## Cross-Module Integration Pattern

**Critical constraint:** All three business modules (inventory, procurement, costcontrol) are CLOSED with `allowedDependencies = {"shared"}`. No business module can import from another.

**Event pattern for cross-module communication:**
1. Events shared between modules must live in `com.omnistock.shared.event.*`
2. Publisher module calls `ApplicationEventPublisher.publishEvent()`
3. Listener module uses `@ApplicationModuleListener` or `@EventListener`
4. Both modules import from `shared` — no boundary violation

**GoodsReceivedEvent** (procurement → inventory):
- Lives in `com.omnistock.shared.event.GoodsReceivedEvent`
- Contains: itemId (UUID), outletId (UUID), quantity (BigDecimal), unitCost (BigDecimal), poNumber (String), receivedAt (Instant)
- Inventory module listens and creates STOCK_IN StockMovement

**Item reference in procurement entities:**
- Procurement cannot import `com.omnistock.inventory.domain.Item`
- Store `itemId` as UUID column (no JPA @ManyToOne to Item)
- Validation of item existence happens at service layer (call shared repository or accept eventual consistency)

## Common Pitfalls

1. **Goods receipt without stock-in trigger** — The #1 failure mode. Goods receipt MUST publish GoodsReceivedEvent. Integration test must verify: receipt → event published → STOCK_IN created.

2. **PO status not reflecting receipt progress** — PO status (partially received / fully received) must be computed from GoodsReceiptLineItem quantities vs POLineItem ordered quantities. Don't manually set PO status — derive it.

3. **Price history not captured** — Every goods receipt records actual cost. This must update SupplierPriceHistory. Without this, Phase 4 recipe costing uses stale prices.

4. **PR approval without audit trail** — AUDT-02 requires every PR/PO action records who performed it and when. Use existing AuditRecord pattern.

5. **Circular dependency via ItemSupplier** — ItemSupplier links Item (inventory) to Supplier (procurement). Since procurement can't import inventory, store itemId as UUID. Consider putting ItemSupplier in procurement (it's supplier-centric).

6. **Partial receipt edge cases** — When receiving 50 of 100 ordered: PO status → partially received. When receiving remaining 50: PO status → fully received. Handle the boundary condition correctly.

7. **Goods receipt cost differs from PO cost** — Actual invoice cost may differ from PO agreed price. Both must be tracked. PO tracks agreed price, GoodsReceipt tracks actual cost. Variance analysis comes later.

## Entity Design Notes

### Supplier
- Name, code (unique), contact person, email, phone, address
- Lead time (days), payment terms (NET 30, COD, etc.)
- Active flag (soft delete)
- Outlet-scoped? No — suppliers are global (shared across outlets). Purchasing Manager manages suppliers centrally.

### ItemSupplier
- Links Item (by UUID) to Supplier
- Supplier-specific price (BigDecimal)
- Purchase unit (the unit the supplier sells in — may differ from item's base unit)
- Active flag
- Composite unique: (itemId, supplierId)

### SupplierPriceHistory
- Records every price change for a supplier-item pair
- Previous price, new price, effective date, changed by
- Automatically updated on goods receipt when actual cost differs

### PurchaseRequest
- PR number: PR-YYYYMMDD-NNNN
- Requester (Outlet Manager / Chef), outlet, preferred supplier
- Status: DRAFT → SUBMITTED → APPROVED / REJECTED
- Rejection reason (when rejected)
- Line items: item, requested quantity, estimated price

### PurchaseOrder
- PO number: PO-YYYYMMDD-NNNN
- Created from approved PR OR directly (for urgent orders)
- Supplier, outlet, issuing user (Purchasing Manager)
- Status: DRAFT → ISSUED → PARTIALLY_RECEIVED → FULLY_RECEIVED
- Line items: item, ordered qty, received qty, agreed unit price

### GoodsReceipt
- GR number: GR-YYYYMMDD-NNNN
- Links to PO (required — cannot receive without PO)
- Receiving user, received date
- Line items: PO line item reference, actual qty received, actual unit cost
- Note: Actual cost may differ from PO agreed price

## Security / RBAC Mapping

| Role | Procurement Permissions |
|------|------------------------|
| Admin | Full access to all procurement data |
| Purchasing Manager | Create/approve POs, manage suppliers, view all outlet inventory |
| Outlet Manager | Create PRs, view own outlet procurement |
| Chef | Create PRs, view own outlet procurement |
| Cost Control | Read-only access to procurement data (reports) |
| Finance | Read-only access to procurement data (reports) |
| Staff | Receive goods against PO (at own outlet) |

## Flyway Migration Strategy

Next migration: **V6__procurement_supplier_management.sql**
- supplier table
- item_supplier table
- supplier_price_history table

**V7__procurement_purchase_request.sql**
- purchase_request table
- purchase_request_line_item table

**V8__procurement_purchase_order.sql**
- purchase_order table
- po_line_item table

**V9__procurement_goods_receipt.sql**
- goods_receipt table
- goods_receipt_line_item table

## Confidence Assessment

| Area | Confidence | Reason |
|------|------------|--------|
| Procurement workflow pattern | HIGH | Standard F&B domain, well-understood |
| Spring Modulith cross-module events | MEDIUM | Event must be in shared module to avoid boundary violation |
| ItemSupplier without JPA relationship | HIGH | UUID reference pattern is established and safe |
| PO status auto-computation | HIGH | Derived from line item quantities, not manually set |
| Price history on goods receipt | HIGH | Straightforward audit pattern |
