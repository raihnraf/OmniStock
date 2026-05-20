# Architecture Research

**Domain:** Multi-outlet F&B Inventory & Cost Control Backend
**Researched:** 2026-05-20
**Confidence:** HIGH (Spring Modulith patterns from official docs + Context7; F&B domain from established industry patterns)

## Standard Architecture

### System Overview

```
┌──────────────────────────────────────────────────────────────────────┐
│                         API Layer (REST)                             │
│  Spring Security + JWT  |  Springdoc-OpenAPI  |  Global Exception   │
├──────────────────────────────────────────────────────────────────────┤
│                                                                      │
│  ┌─────────────────┐  ┌──────────────────┐  ┌─────────────────┐     │
│  │   INVENTORY      │  │  COST CONTROL    │  │  PROCUREMENT    │     │
│  │   MODULE          │  │  MODULE           │  │  MODULE          │     │
│  │                   │  │                   │  │                   │     │
│  │  - Stock Items    │  │  - Recipes        │  │  - Suppliers     │     │
│  │  - Movements      │  │  - Menu Costing   │  │  - Purchase Req  │     │
│  │  - Adjustments    │  │  - Food Cost %    │  │  - Purchase Ord  │     │
│  │  - Opname         │  │  - Variance       │  │  - Approvals     │     │
│  │  - Transfers      │  │  - Dashboards     │  │  - Receiving     │     │
│  └───────┬───┬───────┘  └────────┬──────────┘  └───────┬───┬─────┘     │
│          │   │                    │                     │   │           │
│     events│   │uses          events│               events│   │uses       │
│          │   │                    │                     │   │           │
│  ┌───────▼───▼───────────────────▼─────────────────────▼───▼──────┐   │
│  │                    SHARED INFRASTRUCTURE                        │   │
│  │  - Outlet/Tenant context  - User/Role  - Audit  - Categories  │   │
│  └──────────────────────────┬──────────────────────────────────────┘   │
│                              │                                        │
├──────────────────────────────┼────────────────────────────────────────┤
│                         DATA LAYER                                    │
│  ┌──────────────────┐  ┌──────────────┐                              │
│  │   PostgreSQL      │  │    Redis     │                              │
│  │   (persistent)    │  │   (cache)    │                              │
│  └──────────────────┘  └──────────────┘                              │
└──────────────────────────────────────────────────────────────────────┘
```

### Component Responsibilities

| Component | Responsibility | Typical Implementation |
|-----------|----------------|------------------------|
| Inventory Module | Track real-time stock levels across all outlets; handle all stock movements (in, out, transfer, adjustment, opname, waste/spoilage) | Spring Modulith CLOSED module with JPA aggregates; publishes domain events for every stock change |
| Cost Control Module | Calculate recipe costs, menu profitability, food cost percentages; report inventory variance and waste; provide dashboard data | Spring Modulith CLOSED module; consumes inventory events; reads recipe/cost data; computes derived metrics |
| Procurement Module | Manage suppliers, purchase requests, approval workflows, purchase orders, and goods receiving | Spring Modulith CLOSED module; publishes procurement events; consumes inventory low-stock events |
| Shared Infrastructure | Cross-cutting domain concepts (outlet, user, role, audit, ingredient categories) that all modules reference | Not a Modulith module -- shared package accessed by all three modules via named interface or direct package dependency |
| API Layer | REST endpoints, request validation, auth/authorization, OpenAPI docs | Spring MVC controllers in each module's `api` sub-package |
| Event Publication Registry | Persist and track inter-module events for reliable delivery | Spring Modulith JPA starter; automatic retry for failed listeners |

## Recommended Project Structure

