package com.omnistock.costcontrol.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SalesEntryRequest(
    @NotNull(message = "Recipe ID is required")
    UUID recipeId,

    @NotNull(message = "Quantity sold is required")
    @Positive(message = "Quantity sold must be positive")
    BigDecimal quantitySold,

    @NotNull(message = "Sale date is required")
    LocalDate saleDate
) {}
