package com.omnistock.procurement.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ItemSupplierResponse(
    UUID id,
    UUID itemId,
    UUID supplierId,
    BigDecimal price,
    String purchaseUnit,
    boolean active,
    Instant createdAt,
    Instant updatedAt
) {
}
