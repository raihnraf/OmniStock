package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LowStockAlertResponse(
    UUID itemId,
    String itemName,
    String itemCode,
    String baseUnit,
    BigDecimal currentBalance,
    BigDecimal minLevel,
    BigDecimal maxLevel,
    BigDecimal suggestedReorderQty,
    String alertStatus,
    Instant createdAt
) {
}
