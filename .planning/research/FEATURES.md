# Feature Research

**Domain:** F&B Inventory & Cost Control (multi-outlet restaurant operations)
**Researched:** 2026-05-20
**Confidence:** MEDIUM

Research based on analysis of leading F&B inventory platforms (MarketMan, MarginEdge, Restaurant365, MezzaByte, xtraChef/Toast, 7shifts, TouchBistro) and the PT Omotesando F&B business context. Web search results were sparse; product page scraping and industry guide analysis provided most data. Confidence is MEDIUM because some feature nuances (especially around RBAC and stock opname workflows) derive from domain knowledge rather than direct documentation of specific products.

## Feature Landscape

### Table Stakes (Users Expect These)

Features F&B operators assume exist. Missing these = system is not usable for real restaurant operations.

| Feature | Why Expected | Complexity | Notes |
|---------|--------------|------------|-------|
| Item master / ingredient catalog | Every inventory system starts here. Items with units, categories, cost prices, and suppliers are the foundation. | MEDIUM | Need unit-of-measure conversion (e.g., case to each to kg). This is a deceptively complex domain concept -- purchase unit vs recipe unit vs count unit. |
| Multi-outlet / multi-location structure | PT Omotesando runs multiple outlets + central kitchen. Without this, the system serves only single-location operators. | MEDIUM | Outlets, central kitchen, warehouse as separate locations. Each has its own stock, users, and purchasing context. |
| Stock-in (receiving) | When goods arrive from suppliers, they must be recorded. This is the most basic inventory movement. | LOW | Record quantity received, link to purchase order, update on-hand stock, capture actual invoice cost. |
| Stock-out (consumption/usage) | Tracking what leaves inventory, whether via POS sales sync or manual recording. | LOW | Manual stock-out for non-POS items (cleaning supplies, staff meals). POS-synced stock-out is a differentiator, not table stakes. |
| Stock transfer between outlets | Multi-outlet operations constantly move ingredients between locations. Missing this breaks multi-outlet value. | MEDIUM | Source outlet decreases, destination outlet increases. Need approval workflow to prevent unauthorized transfers. |
| Stock adjustment | Real inventory never matches theory. Adjustments (corrections) are how operators reconcile discrepancies found during stock opname. | LOW | Simple positive/negative adjustment with reason code. Must be auditable (who adjusted, when, why). |
| Stock opname / stock take | Periodic physical inventory counts are standard F&B practice. Operators count shelves and compare to system numbers. | MEDIUM | Create count sheet, record actual quantities, compare to system quantities, generate variance report. This is the basis for variance analysis. |
| Waste / spoilage tracking | F&B has unique waste concerns -- expired items, spoilage, kitchen errors. Every F&B system tracks this. | LOW | Record wasted items with reason (spoilage, expired, overcooked, dropped). Reduces inventory and feeds cost variance reporting. |
| Supplier management | You cannot purchase without suppliers. Basic supplier records (name, contact, lead time, payment terms) are expected. | LOW | CRUD for suppliers. Link to items they supply (item-supplier mapping with price). |
| Purchase request (PR) | In multi-outlet operations, outlet managers request purchases. This is how purchasing starts. | MEDIUM | Outlet creates PR with items and quantities. Routes to purchasing manager for approval. Status workflow: draft -> submitted -> approved/rejected. |
| Purchase order (PO) generation | Approved PRs become POs sent to suppliers. This is standard procurement workflow. | MEDIUM | Convert approved PR to PO, or create PO directly. PO has line items with agreed prices. Status: draft -> issued -> partially received -> fully received. |
| Goods receipt / receiving against PO | When supplier delivers, operators check against PO. Partial deliveries are common in F&B. | MEDIUM | Receive against PO line items. Capture actual quantity received and actual cost (may differ from PO price). Auto-create stock-in. |
| Recipe / menu item definition | F&B systems must define recipes -- what ingredients go into a dish, in what quantities. | MEDIUM | Recipe header (name, category, selling price) + recipe lines (ingredient, quantity, unit). Yield and portion tracking. |
| Recipe costing (food cost %) | The single most important metric in F&B. What does it cost to make a dish? What is the food cost percentage? | MEDIUM | Calculate cost from ingredient prices. Food cost % = (cost / selling price) x 100. Margin = selling price - cost. |
| Low stock alerts | Operators need to know when items are running low before they run out. | LOW | Threshold-based alerts. Compare on-hand to reorder point/minimum stock level. |
| Basic reporting (COGS, inventory value) | Cost of Goods Sold and inventory valuation are the minimum financial reports any F&B operator expects. | MEDIUM | COGS = beginning inventory + purchases - ending inventory. Inventory value = sum of on-hand x unit cost. |
| User authentication & roles | Every system has login and some form of role-based access. | MEDIUM | JWT access + refresh tokens (per project constraint). Basic role assignment. |
| Audit trail / change log | In cost control systems, every stock movement and financial transaction must be traceable. Operators and finance teams demand this. | LOW | Who did what, when, from which outlet. Event logging on all mutations. |

