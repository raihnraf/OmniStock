---
phase: 05-polish-production-readiness
plan: "03"
subsystem: testing
tags: [testcontainers, integration-tests, postgresql, redis, spring-boot-4]
dependency:
  requires: [05-01]
  provides: [integration-test-infrastructure]
  affects: [all-modules]
tech-stack:
  added:
    - "spring-boot-testcontainers (test scope)"
    - "Testcontainers core (transitive via junit-jupiter)"
    - "RestClient for HTTP testing (Spring Boot 4.x replacement for TestRestTemplate)"
  patterns:
    - "@Testcontainers with static PostgreSQL + Redis containers"
    - "@DynamicPropertySource for container-to-Spring wiring"
    - "Profile-based test configuration (application-test.yml)"
    - "BeforeEach setup: signup → grant ADMIN role via repo → login → create test data"
key-files:
  created:
    - "src/test/resources/application-test.yml"
    - "src/test/java/com/omnistock/shared/AuthIntegrationTest.java"
    - "src/test/java/com/omnistock/inventory/ItemIntegrationTest.java"
    - "src/test/java/com/omnistock/procurement/SupplierIntegrationTest.java"
    - "src/test/java/com/omnistock/costcontrol/RecipeIntegrationTest.java"
  modified:
    - "pom.xml"
    - "src/main/java/com/omnistock/procurement/api/SupplierController.java"
decisions:
  - "Used RestClient instead of TestRestTemplate (removed in Spring Boot 4.x)"
  - "org.testcontainers:redis artifact does not exist on Maven Central — Redis container is in core testcontainers module (transitively available via junit-jupiter)"
  - "Integration tests grant ADMIN role via UserRepository @BeforeEach since signup only assigns STAFF role"
  - "Each test class is fully self-contained with its own containers and data setup"
metrics:
  duration: "~15 minutes"
  completed: "2026-05-21"
---

# Phase 05 Plan 03: Testcontainers Integration Tests Summary

**One-liner:** Integration test infrastructure with real PostgreSQL 16 and Redis 7.4 containers via Testcontainers for all four modules — auth, inventory, procurement, cost control — using Spring Boot 4.x RestClient.

## Tasks Completed

| Task | Name | Commit | Files |
|------|------|--------|-------|
| 1 | Add Testcontainers deps + test profile config | `7507257` | pom.xml, application-test.yml |
| 2 | Create AuthIntegrationTest (full auth flow) | `10448b9` | AuthIntegrationTest.java, pom.xml |
| 3 | Create module integration tests (Inventory, Procurement, Cost Control) | `ab7fd46` | 3 test files + SupplierController fix |

## Test Coverage

### AuthIntegrationTest (shared module)
- **signupAndLoginFlow**: signup → login → refresh token → logout → verify token blacklisted (5-step lifecycle)
- **loginWithInvalidCredentialsFails**: verifies 401 for nonexistent user
- Uses PostgreSQL 16 + Redis 7.4 containers with `@DynamicPropertySource` wiring

### ItemIntegrationTest (inventory module)
- **createAndListItem**: create item with outletId → verify 201 → list items → verify item in list
- **getAndUpdateItem**: create item → get by ID → update name → verify updated name
- Sets up outlet via API, uses ADMIN role for authenticated requests

### SupplierIntegrationTest (procurement module)
- **createAndListSupplier**: create supplier → verify 201 → list suppliers → verify in list
- **getSupplierDetail**: create supplier → get by ID → verify all fields match
- Uses ADMIN role for authenticated requests

### RecipeIntegrationTest (cost control module)
- **createAndListRecipe**: create outlet → create item → create recipe with line items → list → verify
- **getRecipeDetail**: create recipe → get by ID → verify name, category, line items present
- Most complex setup: requires outlet, item (for line items), and authenticated requests

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Fixed SupplierController double ROLE_ prefix**
- **Found during:** Task 3 — SupplierIntegrationTest would get 403 on all endpoints
- **Issue:** `@PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_PURCHASING_MANAGER')")` — Spring's `hasAnyRole()` auto-adds `ROLE_` prefix, so this checked for `ROLE_ROLE_ADMIN` which never matches
- **Fix:** Changed all 8 occurrences in SupplierController to use role names without `ROLE_` prefix: `hasAnyRole('ADMIN', 'PURCHASING_MANAGER')`, etc.
- **Files modified:** `src/main/java/com/omnistock/procurement/api/SupplierController.java`
- **Commit:** `ab7fd46`

**2. [Rule 3 - Blocking] TestRestTemplate removed in Spring Boot 4.x**
- **Found during:** Task 2 — compilation failed: "package org.springframework.boot.test.web.client does not exist"
- **Issue:** Spring Boot 4.0.x removed `TestRestTemplate` entirely; the class no longer exists in spring-boot-test
- **Fix:** Rewrote all integration tests to use `RestClient` (Spring Framework 7's modern HTTP client) with `RestClient.Builder` injection and `@LocalServerPort` for base URL construction
- **Files modified:** All 4 integration test classes
- **Commits:** `10448b9`, `ab7fd46`

**3. [Rule 3 - Blocking] org.testcontainers:redis artifact does not exist**
- **Found during:** Task 1 — Maven build failed: "Could not find artifact org.testcontainers:redis:jar:1.21.3"
- **Issue:** The plan specified adding `org.testcontainers:redis` dependency, but this artifact does not exist on Maven Central. The Redis `GenericContainer` class is part of the core `org.testcontainers:testcontainers` module, which is already available transitively via `testcontainers:junit-jupiter`
- **Fix:** Removed the non-existent redis dependency. The `GenericContainer<>("redis:7.4-alpine")` works with the core testcontainers module already on the classpath
- **Files modified:** `pom.xml`
- **Commit:** `10448b9`

## Known Stubs

None — all integration tests are fully wired with real containers and data setup.

## Threat Flags

| Flag | File | Description |
|------|------|-------------|
| threat_flag: test-credentials | AuthIntegrationTest.java | Hardcoded test credentials (test@example.com/password123) — acceptable per threat model T-05-11 |

## Verification

- `mvn compile test-compile` — **PASS** (exit code 0)
- 4 integration test classes exist with `@Testcontainers`, `@SpringBootTest(RANDOM_PORT)`, PostgreSQL + Redis containers
- `application-test.yml` exists in `src/test/resources/`
- `spring-boot-testcontainers` dependency in `pom.xml`
- ModuleVerificationTest unchanged and still valid

## Self-Check: PASSED

All files created, all commits verified, compilation succeeds.
