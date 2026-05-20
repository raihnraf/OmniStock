# Stack Research

**Domain:** Multi-outlet F&B Inventory & Cost Control Backend API
**Researched:** 2026-05-20
**Confidence:** HIGH (core stack), MEDIUM (modulith ecosystem maturity)

## Recommended Stack

### Core Technologies

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Java | 21 LTS | Runtime | Project constraint. LTS release with virtual threads (Project Loom), sealed classes, pattern matching. The sweet spot for Spring Boot 4.x -- not the bleeding edge of Java 25 but not the aging Java 17 either. Java 21 gives you virtual threads for free, which matter for I/O-heavy inventory operations. |
| Spring Boot | 4.0.6 | Application framework | Project constraint. GA as of late 2025, now on patch 6. Built on Spring Framework 7, requires Jakarta EE 11. This is the current production line -- 3.5.x is the maintenance track, 4.1.x is in RC. Use 4.0.x for stability. |
| Spring Framework | 7.0.x | Foundation | Pulled transitively by Spring Boot 4.0.x. Do not override. Provides Jakarta EE 11 support, virtual threads integration, and improved GraalVM AOT. |
| PostgreSQL | 16 | Primary database | Project constraint. Best RDBMS for F&B inventory domain: superior handling of complex relational queries (recipe ingredient trees, multi-outlet stock rollups), advanced aggregate functions for cost control dashboards, JSONB for flexible audit metadata, and partial indexes for multi-tenant-adjacent outlet scoping. Version 16 is current stable. |
| Redis | 7.4 | Caching layer | Project constraint. Use for: (1) session/token blacklist caching, (2) inventory count caching with TTL (stock levels change frequently but reads dominate), (3) dashboard aggregation caching. Spring Data Redis 4.0.x (aligned with Spring Boot 4) provides the integration. |
| Spring Modulith | 2.0.6 | Modular monolith structure | Project constraint. Latest stable. Compiled against Spring Boot 4.0. Enforces module boundaries via package structure and ArchUnit verification. Critical for showing production-quality architectural thinking in a portfolio project -- a plain Spring Boot app with packages would not demonstrate the same rigor. |

### Data Access Layer

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Spring Data JPA | 4.0.x | Repository abstraction | Pulled by spring-boot-starter-data-jpa. Use for 90% of data access -- standard CRUD, simple queries, pagination. The F&B domain is fundamentally relational (ingredient -> recipe -> menu, stock -> outlet -> transfer), and JPA handles this well. |
| Hibernate ORM | 7.0.x | JPA provider | Pulled transitively by Spring Boot 4.0.x. Supports Jakarta Persistence 4.0. Do NOT override the version Spring Boot manages. Hibernate 7 adds Hibernate Data Repositories (Jakarta Data spec), but stick with Spring Data JPA for consistency. |
| Hibernate Validator | 9.0.x | Bean validation | Jakarta Validation 3.1 provider. Used via spring-boot-starter-validation. Handles request DTO validation (`@NotNull`, `@Size`, `@Positive` on quantities) and entity constraints. |
| Flyway | 12.x | Database migration | Spring Boot 4.0.x manages the version. Use Flyway over Liquibase for this project: SQL-based migrations are simpler for a portfolio project, F&B schema evolves predictably (not the chaotic multi-DB scenario where Liquibase XML shines), and Flyway's plain SQL files are easier to review. |

### API Layer

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Spring Web MVC | 7.0.x | REST controllers | Via spring-boot-starter-web. Standard choice for synchronous REST APIs. No need for WebFlux -- F&B inventory is not a high-concurrency streaming use case. Virtual threads on Java 21 handle the I/O concurrency story well enough. |
| Springdoc OpenAPI | 3.0.3 | API documentation / Swagger UI | **Version 3.x is required for Spring Boot 4.** Version 2.x only works with Spring Boot 3.x. Same artifact name: `springdoc-openapi-starter-webmvc-ui`. Auto-generates OpenAPI 3.x spec from your controllers. Essential for portfolio demos -- interviewers can explore the API interactively. |
| Jackson | 2.18.x | JSON serialization | Managed by Spring Boot 4.0.x. Do not override. Handles all JSON marshalling. Use `@JsonView` for controlling response shapes (e.g., stock summary vs. detail in different endpoints). |