### Differentiators (Competitive Advantage)

Features that elevate the system above basic CRUD. These demonstrate production-quality F&B domain thinking.

| Feature | Value Proposition | Complexity | Notes |
|---------|-------------------|------------|-------|
| Unit-of-measure conversion engine | F&B purchases in cases, counts in pieces, recipes in grams. Automatic conversion is what separates toy systems from real ones. | HIGH | Item has base unit (e.g., kg). Purchase unit (case of 12 x 500g). Count unit (piece). Recipe unit (gram). Conversion factors link them. This is the #1 domain complexity. |
| Theoretical vs actual food cost comparison | Theoretical cost = what SHOULD have been used based on recipes and sales. Actual cost = what WAS used based on inventory movements. The gap is where waste and theft hide. | HIGH | Requires recipe costing + POS sales data + inventory movements. Variance = theoretical - actual. This is the holy grail of F&B cost control. |
| Cost control dashboard API | Pre-built analytics endpoints that answer the questions F&B operators actually ask: daily food cost, top waste items, outlet cost comparison, purchase trends. | MEDIUM | Aggregate queries over inventory movements, recipes, and purchase data. Not just raw data -- curated KPIs. |
| Recommended selling price calculation | Based on target food cost %, calculate what price a menu item should sell for. Shows the system understands F&B economics, not just data storage. | LOW | Price = recipe cost / target food cost %. Simple math but powerful when combined with recipe costing. |
| Central kitchen / commissary workflow | Central kitchen prep for multiple outlets is a specific F&B pattern. Tracking production at central kitchen and distribution to outlets. | MEDIUM | Central kitchen produces items (e.g., prepped sauces, dough), then distributes to outlets. Needs production recording + inter-outlet transfer. |
| Approval workflows for PR/PO | Multi-step approval prevents unauthorized spending. Different approval thresholds for different roles. | MEDIUM | PR approval by outlet manager, PO approval by purchasing manager. Configurable approval chains. Different dollar thresholds route to different approvers. |
| Inventory variance analysis | After stock opname, the system should explain WHY there is variance, not just report that variance exists. | MEDIUM | Compare theoretical usage (from recipes x sales) to actual usage (from stock movements + opname). Highlight items with largest variance. |
| Supplier price comparison | Track price changes over time per supplier per item. Alert when prices increase. Compare suppliers for same item. | MEDIUM | Historical price tracking per supplier-item pair. Price change alerts. Cross-supplier comparison for same item. |
| Menu engineering / profitability analysis | Classify menu items as stars (high profit, high popularity), plowhorses (low profit, high popularity), puzzles (high profit, low popularity), dogs (low profit, low popularity). | MEDIUM | Requires food cost % + sales volume data (POS integration). Classic F&B management technique. |
| Outlet-level cost comparison | Compare food cost % across outlets. Identifies which outlets are controlling costs and which are bleeding. | LOW | Aggregate COGS per outlet, compare. Simple but powerful for multi-outlet operators. |
| Par level management | Define minimum and maximum stock levels per item per outlet. Drives automated reorder suggestions. | LOW | Par level = ideal stock level. When on-hand falls below par, system suggests reorder quantity = par - on-hand. |
| Stock movement history per item | Full traceability of where an item came from and where it went. | LOW | Chronological log of all movements for an item at an outlet. Useful for audits and investigations. |

