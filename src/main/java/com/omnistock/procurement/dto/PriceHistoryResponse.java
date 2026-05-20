package com.omnistock.procurement.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PriceHistoryResponse(
    UUID id,
    UUID itemId,
    UUID supplierId,
    BigDecimal previousPrice,
    BigDecimal newPrice,
    Instant effectiveDate,
    String changedBy,
    Instant createdAt
) {
}
