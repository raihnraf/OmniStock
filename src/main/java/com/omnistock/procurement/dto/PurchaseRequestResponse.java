package com.omnistock.procurement.dto;

import com.omnistock.procurement.domain.PRStatus;

import java.time.Instant;
import java.util.UUID;

public record PurchaseRequestResponse(
    UUID id,
    String prNumber,
    UUID outletId,
    UUID requesterId,
    String requesterName,
    UUID preferredSupplierId,
    String supplierName,
    PRStatus status,
    String rejectionReason,
    String notes,
    Instant createdAt,
    Instant updatedAt,
    Instant submittedAt,
    Instant approvedAt,
    int lineItemCount
) {
}
