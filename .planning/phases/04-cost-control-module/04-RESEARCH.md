# Phase 4 Research: Cost Control Module

**Researched:** 2026-05-21
**Phase:** 04-cost-control-module
**Goal:** Recipe definition and costing, theoretical vs actual food cost comparison, variance analysis, and cost control dashboard API.

---

## Standard Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Spring Modulith 2.0.6 | `@ApplicationModuleListener` | Event-driven recipe cost recalculation |
| Spring Data JPA | 4.0.x | Recipe/RecipeLineItem persistence |
| Spring Data Redis | 4.0.x | Recipe cost caching with TTL |
| MapStruct 1.6.3 | Compile-time | Recipe entity → DTO mapping |
| Flyway 12.x | V10, V11 | Schema migrations for recipe + reporting tables |
| Jakarta Validation | 3.1 | DTO validation (`@Positive`, `@NotNull`, `@Size`) |
| Springdoc OpenAPI 3.0.3 | 3.x | Swagger UI for cost control endpoints |

---

## Architecture Patterns

### 1. Recipe Costing Engine Pattern

The recipe costing engine is a **pure computation service** — no state, no persistence. It takes a Recipe entity, resolves each ingredient's cost via UoM conversion + weighted average cost, and returns a computed cost breakdown.

**Formula:**
```
Recipe Total Cost = Σ(RecipeLineItem.quantity × convertedUnitCost)
Food Cost % = (Recipe Total Cost / Selling Price) × 100
Margin = Selling Price - Recipe Total Cost
Yield-Adjusted Cost = Recipe Total Cost / Yield Quantity
Recommended Selling Price = Recipe Total Cost / (1 - Target Food Cost %)
```

**Implementation pattern:** Follow `UnitConversionService` pattern — stateless `@Service` with constructor injection, `@Transactional(readOnly = true)` for cost computation methods. The costing service depends on:
- `UnitConversionService` (from inventory module — convert recipe unit to purchase unit)
- `StockBalanceService` or a new `IngredientCostService` (get weighted average cost per ingredient)

**CRITICAL: CostControl module is CLOSED** — it can only import from `shared`. It cannot directly import `UnitConversionService` from `inventory`. Two options:
- **Option A (Recommended):** Move `UnitConversionService` interface to `shared` module, implementation stays in `inventory`. CostControl imports the shared interface.
- **Option B:** CostControl implements its own unit conversion lookup using `UnitConversionRepository` — but this requires importing inventory domain types, violating module boundaries.
- **Option C (Best for this project):** CostControl uses UUID references only (like procurement does with ItemSupplier). It queries inventory data through a **named interface** or shared repository. Since `UnitConversion` entity lives in inventory, CostControl needs a shared query interface.

**Decision:** Use **Option A** — extract a `UnitConversionQueryService` interface to `shared` module. The inventory module implements it. CostControl depends on the shared interface. This is the cleanest Spring Modulith pattern for cross-module read access.

### 2. Ingredient Cost Resolution Pattern

Weighted average cost is NOT stored on the Item entity — it must be computed from stock movements (STOCK_IN entries with unitCost). The formula:

```
Weighted Average Cost = Σ(movement.quantity × movement.unitCost) / Σ(movement.quantity)
```

This requires querying `StockMovement` table filtered by `movementType = STOCK_IN`. Since CostControl cannot import inventory domain types directly:

**Pattern:** Create a shared `IngredientCostQueryService` interface in `shared` module. Inventory module implements it. The service provides:
- `getWeightedAverageCost(UUID itemId, UUID outletId)` → returns `BigDecimal`
- `getLatestPurchasePrice(UUID itemId, UUID outletId)` → returns `BigDecimal`

This follows the established pattern: procurement already uses `GoodsReceivedEvent` (shared) to communicate with inventory. For read queries, a shared query interface is the Spring Modulith recommended approach.

### 3. Event-Driven Cost Recalculation Pattern

When a GoodsReceivedEvent publishes a price change, recipe costs must be invalidated. Use Spring Modulith's `@ApplicationModuleListener`:

```java
@ApplicationModuleListener
void onPriceChanged(IngredientPriceChangedEvent event) {
    recipeCostCache.invalidateRecipesUsingIngredient(event.itemId());
    // Optionally: trigger async recalculation
}
```

**Event design:** Create `IngredientPriceChangedEvent` in `shared` module. Published by `GoodsReceiptService` (procurement) when actual cost differs from agreed price. Consumed by CostControl module.

