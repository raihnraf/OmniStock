# Pitfalls Research

**Domain:** Multi-outlet F&B Inventory & Cost Control (Java backend, Spring Modulith)
**Researched:** 2026-05-20
**Confidence:** MEDIUM-HIGH

---

## Critical Pitfalls

### Pitfall 1: Spring Modulith Event-Transaction Mismatch (Silent Data Loss)

**What goes wrong:**
Cross-module communication uses Spring `ApplicationEventPublisher` inside `@Transactional` methods. When the publishing transaction rolls back, the event has already been dispatched to listeners which may have committed their own side effects (e.g., inventory decremented, cost reports updated). Result: listeners reflect a state that never happened in the source module. Conversely, if a listener fails after the publisher commits, the event is lost -- inventory movement recorded but cost control never notified.

**Why it happens:**
Spring's `ApplicationEventPublisher` publishes synchronously by default -- within the same transaction as the publisher. If a `@EventListener` throws, the whole transaction rolls back (which is safe but brittle). If `@TransactionalEventListener` is used, the event fires after commit, so a listener failure does not roll back the publisher -- but the listener's work is lost. Spring Modulith's `@ApplicationModuleListener` (which combines `@Async` + `@Transactional(propagation = REQUIRES_NEW)` + `@TransactionalEventListener`) makes this worse: the listener runs in a completely separate transaction and thread. A failure there is invisible to the caller.

**How to avoid:**
- Use Spring Modulith's Event Publication Registry (`spring-modulith-events-api`). This persists event publications to the database and tracks their lifecycle (PUBLISHED, PROCESSING, COMPLETED, FAILED, RESUBMITTED). Failed publications can be resubmitted via `FailedEventPublications.resubmit()`.
- Enable republish-on-restart: `spring.modulith.events.republish-outstanding-events-on-restart=true` so incomplete events are retried after application restart.
- Configure the staleness monitor (Spring Modulith 2.0+): set `spring.modulith.events.staleness` properties to detect and mark stale publications as FAILED.
- Schedule periodic maintenance for incomplete/failed events using `IncompleteEventPublications` and `FailedEventPublications` beans.
- Set `spring.modulith.events.completion-mode=ARCHIVE` (not `DELETE`) during development so you can inspect completed events for debugging.
- Never use plain `@EventListener` for cross-module communication in Spring Modulith. Always use `@ApplicationModuleListener` or `@TransactionalEventListener` with explicit transaction semantics.

**Warning signs:**
- Cross-module events published with plain `@EventListener` or `@Async @EventListener` (no transactional boundary control).
- No `spring-modulith-events-jpa` or `spring-modulith-events-jdbc` dependency on classpath (Event Publication Registry not active).
- Tests that verify only the publisher side without checking that listeners received and processed the event.
- Intermittent "missing data" bugs in cost control reports that correlate with application restarts or transient failures.

**Phase to address:**
Phase 1 (Foundation) -- the Event Publication Registry must be configured from the first cross-module event. Retrofitting it later means rethinking the entire event flow.

---

### Pitfall 2: Inventory Stock Movement Without Immutability (Audit Trail Destruction)

**What goes wrong:**
Stock levels are updated in-place: `stock.setQuantity(newQuantity)`. There is no record of the previous value, when it changed, who changed it, or why. When the daily stock opname (physical count) reveals a variance, there is no trail to investigate. The entire cost control module's calculations become untrustworthy because the input data has no provenance.

**Why it happens:**
Developers coming from CRUD backgrounds model inventory as a mutable `quantity` field on an `Item` or `Stock` entity. This feels natural but is fundamentally wrong for inventory systems. Every stock movement (purchase receipt, transfer out, waste, adjustment, opname correction) must be an immutable ledger entry.

**How to avoid:**
- Model stock as an event-sourced ledger: a `StockMovement` table with columns `(id, item_id, outlet_id, movement_type, quantity, unit_cost, reference_id, reference_type, created_by, created_at)`. Movement types: IN (purchase receipt, transfer in), OUT (issuance, transfer out, waste/spoilage, sale), ADJUSTMENT (opname correction).
- Current stock level = `SUM(StockMovement.quantity WHERE item_id=? AND outlet_id=?)`. Cache this in Redis with cache-invalidation on every new movement.
- Never allow `UPDATE` on a `StockMovement` row. Only `INSERT`. If a correction is needed, insert a reversal movement and a new correct movement.
- Each `StockMovement` must carry a `reference_id` linking it to its source document (purchase order, transfer order, waste record, opname).
- The `created_by` field must be populated from the JWT security context, never from request body.

