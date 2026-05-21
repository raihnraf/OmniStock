---
phase: 05-polish-production-readiness
plan: 04
subsystem: docker, scheduling, documentation
tags: [docker, production, scheduling, documentation]
requires: []
provides:
  - "Multi-stage Dockerfile for production deployment"
  - "Event publication cleanup scheduler"
  - "Docker Compose with app service and production override"
  - "Comprehensive README for portfolio demos"
affects:
  - "pom.xml (added spring-modulith-starter-jpa, spring-modulith-events-core)"
  - "docker-compose.yml (added app service)"
  - "src/main/resources/application.yml (added event-cleanup.cron)"
tech-stack:
  added:
    - "spring-modulith-starter-jpa 2.0.6"
    - "spring-modulith-events-core 2.0.6"
  patterns:
    - "Multi-stage Docker build (Maven builder + JRE runtime)"
    - "Non-root container user for security"
    - "Scheduled task with configurable cron"
key-files:
  created:
    - "Dockerfile"
    - ".dockerignore"
    - "docker-compose.prod.yml"
    - "src/main/java/com/omnistock/shared/scheduler/EventCleanupScheduler.java"
    - "README.md"
  modified:
    - "docker-compose.yml"
    - "src/main/resources/application.yml"
    - "pom.xml"
decisions:
  - "Used eclipse-temurin:21-jre-noble (not alpine) per STACK.md — avoids musl libc issues"
  - "Added curl to runtime image for HEALTHCHECK (actuator endpoint)"
  - "Added spring-modulith-starter-jpa and spring-modulith-events-core to pom.xml — EventPublicationRegistry is in events-core which defaults to runtime scope"
  - "Used deleteCompletedPublicationsOlderThan(Duration) API — Spring Modulith 2.0.6 does not have Threshold class"
metrics:
  duration: "~15 minutes"
  completed: "2026-05-21"
  tasks: 3
  commits: 5
---

# Phase 05 Plan 04: Docker, Scheduling & README Summary

**One-liner:** Multi-stage Dockerfile with non-root user, event cleanup scheduler, Docker Compose production override, and comprehensive README for portfolio demos.

## Tasks Completed

| # | Task | Commit | Status |
|---|------|--------|--------|
| 1 | Create multi-stage Dockerfile and .dockerignore | `0af6f00` | Done |
| 2 | Create EventCleanupScheduler and update docker-compose | `a5b45cb`, `d8a8f50`, `8b7109f` | Done |
| 3 | Review Springdoc OpenAPI annotations and write README | `a8d8d8e` | Done |

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing dependency] Added spring-modulith-starter-jpa and spring-modulith-events-core to pom.xml**
- **Found during:** Task 2 (EventCleanupScheduler compilation)
- **Issue:** `EventPublicationRegistry` and `Threshold` classes not on classpath. `spring-modulith-starter-core` only pulls in `spring-modulith-api`, not the events modules.
- **Fix:** Added `spring-modulith-starter-jpa` (pulls in events-api, events-core, events-jpa) and `spring-modulith-events-core` explicitly with compile scope (it defaults to runtime scope via the starter).
- **Files modified:** `pom.xml`
- **Commit:** `8b7109f`

**2. [Rule 1 - Bug] Spring Modulith 2.0.6 API differs from plan's interface snippet**
- **Found during:** Task 2 (EventCleanupScheduler compilation)
- **Issue:** Plan referenced `org.springframework.modulith.events.Threshold` and `eventPublicationRegistry.deleteCompletedPublications(threshold)` — neither exists in Spring Modulith 2.0.6.
- **Fix:** Used actual API: `org.springframework.modulith.events.core.EventPublicationRegistry` with `deleteCompletedPublicationsOlderThan(Duration.ofDays(7))`.
- **Files modified:** `src/main/java/com/omnistock/shared/scheduler/EventCleanupScheduler.java`
- **Commit:** `8b7109f`

## Springdoc OpenAPI Review

All 19 controllers across all modules have comprehensive `@Operation`, `@Tag`, and `@ApiResponse` annotations (279 total matches). No gaps found — API documentation is complete.

## Verification Results

- `mvn compile` — SUCCESS
- Dockerfile multi-stage build (maven + eclipse-temurin) — PASS
- Dockerfile uses 21-jre-noble (not alpine) — PASS
- Dockerfile has non-root user — PASS
- Dockerfile has HEALTHCHECK — PASS
- .dockerignore exists — PASS
- docker-compose.yml has app service with depends_on — PASS
- docker-compose.prod.yml exists with resource limits — PASS
- EventCleanupScheduler has @Scheduled — PASS
- EventCleanupScheduler uses EventPublicationRegistry — PASS
- application.yml has event-cleanup.cron — PASS
- README has Setup, API Documentation, Production Deployment sections — PASS

## Known Stubs

None — all files are fully implemented.

## Threat Flags

| Flag | File | Description |
|------|------|-------------|
| threat_flag: container_security | Dockerfile | Non-root user (omnistock) prevents container escape; multi-stage build excludes build tools from runtime |
| threat_flag: data_retention | EventCleanupScheduler | Only deletes COMPLETED publications (not in-flight), 7-day threshold allows retry window |

## Self-Check: PASSED

All files verified to exist, all commits verified in git log.
