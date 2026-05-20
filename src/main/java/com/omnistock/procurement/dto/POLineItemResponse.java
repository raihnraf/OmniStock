package com.omnistock.procurement.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record POLineItemResponse(
    UUID id,
    UUID purchaseOrderId,
    UUID itemId,
    BigDecimal orderedQuantity,
    BigDecimal receivedQuantity,
    BigDecimal agreedUnitPrice,
    String purchaseUnit,
    boolean isFullyReceived
) {
}
