package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TheoreticalVsActualResponse(
    UUID outletId,
    LocalDate periodStart,
    LocalDate periodEnd,
    BigDecimal theoreticalFoodCost,
    BigDecimal actualFoodCost,
    BigDecimal costVariance,
    BigDecimal variancePercentage,
    String varianceInterpretation
) {}
