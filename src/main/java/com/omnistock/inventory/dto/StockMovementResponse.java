package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockMovementResponse(
    UUID id,
    String itemName,
    String itemCode,
    String outletName,
    MovementType movementType,
    BigDecimal quantity,
    BigDecimal unitCost,
    String reason,
    UUID referenceId,
    String referenceType,
    String createdBy,
    Instant createdAt
) {
}