```
src/main/java/com/omnistock/
├── OmnistockApplication.java              # @SpringBootApplication entry point
│
├── shared/                                 # Cross-cutting domain (NOT a module)
│   ├── package-info.java                   # @ApplicationModule(type = OPEN)
│   ├── outlet/                             # Outlet entity + repository
│   │   ├── Outlet.java
│   │   └── OutletRepository.java
│   ├── user/                               # User, Role, RBAC
│   │   ├── User.java
│   │   ├── Role.java
│   │   └── UserRepository.java
│   ├── audit/                              # Auditing infrastructure
│   │   └── AuditableEntity.java
│   ├── category/                           # Ingredient/item categories
│   │   ├── ItemCategory.java
│   │   └── ItemCategoryRepository.java
│   └── exception/                          # Shared domain exceptions
│       └── NotFoundException.java
│
├── inventory/                              # INVENTORY MODULE
│   ├── package-info.java                   # @ApplicationModule(type = CLOSED,
│   │                                       #   allowedDependencies = "shared")
│   ├── api/                                # @NamedInterface("api") -- exposed to other modules
│   │   ├── package-info.java
│   │   ├── StockItemService.java           # Public query API for stock levels
│   │   └── StockItemSummary.java           # Read model exposed to Cost Control
│   ├── events/                             # @NamedInterface("events") -- event DTOs
│   │   ├── package-info.java
│   │   ├── StockReceived.java
│   │   ├── StockIssued.java
│   │   ├── StockTransferred.java
│   │   ├── StockAdjusted.java
│   │   ├── StockOpnameCompleted.java
│   │   ├── WasteRecorded.java
│   │   └── LowStockDetected.java
│   ├── internal/                           # NOT accessible outside module
│   │   ├── domain/
│   │   │   ├── StockItem.java             # Aggregate root
│   │   │   ├── StockMovement.java         # Movement line (stock in/out/transfer)
│   │   │   ├── StockAdjustment.java       # Adjustment record
│   │   │   ├── StockOpname.java           # Stock opname (physical count)
│   │   │   ├── WasteRecord.java           # Waste/spoilage record
│   │   │   └── Transfer.java             # Inter-outlet transfer
│   │   ├── repository/
│   │   │   ├── StockItemRepository.java
│   │   │   ├── StockMovementRepository.java
│   │   │   ├── StockAdjustmentRepository.java
│   │   │   ├── StockOpnameRepository.java
│   │   │   ├── WasteRecordRepository.java
│   │   │   └── TransferRepository.java
│   │   └── service/
│   │       ├── InventoryManagement.java    # Core service (publishes events)
│   │       ├── StockMovementService.java
│   │       ├── AdjustmentService.java
│   │       ├── OpnameService.java
│   │       └── TransferService.java
│   └── web/                               # REST controllers
│       ├── StockItemController.java
│       ├── StockMovementController.java
│       ├── AdjustmentController.java
│       ├── OpnameController.java
│       ├── TransferController.java
│       └── WasteController.java
│
├── costcontrol/                            # COST CONTROL MODULE
│   ├── package-info.java                   # @ApplicationModule(type = CLOSED,
│   │                                       #   allowedDependencies = {"shared", "inventory::api", "inventory::events"})
│   ├── api/                                # @NamedInterface("api")
│   │   ├── package-info.java
│   │   ├── RecipeQueryService.java         # Public recipe/cost query API
│   │   └── FoodCostReportService.java      # Public reporting API
│   ├── events/                             # @NamedInterface("events")
│   │   ├── package-info.java
│   │   ├── RecipeCostChanged.java
│   │   └── FoodCostThresholdBreached.java
│   ├── internal/
│   │   ├── domain/
│   │   │   ├── Recipe.java                # Aggregate root
│   │   │   ├── RecipeItem.java            # Ingredient line in recipe
│   │   │   ├── Menu.java                  # Menu item (sellable)
│   │   │   ├── MenuRecipe.java            # Menu-to-recipe link
│   │   │   ├── FoodCostRecord.java        # Daily/period food cost snapshot
│   │   │   └── InventoryVariance.java     # Variance record (opname vs book)
│   │   ├── repository/
│   │   │   ├── RecipeRepository.java
│   │   │   ├── MenuRepository.java
│   │   │   ├── FoodCostRecordRepository.java
│   │   │   └── InventoryVarianceRepository.java
│   │   ├── service/
│   │   │   ├── RecipeCostingService.java   # Calculates cost per recipe
│   │   │   ├── MenuCostingService.java     # Calculates menu profitability
│   │   │   ├── FoodCostService.java        # Daily food cost computation
│   │   │   ├── VarianceService.java        # Variance analysis
│   │   │   └── DashboardService.java       # Aggregates dashboard data
│   │   └── listener/
│   │       ├── InventoryEventListener.java  # @ApplicationModuleListener
│   │       └── ProcurementEventListener.java
│   └── web/
│       ├── RecipeController.java
│       ├── MenuController.java
│       ├── FoodCostController.java
│       ├── VarianceController.java
│       └── DashboardController.java
│
├── procurement/                            # PROCUREMENT MODULE
│   ├── package-info.java                   # @ApplicationModule(type = CLOSED,
│   │                                       #   allowedDependencies = {"shared", "inventory::api", "inventory::events"})
│   ├── api/                                # @NamedInterface("api")
│   │   ├── package-info.java
│   │   ├── PurchaseOrderQueryService.java  # Public PO query API
│   │   └── SupplierQueryService.java       # Public supplier query API
│   ├── events/                             # @NamedInterface("events")
│   │   ├── package-info.java
│   │   ├── PurchaseRequestCreated.java
│   │   ├── PurchaseRequestApproved.java
│   │   ├── PurchaseRequestRejected.java
│   │   ├── PurchaseOrderCreated.java
│   │   └── GoodsReceived.java
│   ├── internal/
│   │   ├── domain/
│   │   │   ├── Supplier.java              # Aggregate root
│   │   │   ├── PurchaseRequest.java       # Aggregate root
│   │   │   ├── PurchaseRequestItem.java   # Line item
│   │   │   ├── PurchaseOrder.java         # Aggregate root
│   │   │   ├── PurchaseOrderItem.java     # Line item
│   │   │   └── GoodsReceipt.java          # Goods received record
│   │   ├── repository/
│   │   │   ├── SupplierRepository.java
│   │   │   ├── PurchaseRequestRepository.java
│   │   │   ├── PurchaseOrderRepository.java
│   │   │   └── GoodsReceiptRepository.java
│   │   ├── service/
│   │   │   ├── SupplierManagement.java
│   │   │   ├── PurchaseRequestService.java
│   │   │   ├── PurchaseOrderService.java  # Generates PO from approved PR
│   │   │   ├── ApprovalService.java       # PR approval/rejection workflow
│   │   │   └── GoodsReceiptService.java   # Receiving against PO
│   │   └── listener/
│   │       └── InventoryEventListener.java  # Listens for LowStockDetected
│   └── web/
│       ├── SupplierController.java
│       ├── PurchaseRequestController.java
│       ├── PurchaseOrderController.java
│       └── GoodsReceiptController.java
│
└── config/                                 # Spring configuration classes
    ├── SecurityConfig.java
    ├── RedisConfig.java
    └── OpenApiConfig.java
```

