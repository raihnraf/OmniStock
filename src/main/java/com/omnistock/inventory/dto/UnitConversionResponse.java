package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record UnitConversionResponse(
    UUID id,
    UUID itemId,
    String itemName,
    String fromUnit,
    String toUnit,
    BigDecimal factor
) {
}
