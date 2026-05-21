package com.omnistock.costcontrol.dto;

import com.omnistock.costcontrol.domain.RecipeCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RecipeResponse(
    UUID id,
    UUID outletId,
    String name,
    RecipeCategory category,
    BigDecimal sellingPrice,
    BigDecimal yieldQuantity,
    String yieldUnit,
    BigDecimal totalCost,
    BigDecimal foodCostPercentage,
    BigDecimal margin,
    BigDecimal recommendedSellingPrice,
    Instant createdAt,
    Instant updatedAt,
    List<RecipeLineItemResponse> lineItems
) {}