**Warning signs:**
- An `Item` or `Stock` entity with a mutable `quantity` or `stockLevel` field.
- Stock update endpoints that do `stock.setQuantity(stock.getQuantity() + delta)`.
- No `StockMovement` or `StockLedger` table in the schema.
- The question "why does the stock show X?" cannot be answered from the data alone.

**Phase to address:**
Phase 1 (Foundation) -- the stock movement ledger is the foundation everything else builds on. If you start with mutable stock, every subsequent feature (costing, opname, reports) will be built on sand.

---

### Pitfall 3: Cost Calculation Using Stale or Wrong Unit Cost (Food Cost Distortion)

**What goes wrong:**
Recipe costing uses a hardcoded or cached unit cost that does not reflect the actual purchase price of the ingredients currently in stock. When the same ingredient is purchased at different prices across multiple deliveries (which is normal in F&B), the cost calculation is wrong. This cascades: menu food cost percentages are wrong, pricing decisions are based on bad data, and the cost control dashboard shows misleading trends.

**Why it happens:**
Several sub-mistakes contribute:
1. **Using last purchase price only**: Ignoring that the same item may have been bought at multiple prices. The actual cost depends on which batch the kitchen used.
2. **Ignoring yield/waste factor**: A recipe calls for 100g of diced onion, but you need ~120g of whole onion to produce 100g diced (yield ~83%). Forgetting the yield factor understates true cost.
3. **Unit-of-measure mismatch**: Purchasing in kg, recipe in grams, but the conversion is wrong or missing. A 1000x error (kg to g) silently inflates cost by 1000x.
4. **Cost not recalculated on purchase**: When a new purchase arrives at a different price, the recipe cost is not updated because it was calculated once and cached.

**How to avoid:**
- Use **weighted average cost** (WAC) for ingredient costing: `WAC = (previous_stock_value + new_purchase_value) / (previous_stock_qty + new_purchase_qty)`. This is the standard F&B industry method and handles multiple purchase prices correctly.
- Store WAC as a computed column on the `StockMovement` ledger: every IN movement recalculates the WAC for that item-outlet combination.
- Every ingredient in a recipe must have a **yield percentage** field. The effective cost = `(purchased_cost / yield_percentage)`. Example: if onion yield is 85%, cost of 100g usable onion = (100/85) * purchase_price_per_100g.
- Every ingredient must have a clear **base unit** for purchasing and a **recipe unit** with an explicit conversion factor stored in the database (not hardcoded).
- Recipe cost should be computed on-demand (not stored) or cached with invalidation triggers when: a new purchase is received, an ingredient price changes, or a recipe is modified.
- Add a data integrity check: if a recipe unit cost is >10x or <0.1x the last purchase price, flag it as suspicious.

**Warning signs:**
- Recipe cost stored as a single static number on the recipe entity.
- No yield/waste factor on recipe ingredients.
- Unit conversion factors hardcoded in Java code rather than stored in the database.
- Food cost percentages that never change despite purchase price fluctuations.
- Menu items showing food cost > 100% or < 5% (both are red flags in F&B).

**Phase to address:**
Phase 2 (Core Business Logic) -- when recipe costing is built. The WAC calculation and yield factor must be part of the initial recipe costing implementation, not added later.

---

### Pitfall 4: Multi-Outlet Data Leakage (Missing Outlet Scope)

**What goes wrong:**
A query returns data from all outlets when it should return data for only the user's assigned outlet. An outlet manager sees other outlets' stock levels, purchase orders, or cost data. In the worst case, a write operation (stock adjustment, transfer) affects the wrong outlet's inventory.

**Why it happens:**
Unlike true multi-tenancy (where tenant isolation is enforced at the infrastructure level), multi-outlet systems in a single organization often use a shared database with an `outlet_id` foreign key. Developers forget to add the `WHERE outlet_id = ?` clause to every query. Spring Data JPA makes this especially easy to overlook because repository methods like `findAll()` return everything.

