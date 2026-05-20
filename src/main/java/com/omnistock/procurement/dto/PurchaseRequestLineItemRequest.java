package com.omnistock.procurement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseRequestLineItemRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Requested quantity is required")
    @Positive(message = "Requested quantity must be positive")
    BigDecimal requestedQuantity,

    BigDecimal estimatedPrice,

    @NotBlank(message = "Purchase unit is required")
    String purchaseUnit
) {
}