### Security

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Spring Security | 7.0.x | Authentication & authorization | Pulled by spring-boot-starter-security. Aligned with Spring Boot 4.0.x. Provides the filter chain, method-level security (`@PreAuthorize`), and integration hooks for JWT. |
| JJWT | 0.13.0 | JWT creation & parsing | Use JJWT (io.jsonwebtoken) over spring-security-oauth2-resource-server for self-issued tokens. The project does not use an external identity provider (Keycloak, Auth0) -- it issues its own JWTs. JJWT gives direct control over token creation (access + refresh), claims, and signing. Spring's resource server JWT support is designed for validating externally-issued tokens; using it for self-issued tokens adds unnecessary abstraction. |
| Spring Security Crypto | 7.0.x | Password hashing | Use BCrypt (via `PasswordEncoder` bean) for user credentials. Ships with spring-boot-starter-security. No additional library needed. |

### Object Mapping

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| MapStruct | 1.6.3 | DTO <-> Entity mapping | Compile-time code generation, zero runtime overhead. F&B domain has many entity-to-DTO transformations: `StockMovement` entity to `StockMovementResponse` DTO, `Recipe` entity with nested ingredients to `RecipeCostResponse`, etc. MapStruct eliminates hand-written mapper boilerplate and catches mapping errors at compile time. Version 1.7.0 is in beta -- stick with stable 1.6.3. |

### Infrastructure & DevOps

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| Docker (multi-stage build) | N/A | Containerization | Project constraint. Use Eclipse Temurin 21-jre-noble as the runtime base image. Multi-stage build: stage 1 builds the JAR with Maven/Gradle, stage 2 copies only the JAR to the JRE image. Keeps final image under 300MB. |
| Eclipse Temurin | 21-jre-noble | JRE base image | Official Adoptium image. `noble` = Ubuntu 24.04 Noble Numbat base. Smaller than `jammy` alternatives and current. Alpine variants exist (`21-jre-alpine`) but have musl libc compatibility issues with some Java libraries -- avoid for production-like demos. |
| Docker Compose | N/A | Local dev environment | Orchestrates app + PostgreSQL + Redis containers for local development. Standard practice. Define `docker-compose.yml` with health checks so the app waits for DB/Redis readiness. |

### Testing

| Technology | Version | Purpose | Why Recommended |
|------------|---------|---------|-----------------|
| JUnit 5 | 5.12.x | Test framework | Managed by Spring Boot 4.0.x. Use Jupiter API (not vintage). |
| Spring Boot Test | 4.0.x | Integration test slices | `@WebMvcTest` for controllers, `@DataJpaTest` for repositories, `@SpringBootTest` for full context. Use test slices aggressively -- they're fast and test only what matters. |
| Testcontainers | 2.0.x | Real DB/Redis in tests | Use for integration tests that need a real PostgreSQL and Redis, not mocks. Spring Boot 4.0.x has first-class Testcontainers support (since 3.1). Version 2.0.x is the current line. Define PostgreSQL and Redis containers in your test configuration. This is a portfolio project -- Testcontainers demonstrates you know how to test with real infrastructure. |
| Spring Modulith Test | 2.0.x | Module verification | `spring-modulith-starter-test`. Verifies module boundaries at test time (no illegal cross-module dependencies). Critical for ensuring the modular monolith stays modular as features are added. |

## Installation

