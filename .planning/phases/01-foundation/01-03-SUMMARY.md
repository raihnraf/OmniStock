# Plan 01-03 Summary: JWT Authentication

## Objective
Implement JWT authentication with Spring Security: signup, login, token refresh, logout with Redis-based token revocation.

## What Was Built
- **JwtTokenProvider**: Access tokens (15min) + refresh tokens (7d) with HS256 signing. Claims: sub (email), roles, outletIds, tokenVersion, jti.
- **JwtAuthenticationFilter**: OncePerRequestFilter that validates Bearer tokens, checks Redis blacklist and tokenVersion, sets SecurityContext. Skips public paths.
- **TokenBlacklistService**: Redis operations for token_version counter and refresh token JTI blacklist.
- **CustomUserDetailsService**: Loads user by email, maps roles to GrantedAuthority with ROLE_ prefix.
- **SecurityConfig**: Stateless session, CSRF disabled, JWT filter before UsernamePasswordAuthenticationFilter, public paths permitAll, @EnableMethodSecurity.
- **AuthService**: signup (BCrypt, default STAFF), login (credential + tokenVersion check), refresh (token rotation + old JTI blacklist), logout (blacklist + tokenVersion in Redis + DB).
- **AuthController**: 4 endpoints — POST /api/auth/signup (201), /login (200), /refresh (200), /logout (204).
- **GlobalExceptionHandler**: Structured error responses for validation (400), access denied (403), email exists (409), token revoked (401), bad credentials (401), generic (500).
- **Auth DTOs**: SignupRequest, LoginRequest, RefreshTokenRequest, LoginResponse, TokenPair.

## Key Decisions
- PasswordEncoder moved from ModuleConfig to SecurityConfig (single source of truth for auth beans)
- Token version check on both login and refresh — immediately blocks deactivated users
- Refresh token rotation: each refresh blacklists the old JTI with remaining TTL
- Generic "Invalid email or password" message — never reveals whether email exists or password is wrong

## Verification
- `mvn compile` succeeds
- All security classes compile with Spring Security 7.x lambda DSL
- JJWT 0.13.0 API used correctly (verifyWith, parseSignedClaims)

## Deviations
- None from plan intent.
