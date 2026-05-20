package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record VarianceReportResponse(
    UUID sessionId,
    String outletName,
    LocalDate periodStart,
    LocalDate periodEnd,
    BigDecimal totalVarianceValue,
    int itemCount,
    List<VarianceItemResponse> items
) {
}
