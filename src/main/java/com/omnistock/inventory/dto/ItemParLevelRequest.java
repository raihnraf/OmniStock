package com.omnistock.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemParLevelRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Min level is required")
    @Positive(message = "Min level must be positive")
    BigDecimal minLevel,

    @NotNull(message = "Max level is required")
    @Positive(message = "Max level must be positive")
    BigDecimal maxLevel
) {
}