**How to avoid:**
- Use **Hibernate `@FilterDef` and `@Filter`** on every entity that belongs to an outlet. This automatically appends `outlet_id = :currentOutletId` to all queries (including lazy-loaded collections).
- Enable the filter at the `SessionFactory` level using a Spring `RequestContextHolder`-based interceptor that reads the outlet ID from the JWT claims.
- For endpoints that deliberately need cross-outlet access (admin dashboard, central kitchen), use a separate repository method that explicitly queries across outlets with proper authorization checks.
- Every API endpoint must validate that the target outlet ID matches the user's permitted outlets (stored as a claim in the JWT or checked against a `user_outlet` table).
- Write integration tests that create data in Outlet A and verify that a request scoped to Outlet B returns zero results.
- The `outlet_id` column must be part of every unique constraint and index for outlet-scoped entities. A stock item is unique per `(item_id, outlet_id)`, not just `item_id`.

**Warning signs:**
- Repository methods that do not include `outlet_id` in their query conditions.
- No Hibernate `@Filter` or AOP-based outlet scoping mechanism.
- API endpoints that accept `outletId` as a request parameter without verifying it against the authenticated user's permissions.
- The phrase "we'll add outlet filtering later" in any design discussion.
- `findAll()` called on any outlet-scoped repository.

**Phase to address:**
Phase 1 (Foundation) -- the outlet-scoping mechanism must be in place before any outlet-specific data is written. Retrofitting Hibernate filters onto existing entities and queries is extremely painful and error-prone.

---

### Pitfall 5: JWT Token Revocation Not Handled (Ghost Sessions)

**What goes wrong:**
When a user is deactivated, their role is changed, or they explicitly log out, their existing JWT access token continues to work until it expires. A fired employee can still access the system. A user whose role was downgraded from Admin to Staff still has admin privileges. This is a fundamental property of stateless JWTs -- they cannot be revoked without additional infrastructure.

**Why it happens:**
Many JWT tutorials show signing and validation but skip revocation entirely. The appeal of JWT is statelessness -- adding a token blacklist or version check reintroduces state. Developers implement login and token generation correctly but treat logout as a no-op ("just delete the token from the client").

**How to avoid:**
- **Short access token lifetime** (15-30 minutes) is the primary defense. Even without revocation, a compromised token has a short window.
- **Refresh token rotation**: On every refresh, issue a new refresh token and invalidate the old one. Store refresh tokens in the database with a `revoked_at` column. If a refresh request comes with a revoked token, revoke ALL refresh tokens for that user (signal of token theft).
- **Redis-based token versioning**: Store a `token_version` per user in Redis. Include the version in the JWT payload. On every request, check that the JWT's version matches Redis. To revoke all tokens for a user, increment the version. This is O(1) per request and does not require storing every issued token.
- **Explicit logout**: On logout, increment the user's `token_version` in Redis and revoke the refresh token in the database.
- **User deactivation**: When a user is deactivated, increment their `token_version` and revoke all refresh tokens.
- **Role change**: When a user's role is updated, increment their `token_version` so they must re-authenticate with the new role embedded in the token.
- **Security config**: Set `SessionCreationPolicy.STATELESS` on the `SecurityFilterChain`. Do NOT accidentally create HTTP sessions.

**Warning signs:**
- Access token expiration set to hours or days instead of minutes.
- Logout endpoint returns 200 but does nothing server-side.
- No `token_version`, `token_family`, or similar revocation mechanism in the auth design.
- Refresh tokens stored without a revocation mechanism.
- `SessionCreationPolicy.NEVER` used instead of `STATELESS` (NEVER can still create sessions for saved requests).
- Custom JWT filter that does not explicitly save `SecurityContext` (required in Spring Security 6+).

**Phase to address:**
Phase 1 (Foundation) -- authentication and authorization must be production-quality from day one. Every endpoint will depend on it. Retrofitting token revocation means all previously issued tokens are unrevocable.

---

### Pitfall 6: Spring Modulith Module Boundary Erosion (Accidental Monolith)

**What goes wrong:**
The application starts as a modular monolith but gradually becomes a "big ball of mud" because modules directly reference each other's internal classes. The Inventory module directly calls Cost Control's repository. The Procurement module imports Inventory's service class. Over time, the modules become tightly coupled, negating the entire purpose of Spring Modulith.

**Why it happens:**
Spring Modulith enforces module boundaries at the package level, but the default verification is lenient. Without explicit `@ApplicationModule(allowedDependencies = ...)` declarations and without running `modules.verify()` in the test suite, violations go undetected. The path of least resistance for a developer who needs data from another module is to directly inject that module's Spring bean rather than designing an event or API boundary.

