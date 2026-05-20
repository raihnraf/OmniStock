package com.omnistock.inventory.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferLineItemResponse(
    UUID id,
    String itemName,
    String itemCode,
    String baseUnit,
    BigDecimal quantity,
    BigDecimal receivedQuantity,
    BigDecimal unitCost,
    String notes
) {
}
