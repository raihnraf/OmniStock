package com.omnistock.procurement.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseRequestLineItemResponse(
    UUID id,
    UUID purchaseRequestId,
    UUID itemId,
    BigDecimal requestedQuantity,
    BigDecimal estimatedPrice,
    String purchaseUnit
) {
}
