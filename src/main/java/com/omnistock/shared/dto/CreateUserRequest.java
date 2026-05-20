package com.omnistock.shared.dto;

import com.omnistock.shared.domain.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateUserRequest(
    @NotBlank String email,
    @NotBlank @Size(min = 8) String password,
    String fullName,
    Set<Role> roles,
    Set<UUID> outletIds
) {
}