### Anti-Features (Commonly Requested, Often Problematic)

Features that seem appealing but create complexity, scope creep, or maintenance burden without proportional value for a portfolio project.

| Feature | Why Requested | Why Problematic | Alternative |
|---------|---------------|-----------------|-------------|
| POS integration (real) | Operators want automatic sales-to-recipe depletion. | Real POS integration requires per-vendor API work. Each POS system (Toast, Clover, Moka, Pawoon) has different APIs. For a portfolio project, this is endless scope with no end. | Design the API endpoint schema for POS sales data ingestion, but implement a manual sales entry or seeded data approach for demo. Show the integration boundary clearly. |
| Real-time inventory (WebSocket/SSE) | "Real-time" sounds modern and impressive. | F&B inventory does not change fast enough to warrant real-time push. Stock movements happen in batches (receiving, end-of-day counts). Real-time adds infrastructure complexity (Redis pub/sub, WebSocket management) with minimal user benefit. | Use standard REST with polling or on-demand refresh. Cache inventory snapshots in Redis with TTL. Update on mutation. This is "near real-time" and sufficient. |
| Invoice OCR / AI scanning | Modern platforms (MezzaByte, MarketMan) advertise AI invoice scanning. | Requires ML model integration, image processing, and edge case handling. This is a product in itself, not a feature. Invoices come in wildly different formats. | Manual invoice entry with line-item linking to PO. Show clean data model. AI scanning is a v2+ ambition. |
| Accounting / general ledger integration | Finance teams want inventory data flowing into accounting. | Double-entry bookkeeping, chart of accounts, journal entries -- this is an entirely different domain. Mixing inventory and accounting creates a system that does neither well. | Export API endpoints that an accounting system could consume. COGS and inventory valuation reports serve as the bridge. Do not build GL. |
| Multi-tenancy / multi-org | "What if we sell this to multiple restaurant groups?" | Adds database isolation, tenant context propagation, and billing complexity. PT Omotesando is a single organization. Multi-tenancy is premature generalization. | Single org with multi-outlet. If multi-tenancy is ever needed, tenant ID is an additive field -- design schema to not block it, but do not implement it. |
| Demand forecasting / AI prediction | MezzaByte advertises AI demand forecasting. | Requires historical sales data, seasonality models, and ML infrastructure. For a portfolio project, this is vaporware. | Provide raw data endpoints (historical usage, purchase trends) that could feed a forecasting model. Do not build the model. |
| Mobile app | "Chefs need to count inventory on a phone." | Mobile app is a frontend project. This is backend-only. Building a mobile app doubles the scope. | Design REST APIs that a mobile app could consume. Responsive API design (pagination, filtering, efficient payloads) shows awareness. |
| Barcode / QR scanning | Speed up stock counting and receiving. | Requires hardware integration and mobile frontend. Camera API, barcode libraries, device testing -- all frontend concerns. | Provide item code / SKU lookup endpoint. A mobile app could use this for scanning. Do not build scanning. |
| Batch cooking / production BOM | Central kitchen produces in batches with yield loss. | Adds a manufacturing layer (BOM, routing, yield tracking). F&B production is simpler than manufacturing -- recipes handle most of this. | Use recipes with yield percentages. Track production as stock-out of raw ingredients + stock-in of finished items. This is sufficient for F&B. |
| Allergen / nutrition tracking | Regulatory compliance feature in some markets. | Requires detailed ingredient composition data per item. Nutritional databases are large and complex. Allergen declarations change by jurisdiction. | Not core to cost control. Add item attributes (tags) that could store allergen flags, but do not build allergen management. |