**How to avoid:**
- Declare explicit `allowedDependencies` on every module's `package-info.java`:
  ```java
  @ApplicationModule(allowedDependencies = {"inventory :: api", "procurement :: api"})
  package com.example.omnistock.costcontrol;
  ```
- Define **named interfaces** (`@NamedInterface`) for each module's public API surface. Other modules can only depend on types in the named interface packages, not internal implementation classes.
- Add a **module structure verification test** that runs on every CI build:
  ```java
  @Test
  void verifyModuleStructure() {
      ApplicationModules.of(Application.class).verify();
  }
  ```
- Use `ApplicationModules.detectViolations()` with custom filters for selective ignoring (and document why each exception is acceptable).
- **Never** inject another module's repository or internal service. Communication between modules must go through: (a) application events, (b) a module's public API service interface, or (c) a shared kernel of truly common types (enums, DTOs, event records).
- Generate module documentation with `Documenter` to visualize dependencies and catch unexpected couplings early.

**Warning signs:**
- An `@Autowired` injection of a class from a different module's internal package.
- `import com.example.omnistock.inventory.internal.*` in the cost control module.
- Module structure verification test does not exist or is disabled.
- No `@ApplicationModule` annotation with `allowedDependencies` on any module.
- Developers saying "I just need to quickly call X from module Y" without going through events or API.

**Phase to address:**
Phase 1 (Foundation) -- module boundaries must be defined and verified before writing business logic. Once cross-module dependencies are established, they are very hard to remove.

---

### Pitfall 7: Stock Opname (Physical Count) Treated as Simple Update (Variance Blindness)

**What goes wrong:**
Stock opname (stock taking / physical inventory count) is implemented as a simple `UPDATE stock SET quantity = ?`. The variance between system stock and physical count is not calculated or recorded. There is no record of when variance occurred, how large it was, or whether it indicates theft, spoilage, or recording errors. The cost control module cannot report inventory variance because the data was never captured.

**Why it happens:**
Stock opname is often seen as a "correction" rather than a business event with analytical value. Developers implement it as an edit form rather than a two-step process: record physical count, then analyze variance before committing adjustments.

**How to avoid:**
- Stock opname is a **separate workflow**, not a stock update:
  1. Create an `OpnameSession` record with `(outlet_id, period_start, period_end, status, created_by)`.
  2. Record each item's physical count in an `OpnameItem` table with `(opname_session_id, item_id, system_quantity, physical_quantity, variance, variance_value)`. The `system_quantity` is snapshotted at the time of count, not looked up later.
  3. Variance = `physical_quantity - system_quantity`. Variance value = `variance * weighted_average_cost`.
  4. The opname session has states: DRAFT, SUBMITTED, APPROVED, ADJUSTED.
  5. Only on APPROVED status does the system create adjustment `StockMovement` entries to bring system stock in line with physical count.
- Variance data feeds directly into the cost control dashboard: inventory variance report, top variance items, variance trends over time.
- Large variances (>5% of stock value) should require supervisor approval before adjustment.

**Warning signs:**
- Stock opname endpoint that directly updates stock quantity without recording the variance.
- No `OpnameSession` or `StockTake` entity in the domain model.
- No `system_quantity` vs `physical_quantity` fields.
- Variance data not available in any cost control report.

**Phase to address:**
Phase 2 (Core Business Logic) -- when inventory features are built. Opname must be designed as a workflow, not a simple CRUD operation.

---

### Pitfall 8: Cross-Module Distributed Transaction Attempt (Spring Modulith Anti-Pattern)

**What goes wrong:**
A single `@Transactional` method spans operations in multiple modules (e.g., creating a purchase order in Procurement AND updating stock in Inventory). When the stock update fails, the purchase order rolls back. When the purchase order fails after stock is updated, inventory is corrupted. This violates the modular monolith principle: modules should be independently deployable and testable.

**Why it happens:**
Developers accustomed to monolithic transaction management assume that a single database transaction can and should cover all related operations. In Spring Modulith, modules communicate via events precisely to avoid tight transactional coupling. Wrapping cross-module operations in a single transaction creates hidden dependencies and makes modules impossible to test in isolation.

