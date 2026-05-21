package com.omnistock.costcontrol.dto;

import com.omnistock.costcontrol.domain.RecipeCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record RecipeRequest(
    @NotBlank(message = "Recipe name is required")
    @Size(max = 200, message = "Name must be at most 200 characters")
    String name,

    @NotNull(message = "Category is required")
    RecipeCategory category,

    @NotNull(message = "Selling price is required")
    @Positive(message = "Selling price must be positive")
    BigDecimal sellingPrice,

    @NotNull(message = "Yield quantity is required")
    @Positive(message = "Yield quantity must be positive")
    BigDecimal yieldQuantity,

    @NotBlank(message = "Yield unit is required")
    @Size(max = 30, message = "Yield unit must be at most 30 characters")
    String yieldUnit,

    @NotNull(message = "At least one line item is required")
    @Size(min = 1, message = "At least one line item is required")
    @Valid
    List<RecipeLineItemRequest> lineItems
) {}
