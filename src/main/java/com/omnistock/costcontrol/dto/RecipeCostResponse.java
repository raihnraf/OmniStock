package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record RecipeCostResponse(
    UUID recipeId,
    String recipeName,
    BigDecimal totalCost,
    BigDecimal yieldAdjustedCost,
    BigDecimal foodCostPercentage,
    BigDecimal margin,
    BigDecimal recommendedSellingPrice,
    List<RecipeLineCostResponse> lineCosts
) {}
