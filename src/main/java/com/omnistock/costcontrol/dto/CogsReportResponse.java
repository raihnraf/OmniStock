package com.omnistock.costcontrol.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CogsReportResponse(
    UUID outletId,
    LocalDate periodStart,
    LocalDate periodEnd,
    BigDecimal beginningInventoryValue,
    BigDecimal purchasesValue,
    BigDecimal endingInventoryValue,
    BigDecimal cogs
) {}
