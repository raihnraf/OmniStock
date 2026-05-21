package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyCostEntry(
    LocalDate date,
    BigDecimal totalFoodCost,
    BigDecimal totalSalesValue
) {}
