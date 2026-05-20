package com.omnistock.procurement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemSupplierRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Supplier ID is required")
    UUID supplierId,

    @NotNull(message = "Price is required")
    @Positive(message = "Price must be positive")
    BigDecimal price,

    @NotBlank(message = "Purchase unit is required")
    String purchaseUnit
) {
}