**How to avoid:**
- Each module owns its own transactional boundary. A purchase order creation in Procurement commits independently. It then publishes a `PurchaseOrderApproved` event. Inventory listens and creates stock movements in its own transaction (`@ApplicationModuleListener` with `REQUIRES_NEW`).
- If eventual consistency is unacceptable for a specific operation (e.g., stock transfer where both sides must succeed or both fail), implement a **saga pattern**: the initiating module creates a "pending" state, publishes an event, the receiving module processes it and publishes a completion event, and the initiator moves to "completed" or "failed" based on the response. Spring Modulith's Event Publication Registry handles retry for failed events.
- Never inject another module's repository and call it within your own `@Transactional` method. Use events.
- For the central kitchen transfer scenario: create a `StockTransfer` entity in Inventory with states (PENDING, IN_TRANSIT, RECEIVED, CANCELLED). The sending outlet decrements stock when the transfer is dispatched; the receiving outlet increments stock when the transfer is received. If the transfer is cancelled, a reversal movement is created.

**Warning signs:**
- A `@Transactional` method that calls services from two different modules.
- Direct repository injection from another module within a transactional method.
- "I need both operations to succeed or both to fail" discussions without considering saga patterns.
- Tests that break when one module's database schema changes.

**Phase to address:**
Phase 1 (Foundation) -- the transaction boundary discipline must be established with the first cross-module interaction. Once developers get used to cross-module transactions, the pattern spreads.

---

## Technical Debt Patterns

| Shortcut | Immediate Benefit | Long-term Cost | When Acceptable |
|----------|-------------------|----------------|-----------------|
| Mutable stock quantity on Item entity | Faster to implement, fewer tables | No audit trail, no variance analysis, untrustworthy cost data | Never -- this is foundational |
| Storing recipe cost as a static field | Simple to display, no computation needed | Costs never update, decisions based on stale data | Never -- at minimum, compute on-demand |
| Skipping Hibernate @Filter for outlet isolation | Less boilerplate, faster CRUD development | Data leakage between outlets, security vulnerability | Never -- this is a security requirement |
| Plain @EventListener for cross-module events | Simpler code, synchronous and predictable | Event lost on listener failure, no retry, no audit | Never in production -- use @ApplicationModuleListener with Event Publication Registry |
| Hardcoded unit conversion factors | No conversion table needed, less code | Cannot handle different suppliers with different pack sizes | MVP only if ingredient list is small -- migrate to DB before Phase 2 |
| No yield percentage on recipe ingredients | Simpler recipe model, less data entry | Food cost consistently understated by 15-30% | Never -- yield factors are fundamental to accurate costing |
| JWT without refresh token rotation | Simpler auth implementation | Stolen refresh tokens grant permanent access | Never -- this is a security requirement |
| Skipping module verification test | One less test to write, no CI failures from boundary violations | Modules erode into a monolith, Spring Modulith adds complexity without benefit | Never -- the verification test is the whole point of using Spring Modulith |

## Integration Gotchas

| Integration | Common Mistake | Correct Approach |
|-------------|----------------|------------------|
| Spring Modulith Event Publication Registry | Forgetting to add `spring-modulith-events-jpa` (or `jdbc`) starter, so events are published but never persisted | Include the events starter from day one; configure `spring.modulith.events.jdbc.schema-initialization.enabled=true` for auto-DDL |
| Spring Modulith + Spring Boot 4.x | Using Spring Modulith 1.x (compiled against Spring Boot 3.x) with Spring Boot 4.x | Use Spring Modulith 2.0+ (2.0.6 is current stable), which is compiled against Spring Boot 4.0 |
| Redis for caching | Caching stock levels without cache invalidation on stock movements | Use Spring Cache with `@CacheEvict` on every StockMovement insert, or manual `redisTemplate.delete()` with a key pattern |
| Redis for JWT token version | Storing token version without TTL, causing stale data after Redis restart | Set a TTL on token version keys equal to the maximum access token lifetime plus a safety margin |
| Spring Security + JWT | Creating `@Bean JwtDecoder` without proper validators (iss, aud, exp) | Use `JwtDecoders.fromIssuerLocation()` for safe defaults, or configure `DelegatingOAuth2TokenValidator` with all required checks |
| Spring Security session management | Using `SessionCreationPolicy.NEVER` instead of `STATELESS` | `NEVER` can still create sessions for saved requests; `STATELESS` uses `NullSecurityContextRepository` |
| PostgreSQL + Hibernate filters | Forgetting to enable the filter at the session level before queries execute | Use a Hibernate interceptor or Spring `RequestContextHolder` filter to enable `@Filter` on every request |
| Springdoc OpenAPI with Spring Security | Swagger UI endpoints not excluded from JWT authentication | Add `requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()` in SecurityFilterChain |

