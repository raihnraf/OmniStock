package com.omnistock.shared.dto;

import com.omnistock.shared.domain.Role;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    String fullName,
    Set<Role> roles,
    List<OutletResponse> outlets,
    boolean isActive,
    Instant createdAt
) {
}