## Feature Dependencies

```
Item Master (ingredients, units, categories)
    |
    +--requires--> Multi-Outlet Structure (items exist per outlet)
    |
    +--requires--> Unit-of-Measure Conversion (items have multiple units)
    |
    +--enables--> Stock Movements (stock-in, stock-out, transfer, adjustment, waste, opname)
    |                |
    |                +--requires--> Outlet context (each movement belongs to an outlet)
    |                |
    |                +--enables--> Basic Reporting (COGS, inventory value)
    |                |
    |                +--enables--> Variance Analysis (opname vs theoretical)
    |                |
    |                +--enables--> Low Stock Alerts (on-hand vs reorder point)
    |
    +--enables--> Supplier Management
    |                |
    |                +--enables--> Item-Supplier Mapping (who supplies what, at what price)
    |                |
    |                +--enables--> Purchase Request
    |                |                |
    |                |                +--requires--> Approval Workflow
    |                |                |
    |                |                +--enables--> Purchase Order Generation
    |                |                                |
    |                |                                +--enables--> Goods Receipt / Receiving
    |                |                                                |
    |                |                                                +--triggers--> Stock-In
    |                |
    |                +--enables--> Supplier Price Comparison
    |
    +--enables--> Recipe Definition
                     |
                     +--requires--> Unit-of-Measure Conversion (recipe units differ from purchase units)
                     |
                     +--enables--> Recipe Costing (food cost %, margin)
                     |                |
                     |                +--enables--> Recommended Selling Price
                     |                |
                     |                +--enables--> Theoretical vs Actual Cost
                     |                |                |
                     |                |                +--requires--> Sales/POS data (at least manual entry)
                     |                |                |
                     |                |                +--requires--> Stock Movements (actual usage)
                     |                |                |
                     |                |                +--enables--> Variance Analysis
                     |                |
                     |                +--enables--> Menu Engineering (requires sales volume)
                     |
                     +--enables--> Central Kitchen Production (recipe as production template)

User / Role Management
    |
    +--required-by--> All features (access control)
    |
    +--enables--> Approval Workflows (who can approve what)
    |
    +--enables--> Audit Trail (who did what)

Audit Trail
    |
    +--required-by--> Stock Movements
    +--required-by--> Purchase Request / PO
    +--required-by--> Recipe Changes
```

### Dependency Notes

- **Item Master requires UoM Conversion:** Items in F&B are always purchased in one unit (case), counted in another (piece), and used in recipes in a third (gram). Without conversion, recipe costing breaks. This dependency is the most commonly underestimated complexity in F&B systems.
- **Recipe Costing requires UoM Conversion:** A recipe calls for 50g of an onion. The onion was purchased at $25/case of 24 onions, each weighing 200g. You need the conversion chain: case -> each -> gram to calculate that 50g costs $0.26.
- **Theoretical vs Actual Cost requires both Recipes AND Stock Movements:** This is the single most valuable cost control feature, but it depends on having complete recipe data and complete stock movement data. Neither alone is sufficient.
- **Variance Analysis enhances Opname:** Stock opname without variance analysis is just counting. Variance analysis turns counting into cost control insight.
- **Approval Workflows conflict with Speed:** Overly rigid approval chains slow down operations. Need a balance: low-value PRs auto-approved, high-value PRs require manager sign-off.
- **Central Kitchen Production uses Recipes as BOM:** Central kitchen follows recipes to produce items. The recipe serves as the bill of materials. Do NOT build a separate production/BOM module.

## MVP Definition

