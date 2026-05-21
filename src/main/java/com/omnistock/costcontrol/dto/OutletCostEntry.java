package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record OutletCostEntry(
    UUID outletId,
    String outletName,
    String outletType,
    BigDecimal foodCostPercentage,
    BigDecimal theoreticalCost,
    BigDecimal actualCost,
    BigDecimal variance,
    int rank
) {}
