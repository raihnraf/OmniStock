# Requirements: OmniStock

**Defined:** 2026-05-20
**Core Value:** Accurate, real-time food cost visibility across all outlets — from raw ingredient to menu profitability

## v1 Requirements

### Multi-Outlet Structure

- [ ] **OUTL-01**: Admin can create, update, and deactivate outlets (restaurant, central kitchen, warehouse, head office)
- [ ] **OUTL-02**: Each outlet has its own stock, users, and purchasing context
- [ ] **OUTL-03**: System enforces outlet-level data isolation — users scoped to an outlet can only see their outlet's data
- [ ] **OUTL-04**: Users can be assigned to one or more outlets

### Authentication

- [ ] **AUTH-01**: User can sign up with email and password
- [ ] **AUTH-02**: User can log in and receive JWT access token (short-lived) and refresh token
- [ ] **AUTH-03**: User can refresh access token using valid refresh token
- [ ] **AUTH-04**: User can log out and invalidate refresh token
- [ ] **AUTH-05**: System revokes access of deactivated users via token version check in Redis

### Role-Based Access Control

- [ ] **RBAC-01**: System supports 7 roles: Admin, Purchasing Manager, Outlet Manager, Chef, Cost Control, Finance, Staff
- [ ] **RBAC-02**: Admin has full system access including user management and configuration
- [ ] **RBAC-03**: Purchasing Manager can create/approve POs, manage suppliers, view all outlet inventory
- [ ] **RBAC-04**: Outlet Manager can view own outlet inventory, create PRs, approve transfers, view outlet reports
- [ ] **RBAC-05**: Chef can view own outlet inventory, record waste/usage, view recipes and costs
- [ ] **RBAC-06**: Cost Control and Finance have read-only access to all reports (no stock mutation rights)
- [ ] **RBAC-07**: Staff can record stock movements (receiving, waste) and count inventory during opname at own outlet only
- [ ] **RBAC-08**: API returns 403 Forbidden when user attempts action outside their role or outlet scope

### Audit Trail

- [ ] **AUDT-01**: Every stock movement records who, when, from which outlet, and source document reference
- [ ] **AUDT-02**: Every purchase request/approval/PO records who performed each action and when
- [ ] **AUDT-03**: Recipe changes are logged with before/after values
- [ ] **AUDT-04**: Audit trail is immutable — records cannot be edited or deleted

### Item Master & UoM

- [ ] **ITEM-01**: Admin can create, update, and deactivate ingredient/item records with name, category, base unit, and description
- [ ] **ITEM-02**: Item supports multiple units of measure: purchase unit (e.g., case), count unit (e.g., piece), recipe unit (e.g., gram)
- [ ] **ITEM-03**: System provides UoM conversion engine that converts between purchase, count, and recipe units automatically
- [ ] **ITEM-04**: Recipe costing uses UoM conversion to calculate cost per recipe unit from purchase price (e.g., $48/case → $0.16/30ml)
- [ ] **ITEM-05**: Items can be assigned to one or more suppliers with supplier-specific prices and purchase units

### Stock Movements

- [ ] **STCK-01**: User can record stock-in (receiving) — increases on-hand, links to PO if applicable, captures actual invoice cost
- [ ] **STCK-02**: User can record stock-out (usage/consumption) — decreases on-hand, manual entry for non-POS items
- [ ] **STCK-03**: User can transfer stock between outlets — decreases source, increases destination, requires approval
- [ ] **STCK-04**: User can record stock adjustment (positive/negative) with mandatory reason code
- [ ] **STCK-05**: User can perform stock opname — create count sheet, record actual quantities, compare to system quantities, generate variance
- [ ] **STCK-06**: User can record waste/spoilage with reason codes (expired, spoiled, overcooked, dropped, contamination)
- [ ] **STCK-07**: Current stock balance is computed from immutable append-only stock ledger (never updated in-place)
- [ ] **STCK-08**: Stock balance is cached in Redis and updated on each movement

### Low Stock & Par Levels

- [ ] **LOW-01**: Admin can set minimum stock level (reorder point) and maximum stock level per item per outlet
- [ ] **LOW-02**: System identifies items where on-hand falls below minimum stock level (low stock alerts)
- [ ] **LOW-03**: System suggests reorder quantity = par level - on-hand when item is below reorder point

### Inventory Variance Analysis