**Alternative:** Reuse `GoodsReceivedEvent` — it already contains `itemId` and `unitCost`. CostControl can listen to the same event and invalidate affected recipe caches. This avoids creating a new event type.

**Decision:** **Reuse `GoodsReceivedEvent`** — it already carries the data CostControl needs (itemId, unitCost). CostControl listens to the same event, finds all recipes using that ingredient, and invalidates their cached costs.

### 4. Redis Caching Pattern for Recipe Costs

Follow `StockBalanceService` pattern:
- Cache key: `recipe:cost:{recipeId}:{outletId}`
- TTL: 30 minutes (recipe costs change infrequently — only on price changes)
- Invalidation: On `GoodsReceivedEvent`, delete affected recipe cache entries
- Cache value: Serialized `RecipeCostResponse` DTO

```java
private static final String RECIPE_COST_CACHE_PREFIX = "recipe:cost:";
private static final Duration RECIPE_COST_TTL = Duration.ofMinutes(30);
```

### 5. Theoretical vs Actual Food Cost Pattern

**Theoretical Food Cost:**
```
Theoretical = Σ(recipe.cost × salesEntry.quantitySold)
```
Requires: Recipe cost (from costing engine) + Sales entries (manual for demo).

**Actual Food Cost (COGS):**
```
COGS = Beginning Inventory Value + Purchases Value - Ending Inventory Value
```
Requires:
- Beginning Inventory: Sum of (stock balance × weighted average cost) at period start
- Purchases: Sum of (goods receipt quantity × actual unit cost) within period
- Ending Inventory: Sum of (stock balance × weighted average cost) at period end

**Cost Variance:**
```
Variance = Theoretical - Actual
Positive variance = waste/theft/over-portioning (used more than recipes predict)
Negative variance = under-portioning/data error (used less than recipes predict)
```

**Implementation:** Create a `CostAnalysisService` in CostControl module. It queries:
- Sales entries (from `SalesEntry` entity — new, for manual POS demo)
- Stock movements (via shared query interface)
- Goods receipts (via shared query interface)
- Recipe costs (via costing engine)

### 6. Dashboard Aggregation Pattern

Dashboard endpoints aggregate data across multiple sources. Use Spring Data JPA native queries for performance:

```java
@Query(value = """
    SELECT DATE(sm.created_at) as date,
           SUM(sm.quantity * sm.unit_cost) as totalCost
    FROM stock_movements sm
    WHERE sm.outlet_id = :outletId
      AND sm.movement_type = 'STOCK_OUT'
      AND sm.created_at BETWEEN :start AND :end
    GROUP BY DATE(sm.created_at)
    """, nativeQuery = true)
List<Object[]> getDailyFoodCost(@Param("outletId") UUID outletId, ...);
```

**Dashboard data points:**
- Daily food cost: Aggregated STOCK_OUT values by date
- Top wasted items: Items with highest variance value (from opname data)
- Outlet cost comparison: Food cost % per outlet, ranked
- Purchase trends: Goods receipt costs over time

---

## Architectural Responsibility Map

| Tier | Module | Responsibility |
|------|--------|---------------|
| **Domain** | `costcontrol.domain` | Recipe, RecipeLineItem, RecipeCategory, SalesEntry entities |
| **Domain** | `costcontrol.service` | RecipeCostingService, CostAnalysisService, DashboardService |
| **Repository** | `costcontrol.repository` | RecipeRepository, RecipeLineItemRepository, SalesEntryRepository |
| **API** | `costcontrol.api` | RecipeController, CostAnalysisController, DashboardController |
| **DTO** | `costcontrol.dto` | RecipeRequest/Response, RecipeCostResponse, DashboardResponse |
| **Mapper** | `costcontrol.mapper` | RecipeMapper, SalesEntryMapper |
| **Shared** | `shared.service` | UnitConversionQueryService (interface), IngredientCostQueryService (interface) |
| **Shared** | `shared.event` | GoodsReceivedEvent (reuse existing) |
| **Inventory** | `inventory.service` | UnitConversionQueryServiceImpl, IngredientCostQueryServiceImpl (implement shared interfaces) |

**Module dependency graph:**
```
costcontrol → shared (CLOSED, allowedDependencies = {"shared"})
costcontrol ↛ inventory (NO direct dependency — uses shared query interfaces)
procurement → shared (CLOSED, allowedDependencies = {"shared"})
inventory → shared (CLOSED, allowedDependencies = {"shared"})
```