## Performance Traps

| Trap | Symptoms | Prevention | When It Breaks |
|------|----------|------------|----------------|
| Computing stock level by SUM of all StockMovement rows on every request | API response time increases linearly with transaction history; slow stock queries | Maintain a materialized current stock level (cached in Redis, updated on every movement) with periodic reconciliation against the ledger | 10K+ movements per item |
| Recipe cost computation on every API call traversing all recipe ingredients | Slow dashboard, slow menu cost report | Cache recipe costs with event-driven invalidation (recompute when purchase price changes, when recipe is modified, when ingredient yield changes) | 50+ recipes with 5+ ingredients each |
| N+1 queries on outlet-scoped list endpoints | Slow paginated list APIs, excessive DB round trips | Use `@EntityGraph` or JPQL `JOIN FETCH` for eager loading of frequently-accessed relations; use Spring Data Projections for read-only list views | 100+ items per page |
| Stock opname with locked rows | Concurrent opname sessions blocking each other, deadlocks | Use optimistic locking (`@Version`) on stock entities; opname should work on snapshots, not live data; adjustment creates new movements rather than updating existing rows | 2+ users doing opname simultaneously |
| Unbounded event publication table growth | Database bloat, slow event queries, long startup if republish-on-restart is enabled | Schedule cleanup of completed events: `completed.deletePublicationsOlderThan(Duration.ofDays(7))` via `@Scheduled`; configure `spring.modulith.events.completion-mode=DELETE` in production | Months of running without cleanup |

## Security Mistakes

| Mistake | Risk | Prevention |
|---------|------|------------|
| Accepting `outletId` from request body without verifying it matches the JWT user's permitted outlets | User can read/write data for any outlet, including unauthorized ones | Always derive outlet scope from the JWT claims or a server-side `user_outlet` mapping; validate any client-provided `outletId` against this |
| Storing JWT signing key as a string literal in `application.yml` committed to git | Key exposure in version control; anyone with repo access can forge tokens | Store signing key in environment variable or Docker secret; use asymmetric keys (RSA/EC) for production so private key never leaves the auth server |
| Not setting `SecurityContext` explicitly in custom JWT filter | Authentication lost between requests in Spring Security 6+; subsequent filters see unauthenticated user | After validating JWT, create `UsernamePasswordAuthenticationToken` and call `SecurityContextHolder.getContext().setAuthentication(...)`; then explicitly save via `SecurityContextRepository.saveContext()` |
| Using HS256 with a shared secret for JWT signing | If secret is compromised, attacker can sign any token for any user | Use RS256 or ES256 with asymmetric keys; even for a demo project, this shows production awareness |
| No rate limiting on login and token refresh endpoints | Brute force attacks on passwords; refresh token abuse | Add rate limiting (Spring Boot + Redis or Bucket4j); limit login attempts per IP and per username; limit refresh requests per token family |
| Missing CORS configuration for API | Browser-based attacks if frontend is added later; Swagger UI may not work | Configure CORS explicitly in Spring Security; allow only known origins in production |
| Not including outlet/role claims in JWT | Every request requires a database lookup to determine user's outlets and roles, defeating JWT's purpose | Embed outlet IDs and roles in JWT claims; validate claims on every request; refresh claims on role/outlet assignment changes via token version increment |

## "Looks Done But Isn't" Checklist

- [ ] **Stock Movement:** Has audit trail? Every movement linked to a source document (PO, transfer, waste record, opname)? Reversal movements for corrections instead of UPDATE?
- [ ] **Recipe Costing:** Uses weighted average cost (not last purchase price)? Includes yield percentage? Unit conversion stored in DB (not hardcoded)? Recalculates on price changes?
- [ ] **Outlet Isolation:** Hibernate `@Filter` active on every request? Integration tests verify cross-outlet data is NOT returned? Admin-only endpoints are explicitly documented and authorized?
- [ ] **JWT Auth:** Token version check on every request? Refresh token rotation implemented? Logout revokes tokens server-side? `SessionCreationPolicy.STATELESS` configured? Custom filter saves `SecurityContext`?
- [ ] **Module Boundaries:** `modules.verify()` test passes? `@ApplicationModule(allowedDependencies=...)` declared on every module? No cross-module repository injections? Named interfaces defined for public API?
- [ ] **Event Publication:** Event Publication Registry active (events-jpa/jdbc starter included)? Failed events can be retried? Republish-on-restart enabled? Cleanup scheduled for completed events?
- [ ] **Stock Opname:** Records variance (system vs physical)? Snapshots system quantity at count time? Requires approval for adjustment? Variance data available in cost control reports?
- [ ] **Cost Control Dashboard:** Food cost % uses COGS (not just purchases)? Variance tracked over time? Low stock alerts based on reorder point (not just zero)?

