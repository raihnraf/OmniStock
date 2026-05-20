package com.omnistock.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record UnitConversionRequest(
    @NotBlank(message = "From unit is required")
    String fromUnit,

    @NotBlank(message = "To unit is required")
    String toUnit,

    @NotNull(message = "Factor is required")
    @Positive(message = "Factor must be positive")
    BigDecimal factor
) {
}
