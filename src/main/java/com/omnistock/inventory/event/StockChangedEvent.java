package com.omnistock.inventory.event;

import com.omnistock.inventory.domain.MovementType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record StockChangedEvent(
    UUID itemId,
    UUID outletId,
    MovementType movementType,
    BigDecimal quantity,
    BigDecimal newBalance,
    Instant occurredAt
) {
}
