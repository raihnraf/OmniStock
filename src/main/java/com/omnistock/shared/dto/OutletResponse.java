package com.omnistock.shared.dto;

import com.omnistock.shared.domain.OutletType;

import java.time.Instant;
import java.util.UUID;

public record OutletResponse(
    UUID id,
    OutletType type,
    String name,
    String code,
    String address,
    boolean isActive,
    Instant createdAt
) {
}