```xml
<!-- pom.xml - Spring Boot 4.0.6 parent -->
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.0.6</version>
</parent>

<properties>
    <java.version>21</java.version>
    <spring-modulith.version>2.0.6</spring-modulith.version>
    <springdoc.version>3.0.3</springdoc.version>
    <jjwt.version>0.13.0</jjwt.version>
    <mapstruct.version>1.6.3</mapstruct.version>
    <testcontainers.version>2.0.5</testcontainers.version>
</properties>

<dependencies>
    <!-- Core -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-redis</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>

    <!-- Database -->
    <dependency>
        <groupId>org.postgresql</groupId>
        <artifactId>postgresql</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>org.flywaydb</groupId>
        <artifactId>flyway-core</artifactId>
    </dependency>
    <dependency>
        <groupId>org.flywaydb</groupId>
        <artifactId>flyway-database-postgresql</artifactId>
    </dependency>

    <!-- Spring Modulith -->
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-core</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-jdbc</artifactId>
    </dependency>

    <!-- API Documentation -->
    <dependency>
        <groupId>org.springdoc</groupId>
        <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
        <version>${springdoc.version}</version>
    </dependency>

    <!-- Security / JWT -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>${jjwt.version}</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>${jjwt.version}</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>${jjwt.version}</version>
        <scope>runtime</scope>
    </dependency>

    <!-- Object Mapping -->
    <dependency>
        <groupId>org.mapstruct</groupId>
        <artifactId>mapstruct</artifactId>
        <version>${mapstruct.version}</version>
    </dependency>

    <!-- Test -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.security</groupId>
        <artifactId>spring-security-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.springframework.modulith</groupId>
        <artifactId>spring-modulith-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>testcontainers-bom</artifactId>
        <version>${testcontainers.version}</version>
        <type>pom</type>
        <scope>import</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>postgresql</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>

<build>
    <plugins>
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct-processor</artifactId>
            <version>${mapstruct.version}</version>
        </dependency>
        <!-- Ensure -parameters flag for springdoc -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <configuration>
                <parameters>true</parameters>
                <annotationProcessorPaths>
                    <path>
                        <groupId>org.mapstruct</groupId>
                        <artifactId>mapstruct-processor</artifactId>
                        <version>${mapstruct.version}</version>
                    </path>
                    <!-- Add Lombok if used (see Alternatives) -->
                </annotationProcessorPaths>
            </configuration>
        </plugin>
    </plugins>
</build>
```

## Alternatives Considered

| Category | Recommended | Alternative | When to Use Alternative |
|----------|-------------|-------------|-------------------------|
| Modular monolith | Spring Modulith 2.0.6 | Plain packages with ArchUnit | If Spring Modulith 2.0 proves too unstable or creates friction with Spring Boot 4.0.x. ArchUnit alone can enforce module boundaries without the Modulith framework. **Risk is LOW** -- Modulith 2.0.6 is stable and tested against Boot 4.0. |
| DB migration | Flyway | Liquibase | If you need multi-database support (Oracle + Postgres + MySQL) or prefer XML/YAML changelogs over SQL. For a single-PostgreSQL project, Flyway is simpler. |
| JWT library | JJWT 0.13.0 | Spring Security OAuth2 Resource Server | If you have an external identity provider (Keycloak, Auth0). The Resource Server module validates tokens from external issuers. For self-issued tokens, JJWT is more direct. |
| Object mapping | MapStruct 1.6.3 | Manual mapping / ModelMapper | Manual mapping for trivial cases (1-2 fields). ModelMapper is reflection-based and slower -- avoid for any non-trivial mapping. MapStruct's compile-time generation is the Java ecosystem standard. |
| JRE base image | Eclipse Temurin 21-jre-noble | Eclipse Temurin 21-jre-alpine | If image size is critical and you've tested all dependencies against musl libc. Alpine images are ~50MB smaller but have caused issues with DNS resolution and native libraries in Java. Not worth the risk for a portfolio project. |
| Caching | Redis 7.4 | Caffeine (in-process) | If you only need local caching and never plan to scale to multiple instances. For a Docker Compose setup, Redis adds minimal complexity and demonstrates distributed caching knowledge. |
| API docs | Springdoc OpenAPI 3.0.3 | Spring REST Docs | If you prefer test-driven documentation (docs generated from passing tests). REST Docs has a steeper learning curve and produces static docs. Springdoc gives interactive Swagger UI out of the box -- better for portfolio demos. |

## What NOT to Use

