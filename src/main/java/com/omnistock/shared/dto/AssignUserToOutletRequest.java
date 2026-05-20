package com.omnistock.shared.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;
import java.util.UUID;

public record AssignUserToOutletRequest(
    @NotEmpty Set<UUID> outletIds
) {
}
