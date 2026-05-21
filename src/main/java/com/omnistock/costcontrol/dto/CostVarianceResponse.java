package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CostVarianceResponse(
    UUID outletId,
    LocalDate periodStart,
    LocalDate periodEnd,
    List<VarianceItemDetail> topVarianceItems
) {}
