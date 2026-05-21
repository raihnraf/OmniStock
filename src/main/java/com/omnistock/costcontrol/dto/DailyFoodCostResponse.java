package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record DailyFoodCostResponse(
    List<DailyCostEntry> entries
) {}
