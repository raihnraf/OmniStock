package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record RecipeLineItemResponse(
    UUID id,
    UUID itemId,
    String itemName,
    BigDecimal quantity,
    String unit,
    BigDecimal unitCost,
    BigDecimal lineCost
) {}