### Structure Rationale

- **shared/ as OPEN module:** Outlet, User, and Category are foundational domain concepts needed by all business modules. Making it an OPEN module with no access restrictions avoids boilerplate while keeping it in the module verification system.
- **Three CLOSED business modules:** Each business module (inventory, costcontrol, procurement) is CLOSED by default, meaning only their base package and explicitly named interfaces (`api`, `events`) are accessible to other modules. This enforces real boundaries.
- **Named interfaces `api` and `events`:** The `api` named interface exposes read-only query services for cross-module queries. The `events` named interface exposes event record types that other modules can listen to. This dual-interface pattern is the primary integration mechanism.
- **`internal/` for implementation details:** All domain logic, repositories, and internal services live under `internal/` and are inaccessible to other modules. Spring Modulith's verification test will fail if another module reaches into `internal/`.
- **Controllers in `web/` not `api/`:** REST controllers are implementation details, not part of the module's API surface. Putting them in `web/` keeps the `api/` package focused on programmatic integration.

## Architectural Patterns

### Pattern 1: Event-Driven Module Integration

**What:** Modules communicate primarily through Spring application events rather than direct bean references. The publishing module owns the event definition and publishes via `ApplicationEventPublisher`. Consuming modules listen via `@ApplicationModuleListener`.

