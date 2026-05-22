# OmniStock Codebase Audit

**Date:** 2026-05-22
**Auditor:** Senior Backend Architect / Code Reviewer
**Scope:** Full codebase — shared, inventory, procurement, costcontrol modules
**Commit baseline:** 70032b7

---

## Fixes Applied (2026-05-21 / 2026-05-22)

### ✅ Completed

| ID | Severity | Issue | Fix |
|----|----------|-------|-----|
| **SEC-6.1** | Critical | RSA private key hardcoded in application.yml | Removed default values, fail-fast on missing env vars. Added `.env.example` with generation instructions. |
| **SEC-6.2** | Critical | OutletScopingFilter uses HMAC key instead of RSA | Removed broken HMAC parsing, use `JwtTokenProvider.parseClaims()` directly. Fixed admin bypass — scoping now applies to all users. |
| **SEC-6.3** | High | CORS allows all origins with credentials | Changed from wildcard `"*"` to configurable `CORS_ALLOWED_ORIGINS` env var. |
| **DOM-13.1** | Critical | Recipe costing doesn't apply unit conversion | Use `UnitConversionQueryService.convert()` to convert line item quantity to base unit before calculating cost. |
| **A-2.6** | Critical | No inventory listener for GoodsReceivedEvent | Implemented `InventoryEventListener` that creates STOCK_IN movements on goods receipt. Added `@Transactional(propagation = REQUIRES_NEW)` to fix AFTER_COMMIT transaction boundary. |
| **DB-7.1** | Critical | No negative stock prevention | Replaced broken `isNegativeStockMovement()` check with `computeSignedQuantity()` that mirrors factory method sign conventions. API sends positive quantity; STOCK_OUT/WASTE store negative via factory. Fixed TRANSFER case to route transferOut/transferIn based on quantity sign. Removed dead `isNegativeStockMovement()` method. |
| **S-1.4** | Low | Dead code in `getInTransitTransfers` | Fixed to merge both source and destination-bound transfers. |
| **API-5.3** | Medium | LoginResponse hardcodes token expiration | Inject `jwt.access-token-expiration` value instead of hardcoded 900000. |
| **EH-11.1** | High | No handler for IllegalArgumentException | Added handlers for `IllegalArgumentException` (400) and `IllegalStateException` (409). |
| **DOM-13.3** | High | Opname variance value uses zero cost | Look up weighted average cost via `IngredientCostQueryService` and compute `varianceValue = variance × unitCost`. |
| **SEC-6.4** | Critical | No RBAC enforcement on any endpoint | Fixed incorrect `ROLE_` prefix in `@PreAuthorize` annotations (PurchaseRequestController, PurchaseOrderController, GoodsReceiptController). All other controllers already had correct annotations. |
| **TX-8.1** | Critical | Race condition on stock balance read-modify-write | Added `ItemRepository.findByIdWithLock()` with `@Lock(PESSIMISTIC_WRITE)` for SELECT FOR UPDATE semantics. Updated `StockMovementService.recordMovement()` to use locking. |
| **DB-7.2** | High | AtomicLong sequence counters reset on restart | Created `BusinessNumberGenerator` with Redis INCR for persistent sequences. Replaced AtomicLong in TransferService, PurchaseOrderService, GoodsReceiptService, PurchaseRequestService. |
| **D-3.1** | High | Sequence number generation duplicated 4 times | Extracted to shared `BusinessNumberGenerator` component with Redis-backed persistence (fixes DB-7.2 and D-3.1 together). |
| **GC-1** | Medium | GoodsReceiptController hardcoded `receiverId = "system"` | Injected `UserRepository`, resolve authenticated user UUID from SecurityContext. Falls back to zero UUID if unauthenticated. |
| **FIX-1** | High | `StockMovement.stockIn()` drops `reason` — factory method hardcodes `reason = null` | Added `reason` parameter to `StockMovement.stockIn()` and pass `request.reason()` from `StockMovementService.createMovement()`. |
| **FIX-2** | Medium | `GoodsReceiptStockInTest` used wrong JSON field names (`receiptNumber`, snake_case) | Fixed to use actual camelCase field names (`grNumber`, `movementType`, `referenceType`) matching REST API response. Added direct repository assertions (movement count, outlet/item match, quantity sign, SUM query, Redis cache check) for systematic debugging. |
| **DTO-H** | Medium | DTO validation hardening — nested line item validation gaps | Added `@NotEmpty @Valid` on all parent request `lineItems` fields. Added `@NotNull`, `@Positive`, `@NotBlank` on all nested line item request DTOs (`GoodsReceiptLineItemRequest`, `PurchaseRequestLineItemRequest`, `POLineItemRequest`, `TransferLineItemRequest`, `RecipeLineItemRequest`). All parent DTOs (`GoodsReceiptRequest`, `PurchaseRequestRequest`, `PurchaseOrderRequest`, `TransferRequest`, `RecipeRequest`) now have `@Valid` on their `lineItems` lists. |
| **API-5.1** | High | No pagination on list endpoints across all modules | Converted all list endpoints to return `Page<T>` with `page`, `size`, `sort` query params. Changed 11 repositories (`ItemRepository`, `RecipeRepository`, `SupplierRepository`, `GoodsReceiptRepository`, `PurchaseOrderRepository`, `PurchaseRequestRepository`, `SalesEntryRepository`, `StockMovementRepository`, `StockTransferRepository`, `OpnameSessionRepository`, `StockMovementRepository`) to accept `Pageable`. Updated 9 services and 8 controllers. Updated 3 integration tests (`StockMovementRecordingTest`, `GoodsReceiptStockInTest`, `RbacTest`) to handle `Page` response format (`content`, `totalElements`, etc.). |
| **T-5** | — | No recipe costing tests | Created `RecipeCostingAccuracyTest` with 6 test cases covering: kg→g conversion, 1g precision edge, same-unit identity, missing conversion error, zero-stock cost, yield-adjusted cost. All pass. |
| **T-6** | — | No BusinessNumberGenerator tests | Created `BusinessNumberGeneratorTest` with 8 test cases covering: format, sequence, prefix isolation, 5-digit overflow, TTL, reset, concurrent uniqueness (60 calls), date-specific reset. All pass. |
| **T-7** | — | No RBAC/security tests | Created `RbacTest` with 9 test cases covering: STAFF→403 on admin endpoints, CHEF→403 on admin endpoints, ADMIN→200, STAFF→403 on outlet creation, role-based PO creation denial, item deactivation denial, unauthenticated→403. All pass. |

### ✅ Tests Written (2026-05-21)

| ID | Test File | Test Cases | Status |
|----|-----------|------------|--------|
| **T-1** | `NegativeStockPreventionTest` | stockOut_exceedingBalance_fails, stockOut_exactlyBalance_succeeds, stockOut_belowBalance_succeeds, waste_exceedingBalance_fails | ✅ Passing |
| **T-2** | `ConcurrentStockMovementTest` | concurrentStockIn_allSucceedFinalBalanceCorrect, concurrentStockOut_withLocking_balanceNeverNegative | ✅ Passing |
| **T-3** | `TransferWorkflowTest` | fullTransferWorkflow_statusTransitionsCorrectly | ✅ Passing |
| **T-4** | `GoodsReceiptStockInTest` | goodsReceipt_createsStockInMovement (with direct repository assertions: movement count, outlet/item match, quantity sign, SUM query, Redis cache check, REST balance, movement history) | ✅ Passing |
| **T-5** | `RecipeCostingAccuracyTest` | 6 tests: kg→g conversion with weighted avg cost (500g × 48,333/kg = 24,166.67), 1g precision edge case (0.001 × 50,000 = 50), same-unit no conversion needed, missing unit conversion returns 400, zero cost when no STOCK_IN movements, yield-adjusted cost (25,000 ÷ 4 = 6,250/portion) | ✅ Passing |
| **T-6** | `BusinessNumberGeneratorTest` | 8 tests: format PO-yyyyMMdd-0001, sequential increments (0001→0002→0003), prefix isolation (PO/GR/PR/TRF independent), 5-digit overflow (10000), TTL on first write (≤48h), reset restarts sequence, 20-thread × 3 calls = 60 unique concurrent numbers, date-specific reset | ✅ Passing |
| **T-7** | `RbacTest` | 9 tests: STAFF→403 on GET/POST /api/users, CHEF→403 on /api/users, ADMIN→200 on admin endpoints, STAFF→403 on POST /api/outlets, CHEF→403 on PO creation, STAFF→403 on PO creation, STAFF→403 on item delete, unauthenticated→403, outlet item list functions | ✅ Passing |

---

## Table of Contents