### Launch With (v1)

Minimum viable product -- what is needed to demonstrate F&B domain competence and validate the core value (accurate food cost visibility).

- [ ] Item Master with UoM conversion -- foundation for everything else; demonstrates F&B domain understanding
- [ ] Multi-Outlet Structure -- without this, the system cannot serve its target user (multi-outlet operator)
- [ ] Stock Movements (in, out, transfer, adjustment, waste, opname) -- core inventory tracking; the reason the system exists
- [ ] Supplier Management + Item-Supplier mapping -- enables purchasing
- [ ] Purchase Request + PO workflow -- demonstrates multi-step business process, not just CRUD
- [ ] Goods Receipt against PO -- closes the procurement loop
- [ ] Recipe Definition + Recipe Costing -- the "cost control" in cost control system
- [ ] User/Role Management with RBAC -- security is non-negotiable
- [ ] Audit Trail -- every stock movement and financial transaction traceable
- [ ] Basic Reporting (COGS, inventory value, food cost per recipe) -- validates the core value proposition

### Add After Validation (v1.x)

Features to add once the core loop works end-to-end.

- [ ] Low stock alerts + par level management -- operational convenience after core tracking works
- [ ] Theoretical vs actual food cost comparison -- the killer feature, but depends on having recipe data AND sales data
- [ ] Cost control dashboard API (daily food cost, variance, top waste, outlet comparison) -- builds on reporting foundation
- [ ] Supplier price comparison + price change alerts -- extends supplier management
- [ ] Inventory variance analysis -- extends opname from counting to insight
- [ ] Recommended selling price calculation -- simple once recipe costing exists
- [ ] Outlet-level cost comparison -- simple aggregation query once per-outlet COGS exists

### Future Consideration (v2+)

Features to defer until core is validated and stable.

- [ ] Central kitchen / commissary production workflow -- specific operational pattern, not all operators need this
- [ ] Menu engineering / profitability analysis -- requires sales volume data (POS integration boundary)
- [ ] POS sales data ingestion API -- design the schema now, implement the endpoint later
- [ ] Export API for accounting systems -- bridge to external systems
- [ ] Historical trend analytics -- requires accumulated data over time

## Feature Prioritization Matrix

| Feature | User Value | Implementation Cost | Priority |
|---------|------------|---------------------|----------|
| Item Master + UoM Conversion | HIGH | HIGH | P1 |
| Multi-Outlet Structure | HIGH | MEDIUM | P1 |
| Stock Movements (all 6 types) | HIGH | MEDIUM | P1 |
| User/Role Management + RBAC | HIGH | MEDIUM | P1 |
| Audit Trail | HIGH | LOW | P1 |
| Supplier Management | HIGH | LOW | P1 |
| Purchase Request + PO Workflow | HIGH | MEDIUM | P1 |
| Goods Receipt / Receiving | HIGH | MEDIUM | P1 |
| Recipe Definition + Costing | HIGH | MEDIUM | P1 |
| Basic Reporting (COGS, inventory value) | HIGH | MEDIUM | P1 |
| Low Stock Alerts | MEDIUM | LOW | P2 |
| Par Level Management | MEDIUM | LOW | P2 |
| Theoretical vs Actual Food Cost | HIGH | HIGH | P2 |
| Cost Control Dashboard API | HIGH | MEDIUM | P2 |
| Recommended Selling Price | MEDIUM | LOW | P2 |
| Variance Analysis | HIGH | MEDIUM | P2 |
| Supplier Price Comparison | MEDIUM | MEDIUM | P2 |
| Outlet Cost Comparison | MEDIUM | LOW | P2 |
| Central Kitchen Production | MEDIUM | MEDIUM | P3 |
| Menu Engineering | MEDIUM | MEDIUM | P3 |
| POS Data Ingestion API | MEDIUM | MEDIUM | P3 |

