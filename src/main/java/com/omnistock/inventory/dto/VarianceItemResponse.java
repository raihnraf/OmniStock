package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record VarianceItemResponse(
    String itemName,
    String itemCode,
    String baseUnit,
    BigDecimal systemQuantity,
    BigDecimal physicalQuantity,
    BigDecimal variance,
    BigDecimal variancePercentage,
    BigDecimal unitCost,
    BigDecimal varianceValue
) {
}