**When to use:** For any state change in one module that another module needs to react to. This is the default inter-module communication pattern in Spring Modulith.

**Trade-offs:**
- (+) Loose coupling -- modules can evolve independently
- (+) Easy to add new consumers without modifying publishers
- (+) Event Publication Registry guarantees delivery (JPA-backed)
- (-) Eventual consistency for async listeners -- not always appropriate
- (-) Harder to trace request flow across modules at development time
- (-) Event schema changes need careful versioning

**Example:**
```java
// --- INVENTORY MODULE (publisher) ---

// Event record in inventory/events/ package
public record StockReceived(
    UUID stockItemId,
    UUID outletId,
    BigDecimal quantity,
    BigDecimal unitCost,
    Instant receivedAt
) {}

// Service in inventory/internal/
@Service
@RequiredArgsConstructor
public class InventoryManagement {

    private final ApplicationEventPublisher events;
    private final StockItemRepository stockItems;

    @Transactional
    public void receiveStock(UUID stockItemId, BigDecimal quantity, BigDecimal unitCost) {
        var item = stockItems.findById(stockItemId).orElseThrow();
        item.addStock(quantity, unitCost);
        stockItems.save(item);

        events.publishEvent(new StockReceived(
            stockItemId, item.getOutletId(), quantity, unitCost, Instant.now()
        ));
    }
}

// --- COST CONTROL MODULE (consumer) ---

@Component
@RequiredArgsConstructor
class InventoryEventListener {

    private final FoodCostService foodCostService;

    @ApplicationModuleListener
    void on(StockReceived event) {
        // Recalculate food cost with new unit cost
        foodCostService.recalculateForOutlet(event.outletId());
    }
}

// --- PROCUREMENT MODULE (consumer) ---

@Component
@RequiredArgsConstructor
class InventoryEventListener {

    private final PurchaseRequestService prService;

    @ApplicationModuleListener
    void on(LowStockDetected event) {
        // Auto-suggest purchase request for low stock items
        prService.suggestRestock(event.stockItemId(), event.outletId());
    }
}
```

### Pattern 2: Synchronous Query via Named Interface API

**What:** When a module needs current-state data from another module (not a reaction to events), it calls a query service exposed through the `api` named interface. This is a deliberate, restricted form of direct coupling.

**When to use:** For read-only queries where you need the current state immediately -- e.g., Cost Control module querying current stock levels and unit costs to compute recipe costs in real time.

**Trade-offs:**
- (+) Immediate consistency -- you get current data
- (+) Simple to understand and implement
- (-) Creates a compile-time dependency between modules
- (-) Must be declared in `allowedDependencies` or the verification test fails

**Example:**
```java
// --- INVENTORY MODULE api/ named interface ---
@Service
public class StockItemService {

    private final StockItemRepository repository;

    public Optional<StockItemSummary> getStockItemSummary(UUID stockItemId) {
        return repository.findById(stockItemId)
            .map(item -> new StockItemSummary(
                item.getId(),
                item.getName(),
                item.getCurrentStock(),
                item.getAverageUnitCost(),
                item.getOutletId()
            ));
    }

    public List<StockItemSummary> getStockItemsByOutlet(UUID outletId) {
        return repository.findByOutletId(outletId).stream()
            .map(item -> new StockItemSummary(/* ... */))
            .toList();
    }
}

// --- COST CONTROL MODULE using the API ---
@Service
@RequiredArgsConstructor
public class RecipeCostingService {

    private final StockItemService stockItemService;  // from inventory::api
    private final RecipeRepository recipes;

    public BigDecimal calculateRecipeCost(UUID recipeId) {
        var recipe = recipes.findById(recipeId).orElseThrow();
        BigDecimal totalCost = BigDecimal.ZERO;

        for (var item : recipe.getItems()) {
            var stock = stockItemService.getStockItemSummary(item.getStockItemId());
            BigDecimal unitCost = stock
                .map(StockItemSummary::averageUnitCost)
                .orElse(item.getFallbackCost());
            totalCost = totalCost.add(unitCost.multiply(item.getQuantity()));
        }
        return totalCost;
    }
}
```