| Avoid | Why | Use Instead |
|-------|-----|-------------|
| Lombok | Creates hidden coupling, generates code you can't debug, breaks IDE navigation for generated methods, annotation processor conflicts with MapStruct (both run at compile time and require specific ordering). In a portfolio project, explicit getters/setters/constructors show you understand Java, not that you know how to hide it. | Write explicit boilerplate or use Java records for immutable DTOs. If you must reduce boilerplate, use Lombok **with extreme caution** and ensure MapStruct's annotation processor runs after Lombok's. |
| Spring Data REST | Auto-generates CRUD endpoints from repositories. Looks impressive in 5 minutes but produces anemic, non-domain APIs. F&B inventory needs custom workflows (stock adjustment with reason codes, purchase order approval chains), not generic CRUD over HTTP. | Spring Web MVC controllers with explicit endpoint design |
| Spring Data Envers | Audit logging via Hibernate Envers. Adds significant complexity (separate audit tables, revision entities) for a domain where a simple `created_at`, `updated_at`, `created_by` on each table plus an event log table is sufficient. | Manual audit columns + application event log table |
| Spring WebFlux | Reactive stack. The F&B inventory backend is I/O-bound but not at the scale where reactive beats virtual threads. WebFlux adds complexity (mono/flux everywhere, different testing patterns) with no benefit for a multi-outlet system handling hundreds of requests, not millions. | Spring Web MVC with virtual threads enabled |
| Spring Cloud (any) | Microservice infrastructure (config server, service registry, circuit breakers). This is a modular monolith, not microservices. Adding Spring Cloud would be architectural overkill and confuse the portfolio narrative. | Spring Modulith for in-process module isolation |
| Springfox (Swagger 2) | Dead project. Last release was 2020. Does not support Spring Boot 3.x or 4.x. Will not compile with Jakarta EE 11 namespace. | Springdoc OpenAPI 3.x |
| javax.* namespace | Replaced by Jakarta EE 11. Spring Boot 4.x uses `jakarta.*` exclusively. Any library still using `javax.*` will not work. | Ensure all dependencies use `jakarta.*` (Flyway 12.x, Hibernate 7.x, etc.) |

## Version Compatibility

| Component | Version | Compatible With | Notes |
|-----------|---------|-----------------|-------|
| Spring Boot | 4.0.6 | Java 17-26, Spring Framework 7.0.7+, Jakarta EE 11 | Minimum Java is 17; Java 21 is recommended for virtual threads |
| Spring Modulith | 2.0.6 | Spring Boot 4.0.x | Compiled against Boot 4.0. Also tested against 4.0 milestones. |
| Springdoc OpenAPI | 3.0.3 | Spring Boot 4.x | 2.x line is for Boot 3.x only. Do not mix. |
| Spring Security | 7.0.x | Spring Boot 4.0.x, Spring Framework 7.0.x | Managed by Boot BOM. Do not override. |
| Hibernate ORM | 7.0.x | Spring Boot 4.0.x, Jakarta Persistence 4.0 | Managed by Boot BOM. Do not override. |
| Flyway | 12.x | Spring Boot 4.0.x, PostgreSQL 16 | Managed by Boot BOM. `flyway-database-postgresql` module is now required (separated in Flyway 10+). |
| JJWT | 0.13.0 | Java 11+ | Independent of Spring version. Self-contained. |
| MapStruct | 1.6.3 | Java 8+ | Independent of Spring version. Annotation processor must be configured in compiler plugin. |
| Testcontainers | 2.0.x | Java 17+, JUnit 5 | Spring Boot 4.0.x has built-in Testcontainers support. Use BOM for version alignment. |
| PostgreSQL JDBC | 42.7.x | PostgreSQL 12+, Java 8+ | Managed by Boot BOM. |
| Redis (server) | 7.4 | Spring Data Redis 4.0.x | Use `redis:7.4-alpine` in Docker Compose. |

## Stack Patterns by Variant