- [ ] **VRNC-01**: After stock opname, system calculates variance per item (system qty - counted qty)
- [ ] **VRNC-02**: System calculates variance value (variance qty × weighted average cost)
- [ ] **VRNC-03**: System ranks items by absolute variance value to highlight biggest discrepancies
- [ ] **VRNC-04**: System compares theoretical usage (from recipes × sales) to actual usage (from stock movements + opname)

### Supplier Management

- [ ] **SUPP-01**: Admin can create, update, and deactivate supplier records (name, contact, lead time, payment terms)
- [ ] **SUPP-02**: Items can be mapped to suppliers with supplier-specific prices and purchase units
- [ ] **SUPP-03**: System tracks historical price changes per supplier-item pair

### Purchase Request & Approval

- [ ] **PURQ-01**: Outlet Manager or Chef can create purchase request with items, quantities, and preferred supplier
- [ ] **PURQ-02**: Purchase request follows status workflow: draft → submitted → approved/rejected
- [ ] **PURQ-03**: Purchasing Manager can approve or reject submitted purchase requests
- [ ] **PURQ-04**: Rejected PRs include rejection reason visible to requester

### Purchase Order

- [ ] **PO-01**: Approved PR can be converted to purchase order with line items and agreed prices
- [ ] **PO-02**: PO follows status workflow: draft → issued → partially received → fully received
- [ ] **PO-03**: Purchasing Manager can create PO directly without PR for urgent orders
- [ ] **PO-04**: System tracks PO line items with ordered quantity, received quantity, and unit price

### Goods Receipt

- [ ] **RECV-01**: User can receive goods against PO line items, capturing actual quantity received and actual cost
- [ ] **RECV-02**: System supports partial delivery — PO moves to "partially received" when some but not all items received
- [ ] **RECV-03**: Goods receipt automatically creates stock-in movement for received items
- [ ] **RECV-04**: PO moves to "fully received" when all line items are fully received

### Recipe & Costing

- [ ] **RCPE-01**: Chef or Admin can define recipe with header (name, category, selling price) and recipe lines (ingredient, quantity, unit)
- [ ] **RCPE-02**: Recipe supports yield tracking (output quantity after preparation)
- [ ] **RCPE-03**: System calculates recipe cost using UoM conversion and weighted average cost of ingredients
- [ ] **RCPE-04**: System calculates food cost percentage = (recipe cost / selling price) × 100
- [ ] **RCPE-05**: System calculates margin = selling price - recipe cost
- [ ] **RCPE-06**: System calculates recommended selling price based on target food cost percentage
- [ ] **RCPE-07**: Recipe cost is automatically recalculated when ingredient costs change

### Theoretical vs Actual Food Cost

- [ ] **THAC-01**: System calculates theoretical food cost = sum of (recipe cost × units sold) for a given period
- [ ] **THAC-02**: System calculates actual food cost = COGS for the same period
- [ ] **THAC-03**: System calculates cost variance = theoretical - actual (positive = waste/theft/over-portioning)
- [ ] **THAC-04**: System provides manual sales entry endpoint for demo purposes (POS integration boundary)

### Cost Control & Reporting

- [ ] **RPT-01**: System provides COGS report (beginning inventory + purchases - ending inventory) per outlet and consolidated
- [ ] **RPT-02**: System provides inventory valuation report (sum of on-hand × unit cost) per outlet
- [ ] **RPT-03**: System provides cost control dashboard API with daily food cost, top wasted items, outlet cost comparison, and purchase trends
- [ ] **RPT-04**: System provides outlet-level cost comparison (food cost % across outlets)

## v2 Requirements

### Enhanced Procurement

- **EPROC-01**: Supplier price comparison across suppliers for same item
- **EPROC-02**: Price change alerts when supplier increases price above threshold
- **EPROC-03**: Configurable multi-step approval chains with dollar thresholds

### Advanced Analytics

- **ANLY-01**: Menu engineering / profitability analysis (stars, plowhorses, puzzles, dogs)
- **ANLY-02**: Historical trend analytics over time periods
- **ANLY-03**: Inventory turnover and days-of-inventory metrics

### Integration Boundaries

- **INTG-01**: POS sales data ingestion API schema (designed but not integrated with real POS)
- **INTG-02**: Export API for accounting system consumption

### Operational Features

- **OPER-01**: Central kitchen / commissary production workflow
- **OPER-02**: Barcode/QR item code lookup endpoint (for future mobile scanning)

## Out of Scope

