package com.omnistock.procurement.dto;

import java.time.Instant;
import java.util.UUID;

public record GoodsReceiptResponse(
    UUID id,
    String grNumber,
    UUID purchaseOrderId,
    String poNumber,
    UUID outletId,
    UUID receiverId,
    Instant receivedAt,
    String notes,
    Instant createdAt,
    Instant updatedAt,
    int lineItemCount
) {
}
