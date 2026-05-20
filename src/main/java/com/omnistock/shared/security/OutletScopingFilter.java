package com.omnistock.shared.security;

import com.omnistock.shared.config.CurrentOutletContext;
import com.omnistock.shared.domain.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.EntityManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.hibernate.Session;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.Base64;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@Order(2)
public class OutletScopingFilter extends OncePerRequestFilter {

    private final EntityManager entityManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final SecretKey jwtKey;

    public OutletScopingFilter(EntityManager entityManager,
                               JwtTokenProvider jwtTokenProvider,
                               @Value("${jwt.secret}") String secret) {
        this.entityManager = entityManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.jwtKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.startsWith("/api/auth/")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/api-docs")
                || path.startsWith("/v3/api-docs")
                || path.startsWith("/actuator/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = extractBearerToken(request);
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Set<Role> roles = jwtTokenProvider.getRolesFromToken(token);
            CurrentOutletContext.setAdmin(roles.contains(Role.ADMIN));

            if (roles.contains(Role.ADMIN)) {
                filterChain.doFilter(request, response);
                return;
            }

            Claims claims = Jwts.parser()
                    .verifyWith(jwtKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            @SuppressWarnings("unchecked")
            java.util.List<?> outletIdStrings = claims.get("outletIds", java.util.List.class);
            Set<UUID> outletIds = outletIdStrings != null
                    ? outletIdStrings.stream().map(o -> UUID.fromString(o.toString())).collect(Collectors.toSet())
                    : Set.of();

            CurrentOutletContext.setOutletIds(outletIds);

            if (!outletIds.isEmpty()) {
                Session session = entityManager.unwrap(Session.class);
                session.enableFilter("outletScope")
                        .setParameter("outletIds", outletIds);
            }

            filterChain.doFilter(request, response);
        } finally {
            CurrentOutletContext.clear();
            try {
                Session session = entityManager.unwrap(Session.class);
                session.disableFilter("outletScope");
            } catch (Exception ignored) {
            }
        }
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}
