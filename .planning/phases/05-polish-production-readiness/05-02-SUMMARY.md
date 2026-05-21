---
phase: 05-polish-production-readiness
plan: 02
subsystem: security
tags: [rate-limiting, cors, redis, spring-security]
dependency:
  requires: [05-01]
  provides: [rate-limited-auth-endpoints, cors-configuration]
  affects: [shared/security, shared/config, shared/exception]
tech-stack:
  added: [OncePerRequestFilter, RedisTemplate counters, Spring Security CORS]
  patterns: [IP-based rate limiting, X-Forwarded-For proxy awareness, CORS per-path configuration]
key-files:
  created:
    - src/main/java/com/omnistock/shared/config/RateLimitFilter.java
    - src/main/java/com/omnistock/shared/exception/RateLimitExceededException.java
  modified:
    - src/main/java/com/omnistock/shared/security/SecurityConfig.java
    - src/main/java/com/omnistock/shared/exception/GlobalExceptionHandler.java
    - src/main/resources/application.yml
decisions:
  - "RateLimitFilter placed in shared.config package (alongside JpaConfig, ModuleConfig) rather than shared.security — follows existing config class organization"
  - "Rate limit key uses IP address (X-Forwarded-For aware) — acceptable for portfolio scope; NAT/shared IP caveat documented in threat model"
  - "CORS default allows all origins (*) — production must override via cors.allowed-origins env var"
metrics:
  duration: ~5 min
  completed: "2026-05-21"
  tasks: 2
  files_created: 2
  files_modified: 3
---

# Phase 05 Plan 02: Rate Limiting & CORS Configuration Summary

**One-liner:** IP-based rate limiting on auth endpoints using Redis counters with configurable window, plus CORS configuration for cross-origin API access.

## Objective

Implement IP-based rate limiting on authentication endpoints to prevent brute-force attacks, and configure CORS for controlled cross-origin access.

## Tasks Completed

| # | Task | Type | Commit | Status |
|---|------|------|--------|--------|
| 1 | Create RateLimitFilter with Redis-backed counters | auto | 8337aa1 | Done |
| 2 | Register RateLimitFilter in SecurityConfig and configure CORS | auto | 7cadb14 | Done |

## Task Details

### Task 1: RateLimitFilter with Redis-backed counters

**Files created:**
- `RateLimitFilter.java` — `@Component` extending `OncePerRequestFilter`, filters only `/api/auth/login` and `/api/auth/signup`
- `RateLimitExceededException.java` — custom runtime exception for rate limit violations

**Files modified:**
- `GlobalExceptionHandler.java` — added `@ExceptionHandler(RateLimitExceededException.class)` returning 429 Too Many Requests

**Key implementation details:**
- Constructor injection: `RedisTemplate<String, Object>`, `maxAttempts` (default 5), `windowSeconds` (default 60)
- `shouldNotFilter()` returns true for non-auth paths — rate limiting scoped to login/signup only
- Redis key pattern: `rate_limit:login:{clientIp}`
- Uses `opsForValue().increment()` for atomic counter, sets TTL on first increment
- IP extraction: `X-Forwarded-For` header (first IP in comma-separated list) with fallback to `request.getRemoteAddr()`
- Sets `X-RateLimit-Remaining` header on successful requests

### Task 2: SecurityConfig integration and CORS

**Files modified:**
- `SecurityConfig.java` — constructor accepts `RateLimitFilter`, filter chain adds it before `JwtAuthenticationFilter`, CORS enabled with `Customizer.withDefaults()`, `corsConfigurationSource` bean with configurable origins
- `application.yml` — added `rate-limit.max-attempts: 5`, `rate-limit.window-seconds: 60`, `cors.allowed-origins: "*"`

**Filter chain order:**
1. `RateLimitFilter` (before `JwtAuthenticationFilter`)
2. `JwtAuthenticationFilter` (before `UsernamePasswordAuthenticationFilter`)

**CORS configuration:**
- Applied to `/api/**` paths
- Allowed methods: GET, POST, PUT, DELETE, OPTIONS
- Allowed headers: *
- Credentials: true
- Max age: 3600 seconds

## Deviations from Plan

None - plan executed exactly as written.

## Threat Flags

| Flag | File | Description |
|------|------|-------------|
| threat_rate_limit_bypass | RateLimitFilter.java | IP-based rate limiting can be bypassed via IP spoofing; X-Forwarded-For trust requires reverse proxy validation in production |
| threat_cors_wildcard | SecurityConfig.java | Default CORS allows all origins (`*`); production must restrict via `cors.allowed-origins` environment variable |

## Known Stubs

None.

## Verification Results

- `mvn compile` succeeds with no errors
- `RateLimitFilter` extends `OncePerRequestFilter` and uses `RedisTemplate` for counters
- `RateLimitExceededException` exists in `com.omnistock.shared.exception`
- `GlobalExceptionHandler` handles `RateLimitExceededException` returning 429
- `SecurityConfig` constructor accepts `RateLimitFilter`
- Filter chain includes `addFilterBefore(rateLimitFilter, JwtAuthenticationFilter.class)`
- `corsConfigurationSource` bean defined with configurable origins
- `application.yml` has `rate-limit.max-attempts`, `rate-limit.window-seconds`, `cors.allowed-origins`

## Self-Check: PASSED

- All created files verified present on disk
- Both commits verified in git log
