# Plan 01-02 Summary: Shared Domain

## Objective
Create shared domain entities (Outlet, User, Role, AuditRecord), JPA repositories, Flyway V1 migration, MapStruct mappers, and DTOs.

## What Was Built
- **7 domain classes**: OutletType, Outlet, Role, User, UserOutletAssignment, AuditActionType, AuditRecord
- **Flyway V1 migration**: 6 tables (outlets, users, user_roles, user_outlet, user_outlet_assignment, audit_records) with constraints, FKs, indexes
- **4 repositories**: OutletRepository, UserRepository, AuditRecordRepository, RoleRepository (placeholder)
- **4 DTOs as Java records**: OutletRequest, OutletResponse, CreateUserRequest, UserResponse with Jakarta Validation
- **2 MapStruct mappers**: OutletMapper, UserMapper with componentModel="spring"
- **JpaConfig**: @EnableJpaAuditing, @EnableJpaRepositories for shared module

## Key Decisions
- AuditRecord is immutable — only static factory methods, no setters for core fields
- UserOutletAssignment is an explicit join entity (not just @ManyToMany) for audit trail
- RoleRepository is a placeholder interface (Role is @ElementCollection, not an entity)
- All entities use jakarta.persistence.* (not javax.*)
- No Lombok — explicit getters/setters/constructors

## Verification
- `mvn compile` succeeds
- MapStruct generates implementations at compile time
- Flyway migration SQL is valid PostgreSQL

## Deviations
- None from plan intent.