---

## What NOT to Hand-Roll

| Don't Build | Use Instead |
|-------------|-------------|
| Custom event retry mechanism | Spring Modulith Event Publication Registry (already configured in Phase 1) |
| Manual JSON serialization for Redis | `GenericJackson2JsonRedisSerializer` (already configured in `ModuleConfig`) |
| Hardcoded unit conversion factors | `UnitConversion` entity + `UnitConversionService` (Phase 2) |
| Mutable stock balance | Immutable `StockMovement` ledger + Redis cache (Phase 2) |
| Separate cost tables per outlet | Single table with `outlet_id` + Hibernate `@Filter` (Phase 1 pattern) |
| Real-time POS integration | Manual `SalesEntry` endpoint (THAC-04 — demo boundary) |

---

## Common Pitfalls

### 1. Recipe Cost Uses Stale Prices
**Problem:** Recipe cost cached in Redis doesn't update when ingredient purchase prices change.
**Mitigation:** CostControl module listens to `GoodsReceivedEvent` (already published by procurement). On receipt, find all recipes using the affected ingredient and invalidate their cache entries. The next cost request triggers recalculation with fresh prices.

### 2. Circular Module Dependency
**Problem:** CostControl needs inventory data (unit conversions, stock costs) but inventory cannot depend on costcontrol.
**Mitigation:** Shared query interfaces. Define `UnitConversionQueryService` and `IngredientCostQueryService` in `shared` module. Inventory implements them. CostControl depends only on `shared`.

### 3. Floating-Point Precision in Cost Calculations
**Problem:** Using `double` for monetary calculations causes rounding errors.
**Mitigation:** Use `BigDecimal` everywhere for costs, quantities, and percentages. Set scale to 4 decimal places for unit costs, 2 for currency amounts. Use `RoundingMode.HALF_UP` consistently.

### 4. N+1 Query on Recipe Costing
**Problem:** Costing a recipe with 20 ingredients triggers 20 separate queries for unit conversion + 20 for ingredient costs.
**Mitigation:** Batch queries. Fetch all unit conversions for a recipe's ingredients in one query. Fetch all weighted average costs in one query. Use JPA `@EntityGraph` or native queries with `IN` clauses.

### 5. Yield Percentage Misapplication
**Problem:** Recipe yield (e.g., 1kg raw chicken → 700g cooked) not applied correctly, causing under-costed recipes.
**Mitigation:** Yield is a divisor, not a multiplier. `Cost Per Serving = Total Recipe Cost / (Yield Quantity × Servings Per Yield)`. Store yield quantity and yield unit on Recipe entity.

### 6. Theoretical Cost Without Sales Data
**Problem:** THAC-01 requires units sold, but there's no POS integration.
**Mitigation:** THAC-04 specifies manual sales entry endpoint. Create `SalesEntry` entity with recipe reference + quantity sold + date. This is the demo boundary — real POS would replace this in production.

---

## Flyway Migration Strategy

Next migration: **V10__costcontrol_recipe.sql**

Tables needed:
1. `recipes` — header (id, outlet_id, name, category, selling_price, yield_quantity, yield_unit, is_active, timestamps)
2. `recipe_line_items` — lines (id, recipe_id, item_id, quantity, unit, is_active)
3. `sales_entries` — manual POS demo (id, outlet_id, recipe_id, quantity_sold, sale_date, created_at)

**V11__costcontrol_indexes.sql** — performance indexes for dashboard queries.

---

## Confidence Assessment

| Area | Confidence | Reason |
|------|------------|--------|
| Recipe entity design | HIGH | Straightforward header-lines pattern, well-established in codebase |
| Costing engine formula | HIGH | Standard F&B formulas, well-defined in requirements |
| Cross-module query interfaces | MEDIUM | New pattern for this project — shared interfaces not yet used. Requires inventory module changes. |
| Event-driven cache invalidation | HIGH | Follows established StockBalanceService invalidation pattern |
| Theoretical vs actual calculation | MEDIUM | COGS formula requires careful period boundary handling |
| Dashboard aggregation queries | MEDIUM | Native SQL queries for multi-source aggregation — needs careful testing |
| Weighted average cost computation | MEDIUM | Requires querying stock movements — performance considerations for large datasets |

---

*Research completed: 2026-05-21*
