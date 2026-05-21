package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OutletCostComparisonResponse(
    List<OutletCostEntry> outlets
) {}