**Priority key:**
- P1: Must have for launch -- forms the complete core loop
- P2: Should have, add when core is stable -- extends value significantly
- P3: Nice to have, future consideration -- specialized or dependent on external data

## Competitor Feature Analysis

| Feature | MarketMan | MarginEdge | Restaurant365 | MezzaByte | Our Approach |
|---------|-----------|------------|---------------|-----------|--------------|
| Inventory tracking | Real-time, automated | Auto-comparison, mobile counting | Multi-location control | AI-powered, live updates | Standard CRUD + stock movement ledger. Near real-time via Redis cache. No AI claims. |
| UoM conversion | Yes (implied) | Yes (implied) | Yes | Yes | First-class conversion engine. Purchase unit, count unit, recipe unit per item with conversion factors. |
| Purchasing | Distributor integrations, auto-order | Integrated order mgmt + transfers | Purchasing + receiving workflows | AI ordering, PO mgmt | PR -> Approval -> PO -> Goods Receipt. Manual but complete workflow. No AI, no distributor integration. |
| Recipe costing | Yes | Real-time ingredient pricing, theoretical food cost | Recipe mgmt, item cost tracking | AI-powered, real-time | Recipe lines with ingredient costs. Food cost %, margin, recommended price. Theoretical vs actual as v1.x. |
| Cost control | 5% food cost reduction claim | Daily P&Ls, price alerts, waste tracking | Food + liquor cost control | COGS/profitability reports | Cost control dashboard API with daily food cost, variance, waste ranking, outlet comparison. |
| Waste tracking | Predictive AI | Waste tracking | Waste reduction tools | Waste trends | Simple waste recording with reason codes. Aggregate in reporting. No prediction. |
| Multi-location | Centralized control | Unified cross-location | Standardized multi-location | Centralized management | Outlet + central kitchen + warehouse as locations. Inter-outlet transfers. Per-outlet reporting. |
| POS integration | Yes (multiple) | Yes | Yes | Yes | NO real integration. Design API schema. Manual sales entry for demo. |
| Invoice scanning | No | Yes (no manual entry) | AI dashboards | AI invoice scanning | Manual entry only. Link receipt lines to PO. |

### Key Differentiation Insight

The competitive landscape (MarketMan, MarginEdge, Restaurant365, MezzaByte) is converging on AI-powered features (invoice scanning, demand forecasting, auto-ordering). These are marketing differentiators but not core value. The core value remains: **accurate, timely food cost visibility**. Our approach should demonstrate deep F&B domain understanding (UoM conversion, theoretical vs actual cost, proper stock opname workflow) rather than chasing AI features that require ML infrastructure.

## Domain-Specific Feature Details

### F&B-Specific Stock Movement Types

F&B inventory has more movement types than generic warehouse systems. The complete set:

1. **Stock-In (Receiving):** Goods received from supplier against PO. Increases on-hand.
2. **Stock-Out (Usage/Consumption):** Items used in production or service. Decreases on-hand. Can be manual (kitchen usage) or POS-derived (sales).
3. **Transfer (Inter-outlet):** Move items between locations. Decreases source, increases destination. Requires approval in multi-outlet setups.
4. **Adjustment (Correction):** Fix discrepancies found during counting or auditing. Can be positive or negative. Always requires reason code.
5. **Opname (Stock Take):** Periodic physical count. Not a movement itself, but generates adjustments. The comparison of counted vs system quantities drives the adjustment.
6. **Waste/Spoilage:** Specific type of stock-out for items that are discarded. Tracked separately because waste is a cost control KPI. Reasons: expired, spoiled, overcooked, dropped, contamination.

### F&B-Specific Unit of Measure Patterns

The UoM problem is the single most underestimated complexity in F&B inventory:

- **Purchase UoM:** The unit the supplier sells in (case, carton, bag, bottle)
- **Count UoM:** The unit used during stock opname (each, piece, bottle)
- **Recipe UoM:** The unit used in recipes (gram, ml, tablespoon, piece)

