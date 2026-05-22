package com.omnistock.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record OpnameItemRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Physical quantity is required")
    @PositiveOrZero(message = "Physical quantity must not be negative")
    BigDecimal physicalQuantity,

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    String notes
) {
}