## Recovery Strategies

| Pitfall | Recovery Cost | Recovery Steps |
|---------|---------------|----------------|
| Mutable stock without ledger | HIGH | 1. Create StockMovement table; 2. Write migration to reconstruct movements from audit logs/timestamps (if available); 3. Rebuild stock levels from movements; 4. Replace all direct stock updates with movement inserts. May require manual data reconciliation. |
| Missing module boundaries | MEDIUM-HIGH | 1. Add `@ApplicationModule(allowedDependencies=...)` and run verify; 2. Refactor each violation (move to event-based communication or named interface); 3. Run verify after each fix. Incremental but tedious. |
| No JWT token revocation | MEDIUM | 1. Add `token_version` to user table and Redis; 2. Update JWT generation to include version; 3. Update JWT filter to check version against Redis; 4. Force all users to re-login (existing tokens without version claim will fail validation). |
| Stale recipe costs | MEDIUM | 1. Add WAC calculation to stock movements; 2. Add yield percentage to recipe ingredients; 3. Run batch job to recalculate all recipe costs; 4. Add event-driven invalidation. |
| Missing outlet isolation | HIGH | 1. Add `outlet_id` column to all scoped entities (if missing); 2. Add Hibernate `@Filter` annotations; 3. Add filter-enabling interceptor; 4. Audit every repository method for missing outlet conditions; 5. Write integration tests. Every existing query must be reviewed. |
| No event publication registry | MEDIUM | 1. Add `spring-modulith-events-jpa` dependency; 2. Configure schema initialization; 3. Enable republish-on-restart; 4. Add scheduled cleanup. Existing missed events cannot be recovered retroactively. |

## Pitfall-to-Phase Mapping

| Pitfall | Prevention Phase | Verification |
|---------|------------------|--------------|
| Event-Transaction Mismatch | Phase 1: Foundation | Integration test: publish event, kill listener thread, restart app, verify event is reprocessed |
| Stock Movement Without Immutability | Phase 1: Foundation | Test: create movement, verify no UPDATE statements in Hibernate SQL log; test: query current stock = SUM of movements |
| Cost Calculation Using Stale Unit Cost | Phase 2: Core Business Logic | Test: purchase same item at two different prices, verify WAC is correct; test: change yield %, verify recipe cost changes |
| Multi-Outlet Data Leakage | Phase 1: Foundation | Integration test: create data in Outlet A, query as Outlet B user, verify empty result set |
| JWT Token Revocation Not Handled | Phase 1: Foundation | Test: login, revoke token (increment version), verify old token returns 401; test: refresh token rotation works |
| Module Boundary Erosion | Phase 1: Foundation | Test: `ApplicationModules.of(App.class).verify()` passes in CI; test: ArchUnit test for no cross-module internal package imports |
| Stock Opname Variance Blindness | Phase 2: Core Business Logic | Test: create opname with physical count different from system, verify variance is recorded; test: adjustment only created after approval |
| Cross-Module Distributed Transaction | Phase 1: Foundation | Test: verify no `@Transactional` method calls services from two different modules; test: verify all cross-module calls go through events |
| Missing Hibernate Filter for Outlet Scope | Phase 1: Foundation | Test: enable Hibernate SQL logging, verify `outlet_id = ?` appears in every outlet-scoped query |
| Event Publication Table Growth | Phase 1: Foundation | Test: configure `@Scheduled` cleanup; verify completed events older than 7 days are deleted |
| Unbounded Stock Query Performance | Phase 2: Core Business Logic | Test: with 10K movements, verify stock query returns in <50ms (uses cache, not SUM) |
| Yield Factor Missing from Recipes | Phase 2: Core Business Logic | Test: recipe with 100g onion at 85% yield, verify cost = (100/0.85) * price_per_gram |