**If Spring Modulith 2.0.6 proves unstable with Spring Boot 4.0.6:**
- Replace Spring Modulith with ArchUnit + manual package structure
- Keep the same 3-module package layout (`inventory`, `costcontrol`, `procurement`)
- Use ArchUnit `@ArchTest` rules to enforce: no cross-module repository injection, events only through Spring ApplicationEventPublisher
- Because: Modulith 2.0.x is new and edge cases may exist. ArchUnit gives 80% of the boundary enforcement with 20% of the framework coupling.

**If the project needs to demo to non-technical stakeholders:**
- Add Spring Boot Actuator (`spring-boot-starter-actuator`) for `/actuator/health` and `/actuator/info`
- Add Spring Modulith Actuator (`spring-modulith-actuator`) for module visibility
- Because: Actuator endpoints are easy to curl during a demo and show operational maturity.

**If the project needs audit trail beyond created_at/updated_at:**
- Add a `domain_events` table with event type, aggregate ID, payload (JSONB), and timestamp
- Use Spring ApplicationEventPublisher within modules, persisted via Spring Modulith's event publication log
- Because: F&B inventory has regulatory requirements in production (food safety traceability). Showing event sourcing patterns -- even simplified -- demonstrates domain awareness.

## Confidence Assessment

| Area | Confidence | Reason |
|------|------------|--------|
| Spring Boot 4.0.x | HIGH | GA release at 4.0.6, well-documented, Context7 verified |
| Spring Modulith 2.0.6 | MEDIUM | Stable release confirmed on GitHub/Maven Central, but 2.0.x line is newer and Spring Boot 4 compatibility was snapshot-tested. May have edge cases. |
| Springdoc 3.0.3 | HIGH | Confirmed on Maven Central, compatibility matrix explicitly states Boot 4.x -> springdoc 3.x |
| JJWT 0.13.0 | HIGH | Confirmed on Maven Central, mature library with stable API |
| MapStruct 1.6.3 | HIGH | Latest stable, confirmed on GitHub releases and Maven Central |
| Flyway 12.x with Boot 4 | HIGH | Managed by Boot BOM, `flyway-database-postgresql` module requirement is documented |
| Hibernate 7.x | HIGH | Managed by Boot BOM, Jakarta Persistence 4.0 support confirmed |
| Testcontainers 2.0.x | HIGH | Confirmed on Maven Central, Spring Boot Testcontainers integration is mature |
| Spring Security 7.0.x | MEDIUM | Managed by Boot BOM but 7.0.x is the newest major version. API is similar to 6.x but verify specific JWT filter chain patterns. |

## Sources

- /spring-projects/spring-boot (Context7) -- Spring Boot 4.0 system requirements, Java 17-26 compatibility
- /spring-projects/spring-modulith (Context7) -- Spring Modulith 2.0.5 BOM configuration, compatibility matrix (Boot 4.0 SNAPSHOT)
- /websites/spring_io_spring-security_reference_6_5 (Context7) -- Spring Security JWT resource server patterns
- /websites/springdoc (Context7) -- springdoc-openapi compatibility matrix (Boot 4.x -> 3.x), v2.8.17 artifact, Swagger UI configuration
- /jwtk/jjwt (Context7) -- JJWT 0.13 API: JWT builder, claims, HMAC signing
- /mapstruct/mapstruct (Context7) -- MapStruct 1.6.3 Maven/Gradle configuration, annotation processor setup
- /hibernate/hibernate-orm (Context7) -- Hibernate 7 supports Jakarta Persistence 4.0, Hibernate Data Repositories
- GitHub Releases (verified 2026-05-20) -- Spring Boot 4.0.6 latest, Spring Modulith 2.0.6 latest, MapStruct 1.6.3 latest stable
- Maven Central (verified 2026-05-20) -- springdoc 3.0.3, JJWT 0.13.0, Flyway 12.6.1, Testcontainers 2.0.5, PostgreSQL JDBC 42.7.11
- Docker Hub (verified 2026-05-20) -- Eclipse Temurin 21-jre-noble available

---
*Stack research for: Multi-outlet F&B Inventory & Cost Control Backend*
*Researched: 2026-05-20*
