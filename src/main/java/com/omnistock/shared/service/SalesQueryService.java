package com.omnistock.shared.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public interface SalesQueryService {
    BigDecimal getTotalSalesByRecipe(UUID outletId, UUID recipeId, LocalDate start, LocalDate end);
    Map<UUID, BigDecimal> getTotalSalesByRecipeGrouped(UUID outletId, LocalDate start, LocalDate end);
}
