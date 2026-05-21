package com.omnistock.costcontrol.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record RecipeLineItemRequest(
    @NotNull(message = "Item ID is required")
    UUID itemId,

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be positive")
    BigDecimal quantity,

    @NotBlank(message = "Unit is required")
    String unit
) {}
