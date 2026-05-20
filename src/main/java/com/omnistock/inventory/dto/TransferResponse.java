package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferResponse(
    UUID id,
    String transferNumber,
    String sourceOutletName,
    String destinationOutletName,
    TransferStatus status,
    int lineItemCount,
    BigDecimal totalQuantity,
    Instant createdAt,
    Instant dispatchedAt,
    Instant receivedAt
) {
}
