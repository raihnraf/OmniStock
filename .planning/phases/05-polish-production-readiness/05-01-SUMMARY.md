---
phase: 05-polish-production-readiness
plan: 01
subsystem: auth
tags: [jwt, rs256, rsa, asymmetric-signing, token-rotation, spring-security]

# Dependency graph
requires:
  - phase: 01-foundation
    provides: JWT auth foundation with HMAC-SHA, TokenBlacklistService, AuthService
provides:
  - RS256 asymmetric JWT signing replacing HMAC-SHA shared secret
  - Refresh token rotation enforcement via existing blacklist mechanism
  - Production profile with mandatory JWT env var enforcement
affects: [all phases consuming JWT tokens — token validation now uses public key]

# Tech tracking
tech-stack:
  added: []
  patterns: [RS256 asymmetric JWT signing, PEM key parsing from base64 config, production profile with :? env var enforcement]

key-files:
  created:
    - src/main/resources/application-prod.yml
  modified:
    - src/main/java/com/omnistock/shared/security/JwtTokenProvider.java
    - src/main/java/com/omnistock/shared/security/SecurityConfig.java
    - src/main/resources/application.yml

key-decisions:
  - "Used JJWT SignatureAlgorithm.RS256 with RSA 2048-bit keypair for asymmetric signing"
  - "Dev defaults use throwaway RSA keypair — production must provide real keys via env vars"
  - "AuthService requires no code changes — rotation logic already correct, RS256 is transparent via JwtTokenProvider"

patterns-established:
  - "RS256 pattern: private key signs, public key validates — eliminates shared secret risk"
  - "PEM parsing: base64-encoded PEM strings in config, parsed at startup with KeyFactory"
  - "Production enforcement: Spring :? syntax fails startup if required env vars are missing"

requirements-completed: []

# Metrics
duration: ~5min
completed: 2026-05-21
---

# Phase 05 Plan 01: RS256 JWT Migration Summary

**Migrate JWT from HMAC-SHA shared secret to RS256 asymmetric signing with refresh token rotation and production profile configuration**

## Performance

- **Duration:** ~5 min
- **Started:** 2026-05-21T04:00:00Z
- **Completed:** 2026-05-21T04:05:00Z
- **Tasks:** 3
- **Files modified:** 4

## Accomplishments

- JwtTokenProvider migrated from HMAC-SHA (SecretKey) to RS256 (RSAPublicKey/RSAPrivateKey) with PEM parsing
- SecurityConfig exposes RSAPublicKey bean for token validation injection
- application.yml configured with base64-encoded RSA keypair (throwaway dev defaults)
- application-prod.yml created with mandatory JWT env var enforcement via `:?` syntax
- AuthService refresh token rotation verified intact — no code changes needed

## Task Commits

Each task was committed atomically:

1. **Task 1: Migrate JwtTokenProvider from HMAC-SHA to RS256** - `780bba6` (feat)
2. **Task 2: Add RSAPublicKey bean to SecurityConfig** - `1200d7c` (feat)
3. **Task 3: Configure RS256 keypair in application.yml and create prod profile** - `794fd86` (feat)

**Plan metadata:** pending (docs: complete plan)

## Files Created/Modified

- `src/main/java/com/omnistock/shared/security/JwtTokenProvider.java` — RS256 signing, PEM parsing, public key validation
- `src/main/java/com/omnistock/shared/security/SecurityConfig.java` — RSAPublicKey bean definition
- `src/main/resources/application.yml` — jwt.private-key and jwt.public-key replacing jwt.secret
- `src/main/resources/application-prod.yml` — Production profile with mandatory env vars and production logging

## Decisions Made

- Used throwaway 2048-bit RSA keypair as dev defaults — generated fresh with openssl for this plan
- No changes to AuthService — existing refresh rotation (blacklist old JTI, issue new RT) works transparently with RS256
- No changes to SecurityFilterChain — JWT validation happens in JwtAuthenticationFilter, not the filter chain

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

**JWT keypair configuration required for production deployment:**

1. Generate a real RSA 2048-bit (or larger) keypair:
   ```bash
   openssl genpkey -algorithm RSA -out private_key.pem -pkeyopt rsa_keygen_bits:2048
   openssl rsa -pubout -in private_key.pem -out public_key.pem
   ```
2. Base64-encode both files:
   ```bash
   export JWT_PRIVATE_KEY=$(cat private_key.pem | base64 -w0)
   export JWT_PUBLIC_KEY=$(cat public_key.pem | base64 -w0)
   ```
3. Set these environment variables in the production Docker/container environment
4. Activate prod profile: `--spring.profiles.active=prod`

**Dev environment:** No setup required — throwaway keypair is embedded in application.yml defaults.

## Next Phase Readiness

- RS256 migration complete — all JWT tokens now signed with private key, validated with public key
- Production profile ready for Docker deployment with env var enforcement
- No blockers for subsequent polish phases

## Self-Check: PASSED

All 11 verification checks passed: SUMMARY.md exists, RS256 fields in JwtTokenProvider, RSAPublicKey bean in SecurityConfig, application.yml configured with keypair (no secret), application-prod.yml with :? enforcement, all 3 commits verified in git log.

---
*Phase: 05-polish-production-readiness*
*Completed: 2026-05-21*
