package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.ItemCategory;

import java.time.Instant;
import java.util.UUID;

public record ItemResponse(
    UUID id,
    UUID outletId,
    String outletName,
    ItemCategory category,
    String name,
    String code,
    String description,
    String baseUnit,
    boolean isActive,
    Instant createdAt,
    Instant updatedAt
) {
}
