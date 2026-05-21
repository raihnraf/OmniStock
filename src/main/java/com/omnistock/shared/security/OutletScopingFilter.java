package com.omnistock.shared.security;

import com.omnistock.shared.config.CurrentOutletContext;
import com.omnistock.shared.domain.Role;
import io.jsonwebtoken.Claims;
import jakarta.persistence.EntityManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.hibernate.Session;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@Order(100)
public class OutletScopingFilter extends OncePerRequestFilter {

    private final EntityManager entityManager;
    private final JwtTokenProvider jwtTokenProvider;

    public OutletScopingFilter(EntityManager entityManager,
                               JwtTokenProvider jwtTokenProvider) {
        this.entityManager = entityManager;
        this.jwtTokenProvider = jwtTokenProvider;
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

            Claims claims = jwtTokenProvider.parseClaims(token);

            @SuppressWarnings("unchecked")
            java.util.List<?> outletIdStrings = claims.get("outletIds", java.util.List.class);
            Set<UUID> outletIds = outletIdStrings != null
                    ? outletIdStrings.stream().map(o -> UUID.fromString(o.toString())).collect(Collectors.toSet())
                    : Set.of();

            CurrentOutletContext.setOutletIds(outletIds);

            if (!outletIds.isEmpty() || roles.contains(Role.ADMIN)) {
                Session session = entityManager.unwrap(Session.class);
                UUID[] outletIdArray = outletIds.toArray(new UUID[0]);
                // Enable filters for all modules
                try {
                    session.enableFilter("inventoryOutletScope")
                            .setParameter("outletIds", outletIdArray);
                } catch (Exception e) {
                    // Filter may not be defined in this session
                }
                try {
                    session.enableFilter("procurementOutletScope")
                            .setParameter("outletIds", outletIdArray);
                } catch (Exception e) {
                    // Filter may not be defined in this session
                }
                try {
                    session.enableFilter("costcontrolOutletScope")
                            .setParameter("outletIds", outletIdArray);
                } catch (Exception e) {
                    // Filter may not be defined in this session
                }
                try {
                    session.enableFilter("outletScope")
                            .setParameter("outletIds", outletIdArray);
                } catch (Exception e) {
                    // Filter may not be defined in this session
                }
            }

            filterChain.doFilter(request, response);
        } finally {
            CurrentOutletContext.clear();
            try {
                Session session = entityManager.unwrap(Session.class);
                session.disableFilter("outletScope");
                session.disableFilter("inventoryOutletScope");
                session.disableFilter("procurementOutletScope");
                session.disableFilter("costcontrolOutletScope");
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
