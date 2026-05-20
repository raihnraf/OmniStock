package com.omnistock.shared.dto;

import com.omnistock.shared.domain.Role;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateUserRolesRequest(
    @NotEmpty Set<Role> roles
) {
}
