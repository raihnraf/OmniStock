# Plan 01-04 Summary: Outlet Management + RBAC

## Objective
Implement outlet management API, user management API, Hibernate @Filter for automatic outlet scoping, RBAC method-level security, and global exception handling.

## What Was Built
- **CurrentOutletContext**: ThreadLocal holder for outlet IDs and admin flag, cleared in finally block
- **OutletScopingFilter**: OncePerRequestFilter (Order 2) that activates Hibernate @Filter for non-admin users, extracts outlet IDs from JWT claims
- **Outlet entity**: Added @FilterDef(name="outletScope") and @Filter(condition="id IN (:outletIds)")
- **OutletService**: createOutlet, updateOutlet, deactivateOutlet (soft delete), listActiveOutlets, getOutlet — all with audit records
- **OutletController**: POST /api/outlets (201), PUT /{id} (200), DELETE /{id} (204) — ADMIN only; GET / (200), GET /{id} (200) — authenticated
- **UserManagementService**: createUser, assignUserToOutlets, revokeUserFromOutlet, updateUserRoles, deactivateUser, listUsers, getUser — all increment tokenVersion in Redis
- **UserManagementController**: 7 ADMIN-only endpoints (create, list, detail, assign outlets, revoke outlet, update roles, deactivate)
- **GlobalExceptionHandler**: Handles validation (400), access denied (403), email exists (409), token revoked (401), bad credentials (401), outlet not found (404), user not found (404), generic (500)
- **Exception classes**: OutletNotFoundException, UserNotFoundException
- **DTOs**: AssignUserToOutletRequest, UpdateUserRolesRequest

## Key Decisions
- Admin users bypass the outlet filter entirely (see all outlets)
- Every role/outlet change increments tokenVersion in Redis — forces re-login with updated JWT claims
- Deactivating a user increments tokenVersion in both Redis AND database — blocks even if Redis restarts
- Outlet scoping uses Hibernate @Filter with UUID parameter (not UUID[] — simpler for IN clause)
- UserManagementService reuses OutletNotFoundException for missing outlets, UserNotFoundException for missing users

## Verification
- `mvn compile` succeeds
- All 16 Phase 1 requirements covered: OUTL-01~04, AUTH-01~05, RBAC-01~08, AUDT-01~04

## Deviations
- None from plan intent.
