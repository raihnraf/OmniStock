package com.omnistock.procurement.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record GoodsReceiptLineItemRequest(
    @NotNull(message = "PO line item ID is required")
    UUID poLineItemId,

    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Actual quantity is required")
    @Positive(message = "Actual quantity must be positive")
    BigDecimal actualQuantity,

    @NotNull(message = "Actual unit cost is required")
    @Positive(message = "Actual unit cost must be positive")
    BigDecimal actualUnitCost
) {
}