Example chain:
- Purchase: 1 case of olive oil = $48.00
- Case contains: 12 bottles x 750ml
- Recipe calls for: 30ml olive oil
- Cost per recipe use: $48 / (12 x 750) x 30 = $0.16

Without automated conversion, recipe costing is manual and error-prone. This is why UoM conversion is a P1 differentiator.

### F&B-Specific RBAC Roles

| Role | Typical Permissions | Scope |
|------|-------------------|-------|
| Admin | Full system access, user management, configuration | All outlets |
| Purchasing Manager | Create/approve PO, manage suppliers, view all outlet inventory | All outlets (purchasing scope) |
| Outlet Manager | View outlet inventory, create PR, approve transfers, view outlet reports | Own outlet |
| Chef | View outlet inventory, record waste/usage, view recipes and costs | Own outlet |
| Cost Control | View all reports, variance analysis, recipe costs, no stock mutation rights | All outlets (read-only) |
| Finance | View COGS, inventory valuation, purchase history, no stock mutation rights | All outlets (read-only) |
| Staff | Record stock movements (receiving, waste), count inventory during opname | Own outlet (limited) |

Key insight: Cost Control and Finance roles have **read-only** access to operational data. They are analysts, not operators. This distinction prevents accidental data mutation by non-operational staff.

### F&B-Specific Cost Control Metrics

| Metric | Formula | Why It Matters |
|--------|---------|---------------|
| Food Cost % | (Cost of ingredients / Selling price) x 100 | The primary KPI. Target: 25-35% for full-service, 20-30% for QSR. |
| COGS | Beginning Inventory + Purchases - Ending Inventory | Total cost of goods used in a period. |
| Theoretical Food Cost | Sum of (recipe cost x units sold) | What cost should have been based on sales. |
| Actual Food Cost | COGS for the period | What cost actually was. |
| Cost Variance | Theoretical Food Cost - Actual Food Cost | Positive variance = waste, theft, over-portioning. |
| Inventory Variance % | (System Qty - Counted Qty) / System Qty x 100 | Per-item variance after stock opname. |
| Waste % | Waste Value / Total Purchases x 100 | How much purchased value was lost to waste. |
| Inventory Turnover | COGS / Average Inventory Value | How quickly inventory is used. Higher = better (usually). |
| Days of Inventory | Average Inventory / (COGS / Days in Period) | How many days of stock you hold. |

## Sources

- MarketMan product page (marketman.com) -- real-time tracking, 60% counting time reduction, multi-location centralized control, recipe costing, AI-powered features
- MarginEdge product page (marginedge.com) -- auto-comparison of purchased/sold/on-hand, mobile counting, integrated order management + commissary transfers, real-time ingredient pricing, theoretical food cost, daily P&Ls, unified cross-location management
- Restaurant365 via Hotel Tech Report -- inventory management, purchasing/receiving, vendor management, invoice workflows, recipe management, food/liquor cost control, AI dashboards, daily flash reports, multi-location visibility
- MezzaByte product page (mezzabytes.com) -- automated tracking, AI demand forecasting, AI ordering, PO management, AI-powered recipe management, real-time COGS/profitability reports, centralized multi-location management
- 7shifts blog -- perpetual inventory via POS integration, reorder prompts with custom levels, shelf life management, variance tracking, par level-based ordering, CoGS calculation, prime cost tracking
- TouchBistro blog -- physical count sheets, stock organization, unique item IDs, category grouping, COGS calculations, low-stock alerts, ingredient consumption reports, automated reorder points, unit cost tracking, inventory value calculations, waste tracking
- PT Omotesando project context -- multi-outlet F&B operator, premium segment, central kitchen operations, purchasing department, cost control team

---
*Feature research for: F&B Inventory & Cost Control (OmniStock)*
*Researched: 2026-05-20*
