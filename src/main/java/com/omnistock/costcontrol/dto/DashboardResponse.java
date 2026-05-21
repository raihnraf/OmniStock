package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DashboardResponse(
    UUID outletId,
    LocalDate periodStart,
    LocalDate periodEnd,
    DailyFoodCostResponse dailyFoodCost,
    TopWastedItemsResponse topWastedItems,
    PurchaseTrendResponse purchaseTrend,
    OutletCostComparisonResponse outletComparison
) {}