### Pattern 3: Aggregate Root with Domain Events

**What:** Each module's core entities are modeled as JPA aggregate roots. State changes go through methods on the aggregate, which also record domain events. A unit-of-work interceptor publishes these events when the transaction commits.

**When to use:** For all write operations in the Inventory and Procurement modules where state transitions must be tracked and other modules notified.

**Trade-offs:**
- (+) Business logic is encapsulated in the domain model, not scattered across services
- (+) Events are published atomically with state changes
- (-) More code than anemic CRUD models
- (-) Requires discipline to keep aggregates small

**Example:**
```java
// Aggregate root in inventory/internal/domain/
@Entity
public class StockItem {

    @Id
    private UUID id;
    private String name;
    private UUID outletId;
    private BigDecimal currentStock;
    private BigDecimal averageUnitCost;

    // Business method -- not a setter
    public void addStock(BigDecimal quantity, BigDecimal unitCost) {
        // Weighted average cost calculation
        var totalOldValue = this.averageUnitCost.multiply(this.currentStock);
        var totalNewValue = unitCost.multiply(quantity);
        this.currentStock = this.currentStock.add(quantity);
        this.averageUnitCost = totalOldValue.add(totalNewValue)
            .divide(this.currentStock, 2, RoundingMode.HALF_UP);
    }

    public void issueStock(BigDecimal quantity) {
        if (quantity.compareTo(currentStock) > 0) {
            throw new InsufficientStockException(name, currentStock, quantity);
        }
        this.currentStock = this.currentStock.subtract(quantity);
    }
}
```

## Data Flow

### Request Flow

```
[HTTP Request]
    |
    v
[Security Filter (JWT)] --> [Controller (module/web/)]
    |
    v
[Service (module/internal/service/)]
    |
    v
[Aggregate Root (module/internal/domain/)] --> [Repository (JPA)]
    |
    v
[ApplicationEventPublisher] --> [Event Publication Registry (JPA table)]
    |
    v
[@ApplicationModuleListener (other module)] --> [That module's service/repo]
    |
    v
[HTTP Response] <-- [Controller returns DTO]
```

### Key Data Flows

1. **Goods Receiving updates Inventory:** When procurement receives goods (GoodsReceiptService), it publishes `GoodsReceived` event. Inventory module listens and calls `InventoryManagement.receiveStock()`, which updates stock levels and average cost, then publishes `StockReceived` event. Cost Control listens to `StockReceived` and recalculates recipe costs if the unit cost changed.

2. **Stock Opname triggers Variance:** When inventory completes a stock opname (physical count), the `StockOpnameCompleted` event fires with book vs. actual quantities. Cost Control listens and creates `InventoryVariance` records. These feed into the daily food cost report and waste analysis.

3. **Low Stock triggers Procurement suggestion:** When inventory detects stock below reorder point, it publishes `LowStockDetected`. Procurement listens and can auto-suggest a purchase request (if configured) or surface an alert to the purchasing manager.

4. **Recipe Costing reads Inventory:** When Cost Control calculates a recipe cost, it synchronously queries `StockItemService` (from inventory::api) for current unit costs. This is a read-only cross-module query, not an event flow. The result feeds into food cost percentage calculation and menu profitability analysis.

