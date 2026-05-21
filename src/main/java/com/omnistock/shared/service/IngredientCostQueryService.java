package com.omnistock.shared.service;

import java.math.BigDecimal;
import java.util.UUID;

public interface IngredientCostQueryService {
    BigDecimal getWeightedAverageCost(UUID itemId, UUID outletId);
    BigDecimal getLatestPurchasePrice(UUID itemId, UUID outletId);
}
