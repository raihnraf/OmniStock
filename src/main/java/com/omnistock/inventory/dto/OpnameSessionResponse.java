package com.omnistock.inventory.dto;

import com.omnistock.inventory.domain.OpnameStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record OpnameSessionResponse(
    UUID id,
    UUID outletId,
    String outletName,
    LocalDate periodStart,
    LocalDate periodEnd,
    OpnameStatus status,
    int itemCount,
    Instant createdAt,
    Instant submittedAt,
    Instant approvedAt
) {
}
