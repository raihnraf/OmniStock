package com.omnistock.procurement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record POLineItemRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Ordered quantity is required")
    @Positive(message = "Ordered quantity must be positive")
    BigDecimal orderedQuantity,

    @NotNull(message = "Agreed unit price is required")
    @Positive(message = "Agreed unit price must be positive")
    BigDecimal agreedUnitPrice,

    @NotBlank(message = "Purchase unit is required")
    String purchaseUnit
) {
}
