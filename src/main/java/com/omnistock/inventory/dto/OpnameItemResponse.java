package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OpnameItemResponse(
    UUID id,
    UUID itemId,
    String itemName,
    String itemCode,
    String baseUnit,
    BigDecimal systemQuantity,
    BigDecimal physicalQuantity,
    BigDecimal variance,
    BigDecimal unitCost,
    BigDecimal varianceValue,
    Instant countedAt,
    String notes
) {
}