5. **Purchase Request Approval Flow:** PurchaseRequest is created (draft) -> submitted for approval -> approved/rejected. On approval, `PurchaseRequestApproved` event fires. PurchaseOrderService listens and generates a PO. On PO creation, `PurchaseOrderCreated` event fires. This is a state machine within the Procurement module.

6. **Daily Food Cost Computation:** A scheduled job (or manual trigger) in Cost Control computes daily food cost: (opening stock + purchases - closing stock) / revenue. This reads from Inventory (stock levels, movements) and Procurement (purchase totals) via their `api` named interfaces.

### State Management

```
[PostgreSQL] <-- primary state store for all modules
    |
    +-- inventory schema tables (stock_items, stock_movements, adjustments, opname, waste, transfers)
    +-- costcontrol schema tables (recipes, recipe_items, menus, food_cost_records, variances)
    +-- procurement schema tables (suppliers, purchase_requests, purchase_orders, goods_receipts)
    +-- shared tables (outlets, users, roles, categories)
    +-- modulith tables (event_publication -- managed by Spring Modulith)
    |
[Redis] <-- cache layer
    |
    +-- stock level cache (per outlet, TTL 5min, invalidated on stock movement)
    +-- recipe cost cache (invalidated on StockReceived with cost change)
    +-- dashboard data cache (TTL 1min for cost control dashboard)
    +-- JWT token blacklist
```

## Module Dependency Graph

```
                    ┌─────────┐
                    │ SHARED  │
                    └────┬────┘
                         │ (all modules depend on shared)
            ┌────────────┼────────────┐
            v            v            v
     ┌──────────┐  ┌───────────┐  ┌──────────┐
     │INVENTORY │  │   COST    │  │PROCURE-  │
     │          │  │ CONTROL   │  │  MENT    │
     └──┬───┬───┘  └──┬───┬───┘  └──┬───┬───┘
        │   │         │   │         │   │
        │   │  events │   │ api     │   │ events
        │   └─────────┘   │ query   │   └─────┐
        │       api       │         │         │
        └─────────────────┘         └─────────┘
  Cost Control reads inventory    Procurement reads
  stock levels via api;           inventory stock levels
  listens to inventory events     via api; listens to
  for cost recalculation          inventory low-stock events
```

**Dependency rules (enforced by Spring Modulith):**
- Inventory depends on: shared only (no cross-module dependencies)
- Cost Control depends on: shared, inventory::api, inventory::events
- Procurement depends on: shared, inventory::api, inventory::events
- Cost Control and Procurement do NOT depend on each other (no direct coupling)

## Suggested Build Order

The build order is driven by dependency direction and domain complexity.

| Phase | Module/Component | Rationale |
|-------|------------------|-----------|
| 1 | Shared Infrastructure + Auth | Everything depends on outlets, users, roles, JWT. Must exist first. Also sets up project skeleton, Spring Modulith config, Docker Compose (PostgreSQL + Redis). |
| 2 | Inventory Module | Inventory is the foundation of F&B cost control. Stock levels and movements are the data that Cost Control and Procurement consume. Build this first because it has zero cross-module dependencies (only shared). Core aggregates: StockItem, StockMovement, Transfer, Adjustment, Opname, WasteRecord. |
| 3 | Procurement Module | Procurement depends on Inventory (reads stock levels, listens for low-stock). It does NOT depend on Cost Control. Building it before Cost Control means we can test the full goods-receiving-to-inventory flow end-to-end. Core aggregates: Supplier, PurchaseRequest, PurchaseOrder, GoodsReceipt. |
| 4 | Cost Control Module | Cost Control is the most read-heavy and analytically complex module. It consumes data from both Inventory and Procurement. Building it last means both data sources are available for integration testing. Core aggregates: Recipe, Menu, FoodCostRecord, InventoryVariance. Dashboard API is the capstone. |

