package com.omnistock.shared.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Cross-module event published when goods are received against a purchase order.
 * Lives in the shared module so both procurement (publisher) and inventory (listener) can import it.
 * Contains all data needed for inventory to create a STOCK_IN movement.
 */
public record GoodsReceivedEvent(
    UUID itemId,
    UUID outletId,
    BigDecimal quantity,
    BigDecimal unitCost,
    String poNumber,
    String receiptNumber,
    Instant occurredAt
) {
    public GoodsReceivedEvent {
        Objects.requireNonNull(itemId, "itemId must not be null");
        Objects.requireNonNull(outletId, "outletId must not be null");
        Objects.requireNonNull(quantity, "quantity must not be null");
        Objects.requireNonNull(unitCost, "unitCost must not be null");
    }
}
