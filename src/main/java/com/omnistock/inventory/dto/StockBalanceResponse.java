package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockBalanceResponse(
    UUID itemId,
    String itemName,
    String itemCode,
    String baseUnit,
    BigDecimal balance,
    UUID outletId,
    String outletName,
    Instant lastUpdated
) {
}