**Phase ordering rationale:**
- Shared first because it has zero business dependencies but everything depends on it.
- Inventory before Procurement because Procurement needs to update inventory on goods receipt. Inventory must be stable first.
- Procurement before Cost Control because food cost calculation needs purchase data (cost of goods purchased). Procurement provides this via its events.
- Cost Control last because it is primarily a consumer of data from the other two modules. Its value (dashboards, variance, food cost %) is only visible when underlying data exists.

## Scaling Considerations

| Scale | Architecture Adjustments |
|-------|--------------------------|
| 1-5 outlets | Single PostgreSQL instance is fine. Modular monolith with JPA. Redis caching for dashboard data. No changes needed. |
| 5-50 outlets | Add database connection pooling (HikariCP tuned). Increase Redis cache TTLs. Consider read replicas for Cost Control dashboard queries. Module boundaries are future extraction points if needed. |
| 50+ outlets | Consider extracting Cost Control into a separate service (it is read-heavy, analytics-focused). Spring Modulith's event externalization (Kafka/AMQP) supports this -- `@Externalized` on key events. Inventory and Procurement likely stay as a monolith due to transactional consistency needs. |

### Scaling Priorities

1. **First bottleneck: Dashboard queries** -- Cost Control dashboard aggregates data across outlets. At scale, these queries get slow. Mitigate with materialized views or pre-computed summary tables refreshed by event listeners.
2. **Second bottleneck: Event publication registry growth** -- The JPA-backed event log grows with every domain event. Configure `spring.modulith.events.jpa.completion-mode=delete` or schedule regular cleanup of completed publications.

## Anti-Patterns

### Anti-Pattern 1: Cross-Module JPA Relationships

**What people do:** Create `@ManyToOne` or `@OneToMany` JPA relationships between entities in different modules (e.g., Cost Control's `RecipeItem` has a `@ManyToOne` to Inventory's `StockItem`).
**Why it's wrong:** Couples modules at the database level. Makes it impossible to extract a module into a separate service later. Violates Spring Modulith's module boundary verification.
**Do this instead:** Store only the `stockItemId` (UUID) as a simple column in RecipeItem. Resolve the reference at query time by calling `StockItemService.getStockItemSummary(stockItemId)` from the inventory::api named interface.

### Anti-Pattern 2: Sharing JPA Entities Between Modules

**What people do:** Put a `StockItem` entity in a shared package and let both Inventory and Cost Control modules use it directly.
**Why it's wrong:** No module owns the entity. Changes to StockItem break two modules simultaneously. Spring Modulith's verification test cannot enforce boundaries because the entity is in shared space.
**Do this instead:** Inventory module owns the `StockItem` entity (in its internal/ package). Cost Control gets a read-only `StockItemSummary` DTO via the inventory::api named interface. The DTO is defined in the inventory module's api/ package.

### Anti-Pattern 3: God-Object Services

