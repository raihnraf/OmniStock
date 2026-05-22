package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.MovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record StockMovementRequest(
    @NotNull(message = "Movement type is required")
    MovementType movementType,

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be positive")
    BigDecimal quantity,

    @Positive(message = "Unit cost must be positive")
    BigDecimal unitCost,

    @Size(max = 100, message = "Reason must not exceed 100 characters")
    String reason,

    UUID referenceId,

    @Size(max = 50, message = "Reference type must not exceed 50 characters")
    String referenceType
) {
}