## F&B Domain-Specific Pitfalls (Supplementary)

### Pitfall A: Treating Central Kitchen as Just Another Outlet

**What goes wrong:**
The central kitchen is modeled with the same entity and rules as a regular outlet. But central kitchen has fundamentally different workflows: it produces semi-finished goods (not menu items), it transfers to multiple outlets (not just one), its recipes are production BOMs (not menu recipes), and its costing model is different (production cost vs. menu cost).

**How to avoid:**
Model `outlet_type` as an enum (RESTAURANT, CENTRAL_KITCHEN, WAREHOUSE). Business rules branch on outlet type: central kitchen can create production BOMs and dispatch transfers; restaurants receive transfers and sell menu items. Do not try to unify these workflows under one entity with conditional logic -- use strategy pattern or separate service methods per outlet type.

**Phase to address:** Phase 1 (Foundation) -- outlet model must distinguish types from the start.

### Pitfall B: Ignoring Ingredient-Recipe Dependency Chain

**What goes wrong:**
Changing an ingredient's unit cost or yield does not automatically flag affected recipes. A 20% price increase on cooking oil (used in 40+ recipes) goes unnoticed because each recipe's cost was calculated once and never updated.

**How to avoid:**
Maintain a `recipe_ingredient` junction table that links ingredients to recipes. When an ingredient's cost changes, publish an `IngredientCostChanged` event. The Cost Control module listens and invalidates cached recipe costs for all affected recipes. The dashboard should show "recipes affected by recent price changes" as a feature.

**Phase to address:** Phase 2 (Core Business Logic) -- event-driven recipe cost invalidation.

### Pitfall C: Stock Transfer Without In-Transit State

**What goes wrong:**
A stock transfer immediately deducts from the source outlet and adds to the destination outlet. When goods are physically in transit, they exist in neither outlet's inventory. During physical count, these items are "missing" and create false variance.

**How to avoid:**
Stock transfer must have states: PENDING (created but not dispatched), IN_TRANSIT (dispatched, not received), RECEIVED (confirmed by destination), CANCELLED. Source outlet decrements stock on dispatch. Destination increments stock on receipt. While IN_TRANSIT, the items are visible in a "transit stock" view (not belonging to either outlet's on-hand inventory).

**Phase to address:** Phase 2 (Core Business Logic) -- when stock transfer is implemented.

### Pitfall D: Purchase Price Without Supplier Comparison

**What goes wrong:**
Each purchase order records the price paid, but there is no mechanism to compare prices across suppliers for the same item. The purchasing manager cannot see that Supplier A charges 20% more than Supplier B for the same ingredient. Cost control reports show "purchases increased" without explaining why.

**How to avoid:**
Store supplier-item pricing as a first-class entity: `SupplierItemPrice(supplier_id, item_id, price, unit, last_quoted_date, min_order_qty)`. When creating a purchase request, show the last quoted price from each supplier. The cost control dashboard should include "supplier price comparison" as a feature.

**Phase to address:** Phase 3 (Procurement) -- when supplier management is built.

## Sources

- Spring Modulith official documentation (docs.spring.io/spring-modulith/reference/) -- Event Publication Registry, module verification, @ApplicationModuleListener, compatibility matrix [HIGH confidence]
- Spring Security 6.x reference documentation -- JWT resource server, session management, SecurityContext persistence [HIGH confidence]
- Spring Boot 4.0 Release Notes (github.com/spring-projects/spring-boot/wiki) -- Spring Boot 4.0 GA, Jakarta EE 11, Spring Framework 7.0 [HIGH confidence]
- Spring Modulith GitHub repository (github.com/spring-projects/spring-modulith) -- code examples, compatibility matrix [HIGH confidence]
- F&B domain knowledge: industry-standard food cost calculation methodology (WAC, yield percentages, COGS formula) [MEDIUM confidence -- based on F&B industry standards, not a specific software reference]
- Hibernate @Filter pattern for multi-tenant/multi-outlet isolation [MEDIUM confidence -- well-documented Hibernate feature, but outlet-specific usage patterns are inferred]
- JWT best practices (RFC 9068, OAuth2 working group guidance on token rotation and revocation) [MEDIUM confidence -- standards-based, but implementation details vary]

---
*Pitfalls research for: OmniStock Multi-Outlet F&B Inventory & Cost Control System*
*Researched: 2026-05-20*