**What people do:** Create a single `InventoryService` that handles stock movements, adjustments, opname, transfers, and waste -- 500+ lines, many responsibilities.
**Why it's wrong:** Violates single responsibility. Hard to test. Hard to understand. Changes to adjustment logic risk breaking transfer logic.
**Do this instead:** One service per aggregate: `StockMovementService`, `AdjustmentService`, `OpnameService`, `TransferService`, `WasteService`. They each call `InventoryManagement` (the aggregate root's service) for the actual stock level update.

### Anti-Pattern 4: Synchronous Chaining Across Modules

**What people do:** Controller in Module A calls Service in Module B, which calls Service in Module C, all in one HTTP request thread.
**Why it's wrong:** Creates tight temporal coupling. If Module C is slow, Module A's HTTP request times out. Impossible to extract modules independently later.
**Do this instead:** Use events for cross-module side effects. Only use synchronous API calls for read-only queries (and keep them simple). If a write operation in one module triggers a write in another, use events.

### Anti-Pattern 5: Storing Computed Values That Other Modules Can Recompute

**What people do:** Cost Control module stores `averageUnitCost` in its own table, duplicating data from Inventory.
**Why it's wrong:** Data drift. When Inventory updates the cost, Cost Control's copy is stale. Leads to incorrect food cost calculations.
**Do this instead:** Cost Control always queries Inventory's `StockItemService` for the current cost. Cache the result in Redis with an appropriate TTL and invalidation strategy. The source of truth is always Inventory.

## Integration Points

### External Services

| Service | Integration Pattern | Notes |
|---------|---------------------|-------|
| PostgreSQL | JPA/Hibernate via Spring Data | Primary persistent store. Use Flyway for schema migration. |
| Redis | Spring Data Redis + Caching | Cache stock levels, recipe costs, dashboard data. JWT blacklist. |
| Docker Compose | Infrastructure orchestration | PostgreSQL + Redis + Application container. Dev/test only. |
| Springdoc OpenAPI | Auto-generated API docs | Swagger UI at /swagger-ui.html. No external integration needed. |

### Internal Boundaries

| Boundary | Communication | Notes |
|----------|---------------|-------|
| Shared <-> Inventory | Direct package dependency (shared is OPEN) | Inventory imports Outlet, User, Category entities directly |
| Shared <-> Cost Control | Direct package dependency (shared is OPEN) | Same as above |
| Shared <-> Procurement | Direct package dependency (shared is OPEN) | Same as above |
| Inventory <-> Cost Control | inventory::api (synchronous query) + inventory::events (async events) | Cost Control queries stock levels; listens for stock change events. One-way: Cost Control depends on Inventory, not vice versa. |
| Inventory <-> Procurement | inventory::api (synchronous query) + inventory::events (async events) | Procurement queries stock levels; listens for low-stock events. One-way dependency. |
| Cost Control <-> Procurement | NONE -- no direct dependency | If Cost Control needs purchase totals for food cost calculation, it queries Procurement::api. But this dependency can be deferred. Initially, food cost uses only inventory data. Add procurement data in a later iteration. |

## Spring Modulith Configuration

### Key Dependencies (Maven)

```xml
<dependencies>
    <!-- Spring Modulith BOM -->
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-bom</artifactId>
        <version>2.0.6</version>
        <type>pom</type>
        <scope>import</scope>
    </dependency>

    <!-- Core + JPA event publication registry -->
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-jpa</artifactId>
    </dependency>

    <!-- Actuator + observability support -->
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-insight</artifactId>
        <scope>runtime</scope>
    </dependency>

    <!-- Test support (module verification, integration tests) -->
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

### Key Properties (application.yml)

```yaml
spring:
  modulith:
    # Republish outstanding events on application restart
    events:
      republish-outstanding-events-on-restart: true
      jpa:
        # Delete completed event publications to prevent table growth
        completion-mode: delete
    # JDBC schema auto-initialization for event publication registry
    events:
      jdbc-schema-initialization:
        enabled: true

management:
  endpoints:
    web:
      exposure:
        include: health,info,modulith
  endpoint:
    modulith:
      enabled: true
```

### Module Verification Test

```java
class ModularityTests {

    @Test
    void verifyModularity() {
        ApplicationModules.of(OmnistockApplication.class).verify();
    }
}
```

This test fails the build if any module violates declared boundaries (e.g., Cost Control reaching into Inventory's `internal/` package).

## Sources

- Spring Modulith official documentation (Context7-verified): https://docs.spring.io/spring-modulith/reference/
- Spring Modulith GitHub (Context7-verified): https://github.com/spring-projects/spring-modulith
- Spring Modulith 2.0.6 compatibility matrix: compiled against Spring Boot 4.0 (confirmed via official appendix)
- Spring Boot 4.0.6 (latest stable as of research date): https://github.com/spring-projects/spring-boot
- F&B domain patterns: established industry knowledge (F&B inventory, recipe costing, procurement workflows are standard across restaurant ERP systems like MarketMan, MarginEdge, Restaurant365)

---
*Architecture research for: Multi-outlet F&B Inventory & Cost Control System*
*Researched: 2026-05-20*