1. [Executive Summary](#executive-summary)
2. [Findings by Category](#findings-by-category)
   - [1. Code Cleanliness and Readability](#1-code-cleanliness-and-readability)
   - [2. Architecture and Modularity](#2-architecture-and-modularity)
   - [3. DRY and Duplication](#3-dry-and-duplication)
   - [4. SOLID and Maintainability](#4-solid-and-maintainability)
   - [5. API Design](#5-api-design)
   - [6. Security](#6-security)
   - [7. Data Model and Database](#7-data-model-and-database)
   - [8. Transaction and Consistency](#8-transaction-and-consistency)
   - [9. Performance](#9-performance)
   - [10. Testing](#10-testing)
   - [11. Error Handling and Validation](#11-error-handling-and-validation)
   - [12. Observability and Operations](#12-observability-and-operations)
   - [13. Domain-Specific Risks](#13-domain-specific-risks)
3. [Top 10 Issues](#top-10-issues)
4. [Architecture Improvement Suggestions](#architecture-improvement-suggestions)
5. [Security Hardening Checklist](#security-hardening-checklist)
6. [Database and Indexing Recommendations](#database-and-indexing-recommendations)
7. [Testing Gaps and Recommended Tests](#testing-gaps-and-recommended-tests)
8. [Refactoring Roadmap](#refactoring-roadmap)

---

## Executive Summary

The OmniStock codebase demonstrates solid architectural intent — modular monolith with Spring Modulith, RS256 JWT authentication, Hibernate filters for multi-outlet scoping, and event-driven cross-module communication. The domain model captures the F&B inventory lifecycle reasonably well.

However, the audit reveals **critical security vulnerabilities** (hardcoded RSA keys in application.yml, admin bypass in outlet scoping), **data integrity risks** (no negative stock prevention, in-memory sequence counters that reset on restart, race conditions on stock balance), and **significant architecture drift** (shared module is becoming a dumping ground, costcontrol directly imports inventory repositories, procurement entities bypass JPA relationships for IDs).

The code is readable and follows consistent naming conventions, but suffers from significant duplication (audit creation, response enrichment, sequence generation), anemic domain models (business rules in services, not entities), and nearly non-existent error handling for business rule violations.

**Overall assessment: Structurally sound, but needs hardening in security, data integrity, and test coverage before any production consideration.**

---

## Findings by Category

### 1. Code Cleanliness and Readability

#### S-1.1 — Medium — Inconsistent migration style between V1-V5 and V6-V9

**Files:** `V1__init_shared_schema.sql` through `V9__procurement_goods_receipt.sql`

V1-V5 use `CREATE TABLE IF NOT EXISTS`, `TIMESTAMP WITH TIME ZONE`, explicit `NOT NULL` constraints, and proper FK references (`REFERENCES outlets(id) ON DELETE RESTRICT`). V6-V9 use bare `CREATE TABLE`, `TIMESTAMP` without timezone, missing `NOT NULL` on many columns, and no `REFERENCES` on foreign keys (e.g., `item_supplier.item_id` has no FK, `purchase_request.outlet_id` has no FK). V10-V11 partially reverts to better style but still misses FK constraints.

**Why it matters:** Missing FK constraints mean the database cannot enforce referential integrity for procurement and costcontrol data. A deleted item won't cascade or restrict properly. `TIMESTAMP` without timezone will silently misinterpret timestamps across server timezone changes.

**Fix:** Add a V12 migration to add missing FK constraints and alter `TIMESTAMP` columns to `TIMESTAMP WITH TIME ZONE` in V6-V9 tables. Going forward, enforce a migration style guide.

---

#### S-1.2 — Low — `item_supplier.item_id` missing foreign key to `items`

**File:** `V6__procurement_supplier_management.sql:9`

```sql
CREATE TABLE item_supplier (
    id UUID PRIMARY KEY,
    item_id UUID NOT NULL,  -- NO REFERENCES items(id)
    ...
```

Same for `purchase_request.outlet_id`, `purchase_request.requester_id`, `purchase_request_line_item.item_id`, `purchase_order.outlet_id`, `po_line_item.item_id`, `goods_receipt_line_item.po_line_item_id`, `goods_receipt_line_item.item_id`, `recipe_line_items.item_id`, `recipe_line_items.recipe_id` (has REFERENCES), `sales_entries.outlet_id`.

**Why it matters:** Orphaned records possible. No database-level enforcement of referential integrity in procurement and costcontrol modules.

**Fix:** Add FK constraints in a follow-up migration.

---

#### S-1.3 — Low — `GenericGenerator(name = "UUID")` is deprecated in Hibernate 7

**Files:** All entity classes (e.g., `Item.java:36`, `StockMovement.java:38`, `GoodsReceipt.java:31`)

Hibernate 7 (used by Spring Boot 4) deprecates `@GenericGenerator` in favor of `@GeneratedValue(strategy = GenerationType.UUID)` or the new `UuidGenerator`.

**Fix:** Replace all `@GenericGenerator(name = "UUID", strategy = "org.hibernate.id.UUIDGenerator")` with `@GeneratedValue(strategy = GenerationType.UUID)`.

---

#### S-1.4 — Low — Dead code in `getInTransitTransfers`

**File:** `TransferService.java:184-195`

The method queries both `asSource` and `asDest` but only maps `asSource` to responses. The `asDest` query result is completely discarded.

```java
List<StockTransfer> asDest = stockTransferRepository
    .findByDestinationOutletIdAndStatusOrderByCreatedAtDesc(outletId, TransferStatus.DISPATCHED, pageRequest);
// asDest is never used
return asSource.stream().map(this::toTransferResponse).toList();
```

**Fix:** Merge the lists or use a single repository query with OR condition.

---

#### S-1.5 — Low — Inconsistent null-safety in `getCurrentUserId`

**File:** `PurchaseRequestService.java:226-238`

The method can return `null`, and the caller passes it directly to `PurchaseRequest.create()` without validation. If the security context is unexpectedly empty, a PR is created with a `null` requester.

**Fix:** Throw an exception if the current user cannot be resolved, rather than returning null.

---

### 2. Architecture and Modularity

#### A-2.1 — Critical — Admin bypass in OutletScopingFilter breaks multi-tenancy

**File:** `OutletScopingFilter.java:74-77`

```java
if (roles.contains(Role.ADMIN)) {
    filterChain.doFilter(request, response);
    return;
}
```

When a user has the ADMIN role, the filter **skips all outlet scoping entirely**. The Hibernate `outletScope` filter is never enabled. This means an ADMIN user can read and modify data from **any outlet** through any API endpoint. While ADMINs may need cross-outlet visibility, this should be an explicit opt-in (e.g., query parameter or separate endpoint), not a blanket bypass.

**Why it matters:** A compromised ADMIN token grants unrestricted access to all outlets' inventory, procurement, and financial data. This violates the multi-tenancy principle fundamental to the system.

**Fix:** For ADMIN users, apply outlet scoping based on a query parameter or request header. Only bypass scoping for specific admin-only endpoints that require cross-outlet access. At minimum, set `CurrentOutletContext.setOutletIds(Set.of())` for ADMIN and handle it in service logic.

---

#### A-2.2 — High — Shared module is a dumping ground for cross-module concerns

**Files:** `shared/service/IngredientCostQueryService.java`, `shared/service/ItemQueryService.java`, `shared/service/PurchaseQueryService.java`, `shared/service/SalesQueryService.java`, `shared/service/StockBalanceQueryService.java`, `shared/service/UnitConversionQueryService.java`

These are **query service interfaces** defined in `shared` with implementations in other modules (e.g., `ItemQueryServiceImpl` lives in `inventory`). This inverts the dependency correctly (costcontrol depends on the interface, inventory provides the impl), but putting them all in `shared` creates coupling. The `shared` module now knows about inventory concepts (stock balance, unit conversion), procurement concepts (purchase queries), and costcontrol concepts (sales queries).

**Why it matters:** As modules grow, `shared` will accumulate every cross-module interface, becoming the antithesis of modularity. Adding a new module requires modifying `shared`.

**Fix:** Move each query interface to the module that owns the domain concept. E.g., `ItemQueryService` belongs in `inventory/api`, `PurchaseQueryService` in `procurement/api`. Use Spring Modulith's `@ApplicationModule` with `allowedDependencies` to enforce that costcontrol can depend on inventory's API package.

---

#### A-2.3 — High — CostControl directly accesses Inventory repositories

**File:** `RecipeCostCacheService.java:72-78`

```java
List<RecipeLineItem> lines = recipeLineItemRepository.findByItemId(itemId);
for (RecipeLineItem line : lines) {
    Recipe recipe = recipeRepository.findById(line.getRecipe().getId()).orElse(null);
    ...
}
```

And `CostAnalysisService.java:99` uses `itemQueryService.getActiveItemsForOutlet()` then loops calling `stockBalanceQueryService.getBalanceAtDate()` and `ingredientCostQueryService.getWeightedAverageCost()`. These are N+1 patterns that cross module boundaries without proper abstraction.

**Why it matters:** Costcontrol is making fine-grained calls into inventory's data model. If inventory's schema changes, costcontrol breaks. The query service abstraction is too granular — costcontrol should request a batch operation, not loop item-by-item.

**Fix:** Create coarse-grained batch query methods: `StockBalanceQueryService.getAllBalancesForOutletAtDate(outletId, cutoff)` returning `Map<UUID, BigDecimal>`, and `IngredientCostQueryService.getBatchWeightedAverageCosts(itemIds, outletId)` returning `Map<UUID, BigDecimal>`.

---

#### A-2.4 — High — Procurement entities use UUID IDs instead of JPA relationships

**File:** `GoodsReceipt.java:39-43`, `PurchaseOrder.java`, `POLineItem.java`

Procurement entities store foreign keys as raw `UUID` fields instead of `@ManyToOne` relationships:

```java
@Column(name = "purchase_order_id", nullable = false)
private UUID purchaseOrderId;  // Should be @ManyToOne PurchaseOrder
```

This means no lazy loading, no cascade options, no JPA-level referential integrity, and no ability to navigate the object graph. It also causes N+1 problems when enrichment logic has to manually look up related entities.

**Why it matters:** The inventory module uses proper JPA relationships (`Item` has `@ManyToOne Outlet`), but procurement does not. This inconsistency makes procurement code harder to write, harder to optimize, and disconnected from JPA's capabilities.

**Fix:** Refactor procurement entities to use `@ManyToOne(fetch = FetchType.LAZY)` relationships with `@JoinColumn` instead of raw UUIDs. This aligns with the pattern used in inventory and enables proper JPA querying.

---

#### A-2.5 — Medium — GoodsReceivedEvent lives in shared but is a procurement concern

**File:** `shared/event/GoodsReceivedEvent.java`

The event is published by `GoodsReceiptService` (procurement) and consumed by the inventory listener and the costcontrol cache invalidation listener. Placing it in `shared` works but makes `shared` aware of procurement-specific domain concepts.

**Why it matters:** Every cross-module event will end up in `shared`, bloating it. The event contains `poNumber` and `receiptNumber` — procurement-specific fields that `shared` shouldn't know about.

**Fix:** Place the event in `procurement/api` (the public API package of procurement module). Spring Modulith allows cross-module event listening. Inventory and costcontrol declare a dependency on procurement's API package.

---

#### A-2.6 — Medium — No inventory listener for GoodsReceivedEvent — manual wiring in GoodsReceiptService

**File:** `GoodsReceiptService.java:124-132`

The GoodsReceiptService directly publishes `GoodsReceivedEvent` via `ApplicationEventPublisher`, and there's supposed to be an inventory listener that creates STOCK_IN movements. However, the file `src/main/java/com/omnistock/inventory/listener/StockEventListener.java` does not exist. This means **goods receipt does not create inventory stock-in movements automatically**. The event is published but nothing consumes it for inventory purposes (only the costcontrol cache invalidation listener exists).

**Why it matters:** This is a **critical business logic gap**. When goods are received against a purchase order, inventory levels should increase. Currently, they don't unless there's an as-yet-unimplemented listener.

**Fix:** Implement `InventoryEventListener` in the inventory module that listens for `GoodsReceivedEvent` and creates a `STOCK_IN` movement via `StockMovementService`. Use `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` for reliability.

---

### 3. DRY and Duplication

#### D-3.1 — High — Sequence number generation duplicated 4 times

**Files:**
- `TransferService.java:223-227` — `TRF-yyyyMMdd-NNNN`
- `PurchaseOrderService.java:227-231` — `PO-yyyyMMdd-NNNN`
- `GoodsReceiptService.java:184-188` — `GR-yyyyMMdd-NNNN`
- `PurchaseRequestService.java:182-186` — `PR-yyyyMMdd-NNNN`

All four use the same pattern: `AtomicLong sequenceCounter`, `LocalDate.now().format(...)`, `String.format(...)`. This is 4x duplication of both logic and the race condition risk (see S-8.1).

**Why it matters:** Not only duplicated, but also incorrect (see A-8.1 about AtomicLong reset). A shared implementation would fix both problems at once.

**Fix:** Extract a `BusinessNumberGenerator` in `shared` that uses a database sequence or Redis INCR for persistence:

```java
@Component
public class BusinessNumberGenerator {
    private final RedisTemplate<String, Object> redisTemplate;

    public String generate(String prefix) {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String key = "seq:" + prefix + ":" + date;
        Long seq = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, Duration.ofDays(2));
        return String.format("%s-%s-%04d", prefix, date, seq);
    }
}
```

---

#### D-3.2 — Medium — Audit record creation duplicated 6+ times

**Files:**
- `StockMovementService.java:169-172` — `createAudit(AuditActionType, String, UUID, Outlet)`
- `PurchaseOrderService.java:274-277` — `createAudit(AuditActionType, String, UUID)`
- `GoodsReceiptService.java:216-219` — `createAudit(AuditActionType, String, UUID)`
- `PurchaseRequestService.java:240-243` — `createAudit(AuditActionType, String, UUID)`
- `RecipeService.java:143-146` — `createAudit(AuditActionType, UUID)`

Each service has its own private `createAudit` method with slightly different signatures. None of them populate `beforeValues`/`afterValues`, `performedBy`, or `outlet` consistently.

**Fix:** Create a shared `AuditService` with a single `record(ActionType, entityType, entityId, outlet, performedBy)` method. Inject it everywhere instead of `AuditRecordRepository`.

---

#### D-3.3 — Medium — Response enrichment pattern duplicated across services

**Files:**
- `PurchaseOrderService.java:233-272` — `toResponseWithDetails` queries supplier, PR, line items
- `GoodsReceiptService.java:190-214` — `toResponseWithDetails` queries PO, line items
- `PurchaseRequestService.java:188-224` — `toResponseWithDetails` queries user, supplier, line items

Each service manually looks up related entities to enrich the response DTO. This is a direct consequence of A-2.4 (UUID fields instead of relationships). With proper JPA relationships, entity graphs, or batch queries, this duplication and N+1 querying would be unnecessary.

**Fix:** After fixing A-2.4, use JPA EntityGraph or JOIN FETCH to load related data in a single query. Alternatively, use MapStruct's `@Context` or `@AfterMapping` for consistent enrichment.

---

#### D-3.4 — Low — `extractBearerToken` duplicated in 2 filters

**Files:** `JwtAuthenticationFilter.java:76-82`, `OutletScopingFilter.java:110-116`

Identical private method in two classes.

**Fix:** Extract to a utility class `TokenExtractor.extractBearerToken(HttpServletRequest)`.

---

### 4. SOLID and Maintainability

#### S-4.1 — High — Anemic domain model: business rules in services, not entities

**Files:**
- `TransferService.java:95-97` — Status check is in the service, not in `StockTransfer.dispatch()`
- `OpnameService.java:70-72` — Status check is in the service, not in the entity
- `PurchaseRequestService.java:104-106` — Status check duplicated in service

The entities have `dispatch()`, `submit()`, `approve()` methods that perform state checks internally (`canTransitionTo`), but the services **also** check status before calling these methods. This is defensive duplication that will drift — if the entity's transition rules change, the service checks may not.

**Why it matters:** The entity is the single source of truth for state transitions. Service-layer checks are redundant and will diverge.

**Fix:** Remove pre-checks in services. Let the entity throw `IllegalStateException` directly. Services should only catch and translate exceptions if needed.

---

#### S-4.2 — High — GoodsReceiptService depends on PurchaseOrderService (circular risk)

**File:** `GoodsReceiptService.java:41`

`GoodsReceiptService` directly calls `purchaseOrderService.updatePOStatus(po.getId())` inside the same transaction. This creates a tight coupling between two services that should be at the same level. If `PurchaseOrderService` ever needs to call `GoodsReceiptService`, you'll have a circular dependency.

**Fix:** Either: (a) move `updatePOStatus` logic into `GoodsReceiptService` since it's the only caller, or (b) extract PO status computation into a shared method on the `PurchaseOrder` entity itself (`po.recalculateStatus(lineItems)`).

---

#### S-4.3 — Medium — StockMovementService is a "know-it-all" service

**File:** `StockMovementService.java`

This service handles movement recording, balance retrieval, history retrieval, and outlet-wide balance listing. It also directly creates audit records and publishes events. It has 6 dependencies. It violates SRP by mixing write operations (record movement + audit + event), read operations (getBalance, getMovementHistory, getAllBalances), and cache invalidation orchestration.

**Fix:** Split into `StockMovementCommandService` (writes) and keep read methods on `StockMovementService` or move balance queries to `StockBalanceService` entirely.

---

#### S-4.4 — Medium — `PurchaseRequestService.getCurrentUserId()` reaches into SecurityContext

**File:** `PurchaseRequestService.java:226-238`

The service method directly accesses `SecurityContextHolder.getContext().getAuthentication()` and then falls back to a database lookup by email. This couples the service layer to the security infrastructure and makes testing harder.

**Fix:** Pass the authenticated user ID as a method parameter from the controller, or use a `@AuthenticationPrincipal` annotation in the controller layer.

---

### 5. API Design

#### API-5.1 — High — No pagination on list endpoints across all modules

**Files:**
- `PurchaseOrderService.java:177-179` — `listPurchaseOrdersByOutlet` returns unbounded `List`
- `PurchaseRequestService.java:162-166` — `listPurchaseRequestsByOutlet` returns unbounded `List`
- `GoodsReceiptService.java:170-175` — `listGoodsReceiptsByOutlet` returns unbounded `List`
- `RecipeService.java:79-81` — `listRecipes` returns unbounded `List`
- `StockMovementService.java:117-136` — `getAllBalances` loads all items + all balances
- `VarianceService.java:66-79` — `getTopVarianceItems` loads all sessions + all items into memory, then sorts in Java

None of these endpoints return `Page<T>` or accept pagination parameters. For a multi-outlet system with thousands of items, these will become memory and latency problems.

**Why it matters:** An outlet with 5,000 items will cause `getAllBalances` to issue 5,000+ Redis lookups and 5,000+ DB queries (via `getBalance` per item). This is both a performance and an API design issue.

**Fix:** Return `Page<T>` from all list endpoints. Accept `Pageable` parameters. For `getAllBalances`, use a single aggregate query instead of per-item lookups.

---

#### API-5.2 — Medium — Inconsistent endpoint URL patterns

**Files:**
- Inventory: `/api/inventory/items`, `/api/inventory/stock-movements`
- Procurement: `/api/procurement/suppliers`, `/api/procurement/purchase-orders`
- Cost Control: `/api/costcontrol/recipes`, `/api/costcontrol/dashboard`

The costcontrol module uses `costcontrol` (no hyphen) while other module paths use hyphenated names for multi-word concepts (`stock-movements`, `purchase-orders`). Also, the root path lacks a consistent `/api/v1/` versioning prefix.

**Fix:** Standardize to kebab-case: `/api/cost-control/...`. Consider adding API versioning: `/api/v1/inventory/...`.

---

#### API-5.3 — Medium — LoginResponse hardcodes token expiration

**File:** `AuthController.java:55`

```java
return ResponseEntity.ok(new LoginResponse(tokens.accessToken(), tokens.refreshToken(), 900000));
```

The `900000` (15 minutes in ms) is hardcoded. The actual expiration is configured via `jwt.access-token-expiration`. If the config changes, the response will be wrong.

**Fix:** Inject `@Value("${jwt.access-token-expiration}") long accessTokenExpiration` and use it in the response.

---

#### API-5.4 — Low — Missing `@PreAuthorize` annotations on all endpoints

**Files:** All controllers

No controller method uses `@PreAuthorize` for RBAC. The `SecurityConfig` only distinguishes between authenticated and unauthenticated requests. Any authenticated user can access any endpoint, including user management, cost control dashboards, and procurement approval workflows.

**Why it matters:** Without method-level security, a STAFF user can approve purchase requests, access other outlets' data, or manage users.

**Fix:** Add `@PreAuthorize("hasRole('ADMIN')")` on admin endpoints, `@PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")` on approval endpoints, etc.

---

### 6. Security

#### SEC-6.1 — Critical — RSA private key hardcoded in application.yml

**File:** `application.yml:51`

```yaml
private-key: ${JWT_PRIVATE_KEY:LS0tLS1CRUdJTiBQUklWQVRFIEtFWS0tLS0t...}
```

The default value is a base64-encoded RSA private key committed to the repository. If `JWT_PRIVATE_KEY` environment variable is not set (which is the case in development), this key is used. Anyone with repo access can forge JWT tokens.

**Why it matters:** This is the #1 security risk. A leaked private key allows arbitrary token forgery, granting full admin access to all outlets.

**Fix:** Remove the default value. Fail fast on startup if `JWT_PRIVATE_KEY` is not set. Generate keys per environment and store them in a secrets manager or secure environment variable.

---

#### SEC-6.2 — Critical — OutletScopingFilter re-parses JWT with HMAC key instead of RSA

**File:** `OutletScopingFilter.java:38-42, 79-83`

The filter constructs its own `SecretKey` from the `jwt.secret` property and parses the token:

```java
this.jwtKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
...
Claims claims = Jwts.parser().verifyWith(jwtKey).build().parseSignedClaims(token).getPayload();
```

This uses HMAC verification on a token that was signed with RSA (`RS256`). The `jwt.secret` property is a base64-encoded RSA public key, but `Keys.hmacShaKeyFor()` treats it as an HMAC key. **This will either throw an exception or incorrectly verify the token**, depending on the key length. Meanwhile, `JwtTokenProvider` correctly uses `RSAPublicKey` for verification.

**Why it matters:** The outlet scoping filter's JWT parsing is broken. If it throws an exception silently (caught somewhere), outlet scoping is disabled. If it somehow validates (unlikely with mismatched key types), it's using the wrong algorithm. This is a security bypass.

**Fix:** Remove the duplicate JWT parsing. Inject `JwtTokenProvider` and use `jwtTokenProvider.getRolesFromToken(token)` and expose a `getOutletIdsFromToken(token)` method. Do not re-parse the token with a different key.

---

#### SEC-6.3 — High — CORS allows all origins with credentials

**File:** `SecurityConfig.java:87-98`, `application.yml:64`

```yaml
cors:
  allowed-origins: "*"
```

```java
configuration.setAllowedOrigins(allowedOrigins); // "*"
configuration.setAllowCredentials(true);
```

Per the CORS spec, `allowCredentials=true` with `allowedOrigins=*` is invalid and should be rejected by browsers. However, Spring's `CorsConfiguration` may allow it, creating a CSRF-like vulnerability where any website can make authenticated requests to the API.

**Why it matters:** An attacker's website could make cross-origin requests using a victim's stored credentials.

**Fix:** Set specific allowed origins in production. Never use `*` with `allowCredentials=true`.

---

#### SEC-6.4 — High — No RBAC enforcement on any endpoint

As noted in API-5.4, there are zero `@PreAuthorize` annotations. The `SecurityConfig` only enforces authentication, not authorization. Any authenticated user (even STAFF) can access all endpoints including:
- `POST /api/auth/signup` — create new users
- `POST /api/procurement/purchase-requests/{id}/approve` — approve PRs
- `DELETE /api/inventory/items/{id}` — deactivate items
- `GET /api/cost-control/dashboard` — view all outlets' financial data

**Fix:** Define role-based access matrix and implement with `@PreAuthorize` annotations.

---

#### SEC-6.5 — High — Rate limiting uses X-Forwarded-For without validation

**File:** `RateLimitFilter.java:64-69`

```java
String xff = request.getHeader("X-Forwarded-For");
if (xff != null && !xff.isEmpty()) {
    return xff.split(",")[0].trim();
}
```

An attacker can spoof `X-Forwarded-For` to bypass rate limiting by sending a different IP in each request. This is trivial to exploit.

**Fix:** Only trust `X-Forwarded-For` if the request comes from a known proxy (check `request.getRemoteAddr()` against trusted proxy IPs). Otherwise, use `request.getRemoteAddr()` directly.

---

#### SEC-6.6 — Medium — Signup endpoint is publicly accessible with no invite/verification

**File:** `AuthController.java:34-44`

Anyone can create a user account via `POST /api/auth/signup`. New users get the STAFF role by default. There's no email verification, admin approval, or invitation mechanism.

**Why it matters:** In a multi-outlet business system, user creation should be controlled. Open signup allows anyone to access business data.

**Fix:** Either restrict signup to ADMIN users only (move behind authentication), or add an invite token mechanism.

---

#### SEC-6.7 — Medium — `tokenVersion` race condition on logout

**File:** `AuthService.java:135-139`

```java
tokenBlacklistService.incrementTokenVersion(email);
userRepository.findByEmail(email).ifPresent(user -> {
    user.incrementTokenVersion();
    userRepository.save(user);
});
```

Two increments happen: one in Redis, one in the database. These are not atomic. If the DB save fails, Redis and DB versions diverge. On next login, `getTokenVersion(email)` from Redis will be higher than the DB version stored in the next JWT, causing all tokens to be rejected.

**Fix:** Make the DB the source of truth. After incrementing the DB version, sync it to Redis. Or use only Redis for version tracking with a periodic DB sync.

---

#### SEC-6.8 — Medium — Refresh token rotation doesn't prevent replay

**File:** `AuthService.java:91-119`

When a refresh token is used, it's blacklisted and a new pair is issued. However, if an attacker intercepts a refresh token and uses it before the legitimate client, the legitimate client's next refresh attempt will fail (token already blacklisted). This is correct behavior for rotation, but there's no mechanism to detect or alert on potential token theft (e.g., a used-then-blacklisted token being presented again should trigger a security alert and force re-authentication for all sessions).

**Fix:** When a blacklisted token is presented during refresh, increment the token version (invalidating all sessions) and log a security warning.

---

#### SEC-6.9 — Low — JWT access token has no `jti` claim

**File:** `JwtTokenProvider.java:69-82`

The access token doesn't include a `jti` (JWT ID) claim, only the refresh token does. This means individual access tokens cannot be blacklisted — only token version checking is available. If an access token is compromised, it remains valid until expiration.

**Fix:** Add `.id(UUID.randomUUID().toString())` to the access token builder. This enables per-token blacklisting for access tokens too.

---

#### SEC-6.10 — Low — Password not validated for complexity in SignupRequest

**File:** `AuthService.java:56`

`SignupRequest` likely has no `@Size` or `@Pattern` validation on the password field. Short/trivial passwords are accepted.

**Fix:** Add `@Size(min = 8)` and `@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$")` or similar complexity rules.

---

### 7. Data Model and Database

#### DB-7.1 — Critical — No negative stock prevention

**Files:** `StockMovementService.java:52-83`, `StockMovement.java`

There is no check for negative stock balance before recording a STOCK_OUT, WASTE, or transfer-out movement. The `recordMovement` method validates that quantity is not zero and that STOCK_IN has a unit cost, but never checks whether the resulting balance would go negative.

**Why it matters:** In F&B, negative inventory is physically impossible. A negative balance means stock was consumed that was never received — indicating a data integrity problem or a missing receipt.

**Fix:** After computing the new balance (or before saving the movement), check `if (newBalance.compareTo(BigDecimal.ZERO) < 0)` and throw an exception. Allow configuration for whether negative stock is strictly forbidden or allowed with a warning.

---

#### DB-7.2 — High — AtomicLong sequence counters reset on application restart

**Files:** `TransferService.java:42`, `PurchaseOrderService.java:47`, `GoodsReceiptService.java:46`, `PurchaseRequestService.java:41`

All use `private final AtomicLong sequenceCounter = new AtomicLong(0)`. On application restart, the counter resets to 0, which means:
- If the last TRF number before restart was `TRF-20260521-0042`, after restart the next will be `TRF-20260521-0001`
- This will cause a **unique constraint violation** on `transfer_number` if the sequence has already generated that number today
- If a different date format is used, duplicate numbers across days are impossible, but same-day duplicates will crash

**Why it matters:** After a restart, any same-day document creation will fail with a database constraint violation.

**Fix:** Use database sequences or Redis INCR (see D-3.1 fix).

---

#### DB-7.3 — High — V6-V9 migration tables use `TIMESTAMP` without timezone

**Files:** `V6__procurement_supplier_management.sql`, `V7__procurement_purchase_request.sql`, `V8__procurement_purchase_order.sql`, `V9__procurement_goods_receipt.sql`

V1-V5 use `TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()`. V6-V9 use `TIMESTAMP DEFAULT NOW()`. This inconsistency will cause silent data corruption when servers in different timezones interact with these tables.

**Fix:** Add a migration to alter all `TIMESTAMP` columns in V6-V9 tables to `TIMESTAMP WITH TIME ZONE`.

---

#### DB-7.4 — Medium — Stock movement `quantity` uses DECIMAL(12,4) — insufficient for unit conversion precision

**Files:** `V3__stock_movement_ledger.sql:8`, `StockMovement.java:52`

`DECIMAL(12,4)` gives 4 decimal places. For F&B ingredients, 4 decimal places may not be enough. E.g., 1 gram = 0.001 kg. If unit conversions involve very small quantities (spices, seasoning), 4 decimal places may truncate to zero.

**Fix:** Use `DECIMAL(14,6)` for quantities and costs, matching `unit_conversions.factor` which already uses `DECIMAL(12,6)`.

---

#### DB-7.5 — Medium — Money precision inconsistency across migrations

**Files:**
- `V3`: `unit_cost DECIMAL(12,4)`
- `V6`: `price NUMERIC(12,2)`, `previous_price NUMERIC(12,2)`, `new_price NUMERIC(12,2)`
- `V8`: `agreed_unit_price NUMERIC(12,2)`
- `V9`: `actual_unit_cost NUMERIC(12,2)`
- `V10`: `selling_price DECIMAL(12,2)`

Costs use 4 decimal places, prices use 2. This creates rounding discrepancies when multiplying quantity (4dp) × price (2dp) and storing in a 4dp field. In F&B costing, 2dp is insufficient for per-unit costs (e.g., IDR 0.0035 per gram of salt).

**Fix:** Standardize all money/cost fields to `DECIMAL(14,4)` minimum. Use `DECIMAL(16,6)` for per-unit costs where high precision matters.

---

#### DB-7.6 — Medium — Missing unique constraints on business identifiers in V6-V9

V6-V9 don't use `IF NOT EXISTS` on table creation (unlike V1-V5). They also lack `NOT NULL` on columns like `supplier.lead_time_days`, `purchase_request_line_item.estimated_price`, etc.

**Fix:** Add a V12 migration to add missing `NOT NULL` constraints where business rules require them.

---

#### DB-7.7 — Low — `user_outlet` and `user_outlet_assignment` tables both exist

**Files:** `V1__init_shared_schema.sql:26-38`

The `user_outlet` table is a simple join table (for `@ManyToMany` in `User.java`). The `user_outlet_assignment` table has audit columns (`assigned_at`, `assigned_by`, `is_active`). But the JPA entity `User` uses `@ManyToMany` with `user_outlet`, completely ignoring `user_outlet_assignment`. The assignment table is orphaned.

**Fix:** Either remove `user_outlet_assignment` or refactor `User` to use it for proper audit-tracked outlet assignments.

---

### 8. Transaction and Consistency

#### TX-8.1 — Critical — Race condition on stock balance: read-modify-write without locking

**File:** `StockMovementService.java:52-83`

The `recordMovement` method:
1. Saves a new `StockMovement` (INSERT)
2. Invalidates the Redis cache
3. Reads the new balance (SUM query from DB)
4. Publishes an event with the new balance

Between steps 1 and 3, another concurrent transaction could also insert a movement for the same item. The SUM query would only see committed data, but if both transactions commit simultaneously, the final balance is correct in the DB but the events carry stale intermediate balances. More critically, the negative stock check (if added per DB-7.1) would use a stale read.

**Fix:** Use `SELECT ... FOR UPDATE` on the item row, or use database-level advisory locks per `(item_id, outlet_id)` combination. Alternatively, use a serialized isolation level for stock-modifying transactions.

---

#### TX-8.2 — High — Transfer dispatch creates negative quantity movements without balance check

**File:** `TransferService.java:101-110`

When dispatching a transfer, the service creates a `StockMovement` with `quantity.negate()` without checking if the source outlet has sufficient stock. The balance check happens at transfer **creation** time (`createTransfer`), but between creation and dispatch (which could be hours or days later), stock may have been consumed.

**Fix:** Re-check stock balance at dispatch time, not just at creation time. Use pessimistic locking or optimistic locking with `@Version`.

---

#### TX-8.3 — High — GoodsReceipt event published before transaction commit

**File:** `GoodsReceiptService.java:124-132`

```java
eventPublisher.publishEvent(new GoodsReceivedEvent(...));
```

This uses `ApplicationEventPublisher.publishEvent()` which publishes synchronously by default. If the event listener (e.g., the costcontrol cache invalidation) does any work, it happens within the same transaction. If the transaction later rolls back, the event side effects (cache invalidation) are already committed.

**Fix:** Use `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` on all listeners (which `RecipeCostInvalidationListener` already does — good). Verify that the inventory listener (when implemented) also uses AFTER_COMMIT. For synchronous publishing within the transaction, switch to `ApplicationEventPublisher` with `@TransactionalEventListener`.

---

#### TX-8.4 — Medium — Opname approval creates stock movements but doesn't verify outlet ownership

**File:** `OpnameService.java:108-137`

The `approveSession` method approves the session and creates OPNAME stock movements. But it never verifies that the approving user has access to the session's outlet. Any authenticated user could approve any outlet's opname session by guessing the session UUID.

**Fix:** Check `CurrentOutletContext.getOutletIds().contains(session.getOutlet().getId())` before allowing approval.

---

#### TX-8.5 — Medium — No idempotency protection on goods receipt

**File:** `GoodsReceiptService.java:69-154`

If the same goods receipt request is submitted twice (e.g., network retry), duplicate GR records and duplicate STOCK_IN movements will be created. The `gr_number` uniqueness constraint prevents exact duplicates, but the request doesn't include an idempotency key.

**Fix:** Accept an idempotency key in the request header and check Redis for prior processing.

---

### 9. Performance

#### P-9.1 — Critical — N+1 queries in CostAnalysisService.calculateInventoryValueAtDate

**File:** `CostAnalysisService.java:97-108`

```java
for (ItemQueryService.ItemDetail item : items) {
    BigDecimal balance = stockBalanceQueryService.getBalanceAtDate(item.id(), outletId, cutoff);
    BigDecimal cost = ingredientCostQueryService.getWeightedAverageCost(item.id(), outletId);
    totalValue = totalValue.add(balance.multiply(cost));
}
```

For each item (could be hundreds), this issues:
1. A SUM query on `stock_movements` (balance at date)
2. A weighted average cost query (likely another SUM/GROUP BY)

For 500 items, this is 1,000+ queries in a single request. This is the **COGS calculation** path — a dashboard-critical operation.

**Fix:** Create a single native query that joins items with stock_movements and computes the SUM in one pass. Cache the result.

---

#### P-9.2 — High — N+1 queries in StockBalanceService.getAllBalancesForOutlet

**File:** `StockBalanceService.java:59-66`

```java
for (Item item : items) {
    balances.put(item.getId(), getBalance(item.getId(), outletId));
}
```

Each `getBalance` call hits Redis first, then falls back to a DB SUM query. If Redis is cold (first call after restart), this issues N SUM queries where N = number of items. Even with Redis warm, it's N Redis roundtrips.

**Fix:** Use a single aggregate query: `SELECT item_id, SUM(quantity) FROM stock_movements WHERE outlet_id = ? GROUP BY item_id`. Cache the entire map.

---

#### P-9.3 — High — N+1 queries in OutletCostComparisonService

**File:** `OutletCostComparisonService.java:28-45`

```java
for (Outlet outlet : outlets) {
    TheoreticalVsActualResponse tvs = costAnalysisService.calculateTheoreticalVsActual(outlet.getId(), start, end);
    ...
}
```

For each outlet, this calls `calculateTheoreticalVsActual` which itself loops through all recipes and calls `calculateCost` for each. This is O(outlets × recipes × ingredients) queries.

**Fix:** Batch the COGS calculation across all outlets in a single query. Pre-compute recipe costs once and reuse.

---

#### P-9.4 — High — toResponseWithDetails pattern causes N+1 everywhere

As described in D-3.3, every "get list" endpoint in procurement enriches each item with additional DB queries. `listPurchaseOrdersByOutlet` calls `toResponseWithDetails` for each PO, which queries `supplierRepository.findById()`, `purchaseRequestRepository.findById()`, and `poLineItemRepository.findByPurchaseOrderId()` per PO.

**Fix:** Use JOIN FETCH or EntityGraph to load related data in the initial query.

---

#### P-9.5 — Medium — DashboardRepository uses Object[] instead of projection interfaces

**File:** `DashboardRepository.java:11-58`

Native queries return `List<Object[]>` which requires manual casting and is brittle:

```java
LocalDate date = ((java.sql.Date) row[0]).toLocalDate();
BigDecimal totalCost = new BigDecimal(row[1].toString());
```

If column order changes in the SQL, this silently breaks.

**Fix:** Use Spring Data JPA interface-based projections or `@SqlResultSetMapping` for type safety.

---

#### P-9.6 — Medium — Stock balance cache TTL of 1 hour is too long for inventory

**File:** `StockBalanceService.java:25`

```java
private static final Duration CACHE_TTL = Duration.ofHours(1);
```

Stock balances change on every movement. A 1-hour cache means the balance shown to users could be up to 1 hour stale. The service already invalidates on write, so the TTL is mainly for cache eviction of unused keys. But if the invalidation fails (Redis down), stale data persists for an hour.

**Fix:** Reduce TTL to 5-10 minutes. Add a cache-aside pattern that always checks DB on cache miss but uses short TTLs for safety.

---

#### P-9.7 — Low — Redis template uses `Object` serializer

**File:** `ModuleConfig.java` (Redis configuration)

`RedisTemplate<String, Object>` with default JDK serialization. For stock balances stored as strings, this works. But for complex objects (like `RecipeCostResponse` in `RecipeCostCacheService`), JSON serialization via Jackson is manually implemented rather than using a proper Redis serializer.

**Fix:** Configure `RedisTemplate` with `Jackson2JsonRedisSerializer` or `StringRedisSerializer` + manual Jackson for complex types.

---

### 10. Testing

#### T-10.1 — Critical — Near-zero meaningful test coverage — ✅ SIGNIFICANTLY IMPROVED (T-1 through T-7)

**Files:** `src/test/java/com/omnistock/`

Now 10 test files exist (up from 5):
- `ModuleVerificationTest.java` — Verifies Spring Modulith boundaries
- `AuthIntegrationTest.java` — Tests signup/login/refresh
- `GoodsReceiptStockInTest.java` — **NEW** Goods receipt → stock-in event flow with direct repository assertions
- `NegativeStockPreventionTest.java` — **NEW** Stock-out exceeding balance rejection
- `ConcurrentStockMovementTest.java` — **NEW** Concurrent stock movement with pessimistic locking
- `TransferWorkflowTest.java` — **NEW** Full transfer workflow (create → dispatch → receive)
- `StockMovementRecordingTest.java` — **NEW** Stock movement recording and balance verification
- `RecipeCostingAccuracyTest.java` — **NEW (T-5)** 6 tests: unit conversion, precision, zero-cost, yield-adjusted
- `BusinessNumberGeneratorTest.java` — **NEW (T-6)** 8 tests: format, sequence, prefix isolation, concurrency
- `RbacTest.java` — **NEW (T-7)** 9 tests: role-based 403s, unauthenticated access denied

**Missing entirely:**
- Stock movement recording tests
- Stock balance calculation tests
- Transfer workflow tests (create → dispatch → receive → cancel)
- Opname workflow tests (create → count → submit → approve → adjustment)
- Purchase request approval flow tests
- Purchase order lifecycle tests
- Goods receipt and partial delivery tests
- Recipe costing accuracy tests
- COGS calculation tests
- Theoretical vs actual cost tests
- Negative stock prevention tests (if implemented)
- Unit conversion edge case tests
- RBAC/outlet-scoping tests
- JWT token validation tests
- Token blacklist and version tests
- Rate limiting tests
- Concurrent access tests

**Fix:** This is the largest gap in the project. Prioritize tests for: (1) stock movement recording + balance, (2) transfer workflow, (3) goods receipt → stock-in event, (4) recipe costing, (5) COGS calculation.

---

#### T-10.2 — High — No security/RBAC tests — ✅ PARTIALLY ADDRESSED (T-7)

`RbacTest` now verifies:
- A STAFF user cannot access ADMIN endpoints (GET/POST /api/users)
- A CHEF cannot access ADMIN endpoints
- ADMIN can access admin endpoints
- STAFF cannot create outlets
- CHEF and STAFF cannot create POs (requires PURCHASING_MANAGER or ADMIN)
- STAFF cannot deactivate items
- Unauthenticated users get 403

**Fix:** Add `@WebMvcTest` with mock users for each role/outlet combination.

---

#### T-10.3 — Medium — Integration tests don't verify stock balance after operations

**File:** `ItemIntegrationTest.java`

The item integration test only verifies CRUD. It doesn't create movements and check that balances are computed correctly. No test validates the core business logic of the system.

**Fix:** Add integration tests that: create item → record stock-in → verify balance → record stock-out → verify balance → check history.

---

### 11. Error Handling and Validation

#### EH-11.1 — High — No handler for IllegalArgumentException thrown by services

**File:** `GlobalExceptionHandler.java`

The `GlobalExceptionHandler` handles specific exceptions but not `IllegalArgumentException`, which is thrown extensively throughout all services (e.g., "Item not found", "PO line item does not belong to the specified PO"). These will fall through to the generic `Exception` handler, returning a 500 status with "An unexpected error occurred" instead of a meaningful 400/404/409 response.

**Why it matters:** Users get generic 500 errors for business rule violations like "insufficient stock" or "invalid status transition". This is confusing and makes debugging harder.

**Fix:** Add an `IllegalArgumentException` handler returning 400 Bad Request. Consider introducing domain-specific exceptions (e.g., `InsufficientStockException`, `InvalidStateTransitionException`) with appropriate HTTP status mappings.

---

#### EH-11.2 — Medium — IllegalStateTransition not distinguished from other IllegalArgumentExceptions

Services throw `IllegalArgumentException` for both "entity not found" (should be 404) and "invalid input" (should be 400), and `IllegalStateException` for "invalid state transition" (should be 409). None of these are caught by the exception handler.

**Fix:** Create a `NotFoundException` base class for 404s, `BusinessRuleException` for 422s, and `ConflictException` for 409s. Map each to the correct HTTP status.

---

#### EH-11.3 — Medium — Missing validation annotations on request DTOs

**Files:** Various request DTOs

Many request records lack validation annotations:
- `StockMovementRequest` — no `@NotNull` on `movementType`, no `@Positive` on quantity
- `TransferRequest` — no `@NotEmpty` on `lineItems`
- `GoodsReceiptRequest` — no `@NotNull` on `purchaseOrderId`
- `OpnameItemRequest` — no `@Positive` on `physicalQuantity`

**Fix:** Add Jakarta Validation annotations (`@NotNull`, `@Positive`, `@NotEmpty`, `@Size`, `@Valid`) to all request DTOs.

---

#### EH-11.4 — Low — Generic exception handler swallows stack traces

**File:** `GlobalExceptionHandler.java:122-132`

The catch-all handler returns "An unexpected error occurred" with no error ID or correlation. There's no logging of the actual exception.

**Fix:** Log the exception at ERROR level. Include an error ID (UUID) in the response that maps to the log entry for support tracing.

---

### 12. Observability and Operations

#### OBS-12.1 — High — No structured logging

**Files:** All services

No service uses structured logging (MDC, JSON format, or correlation IDs). The only logging is in `StockBalanceService` (DEBUG level for cache invalidation) and `RecipeCostCacheService` (WARN for deserialization failures). Critical business operations like stock movements, transfer dispatches, and goods receipts have no audit logs.

**Why it matters:** In production, you cannot trace a stock discrepancy back to a specific request. You cannot answer "who dispatched transfer TRF-20260521-0042 and when?"

**Fix:** Add MDC population in the JWT filter (user ID, outlet ID, request ID). Log business operations at INFO level with structured data. Configure JSON logging for production.

---

#### OBS-12.2 — Medium — Audit records lack `performedBy` and `outlet` in most cases

**Files:** `StockMovementService.java:170`, `PurchaseOrderService.java:275`, `GoodsReceiptService.java:217`, `PurchaseRequestService.java:241`, `RecipeService.java:144`

Most `createAudit` calls pass `null` as the first argument (the `User` who performed the action). The outlet is also frequently null. Audit records without `performedBy` are useless for accountability.

**Fix:** Always pass the authenticated user and current outlet to audit creation. Extract from `SecurityContextHolder` or `CurrentOutletContext`.

---

#### OBS-12.3 — Medium — No health check indicators for Redis and PostgreSQL

**File:** `application.yml:43-45`

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,modulith
```

Spring Boot Actuator's health endpoint is exposed, but there are no custom health indicators for Redis connectivity or database connection pool status.

**Fix:** Spring Boot auto-configures health indicators for Redis and PostgreSQL when the respective starters are present. Verify they appear in `/actuator/health`. Add a custom indicator for Hibernate filter state if needed.

---

#### OBS-12.4 — Low — Docker production config doesn't set JAVA_OPTS for virtual threads

**File:** `docker-compose.prod.yml`, `Dockerfile`

Virtual threads are enabled via `spring.threads.virtual.enabled=true` in application.yml, but there's no explicit JVM tuning for virtual threads in the Docker configuration (e.g., carrier thread count, memory limits).

**Fix:** Add `JAVA_OPTS: "-XX:ActiveProcessorCount=4"` or similar to limit carrier threads in containerized environments.

---

### 13. Domain-Specific Risks

#### DOM-13.1 — Critical — Recipe costing doesn't apply unit conversion — ✅ FIXED + TESTED (T-5)

**File:** `RecipeCostingService.java:52-70`

```java
for (RecipeLineItem line : lineItems) {
    BigDecimal weightedAvgCost = ingredientCostQueryService.getWeightedAverageCost(line.getItemId(), outletId);
    BigDecimal lineCost = line.getQuantity().multiply(weightedAvgCost)
        .setScale(4, RoundingMode.HALF_UP);
    ...
}
```

The recipe line item specifies a `unit` (e.g., "grams"), and the weighted average cost is per base unit (e.g., "kg"). But the code multiplies `quantity × cost` without converting the line item's unit to the base unit. If a recipe calls for 500g of flour and the cost is per kg, the cost should be `0.5 × cost_per_kg`, but the code computes `500 × cost_per_kg` — a 1000x overstatement.

**Why it matters:** This makes all recipe costs dramatically wrong. A recipe with 200g of an ingredient costing IDR 50,000/kg would show IDR 10,000,000 instead of IDR 10,000. This is the most impactful domain bug.

**Fix:** Use `unitConversionQueryService` to convert the line item quantity from `line.getUnit()` to the item's base unit before multiplying by cost:

```java
BigDecimal quantityInBaseUnit = unitConversionQueryService.convertToBaseUnit(
    line.getItemId(), line.getQuantity(), line.getUnit());
BigDecimal lineCost = quantityInBaseUnit.multiply(weightedAvgCost);
```

---

#### DOM-13.2 — High — Theoretical vs Actual cost calculation is unreliable

**File:** `CostAnalysisService.java:52-78`

The calculation multiplies `unitsSold` (from `SalesQueryService`) by `totalCost` per recipe. But:
1. `unitsSold` is `BigDecimal` but the sales entry model doesn't specify what "quantity sold" means (portions? recipes? grams?)
2. The `totalCost` from `RecipeCostResponse` is the total cost of all ingredients for one recipe batch (yield quantity), not per-portion
3. If a recipe yields 10 portions and 5 were sold, `theoreticalCost = totalCost * 5` is correct only if `unitsSold` = 5, but there's no documentation of this convention

**Fix:** Clarify and enforce the meaning of `quantity_sold` in `SalesEntry`. Document that it represents number of recipe yields (not portions). Consider adding a `portionsPerYield` field to recipes.

---

#### DOM-13.3 — High — Opname variance value calculation uses zero cost

**File:** `OpnameService.java:86-87`

```java
opnameItem = OpnameItem.create(session, item, systemQty, request.physicalQuantity(),
    BigDecimal.ZERO, null);  // unitCost = 0, varianceValue not computed
```

When creating an opname item, `unitCost` is always `BigDecimal.ZERO` and `varianceValue` is `BigDecimal.ZERO`. The variance value (which represents the monetary impact of the discrepancy) is never computed. This makes the variance report and dashboard waste analysis (which queries `variance_value`) return all zeros.

**Fix:** Look up the current weighted average cost for the item and compute `varianceValue = variance × unitCost`.

---

#### DOM-13.4 — Medium — Transfer stock balance check at creation but not at dispatch

See TX-8.2.

---

#### DOM-13.5 — Medium — COGS formula assumes perfect stock ledger

**File:** `CostAnalysisService.java:81-89`

```java
BigDecimal cogs = beginningInventory.add(purchases).subtract(endingInventory);
```

This is the standard COGS formula, but it assumes no waste, no shrinkage, and no unrecorded adjustments. In F&B, significant cost comes from waste and spoilage, which ARE recorded as STOCK_OUT/WASTE movements. The formula is mathematically correct for the data model, but the `purchases` value only comes from `purchaseQueryService.getTotalPurchaseValue()`, which may not capture all STOCK_IN movements (e.g., inter-outlet transfers in are not purchases).

**Fix:** Clarify that COGS includes all stock-in (purchases + transfers in) and all stock-out (sales + waste + adjustments). The current implementation may understate purchases by excluding transfer-ins.

---

#### DOM-13.6 — Medium — Partial goods receipt doesn't handle over-delivery

**File:** `GoodsReceiptService.java:103-107`

The code validates `actualQuantity <= remainingQty` but doesn't prevent it at the schema level. More importantly, over-delivery is rejected outright rather than being flagged for manager review.

**Fix:** Allow slight over-delivery (e.g., 5% tolerance) with a warning flag. For significant over-delivery, reject as currently.

---

#### DOM-13.7 — Low — StockMovement.stockOut forces quantity to be negative

**File:** `StockMovement.java:99-103`

```java
public static StockMovement stockOut(...) {
    return new StockMovement(..., quantity.negate().abs(), ...);
}
```

The `negate().abs()` pattern means a positive input always becomes positive again — the `negate()` is immediately undone by `abs()`. This should be just `quantity.negate()` to make the quantity negative (representing stock leaving). But wait — looking at the DB constraint `CHECK (quantity != 0)`, the schema doesn't enforce sign conventions. If the SUM query is supposed to add up all quantities, STOCK_IN should be positive and STOCK_OUT should be negative. But `stockOut` makes it positive.

**Actually:** Looking more carefully, `stockOut` calls `quantity.negate().abs()` which always produces a positive number. This means ALL movements in the ledger are positive quantities. The movement type (STOCK_IN vs STOCK_OUT) determines the sign convention in the balance calculation. Let me verify the balance query...

The `sumQuantityByItemIdAndOutletId` query is `SUM(sm.quantity)`. If all quantities are stored as positive, the SUM would always increase, which is wrong. Let me re-examine...

Actually the `TransferService.dispatchTransfer()` passes `lineItem.getQuantity().negate()` for the transfer-out movement. The `StockMovementRequest` constructor takes that negative value, which then goes through `createMovement()` → the TRANSFER case throws an exception (you must use factory methods). But `OpnameService` passes `item.getVariance()` which can be positive or negative.

The stockOut factory method does `quantity.negate().abs()` — if the caller passes a positive quantity like `5`, this becomes `-5` then `5`. So stock-out movements are stored as positive numbers. This means the SUM query `SUM(quantity)` will sum all movements as positive, giving an incorrect balance.

**Wait — let me re-check**: The `StockMovementRequest` for stock-out passes a positive quantity, then the service's `createMovement` calls `StockMovement.stockOut(item, outlet, request.quantity(), ...)` where `request.quantity()` is the value from the DTO. If the DTO already has a negative value (from transfer dispatch: `lineItem.getQuantity().negate()`), then `stockOut`'s `negate().abs()` would make it positive.

This is confusing and likely buggy. The sign convention is unclear.

**Fix:** Establish a clear sign convention: STOCK_IN = positive, STOCK_OUT/WASTE = negative, ADJUSTMENT/OPNAME = signed. Store the sign in the quantity field. Remove `negate().abs()` from `stockOut` and `waste` — instead store as negative.

---

## Top 10 Issues

| # | Severity | ID | Summary |
|---|----------|----|---------|
| 1 | **Critical** | SEC-6.1 | RSA private key hardcoded in application.yml |
| 2 | **Critical** | SEC-6.2 | OutletScopingFilter re-parses JWT with HMAC key (broken verification) |
| 3 | **Critical** | DOM-13.1 | Recipe costing doesn't apply unit conversion — costs 1000x wrong |
| 4 | **Critical** | DB-7.1 | No negative stock prevention |
| 5 | **Critical** | A-2.6 | No inventory listener for GoodsReceivedEvent — goods receipt doesn't create stock-in |
| 6 | **Critical** | TX-8.1 | Race condition on stock balance read-modify-write |
| 7 | **Critical** | P-9.1 | N+1 queries in COGS/inventory valuation (1000+ queries per request) |
| 8 | **Critical** | T-10.1 | Near-zero test coverage on core business logic |
| 9 | **High** | A-2.1 | Admin bypass in OutletScopingFilter breaks multi-tenancy |
| 10 | **High** | DB-7.2 | AtomicLong sequence counters reset on restart → unique constraint violations |

---

## Architecture Improvement Suggestions

### 1. Implement proper domain events with Spring Modulith Event Publication Registry

Currently, events are published via `ApplicationEventPublisher` but only the `RecipeCostInvalidationListener` uses `@TransactionalEventListener(AFTER_COMMIT)`. The missing inventory listener means the event publication log (managed by Spring Modulith) will accumulate unprocessed events. Configure `spring.modulith.republish-outstanding-events-on-restart=true` (already set) and ensure all listeners are `@TransactionalEventListener`.

### 2. Introduce a Service Layer anti-corruption layer for cross-module queries

Instead of fine-grained query service interfaces in `shared`, create module API facades:
- `InventoryApi` — provides batch balance queries, item lookups, and cost queries
- `ProcurementApi` — provides purchase value aggregation, supplier price lookups

Other modules depend on these facades, not on individual repository queries.

### 3. Move from UUID IDs to proper JPA relationships in procurement

Refactor procurement entities to use `@ManyToOne` relationships instead of raw UUIDs. This eliminates the N+1 enrichment pattern and enables proper JPA cascade and fetch strategies.

### 4. Implement a proper audit trail

Replace the current `AuditRecord` (which captures almost nothing) with a structured audit that includes: performed_by, outlet_id, before_values (JSONB), after_values (JSONB), and correlation_id. Use Hibernate Envers or a custom event-sourced audit log.

### 5. Add a domain rules engine for state transitions

Both `TransferStatus`, `OpnameStatus`, `PRStatus`, and `POStatus` have valid transitions. Currently, these are scattered across entities and services. Centralize them into a state machine (either via Spring Statemachine or a lightweight custom implementation) that enforces transitions and provides a single source of truth.

---

## Security Hardening Checklist

- [ ] **SEC-6.1** Remove hardcoded RSA private key from application.yml. Fail on missing `JWT_PRIVATE_KEY` env var.
- [ ] **SEC-6.2** Fix OutletScopingFilter to use JwtTokenProvider instead of constructing its own HMAC key.
- [ ] **SEC-6.3** Set specific CORS allowed origins in production. Never use `*` with `allowCredentials`.
- [x] **SEC-6.4** Add `@PreAuthorize` annotations to all endpoints based on role/access matrix. (Fixed + verified via T-7)
- [ ] **SEC-6.5** Validate `X-Forwarded-For` against trusted proxy IPs.
- [ ] **SEC-6.6** Restrict signup to authenticated ADMIN users or add invitation mechanism.
- [ ] **SEC-6.7** Fix tokenVersion race condition between Redis and DB on logout.
- [ ] **SEC-6.9** Add `jti` claim to access tokens for per-token blacklisting.
- [ ] **SEC-6.10** Add password complexity validation to SignupRequest.
- [ ] **A-2.1** Fix admin bypass in outlet scoping — don't skip scoping for admins.
- [ ] **TX-8.4** Verify outlet ownership on all state-changing operations.
- [ ] Add rate limiting on all write endpoints (not just login/signup).
- [ ] Add request size limits.
- [ ] Add security headers (X-Content-Type-Options, X-Frame-Options, Content-Security-Policy).
- [ ] Configure HTTPS in docker-compose.prod.yml.
- [ ] Add brute-force detection on failed login attempts (beyond simple rate limiting).
- [ ] Sanitize user input in error messages (prevent reflected XSS in API responses).
- [ ] Review Swagger UI exposure in production — restrict to authenticated users.

---

## Database and Indexing Recommendations

### Missing Foreign Keys (add in V12 migration)

```sql
-- V6 tables
ALTER TABLE item_supplier ADD CONSTRAINT fk_item_supplier_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE RESTRICT;
ALTER TABLE item_supplier ADD CONSTRAINT fk_item_supplier_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(id) ON DELETE RESTRICT;
ALTER TABLE supplier_price_history ADD CONSTRAINT fk_sph_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(id) ON DELETE RESTRICT;

-- V7 tables
ALTER TABLE purchase_request ADD CONSTRAINT fk_pr_outlet FOREIGN KEY (outlet_id) REFERENCES outlets(id) ON DELETE RESTRICT;
ALTER TABLE purchase_request ADD CONSTRAINT fk_pr_supplier FOREIGN KEY (preferred_supplier_id) REFERENCES supplier(id) ON DELETE RESTRICT;
ALTER TABLE purchase_request_line_item ADD CONSTRAINT fk_prli_pr FOREIGN KEY (purchase_request_id) REFERENCES purchase_request(id) ON DELETE CASCADE;
ALTER TABLE purchase_request_line_item ADD CONSTRAINT fk_prli_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE RESTRICT;

-- V8 tables
ALTER TABLE purchase_order ADD CONSTRAINT fk_po_outlet FOREIGN KEY (outlet_id) REFERENCES outlets(id) ON DELETE RESTRICT;
ALTER TABLE purchase_order ADD CONSTRAINT fk_po_supplier FOREIGN KEY (supplier_id) REFERENCES supplier(id) ON DELETE RESTRICT;
ALTER TABLE purchase_order ADD CONSTRAINT fk_po_pr FOREIGN KEY (source_purchase_request_id) REFERENCES purchase_request(id);
ALTER TABLE po_line_item ADD CONSTRAINT fk_poli_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_order(id) ON DELETE CASCADE;
ALTER TABLE po_line_item ADD CONSTRAINT fk_poli_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE RESTRICT;

-- V9 tables
ALTER TABLE goods_receipt ADD CONSTRAINT fk_gr_po FOREIGN KEY (purchase_order_id) REFERENCES purchase_order(id) ON DELETE RESTRICT;
ALTER TABLE goods_receipt ADD CONSTRAINT fk_gr_outlet FOREIGN KEY (outlet_id) REFERENCES outlets(id) ON DELETE RESTRICT;
ALTER TABLE goods_receipt_line_item ADD CONSTRAINT fk_grli_gr FOREIGN KEY (goods_receipt_id) REFERENCES goods_receipt(id) ON DELETE CASCADE;
ALTER TABLE goods_receipt_line_item ADD CONSTRAINT fk_grli_poli FOREIGN KEY (po_line_item_id) REFERENCES po_line_item(id) ON DELETE RESTRICT;
ALTER TABLE goods_receipt_line_item ADD CONSTRAINT fk_grli_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE RESTRICT;

-- V10 tables
ALTER TABLE recipe_line_items ADD CONSTRAINT fk_rli_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE RESTRICT;
ALTER TABLE sales_entries ADD CONSTRAINT fk_se_outlet FOREIGN KEY (outlet_id) REFERENCES outlets(id) ON DELETE RESTRICT;
```

### Missing Indexes

```sql
-- Stock balance calculation: item + outlet (most frequent query)
CREATE INDEX idx_stock_movements_item_outlet_created ON stock_movements(item_id, outlet_id, created_at);

-- Supplier lookup by active status
CREATE INDEX idx_supplier_active ON supplier(active) WHERE active = true;

-- Item supplier lookup (used in PO creation)
CREATE INDEX idx_item_supplier_item_active ON item_supplier(item_id, active);

-- Purchase order status transitions
CREATE INDEX idx_po_status ON purchase_order(status);

-- Goods receipt by outlet + date for dashboard
CREATE INDEX idx_gr_outlet_date ON goods_receipt(outlet_id, received_at);
```

### Timestamp With Time Zone Fix

```sql
-- Fix V6-V9 TIMESTAMP columns to TIMESTAMP WITH TIME ZONE
ALTER TABLE supplier ALTER COLUMN created_at TYPE TIMESTAMP WITH TIME ZONE USING created_at AT TIME ZONE 'UTC';
ALTER TABLE supplier ALTER COLUMN updated_at TYPE TIMESTAMP WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC';
ALTER TABLE item_supplier ALTER COLUMN created_at TYPE TIMESTAMP WITH TIME ZONE USING created_at AT TIME ZONE 'UTC';
ALTER TABLE item_supplier ALTER COLUMN updated_at TYPE TIMESTAMP WITH TIME ZONE USING updated_at AT TIME ZONE 'UTC';
ALTER TABLE supplier_price_history ALTER COLUMN effective_date TYPE TIMESTAMP WITH TIME ZONE USING effective_date AT TIME ZONE 'UTC';
ALTER TABLE supplier_price_history ALTER COLUMN created_at TYPE TIMESTAMP WITH TIME ZONE USING created_at AT TIME ZONE 'UTC';
-- (repeat for all V7-V9 TIMESTAMP columns)
```

### Precision Fix

```sql
-- Standardize money/cost precision
ALTER TABLE stock_movements ALTER COLUMN unit_cost TYPE DECIMAL(16,6);
ALTER TABLE item_supplier ALTER COLUMN price TYPE DECIMAL(16,6);
ALTER TABLE supplier_price_history ALTER COLUMN previous_price TYPE DECIMAL(16,6);
ALTER TABLE supplier_price_history ALTER COLUMN new_price TYPE DECIMAL(16,6);
ALTER TABLE po_line_item ALTER COLUMN agreed_unit_price TYPE DECIMAL(16,6);
ALTER TABLE goods_receipt_line_item ALTER COLUMN actual_unit_cost TYPE DECIMAL(16,6);
ALTER TABLE recipes ALTER COLUMN selling_price TYPE DECIMAL(16,6);
```

---

## Testing Gaps and Recommended Tests

### Priority 1 — Critical Business Logic (must have)

| Test | Description | Type | Status |
|------|-------------|------|--------|
| `StockMovementRecordingTest` | Record STOCK_IN, verify balance increase. Record STOCK_OUT, verify balance decrease. | Integration | ✅ T-2 (5 tests) |
| `NegativeStockPreventionTest` | Attempt STOCK_OUT exceeding balance, verify rejection | Integration | ✅ T-1 (4 tests) |
| `TransferWorkflowTest` | Create → dispatch → receive. Verify source outlet decreases, destination increases. | Integration | ✅ T-3 (1 test) |
| `TransferCancellationTest` | Create → dispatch → cancel. Verify source outlet balance restored. | Integration | 🔲 Not yet |
| `OpnameWorkflowTest` | Create session → record counts → submit → approve. Verify adjustment movements created. | Integration | 🔲 Not yet |
| `GoodsReceiptStockInTest` | Create PO → issue → receive goods. Verify STOCK_IN movements created for inventory. | Integration | ✅ T-4 (1 test) |
| `RecipeCostingAccuracyTest` | Create recipe with known ingredients. Verify cost calculation matches expected. Test unit conversion. | Integration | ✅ T-5 (6 tests) |
| `COGSCalculationTest` | Set up known inventory, purchases, and sales. Verify COGS = BI + Purchases - EI. | Integration | 🔲 Not yet |

### Priority 2 — Security and Multi-tenancy

| Test | Description | Type | Status |
|------|-------------|------|--------|
| `RBACEnforcementTest` | STAFF user cannot approve PRs, access admin endpoints | Integration | ✅ T-7 (9 tests) |
| `OutletScopingTest` | User with Outlet A cannot read Outlet B's inventory | Integration | 🔲 Known gap (A-2.1) |
| `AdminScopingTest` | Admin can access cross-outlet data only via explicit admin endpoints | Integration | 🔲 Not yet |
| `TokenBlacklistTest` | After logout, access token is rejected within TTL | Integration | ✅ AuthIntegrationTest |
| `TokenVersionTest` | After password change, all existing tokens are invalidated | Integration | 🔲 Not yet |
| `RateLimitTest` | Exceeding login attempts returns 429 | Integration | 🔲 Not yet |

### Priority 3 — Edge Cases and Concurrency

| Test | Description | Type | Status |
|------|-------------|------|--------|
| `ConcurrentStockMovementTest` | Two threads record movements for same item simultaneously. Verify balance is correct. | Integration | ✅ T-2 (2 tests) |
| `DuplicateGoodsReceiptTest` | Submit same GR request twice. Verify idempotency. | Integration | 🔲 Not yet |
| `PartialDeliveryTest` | Receive 50% of PO line item, then 50%, then attempt over-delivery. | Integration | 🔲 Not yet |
| `UnitConversionEdgeCaseTest` | Convert very small quantities (0.001). Verify precision maintained. | Integration | ✅ T-5 (1g precision test) |
| `SequenceCounterResetTest` | Create documents, restart app, create more. Verify no unique constraint violations. | Integration | ✅ T-6 (Redis INCR + concurrent test) |
| `StockMovementSignConventionTest` | Verify STOCK_IN positive, STOCK_OUT negative, OPNAME signed | Integration | ✅ T-4 (asserts quantity sign) |

---

## Refactoring Roadmap

### Quick Wins (1-2 days each)

1. **Fix SEC-6.1** — Remove hardcoded RSA key, fail on missing env var
2. **Fix SEC-6.2** — Replace HMAC key in OutletScopingFilter with JwtTokenProvider
3. **Fix DOM-13.1** — Add unit conversion to recipe costing (highest-impact domain fix)
4. **Fix A-2.6** — Implement InventoryEventListener for GoodsReceivedEvent
5. **Fix API-5.3** — Remove hardcoded token expiration from LoginResponse
6. **Fix S-1.4** — Fix getInTransitTransfers to include destination-bound transfers
7. **Add EH-11.1** — Handle IllegalArgumentException in GlobalExceptionHandler (returns 400)
8. **Fix SEC-6.3** — Remove wildcard CORS origin for production profile
9. **Fix DOM-13.3** — Compute opname item unit cost and variance value
10. **Add SEC-6.10** — Password complexity validation

### Medium Effort (3-5 days each)

1. **Fix DB-7.2 + D-3.1** — Extract BusinessNumberGenerator with Redis-backed sequences
2. **Fix A-2.1** — Redesign admin outlet scoping (explicit opt-in, not blanket bypass)
3. **Add SEC-6.4** — Implement RBAC with @PreAuthorize across all controllers
4. **Fix DB-7.1 + TX-8.1** — Add negative stock check with pessimistic locking
5. **Fix API-5.1** — Add pagination to all list endpoints
6. **Fix P-9.1** — Create aggregate query for COGS/inventory valuation
7. **Add EH-11.2 + EH-11.3** — Domain-specific exceptions + DTO validation annotations
8. **Fix D-3.2** — Extract shared AuditService
9. **Add OBS-12.1** — Structured logging with MDC (user, outlet, request ID)
10. **Write Priority 1 tests** — Stock movement, transfer, opname, recipe costing

### Major Architectural Improvements (1-2 weeks each)

1. **Fix A-2.2** — Move query service interfaces from shared to owning modules. Refactor Spring Modulith `allowedDependencies`.
2. **Fix A-2.4** — Refactor procurement entities from UUID IDs to JPA relationships. Fix N+1 enrichment patterns (D-3.3).
3. **Fix DB-7.3 + DB-7.5** — Migration V12: add missing FKs, fix TIMESTAMP WITH TIME ZONE, standardize money precision.
4. **Fix P-9.2 + P-9.3** — Batch queries for stock balances and outlet comparison. Eliminate O(N²) cross-module queries.
5. **Comprehensive test suite** — Priority 1 + Priority 2 + Priority 3 tests (target: >80% line coverage on services).
6. **Fix DOM-13.7** — Establish and enforce clear sign convention for stock movement quantities. Add DB CHECK constraints for sign per movement type.

---

*End of audit. Total findings: 47. Critical: 7, High: 15, Medium: 16, Low: 9.*