| Feature | Reason |
|---------|--------|
| Real POS integration | Per-vendor API work, endless scope for portfolio project |
| Invoice OCR / AI scanning | ML model integration is a separate product |
| Accounting / GL integration | Different domain — export API is the bridge |
| Multi-tenancy / multi-org | Single organization only; premature generalization |
| Demand forecasting / AI prediction | Requires ML infrastructure and historical data |
| Mobile app | Backend only project |
| Real-time WebSocket/SSE | F&B inventory doesn't change fast enough; REST + Redis cache is sufficient |
| File storage (MinIO/S3) | Not needed for demo project |
| CI/CD pipelines | Docker only per project constraint |
| Allergen / nutrition tracking | Not core to cost control value |

## Traceability

Which phases cover which requirements. Updated during roadmap creation.

| Requirement | Phase | Status |
|-------------|-------|--------|
| OUTL-01 | Phase 1 | Pending |
| OUTL-02 | Phase 1 | Pending |
| OUTL-03 | Phase 1 | Pending |
| OUTL-04 | Phase 1 | Pending |
| AUTH-01 | Phase 1 | Pending |
| AUTH-02 | Phase 1 | Pending |
| AUTH-03 | Phase 1 | Pending |
| AUTH-04 | Phase 1 | Pending |
| AUTH-05 | Phase 1 | Pending |
| RBAC-01 | Phase 1 | Pending |
| RBAC-02 | Phase 1 | Pending |
| RBAC-03 | Phase 1 | Pending |
| RBAC-04 | Phase 1 | Pending |
| RBAC-05 | Phase 1 | Pending |
| RBAC-06 | Phase 1 | Pending |
| RBAC-07 | Phase 1 | Pending |
| RBAC-08 | Phase 1 | Pending |
| AUDT-01 | Phase 1 | Pending |
| AUDT-02 | Phase 1 | Pending |
| AUDT-03 | Phase 1 | Pending |
| AUDT-04 | Phase 1 | Pending |
| ITEM-01 | Phase 2 | Pending |
| ITEM-02 | Phase 2 | Pending |
| ITEM-03 | Phase 2 | Pending |
| ITEM-04 | Phase 2 | Pending |
| ITEM-05 | Phase 2 | Pending |
| STCK-01 | Phase 2 | Pending |
| STCK-02 | Phase 2 | Pending |
| STCK-03 | Phase 2 | Pending |
| STCK-04 | Phase 2 | Pending |
| STCK-05 | Phase 2 | Pending |
| STCK-06 | Phase 2 | Pending |
| STCK-07 | Phase 2 | Pending |
| STCK-08 | Phase 2 | Pending |
| LOW-01 | Phase 2 | Pending |
| LOW-02 | Phase 2 | Pending |
| LOW-03 | Phase 2 | Pending |
| VRNC-01 | Phase 2 | Pending |
| VRNC-02 | Phase 2 | Pending |
| VRNC-03 | Phase 2 | Pending |
| VRNC-04 | Phase 2 | Pending |
| SUPP-01 | Phase 3 | Pending |
| SUPP-02 | Phase 3 | Pending |
| SUPP-03 | Phase 3 | Pending |
| PURQ-01 | Phase 3 | Pending |
| PURQ-02 | Phase 3 | Pending |
| PURQ-03 | Phase 3 | Pending |
| PURQ-04 | Phase 3 | Pending |
| PO-01 | Phase 3 | Pending |
| PO-02 | Phase 3 | Pending |
| PO-03 | Phase 3 | Pending |
| PO-04 | Phase 3 | Pending |
| RECV-01 | Phase 3 | Pending |
| RECV-02 | Phase 3 | Pending |
| RECV-03 | Phase 3 | Pending |
| RECV-04 | Phase 3 | Pending |
| RCPE-01 | Phase 4 | Pending |
| RCPE-02 | Phase 4 | Pending |
| RCPE-03 | Phase 4 | Pending |
| RCPE-04 | Phase 4 | Pending |
| RCPE-05 | Phase 4 | Pending |
| RCPE-06 | Phase 4 | Pending |
| RCPE-07 | Phase 4 | Pending |
| THAC-01 | Phase 4 | Pending |
| THAC-02 | Phase 4 | Pending |
| THAC-03 | Phase 4 | Pending |
| THAC-04 | Phase 4 | Pending |
| RPT-01 | Phase 4 | Pending |
| RPT-02 | Phase 4 | Pending |
| RPT-03 | Phase 4 | Pending |
| RPT-04 | Phase 4 | Pending |

**Coverage:**
- v1 requirements: 72 total
- Mapped to phases: 72
- Unmapped: 0 ✓

---
*Requirements defined: 2026-05-20*
*Last updated: 2026-05-20 after initial definition*
