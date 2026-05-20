package com.omnistock.procurement.dto;

import com.omnistock.procurement.domain.POStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PurchaseOrderResponse(
    UUID id,
    String poNumber,
    UUID outletId,
    UUID supplierId,
    String supplierName,
    UUID sourcePurchaseRequestId,
    String prNumber,
    POStatus status,
    String notes,
    Instant createdAt,
    Instant updatedAt,
    Instant issuedAt,
    int lineItemCount,
    BigDecimal totalOrderedValue
) {
}
